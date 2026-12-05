package com.example.ai

import android.util.Log
import com.example.domain.CourseRecommendationEngine
import com.example.model.CefrLevel
import com.example.model.LanguageCatalog
import com.example.model.LearningGoal
import com.example.model.SessionFeedbackResult
import com.example.model.SpeakingAssessmentResult
import com.example.model.TutorContext
import com.example.model.TutorMood
import com.example.model.TutorSessionMode
import com.example.model.TutorTurn
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GeminiTutorRepo"
private const val PRIMARY_TIMEOUT_MS = 14_000L
private const val FALLBACK_TIMEOUT_MS = 24_000L
private const val RETRY_DELAY_MS = 450L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|500|502|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "timeout",
    "timed out",
    "connection reset",
    "unable to resolve host",
    "network",
)

private data class ModelKey(
    val knownCode: String,
    val targetCode: String,
    val accentId: String,
    val mood: TutorMood,
    val mode: TutorSessionMode,
    val levelCode: String,
    val lessonTag: String
)

private data class ModelPair(
    val primary: GenerativeModel,
    val fallback: GenerativeModel
)

class GeminiTutorRepository {

    private val modelCache = mutableMapOf<ModelKey, ModelPair>()

    private val tutorTurnSchema = Schema.obj(
        properties = mapOf(
            "reactionMood" to Schema.enumeration(
                values = listOf("SCOLD", "PRAISE", "NEUTRAL"),
                description = "Mascot expression"
            ),
            "isCorrect" to Schema.boolean(
                description = "True if learner attempt is accurate or natural enough"
            ),
            "spokenFeedback" to Schema.string(
                description = "1-2 short natural conversational sentences"
            ),
            "nextPhraseTarget" to Schema.string(
                description = "Short phrase or conversational prompt in target language"
            ),
            "romanizedGuide" to Schema.string(
                description = "Phonetic pronunciation in Latin letters if helpful"
            ),
            "meaningInKnownLanguage" to Schema.string(
                description = "Short translation or hint in known language"
            )
        )
    )

    private val assessmentSchema = Schema.obj(
        properties = mapOf(
            "overall_score" to Schema.integer(description = "0 to 100 overall speaking score"),
            "estimated_level" to Schema.enumeration(
                values = listOf("A1", "A2", "B1", "B2", "C1", "C2"),
                description = "Estimated CEFR level"
            ),
            "grammar_score" to Schema.integer(description = "0 to 100 grammar score"),
            "vocabulary_score" to Schema.integer(description = "0 to 100 vocabulary score"),
            "fluency_score" to Schema.integer(description = "0 to 100 fluency and sentence formation score"),
            "pronunciation_score" to Schema.integer(
                description = "0 to 100 pronunciation score ONLY when audio was used, otherwise null",
                nullable = true
            ),
            "strengths" to Schema.array(Schema.string(), description = "2 to 4 concise strengths"),
            "weaknesses" to Schema.array(Schema.string(), description = "2 to 4 concise areas to improve"),
            "recommended_daily_minutes" to Schema.integer(description = "Recommended daily study minutes"),
            "recommended_learning_goal" to Schema.enumeration(
                values = listOf("daily_conversation", "professional", "accent_training", "general_fluency"),
                description = "Best matching learning goal ID"
            ),
            "recommended_course_duration" to Schema.integer(description = "Estimated days for personalized roadmap"),
            "learning_topics" to Schema.array(Schema.string(), description = "4 to 6 personalized learning topics"),
            "assessment_summary" to Schema.string(description = "Warm 2-sentence encouraging summary")
        )
    )

    private val sessionFeedbackSchema = Schema.obj(
        properties = mapOf(
            "overall_performance" to Schema.string(description = "Concise encouraging 1-2 sentence performance overview"),
            "mistakes" to Schema.array(Schema.string(), description = "Up to 4 specific learner mistakes from the chat"),
            "corrected_sentences" to Schema.array(Schema.string(), description = "Natural target-language corrections matching mistakes"),
            "new_vocabulary" to Schema.array(Schema.string(), description = "Up to 4 helpful words formatted as 'word - meaning'"),
            "pronunciation_feedback" to Schema.string(
                description = "Pronunciation feedback ONLY if audio was used, otherwise null",
                nullable = true
            ),
            "next_suggestion" to Schema.string(description = "Actionable next practice suggestion"),
            "xp_earned" to Schema.integer(description = "XP earned between 15 and 80")
        )
    )

    private fun tutorGenerationConfig(level: ThinkingLevel, schema: Schema = tutorTurnSchema, maxTokens: Int = 512) =
        generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            temperature = 0.7f
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }

    private fun buildSystemInstruction(ctx: TutorContext): Content {
        val moodRule = when {
            ctx.sessionMode == TutorSessionMode.SPEAKING_ASSESSMENT ->
                "Persona: Buddy, a warm, perceptive AI speaking evaluator conducting a natural conversation—never a rigid school exam."
            ctx.mood == TutorMood.PLAYFUL_ROAST ->
                "Persona: Buddy, a hilarious dramatic cartoon cat tutor. On mistakes, roast playfully in ${ctx.knownLanguage.name} — strictly safe & comedic, never profanity or slurs. On success, celebrate."
            else ->
                "Persona: Buddy, a warm, upbeat cartoon cat tutor giving clear, encouraging guidance."
        }

        val completedNote = if (ctx.completedLessonTitles.isNotEmpty()) {
            "Already completed lessons (do NOT repeat beginner basics covered here): ${ctx.completedLessonTitles.take(6).joinToString(", ")}."
        } else {
            ""
        }

        val weaknessNote = if (ctx.weaknesses.isNotEmpty()) {
            "Learner weaknesses to gently reinforce: ${ctx.weaknesses.take(4).joinToString(", ")}."
        } else {
            ""
        }

        val vocabNote = if (ctx.learnedVocabulary.isNotEmpty()) {
            "Known vocabulary to reuse naturally: ${ctx.learnedVocabulary.take(6).joinToString(", ")}."
        } else {
            ""
        }

        val modeInstruction = when (ctx.sessionMode) {
            TutorSessionMode.SPEAKING_ASSESSMENT -> """
                Conduct a natural speaking assessment in ${ctx.targetLanguage.name} (${ctx.accent.label}).
                Use ${ctx.knownLanguage.name} ONLY briefly if the learner asks for clarification or gets stuck.
                Start with an approachable practical question, then gradually increase complexity based on their answers to evaluate grammar, vocabulary, fluency, sentence formation, and confidence.
                Put your conversational question or follow-up prompt in nextPhraseTarget (in ${ctx.targetLanguage.name}), and brief reaction in spokenFeedback.
            """.trimIndent()

            TutorSessionMode.LESSON_PRACTICE -> """
                Teach lesson "${ctx.currentLessonTitle}" (topic: ${ctx.currentLessonTopic}).
                Objective: ${ctx.currentLessonObjective}.
                Adapt to CEFR level ${ctx.cefrLevel.code}. Speak and model ${ctx.accent.label} (${ctx.accent.voiceHint}).
                Give 1 short reaction in ${ctx.knownLanguage.name} and 1 practical ${ctx.targetLanguage.name} phrase/question to practice next.
            """.trimIndent()

            TutorSessionMode.FREE_PRACTICE -> """
                Teach ${ctx.targetLanguage.name} (${ctx.accent.label} accent) to a ${ctx.knownLanguage.name} speaker at CEFR ${ctx.cefrLevel.code} level.
                Goal: ${ctx.learningGoal.title}. ${if (ctx.scenarioPrompt.isNotBlank()) "Scenario: ${ctx.scenarioPrompt}." else ""}
                Keep spokenFeedback to 1 short TTS-friendly sentence and nextPhraseTarget to 2-8 natural words in ${ctx.targetLanguage.name}.
            """.trimIndent()
        }

        return content {
            text(
                """
                $moodRule
                $modeInstruction
                $completedNote
                $weaknessNote
                $vocabNote
                """.trimIndent()
            )
        }
    }

    private fun getModelPair(ctx: TutorContext): ModelPair {
        val key = ModelKey(
            knownCode = ctx.knownLanguage.code,
            targetCode = ctx.targetLanguage.code,
            accentId = ctx.accent.id,
            mood = ctx.mood,
            mode = ctx.sessionMode,
            levelCode = ctx.cefrLevel.code,
            lessonTag = ctx.currentLessonTitle.take(32) + "|" + ctx.scenarioPrompt.take(24)
        )
        return modelCache.getOrPut(key) {
            val instruction = buildSystemInstruction(ctx)
            ModelPair(
                primary = Firebase.ai.generativeModel(
                    modelName = "gemini-3.5-flash-lite",
                    generationConfig = tutorGenerationConfig(ThinkingLevel.MINIMAL),
                    systemInstruction = instruction
                ),
                fallback = Firebase.ai.generativeModel(
                    modelName = "gemini-4-hydrogen",
                    generationConfig = tutorGenerationConfig(ThinkingLevel.LOW),
                    systemInstruction = instruction
                )
            )
        }
    }

    private fun isNonTransientAuthOrClientError(e: Exception): Boolean {
        val message = e.message.orEmpty().lowercase()
        return "app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (isNonTransientAuthOrClientError(e)) return false
        if (e is RequestTimeoutException || e is QuotaExceededException ||
            e is IOException || e is SocketTimeoutException
        ) {
            return true
        }
        val message = e.message.orEmpty().lowercase()
        if (e is ServerException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; trying fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure (${e.message}); retrying", e)
            delay(RETRY_DELAY_MS)
            try {
                return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
            } catch (retryTimeout: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
            } catch (retryCancel: CancellationException) {
                throw retryCancel
            } catch (retryEx: Exception) {
                if (!isTransientAiFailure(retryEx)) throw retryEx
            }
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun startSession(ctx: TutorContext): TutorTurn {
        val prompt = when (ctx.sessionMode) {
            TutorSessionMode.SPEAKING_ASSESSMENT ->
                "Begin the conversational speaking assessment! Welcome the learner briefly in ${ctx.knownLanguage.name} (1 short friendly line in spokenFeedback) and ask your first simple, warm opening question in ${ctx.targetLanguage.name} (${ctx.accent.label}) inside nextPhraseTarget. Set reactionMood=NEUTRAL, isCorrect=true."
            TutorSessionMode.LESSON_PRACTICE ->
                "Start lesson '${ctx.currentLessonTitle}'. Briefly introduce the focus in ${ctx.knownLanguage.name} and give 1 practical ${ctx.targetLanguage.name} phrase/question to practice inside nextPhraseTarget. Set reactionMood=NEUTRAL, isCorrect=true."
            TutorSessionMode.FREE_PRACTICE ->
                if (ctx.scenarioPrompt.isNotBlank()) {
                    "Start the roleplay scenario: ${ctx.scenarioPrompt}. Set the scene in 1 brief ${ctx.knownLanguage.name} line and say your opening line in ${ctx.targetLanguage.name} (${ctx.accent.label}) inside nextPhraseTarget. Set reactionMood=NEUTRAL, isCorrect=true."
                } else {
                    "Greet in ${ctx.knownLanguage.name} and give 1 natural ${ctx.targetLanguage.name} (${ctx.accent.label}) phrase suited for ${ctx.cefrLevel.code} level. Set reactionMood=NEUTRAL, isCorrect=true."
                }
        }
        return requestTurn(ctx = ctx, history = emptyList(), userPrompt = prompt)
    }

    suspend fun evaluateAttempt(
        ctx: TutorContext,
        expectedPhrase: String,
        userAttempt: String,
        history: List<Content>,
        turnIndex: Int = 1
    ): TutorTurn {
        val prompt = when (ctx.sessionMode) {
            TutorSessionMode.SPEAKING_ASSESSMENT -> {
                val difficultyHint = when {
                    turnIndex <= 2 -> "Keep it friendly and slightly step up to everyday follow-up questions."
                    turnIndex <= 4 -> "Ask a practical question requiring past/future time, reasons, or opinions to test sentence formation."
                    else -> "Ask one slightly deeper situational question to confirm their upper CEFR ceiling."
                }
                """
                Assessment turn #$turnIndex.
                Previous prompt: "$expectedPhrase"
                Learner replied: "$userAttempt"
                Respond naturally in ${ctx.targetLanguage.name} (${ctx.accent.label}). Only use ${ctx.knownLanguage.name} briefly in spokenFeedback if clarification is needed.
                $difficultyHint
                Put your next conversational question in nextPhraseTarget.
                """.trimIndent()
            }
            else -> """
                Expected / prompt: "$expectedPhrase"
                User replied: "$userAttempt"
                Judge fairly (ignore minor STT spelling quirks). React in ${ctx.knownLanguage.name} and model ${ctx.accent.label} in nextPhraseTarget.
            """.trimIndent()
        }
        return requestTurn(ctx = ctx, history = history, userPrompt = prompt)
    }

    private suspend fun requestTurn(
        ctx: TutorContext,
        history: List<Content>,
        userPrompt: String
    ): TutorTurn {
        val models = getModelPair(ctx)
        val jsonString = runWithFallback(models.primary, models.fallback) { model ->
            val buffer = StringBuilder()
            if (history.isEmpty()) {
                model.generateContentStream(userPrompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
            } else {
                val chat = model.startChat(history = history)
                chat.sendMessageStream(userPrompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI tutor returned an empty response.")
        }

        val json = JSONObject(jsonString)
        return TutorTurn(
            reactionMood = json.optString("reactionMood", "NEUTRAL"),
            isCorrect = json.optBoolean("isCorrect", false),
            spokenFeedback = json.optString("spokenFeedback", ""),
            nextPhraseTarget = json.optString("nextPhraseTarget", ""),
            romanizedGuide = json.optString("romanizedGuide", ""),
            meaningInKnownLanguage = json.optString("meaningInKnownLanguage", "")
        )
    }

    suspend fun evaluateSpeakingAssessment(
        ctx: TutorContext,
        transcript: List<Pair<String, String>>,
        audioUsed: Boolean,
        preferredDailyMinutes: Int
    ): SpeakingAssessmentResult {
        val transcriptText = transcript.joinToString("\n") { (speaker, line) -> "$speaker: $line" }
        val prompt = """
            Evaluate this language speaking assessment conversation for a ${ctx.knownLanguage.name} speaker learning ${ctx.targetLanguage.name} (${ctx.accent.label}).
            Learner's stated goal: ${ctx.learningGoal.id} (${ctx.learningGoal.title}), daily available time: $preferredDailyMinutes minutes.
            Real microphone audio used: $audioUsed.
            CRITICAL RULES:
            1. If audioUsed is false (user only typed text), you MUST set "pronunciation_score" to null! Never invent a pronunciation score from text.
            2. Estimate CEFR level accurately from A1, A2, B1, B2, C1, or C2 based on actual grammar, vocabulary, sentence complexity, and fluency shown.
            3. Evaluate grammar, vocabulary, fluency, sentence formation, and communication confidence fairly.
            4. Write assessment_summary in clear encouraging English/known language, without promising guaranteed fluency in fixed days.

            Conversation transcript:
            $transcriptText
        """.trimIndent()

        val primary = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = tutorGenerationConfig(ThinkingLevel.LOW, assessmentSchema, maxTokens = 1024)
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = tutorGenerationConfig(ThinkingLevel.LOW, assessmentSchema, maxTokens = 1024)
        )

        val jsonString = runWithFallback(primary, fallback) { model ->
            val response = model.generateContent(prompt)
            response.text.orEmpty()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("Could not generate speaking assessment report.")
        }

        val parsed = JSONObject(jsonString)
        val overallScore = parsed.optInt("overall_score", 55).coerceIn(10, 99)
        val grammarScore = parsed.optInt("grammar_score", overallScore).coerceIn(10, 99)
        val vocabularyScore = parsed.optInt("vocabulary_score", overallScore).coerceIn(10, 99)
        val fluencyScore = parsed.optInt("fluency_score", overallScore).coerceIn(10, 99)
        val estimatedLevel = CefrLevel.fromCode(parsed.optString("estimated_level", "A2"))

        // Enforce strict rule: never invent pronunciation score if user only typed
        val rawPron = if (!audioUsed || parsed.isNull("pronunciation_score")) {
            null
        } else {
            parsed.optInt("pronunciation_score", -1).takeIf { it in 0..100 }
        }

        val strengths = parsed.optJSONArray("strengths").toStringList(limit = 6)
            .ifEmpty { listOf("Willingness to communicate in ${ctx.targetLanguage.name}") }
        val weaknesses = parsed.optJSONArray("weaknesses").toStringList(limit = 6)
            .ifEmpty { listOf("Expanding everyday vocabulary", "Sentence flow confidence") }
        val learningTopics = parsed.optJSONArray("learning_topics").toStringList(limit = 8)
            .ifEmpty { LanguageCatalog.getConfig(ctx.targetLanguage.code).lessonTopicBank[ctx.learningGoal].orEmpty().take(5) }

        val recommendedGoal = CourseRecommendationEngine.recommendBestGoal(
            grammarScore = grammarScore,
            vocabularyScore = vocabularyScore,
            fluencyScore = fluencyScore,
            pronunciationScore = rawPron,
            preferredGoal = ctx.learningGoal
        )
        val recommendedMinutes = CourseRecommendationEngine.recommendDailyMinutes(
            requestedMinutes = preferredDailyMinutes,
            cefrLevel = estimatedLevel,
            overallScore = overallScore
        )
        val dynamicDuration = CourseRecommendationEngine.calculateDynamicDurationDays(
            cefrLevel = estimatedLevel,
            overallScore = overallScore,
            grammarScore = grammarScore,
            vocabularyScore = vocabularyScore,
            fluencyScore = fluencyScore,
            pronunciationScore = rawPron,
            goal = recommendedGoal,
            dailyMinutes = recommendedMinutes,
            weaknessesCount = weaknesses.size
        )

        val summary = parsed.optString("assessment_summary").ifBlank {
            "Great effort! Your speaking level is ${estimatedLevel.code}. Let's build your speaking confidence step by step."
        }

        // Canonical valid JSON matching exact schema
        val canonicalJson = JSONObject().apply {
            put("overall_score", overallScore)
            put("estimated_level", estimatedLevel.code)
            put("grammar_score", grammarScore)
            put("vocabulary_score", vocabularyScore)
            put("fluency_score", fluencyScore)
            put("pronunciation_score", rawPron ?: JSONObject.NULL)
            put("strengths", JSONArray(strengths))
            put("weaknesses", JSONArray(weaknesses))
            put("recommended_daily_minutes", recommendedMinutes)
            put("recommended_learning_goal", recommendedGoal.id)
            put("recommended_course_duration", dynamicDuration)
            put("learning_topics", JSONArray(learningTopics))
            put("assessment_summary", summary)
        }.toString()

        return SpeakingAssessmentResult(
            overallScore = overallScore,
            estimatedLevel = estimatedLevel,
            grammarScore = grammarScore,
            vocabularyScore = vocabularyScore,
            fluencyScore = fluencyScore,
            pronunciationScore = rawPron,
            strengths = strengths,
            weaknesses = weaknesses,
            recommendedDailyMinutes = recommendedMinutes,
            recommendedLearningGoal = recommendedGoal,
            recommendedCourseDuration = dynamicDuration,
            learningTopics = learningTopics,
            assessmentSummary = summary,
            rawJson = canonicalJson,
            audioUsed = audioUsed
        )
    }

    suspend fun generateSessionFeedback(
        ctx: TutorContext,
        transcript: List<Pair<String, String>>,
        audioUsed: Boolean
    ): SessionFeedbackResult {
        val transcriptText = transcript.joinToString("\n") { (speaker, line) -> "$speaker: $line" }
        val prompt = """
            Summarize this ${ctx.targetLanguage.name} (${ctx.accent.label}) tutor conversation for a ${ctx.knownLanguage.name} speaker at CEFR ${ctx.cefrLevel.code}.
            Topic: ${ctx.currentLessonTitle.ifBlank { ctx.scenarioPrompt.ifBlank { ctx.learningGoal.title } }}.
            Real microphone audio used: $audioUsed.
            Rule: If audioUsed is false, set pronunciation_feedback to null. Never invent pronunciation notes from typed text.

            Transcript:
            $transcriptText
        """.trimIndent()

        val primary = Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = tutorGenerationConfig(ThinkingLevel.LOW, sessionFeedbackSchema, maxTokens = 768)
        )
        val fallback = Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = tutorGenerationConfig(ThinkingLevel.LOW, sessionFeedbackSchema, maxTokens = 768)
        )

        val jsonString = runWithFallback(primary, fallback) { model ->
            model.generateContent(prompt).text.orEmpty()
        }

        if (jsonString.isBlank()) {
            return SessionFeedbackResult(
                overallPerformance = "Good conversation practice with Buddy in ${ctx.targetLanguage.name}!",
                mistakes = emptyList(),
                correctedSentences = emptyList(),
                newVocabulary = emptyList(),
                pronunciationFeedback = null,
                nextSuggestion = "Try another short conversation tomorrow to keep your streak alive.",
                xpEarned = 25,
                audioUsed = audioUsed
            )
        }

        val parsed = JSONObject(jsonString)
        val pronFeedback = if (!audioUsed || parsed.isNull("pronunciation_feedback")) {
            null
        } else {
            parsed.optString("pronunciation_feedback").takeIf { it.isNotBlank() && it != "null" }
        }

        return SessionFeedbackResult(
            overallPerformance = parsed.optString("overall_performance", "Nice speaking effort!"),
            mistakes = parsed.optJSONArray("mistakes").toStringList(limit = 5),
            correctedSentences = parsed.optJSONArray("corrected_sentences").toStringList(limit = 5),
            newVocabulary = parsed.optJSONArray("new_vocabulary").toStringList(limit = 6),
            pronunciationFeedback = pronFeedback,
            nextSuggestion = parsed.optString("next_suggestion", "Practice today's phrases aloud twice."),
            xpEarned = parsed.optInt("xp_earned", 30).coerceIn(15, 80),
            audioUsed = audioUsed
        )
    }

    private fun JSONArray?.toStringList(limit: Int): List<String> {
        if (this == null) return emptyList()
        val result = mutableListOf<String>()
        for (i in 0 until minOf(length(), limit)) {
            val value = optString(i).trim()
            if (value.isNotBlank() && value != "null") {
                result.add(value)
            }
        }
        return result
    }
}

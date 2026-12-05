package com.example.ai

import android.annotation.SuppressLint
import android.media.AudioAttributes
import android.media.MediaRecorder
import android.util.Log
import com.example.model.TutorContext
import com.example.model.TutorMood
import com.example.model.TutorSessionMode
import com.example.model.TutorTurn
import com.google.firebase.Firebase
import com.google.firebase.ai.LiveGenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ActivityDetectionConfig
import com.google.firebase.ai.type.AudioTranscriptionConfig
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.LiveSession
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.activityDetectionConfig
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.liveAudioConversationConfig
import com.google.firebase.ai.type.liveGenerationConfig
import com.google.firebase.ai.type.realtimeInputConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiLiveTutor"
private const val LIVE_CONNECT_TIMEOUT_MS = 6_500L
private const val PRIMARY_LIVE_MODEL = "gemini-3.1-flash-live-preview"
private const val FALLBACK_LIVE_MODEL = "gemini-2.5-flash-native-audio-preview-12-2025"

private val QUOTED_PHRASE_REGEX = Regex("[\"“'‘]([^\"”'’]{2,80})[\"”'’]")
private val SCOLD_KEYWORDS = listOf(
    "bewakoof", "galat", "wrong", "nope", "try again", "phir se", "dobara",
    "kya bol", "arey", "arre", "terrible", "oops", "careful", "wait", "no no"
)
private val PRAISE_KEYWORDS = listOf(
    "shabash", "wah", "great", "perfect", "awesome", "nice", "good job",
    "sahi", "bilkul", "bravo", "excellent", "well done", "amazing"
)

@OptIn(PublicPreviewAPI::class)
class GeminiLiveTutorManager(
    private val scope: CoroutineScope,
    private val onUserTranscript: (String, Boolean) -> Unit,
    private val onBuddyTranscript: (String) -> Unit,
    private val onBuddySpeakingChanged: (Boolean) -> Unit,
    private val onLessonCardUpdated: (TutorTurn) -> Unit,
    private val onConnected: () -> Unit,
    private val onConnectionError: (String) -> Unit
) {

    private var session: LiveSession? = null
    private var speakingTimeoutJob: Job? = null
    private var buddyLineBuffer = StringBuilder()
    private var userLineBuffer = StringBuilder()
    private var lastWasUserSpeaking = false
    private var lastExtractedTurnText = ""
    private var committedTurnCount = 0

    private fun buildLiveInstruction(ctx: TutorContext): Content {
        val personality = when {
            ctx.sessionMode == TutorSessionMode.SPEAKING_ASSESSMENT ->
                "You are Buddy, a warm, encouraging AI speaking assessor on a live voice call."
            ctx.mood == TutorMood.PLAYFUL_ROAST ->
                "You are Buddy, a super fast, witty, dramatic cartoon cat tutor on a voice call. " +
                    "On mistakes, scold playfully in ${ctx.knownLanguage.name} (lighthearted & safe, zero profanity or slurs). On success, cheer excitedly!"
            else ->
                "You are Buddy, a warm, upbeat cartoon cat tutor on a fast voice call."
        }

        val completedHint = if (ctx.completedLessonTitles.isNotEmpty()) {
            "Do not repeat completed beginner topics: ${ctx.completedLessonTitles.take(5).joinToString(", ")}."
        } else {
            ""
        }

        val weaknessHint = if (ctx.weaknesses.isNotEmpty()) {
            "Gently coach on: ${ctx.weaknesses.take(3).joinToString(", ")}."
        } else {
            ""
        }

        val modeRules = when (ctx.sessionMode) {
            TutorSessionMode.SPEAKING_ASSESSMENT -> """
                Conduct an interactive speaking assessment in ${ctx.targetLanguage.name} (${ctx.accent.label}).
                Use ${ctx.knownLanguage.name} ONLY if the user gets stuck and needs brief help.
                Ask one natural, practical question at a time, starting simple and gradually increasing difficulty based on their answers to check grammar, vocabulary, fluency, pronunciation, and confidence.
                Never lecture. Keep each turn under 25 words.
            """.trimIndent()

            TutorSessionMode.LESSON_PRACTICE -> """
                Guide lesson '${ctx.currentLessonTitle}' (${ctx.currentLessonTopic}) at CEFR ${ctx.cefrLevel.code} level.
                Strictly speak and model ${ctx.accent.label} (${ctx.accent.voiceHint}) for ${ctx.targetLanguage.name}, and explain briefly in ${ctx.knownLanguage.name}.
                Keep every turn crisp: 1 short reaction + 1 short practice phrase in quotes ("...") under 22 words total.
            """.trimIndent()

            TutorSessionMode.FREE_PRACTICE -> """
                Teach ${ctx.targetLanguage.name} (${ctx.accent.label}, ${ctx.accent.voiceHint}) to a ${ctx.knownLanguage.name} speaker at CEFR ${ctx.cefrLevel.code} level.
                Goal: ${ctx.learningGoal.title}. ${if (ctx.scenarioPrompt.isNotBlank()) "Roleplay: ${ctx.scenarioPrompt}." else ""}
                Be ultra-brief like a live phone call: max 1 short reaction + 1 short target phrase or question in quotes ("...") under 22 words total.
            """.trimIndent()
        }

        return content {
            text(
                """
                $personality
                $modeRules
                $completedHint
                $weaknessHint
                """.trimIndent()
            )
        }
    }

    private fun createLiveModel(modelName: String, ctx: TutorContext): LiveGenerativeModel {
        return Firebase.ai(backend = GenerativeBackend.googleAI()).liveModel(
            modelName = modelName,
            generationConfig = liveGenerationConfig {
                responseModality = ResponseModality.AUDIO
                speechConfig = SpeechConfig(voice = Voice("Puck"))
                inputAudioTranscription = AudioTranscriptionConfig()
                outputAudioTranscription = AudioTranscriptionConfig()
                realtimeInputConfig = realtimeInputConfig {
                    automaticActivityDetection = activityDetectionConfig {
                        startSensitivity = ActivityDetectionConfig.Sensitivity.HIGH
                        endSensitivity = ActivityDetectionConfig.Sensitivity.HIGH
                        prefixPaddingMs = 100
                        silenceDurationMs = 280
                    }
                }
            },
            systemInstruction = buildLiveInstruction(ctx)
        )
    }

    @SuppressLint("MissingPermission")
    suspend fun startLiveCall(ctx: TutorContext) {
        stopLiveCall()

        val activeSession = connectWithFallback(ctx)
        session = activeSession
        onConnected()

        val conversationConfig = liveAudioConversationConfig {
            enableInterruptions = true
            initializationHandler = { audioRecordBuilder, audioTrackBuilder ->
                audioRecordBuilder.setAudioSource(MediaRecorder.AudioSource.VOICE_COMMUNICATION)
                audioTrackBuilder.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
            }
            transcriptHandler = { input, output ->
                val userChunk = input?.text
                if (!userChunk.isNullOrEmpty()) {
                    val isNewTurn = !lastWasUserSpeaking
                    if (isNewTurn) {
                        userLineBuffer.clear()
                        lastWasUserSpeaking = true
                    }
                    userLineBuffer.append(userChunk)
                    onUserTranscript(userLineBuffer.toString().trim(), isNewTurn)
                    onBuddySpeakingChanged(false)
                }

                val buddyChunk = output?.text
                if (!buddyChunk.isNullOrEmpty()) {
                    if (lastWasUserSpeaking) {
                        buddyLineBuffer.clear()
                        lastWasUserSpeaking = false
                        lastExtractedTurnText = ""
                        committedTurnCount++
                    }
                    buddyLineBuffer.append(buddyChunk)
                    val fullBuddyLine = buddyLineBuffer.toString().trim()
                    onBuddyTranscript(fullBuddyLine)
                    updateMascotFromTranscript(fullBuddyLine)
                    markBuddySpeakingActive()
                }
            }
            goAwayHandler = {
                Log.w(TAG, "Live session approaching limit (${it.timeLeft})")
            }
        }

        activeSession.startAudioConversation(conversationConfig)

        val openingPrompt = when (ctx.sessionMode) {
            TutorSessionMode.SPEAKING_ASSESSMENT ->
                "Say a quick friendly hello in ${ctx.knownLanguage.name} and ask your first simple speaking-test question in ${ctx.targetLanguage.name} (${ctx.accent.label})."
            TutorSessionMode.LESSON_PRACTICE ->
                "Start lesson '${ctx.currentLessonTitle}': greet briefly in ${ctx.knownLanguage.name} and give 1 short ${ctx.targetLanguage.name} phrase in quotes for the learner to repeat."
            TutorSessionMode.FREE_PRACTICE ->
                if (ctx.scenarioPrompt.isNotBlank()) {
                    "Start roleplay '${ctx.scenarioPrompt}': speak naturally in ${ctx.targetLanguage.name} (${ctx.accent.label}) with a quick intro."
                } else {
                    "Greet quickly in ${ctx.knownLanguage.name} and give 1 short ${ctx.targetLanguage.name} (${ctx.accent.label}) phrase in quotes."
                }
        }
        activeSession.send(openingPrompt)
    }

    private fun updateMascotFromTranscript(fullText: String) {
        val lower = fullText.lowercase()
        val isScold = SCOLD_KEYWORDS.any { it in lower }
        val isPraise = PRAISE_KEYWORDS.any { it in lower }
        val mood = when {
            isScold -> "SCOLD"
            isPraise -> "PRAISE"
            else -> "NEUTRAL"
        }
        val quotedPhrase = QUOTED_PHRASE_REGEX.findAll(fullText).lastOrNull()?.groupValues?.getOrNull(1).orEmpty()

        if (mood != "NEUTRAL" || quotedPhrase.isNotBlank()) {
            val shouldCountStreak = isPraise && lastExtractedTurnText.isEmpty() && fullText.length > 10
            if (shouldCountStreak) {
                lastExtractedTurnText = fullText
            }
            onLessonCardUpdated(
                TutorTurn(
                    reactionMood = mood,
                    isCorrect = shouldCountStreak,
                    spokenFeedback = fullText,
                    nextPhraseTarget = quotedPhrase,
                    romanizedGuide = "",
                    meaningInKnownLanguage = ""
                )
            )
        }
    }

    private suspend fun connectWithFallback(ctx: TutorContext): LiveSession {
        val primary = createLiveModel(PRIMARY_LIVE_MODEL, ctx)
        try {
            return withTimeout(LIVE_CONNECT_TIMEOUT_MS) { primary.connect() }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary live model timed out, falling back to $FALLBACK_LIVE_MODEL", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || "403" in msg) throw e
            Log.w(TAG, "Primary live model failed (${e.message}), falling back to $FALLBACK_LIVE_MODEL", e)
        }

        val fallback = createLiveModel(FALLBACK_LIVE_MODEL, ctx)
        return withTimeout(LIVE_CONNECT_TIMEOUT_MS) { fallback.connect() }
    }

    fun sendTextMessage(text: String) {
        val activeSession = session ?: return
        val cleaned = text.trim()
        if (cleaned.isEmpty()) return
        buddyLineBuffer.clear()
        lastWasUserSpeaking = false
        lastExtractedTurnText = ""
        scope.launch(Dispatchers.IO) {
            try {
                activeSession.send(cleaned)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to send text to live session", e)
                onConnectionError(e.localizedMessage ?: "Failed to send message.")
            }
        }
    }

    private fun markBuddySpeakingActive() {
        onBuddySpeakingChanged(true)
        speakingTimeoutJob?.cancel()
        speakingTimeoutJob = scope.launch {
            delay(1_100L)
            onBuddySpeakingChanged(false)
        }
    }

    fun stopLiveCall() {
        speakingTimeoutJob?.cancel()
        speakingTimeoutJob = null
        buddyLineBuffer.clear()
        userLineBuffer.clear()
        lastExtractedTurnText = ""
        committedTurnCount = 0
        onBuddySpeakingChanged(false)

        val current = session
        session = null
        if (current != null) {
            try {
                current.stopAudioConversation()
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping audio conversation", e)
            }
            scope.launch(Dispatchers.IO) {
                try {
                    current.close()
                } catch (e: Exception) {
                    Log.w(TAG, "Error closing live session", e)
                }
            }
        }
    }
}

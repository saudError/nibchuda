package com.example.domain

import com.example.model.AccentConfig
import com.example.model.CefrLevel
import com.example.model.CourseRecommendationPlan
import com.example.model.LanguageConfig
import com.example.model.LearningGoal
import com.example.model.PlannedLesson
import kotlin.math.ceil
import kotlin.math.roundToInt

object CourseRecommendationEngine {

    /**
     * Computes realistic, dynamic course duration from speaking assessment metrics,
     * selected learning goal, daily learning time, and skill gaps.
     * Never returns hardcoded static durations or promises guaranteed fluency.
     */
    fun calculateDynamicDurationDays(
        cefrLevel: CefrLevel,
        overallScore: Int,
        grammarScore: Int,
        vocabularyScore: Int,
        fluencyScore: Int,
        pronunciationScore: Int?,
        goal: LearningGoal,
        dailyMinutes: Int,
        weaknessesCount: Int
    ): Int {
        val safeDailyMinutes = dailyMinutes.coerceIn(10, 120)

        // Skill gaps needing focused work
        var skillsToImprove = 0
        if (grammarScore < 72) skillsToImprove++
        if (vocabularyScore < 72) skillsToImprove++
        if (fluencyScore < 72) skillsToImprove++
        if (pronunciationScore != null && pronunciationScore < 72) skillsToImprove++
        skillsToImprove = maxOf(skillsToImprove, weaknessesCount.coerceIn(1, 5))

        // Base study hours needed for the next meaningful milestone in the chosen goal
        val levelHoursFactor = when (cefrLevel) {
            CefrLevel.A1 -> 9.5
            CefrLevel.A2 -> 8.0
            CefrLevel.B1 -> 6.8
            CefrLevel.B2 -> 5.6
            CefrLevel.C1 -> 4.8
            CefrLevel.C2 -> 4.0
        }

        val goalComplexity = when (goal) {
            LearningGoal.DAILY_CONVERSATION -> 1.00
            LearningGoal.ACCENT_TRAINING -> 0.90
            LearningGoal.GENERAL_FLUENCY -> 1.18
            LearningGoal.PROFESSIONAL -> 1.25
        }

        val scoreAdjustment = ((100 - overallScore.coerceIn(10, 98)) / 100.0) * 0.45 + 0.72
        val skillFactor = 1.0 + (skillsToImprove * 0.09)

        val totalEstimatedMinutes = (levelHoursFactor * 60.0 * goalComplexity * scoreAdjustment * skillFactor)
        val rawDays = ceil(totalEstimatedMinutes / safeDailyMinutes.toDouble()).toInt()
        return rawDays.coerceIn(8, 90)
    }

    fun recommendBestGoal(
        grammarScore: Int,
        vocabularyScore: Int,
        fluencyScore: Int,
        pronunciationScore: Int?,
        preferredGoal: LearningGoal
    ): LearningGoal {
        if (pronunciationScore != null && pronunciationScore + 6 < minOf(grammarScore, fluencyScore)) {
            return LearningGoal.ACCENT_TRAINING
        }
        if (grammarScore + 8 < fluencyScore && vocabularyScore < 65) {
            return LearningGoal.GENERAL_FLUENCY
        }
        return preferredGoal
    }

    fun recommendDailyMinutes(
        requestedMinutes: Int,
        cefrLevel: CefrLevel,
        overallScore: Int
    ): Int {
        val base = requestedMinutes.coerceIn(10, 60)
        return when {
            overallScore < 45 && base < 20 -> 20
            cefrLevel == CefrLevel.A1 && base < 15 -> 15
            else -> base
        }
    }

    fun buildPlan(
        language: LanguageConfig,
        accent: AccentConfig,
        cefrLevel: CefrLevel,
        overallScore: Int,
        grammarScore: Int,
        vocabularyScore: Int,
        fluencyScore: Int,
        pronunciationScore: Int?,
        goal: LearningGoal,
        dailyMinutes: Int,
        weaknesses: List<String>,
        recommendedTopics: List<String>
    ): CourseRecommendationPlan {
        val effectiveDailyMinutes = recommendDailyMinutes(dailyMinutes, cefrLevel, overallScore)
        val durationDays = calculateDynamicDurationDays(
            cefrLevel = cefrLevel,
            overallScore = overallScore,
            grammarScore = grammarScore,
            vocabularyScore = vocabularyScore,
            fluencyScore = fluencyScore,
            pronunciationScore = pronunciationScore,
            goal = goal,
            dailyMinutes = effectiveDailyMinutes,
            weaknessesCount = weaknesses.size
        )

        val focusSkills = buildList {
            if (grammarScore < 75) add("Grammar precision")
            if (vocabularyScore < 75) add("Active vocabulary")
            if (fluencyScore < 75) add("Spontaneous speaking")
            if (pronunciationScore != null && pronunciationScore < 75) {
                add("${accent.label} pronunciation")
            }
            if (isEmpty()) addAll(goal.focusAreas.take(3))
        }.distinct().take(4)

        val goalLabel = when (goal) {
            LearningGoal.PROFESSIONAL -> "Professional ${language.name}"
            LearningGoal.ACCENT_TRAINING -> "${accent.label} Accent Lab"
            LearningGoal.DAILY_CONVERSATION -> "Daily ${language.name} Conversation"
            LearningGoal.GENERAL_FLUENCY -> "${language.name} Core Fluency"
        }

        val topicPool = (recommendedTopics + language.lessonTopicBank[goal].orEmpty() +
            language.lessonTopicBank[LearningGoal.DAILY_CONVERSATION].orEmpty())
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .distinct()

        val lessonCount = ((durationDays / 2.2).roundToInt()).coerceIn(6, 12)
        val dayStep = maxOf(1, durationDays / lessonCount)

        val lessons = (0 until lessonCount).map { index ->
            val topic = topicPool[index % topicPool.size]
            val dayNum = (index * dayStep + 1).coerceAtMost(durationDays)
            val seedVocab = language.vocabSeeds.getOrNull(index % language.vocabSeeds.size)
            val seedGrammar = language.grammarSeeds.getOrNull(index % language.grammarSeeds.size)
            val keyPhrases = buildList {
                if (seedVocab != null) {
                    add("${seedVocab.word} — ${seedVocab.meaning}")
                    if (seedVocab.exampleSentence.isNotBlank()) {
                        add(seedVocab.exampleSentence)
                    }
                }
                if (seedGrammar != null) {
                    add(seedGrammar.exampleCorrection)
                }
            }.distinct()

            PlannedLesson(
                dayNumber = dayNum,
                orderIndex = index,
                title = topic,
                topic = topic,
                objective = "Practice $topic in ${language.name} (${accent.label}) at ${cefrLevel.code} level.",
                keyPhrases = keyPhrases.ifEmpty { listOf("Practice $topic naturally with Buddy") },
                grammarFocus = seedGrammar?.topic ?: weaknesses.getOrNull(index % maxOf(1, weaknesses.size)) ?: "Natural sentence flow",
                estimatedMinutes = effectiveDailyMinutes.coerceIn(10, 30),
                xpReward = 35 + (index * 5)
            )
        }

        return CourseRecommendationPlan(
            targetLanguageCode = language.code,
            accentId = accent.id,
            goal = goal,
            cefrLevel = cefrLevel,
            title = "$goalLabel (${cefrLevel.code})",
            subtitle = "Estimated time to reach your learning goal: $durationDays days",
            estimatedDurationDays = durationDays,
            dailyMinutes = effectiveDailyMinutes,
            focusSkills = focusSkills,
            lessons = lessons
        )
    }

    fun buildAlternativeGoalRecommendations(
        language: LanguageConfig,
        accent: AccentConfig,
        cefrLevel: CefrLevel,
        overallScore: Int,
        grammarScore: Int,
        vocabularyScore: Int,
        fluencyScore: Int,
        pronunciationScore: Int?,
        dailyMinutes: Int,
        weaknesses: List<String>
    ): List<CourseRecommendationPlan> {
        return LearningGoal.entries.map { goal ->
            buildPlan(
                language = language,
                accent = accent,
                cefrLevel = cefrLevel,
                overallScore = overallScore,
                grammarScore = grammarScore,
                vocabularyScore = vocabularyScore,
                fluencyScore = fluencyScore,
                pronunciationScore = pronunciationScore,
                goal = goal,
                dailyMinutes = dailyMinutes,
                weaknesses = weaknesses,
                recommendedTopics = emptyList()
            )
        }
    }
}

package com.example

import com.example.domain.CourseRecommendationEngine
import com.example.model.CefrLevel
import com.example.model.LanguageCatalog
import com.example.model.LearningGoal
import com.example.model.SpeakingAssessmentResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CourseAndLanguageTests {

    @Test
    fun catalogContainsAllTenLanguagesWithAccentsAndSeeds() {
        val expectedCodes = listOf("hi", "en", "ko", "ru", "ja", "zh", "fr", "de", "es", "ar")
        assertEquals(10, LanguageCatalog.allConfigs.size)
        expectedCodes.forEach { code ->
            val cfg = LanguageCatalog.getConfig(code)
            assertEquals(code, cfg.code)
            assertTrue("Accents missing for $code", cfg.supportedAccents.isNotEmpty())
            assertTrue("Vocab seeds missing for $code", cfg.vocabSeeds.isNotEmpty())
            assertTrue("Grammar seeds missing for $code", cfg.grammarSeeds.isNotEmpty())
            assertTrue("Scenarios missing for $code", cfg.scenarios.isNotEmpty())
            LearningGoal.entries.forEach { goal ->
                assertTrue(
                    "Topic bank missing $goal for $code",
                    cfg.lessonTopicBank[goal].orEmpty().isNotEmpty()
                )
            }
        }
        assertTrue(LanguageCatalog.getConfig("ar").isRtl)
        assertFalse(LanguageCatalog.getConfig("ko").isRtl)
        assertFalse(LanguageCatalog.getConfig("en").isRtl)
    }

    @Test
    fun courseDurationVariesDynamicallyAcrossLevelMinutesAndGoals() {
        val beginnerShortDaily = CourseRecommendationEngine.calculateDynamicDurationDays(
            cefrLevel = CefrLevel.A1,
            overallScore = 38,
            grammarScore = 35,
            vocabularyScore = 40,
            fluencyScore = 35,
            pronunciationScore = 40,
            goal = LearningGoal.PROFESSIONAL,
            dailyMinutes = 15,
            weaknessesCount = 4
        )

        val intermediateLongDaily = CourseRecommendationEngine.calculateDynamicDurationDays(
            cefrLevel = CefrLevel.B2,
            overallScore = 82,
            grammarScore = 84,
            vocabularyScore = 80,
            fluencyScore = 82,
            pronunciationScore = null,
            goal = LearningGoal.ACCENT_TRAINING,
            dailyMinutes = 45,
            weaknessesCount = 1
        )

        val midConversation = CourseRecommendationEngine.calculateDynamicDurationDays(
            cefrLevel = CefrLevel.A2,
            overallScore = 62,
            grammarScore = 58,
            vocabularyScore = 65,
            fluencyScore = 60,
            pronunciationScore = null,
            goal = LearningGoal.DAILY_CONVERSATION,
            dailyMinutes = 20,
            weaknessesCount = 2
        )

        assertTrue(beginnerShortDaily > midConversation)
        assertTrue(midConversation > intermediateLongDaily)
        assertTrue(beginnerShortDaily in 8..90)
        assertTrue(intermediateLongDaily in 8..90)
    }

    @Test
    fun buildPlanAdaptsDynamicallyToSelectedTargetLanguageAndOmitsHardPromisedFluency() {
        val korean = LanguageCatalog.getConfig("ko")
        val accent = korean.defaultAccent

        val plan = CourseRecommendationEngine.buildPlan(
            language = korean,
            accent = accent,
            cefrLevel = CefrLevel.A2,
            overallScore = 64,
            grammarScore = 60,
            vocabularyScore = 68,
            fluencyScore = 63,
            pronunciationScore = null,
            goal = LearningGoal.DAILY_CONVERSATION,
            dailyMinutes = 20,
            weaknesses = listOf("Honorifics", "Sentence endings"),
            recommendedTopics = listOf("Ordering street food in Seoul")
        )

        assertEquals("ko", plan.targetLanguageCode)
        assertTrue(plan.title.contains("Korean"))
        assertTrue(plan.subtitle.startsWith("Estimated time to reach your learning goal:"))
        assertFalse(plan.subtitle.contains("guaranteed", ignoreCase = true))
        assertTrue(plan.lessons.size in 6..12)
        assertEquals("Ordering street food in Seoul", plan.lessons.first().title)
    }

    @Test
    fun textOnlyAssessmentKeepsNullPronunciationScore() {
        val result = SpeakingAssessmentResult(
            overallScore = 65,
            estimatedLevel = CefrLevel.A2,
            grammarScore = 62,
            vocabularyScore = 68,
            fluencyScore = 65,
            pronunciationScore = null,
            strengths = listOf("Clear basic sentences"),
            weaknesses = listOf("Past tense endings"),
            recommendedDailyMinutes = 20,
            recommendedLearningGoal = LearningGoal.DAILY_CONVERSATION,
            recommendedCourseDuration = 24,
            learningTopics = listOf("Everyday introductions"),
            assessmentSummary = "Solid A2 foundation.",
            rawJson = "{\"estimated_level\":\"A2\"}",
            audioUsed = false
        )
        assertNull(result.pronunciationScore)
        assertEquals(CefrLevel.A2, result.estimatedLevel)
    }
}

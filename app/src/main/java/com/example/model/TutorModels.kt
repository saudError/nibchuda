package com.example.model

data class LanguageOption(
    val code: String,
    val name: String,
    val nativeName: String,
    val bcp47Locale: String,
    val badge: String,
    val isRtl: Boolean = false
)

enum class TutorMood {
    PLAYFUL_ROAST,
    FRIENDLY_COACH;

    companion object {
        fun fromName(raw: String?): TutorMood {
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FRIENDLY_COACH
        }
    }
}

enum class MascotExpression {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    SCOLDING,
    CELEBRATING
}

enum class TutorSessionMode {
    FREE_PRACTICE,
    SPEAKING_ASSESSMENT,
    LESSON_PRACTICE
}

enum class AppRoute {
    AUTH,
    ONBOARDING,
    MAIN,
    TUTOR_CALL,
    ASSESSMENT_RESULT,
    SESSION_FEEDBACK
}

enum class MainTab(val label: String) {
    HOME("Home"),
    LEARN("Learn"),
    AI_TUTOR("AI Tutor"),
    PRACTICE("Practice"),
    PROFILE("Profile")
}

data class TutorContext(
    val knownLanguage: LanguageOption,
    val targetLanguage: LanguageOption,
    val accent: AccentConfig,
    val mood: TutorMood,
    val sessionMode: TutorSessionMode = TutorSessionMode.FREE_PRACTICE,
    val cefrLevel: CefrLevel = CefrLevel.A1,
    val learningGoal: LearningGoal = LearningGoal.DAILY_CONVERSATION,
    val activeCourseTitle: String = "",
    val currentLessonTitle: String = "",
    val currentLessonTopic: String = "",
    val currentLessonObjective: String = "",
    val completedLessonTitles: List<String> = emptyList(),
    val weaknesses: List<String> = emptyList(),
    val learnedVocabulary: List<String> = emptyList(),
    val scenarioPrompt: String = ""
)

data class TutorTurn(
    val reactionMood: String,
    val isCorrect: Boolean,
    val spokenFeedback: String,
    val nextPhraseTarget: String,
    val romanizedGuide: String,
    val meaningInKnownLanguage: String
)

data class SpeakingAssessmentResult(
    val overallScore: Int,
    val estimatedLevel: CefrLevel,
    val grammarScore: Int,
    val vocabularyScore: Int,
    val fluencyScore: Int,
    val pronunciationScore: Int?,
    val strengths: List<String>,
    val weaknesses: List<String>,
    val recommendedDailyMinutes: Int,
    val recommendedLearningGoal: LearningGoal,
    val recommendedCourseDuration: Int,
    val learningTopics: List<String>,
    val assessmentSummary: String,
    val rawJson: String,
    val audioUsed: Boolean
)

data class CourseRecommendationPlan(
    val targetLanguageCode: String,
    val accentId: String,
    val goal: LearningGoal,
    val cefrLevel: CefrLevel,
    val title: String,
    val subtitle: String,
    val estimatedDurationDays: Int,
    val dailyMinutes: Int,
    val focusSkills: List<String>,
    val lessons: List<PlannedLesson>
)

data class PlannedLesson(
    val dayNumber: Int,
    val orderIndex: Int,
    val title: String,
    val topic: String,
    val objective: String,
    val keyPhrases: List<String>,
    val grammarFocus: String,
    val estimatedMinutes: Int,
    val xpReward: Int
)

data class SessionFeedbackResult(
    val overallPerformance: String,
    val mistakes: List<String>,
    val correctedSentences: List<String>,
    val newVocabulary: List<String>,
    val pronunciationFeedback: String?,
    val nextSuggestion: String,
    val xpEarned: Int,
    val audioUsed: Boolean
)

sealed interface AiCallStatus {
    data object Idle : AiCallStatus
    data object Loading : AiCallStatus
    data class Error(val message: String) : AiCallStatus
}

object SupportedLanguages {
    val all: List<LanguageOption>
        get() = LanguageCatalog.allOptions
}

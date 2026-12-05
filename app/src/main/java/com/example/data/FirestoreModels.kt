package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Learner",
    val email: String? = null,
    val photoUrl: String? = null,
    val knownLanguageCode: String = "hi",
    val targetLanguageCode: String = "en",
    val preferredAccentId: String = "en-US",
    val learningGoal: String = "daily_conversation",
    val dailyMinutes: Long = 15L,
    val tutorMood: String = "FRIENDLY_COACH",
    val onboardingCompleted: Boolean = false,
    val xp: Long = 0L,
    val streakDays: Long = 0L,
    val lastPracticeDate: String = "",
    val sessionsCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LanguageProfileDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val languageCode: String = "",
    val preferredAccentId: String = "",
    val learningGoal: String = "daily_conversation",
    val estimatedLevel: String = "",
    val lastAssessmentScore: Long = 0L,
    val hasCompletedAssessment: Boolean = false,
    val activeCourseId: String = "",
    val completedLessonsCount: Long = 0L,
    val totalLessonsCount: Long = 0L,
    val xpInLanguage: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SpeakingAssessmentDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetLanguageCode: String = "",
    val knownLanguageCode: String = "",
    val accentId: String = "",
    val overallScore: Long = 0L,
    val estimatedLevel: String = "A1",
    val grammarScore: Long = 0L,
    val vocabularyScore: Long = 0L,
    val fluencyScore: Long = 0L,
    val pronunciationScore: Long? = null,
    val audioUsed: Boolean = false,
    val strengths: List<String> = emptyList(),
    val weaknesses: List<String> = emptyList(),
    val recommendedDailyMinutes: Long = 15L,
    val recommendedLearningGoal: String = "daily_conversation",
    val recommendedCourseDuration: Long = 14L,
    val learningTopics: List<String> = emptyList(),
    val assessmentSummary: String = "",
    val rawJson: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetLanguageCode: String = "",
    val accentId: String = "",
    val goalId: String = "daily_conversation",
    val title: String = "",
    val subtitle: String = "",
    val cefrLevel: String = "A1",
    val estimatedDurationDays: Long = 14L,
    val dailyMinutes: Long = 15L,
    val totalLessons: Long = 6L,
    val completedLessons: Long = 0L,
    val focusSkills: List<String> = emptyList(),
    val status: String = "active",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CourseLessonDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val courseId: String = "",
    val targetLanguageCode: String = "",
    val dayNumber: Long = 1L,
    val orderIndex: Long = 0L,
    val title: String = "",
    val topic: String = "",
    val objective: String = "",
    val keyPhrases: List<String> = emptyList(),
    val grammarFocus: String = "",
    val estimatedMinutes: Long = 15L,
    val completed: Boolean = false,
    val xpReward: Long = 35L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TutorSessionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetLanguageCode: String = "",
    val knownLanguageCode: String = "",
    val accentId: String = "",
    val sessionMode: String = "FREE_PRACTICE",
    val topic: String = "",
    val audioUsed: Boolean = false,
    val overallPerformance: String = "",
    val mistakes: List<String> = emptyList(),
    val correctedSentences: List<String> = emptyList(),
    val newVocabulary: List<String> = emptyList(),
    val pronunciationFeedback: String? = null,
    val nextSuggestion: String = "",
    val xpEarned: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VocabularyItemDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetLanguageCode: String = "",
    val word: String = "",
    val phonetic: String = "",
    val meaning: String = "",
    val exampleSentence: String = "",
    val mastered: Boolean = false,
    val reviewCount: Long = 0L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GrammarWeaknessDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val targetLanguageCode: String = "",
    val topic: String = "",
    val explanation: String = "",
    val exampleMistake: String = "",
    val exampleCorrection: String = "",
    val resolved: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

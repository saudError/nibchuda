package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CourseDoc
import com.example.data.CourseLessonDoc
import com.example.data.GrammarWeaknessDoc
import com.example.data.LanguageProfileDoc
import com.example.data.SpeakingAssessmentDoc
import com.example.data.TutorFirestoreRepository
import com.example.data.TutorSessionDoc
import com.example.data.UserProfileDoc
import com.example.data.VocabularyItemDoc
import com.example.domain.CourseRecommendationEngine
import com.example.model.AccentConfig
import com.example.model.AppRoute
import com.example.model.CefrLevel
import com.example.model.CourseRecommendationPlan
import com.example.model.LanguageCatalog
import com.example.model.LanguageConfig
import com.example.model.LearningGoal
import com.example.model.MainTab
import com.example.model.SessionFeedbackResult
import com.example.model.SpeakingAssessmentResult
import com.example.model.TutorContext
import com.example.model.TutorMood
import com.example.model.TutorSessionMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "AppViewModel"
private const val STOP_TIMEOUT_MILLIS = 5000L

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data class Ready(val data: AppDashboardData) : ProfileUiState
    data class Error(val message: String) : ProfileUiState
}

data class AchievementBadge(
    val id: String,
    val title: String,
    val description: String,
    val unlocked: Boolean
)

data class AppDashboardData(
    val userProfile: UserProfileDoc,
    val knownLanguageConfig: LanguageConfig,
    val targetLanguageConfig: LanguageConfig,
    val preferredAccent: AccentConfig,
    val learningGoal: LearningGoal,
    val tutorMood: TutorMood,
    val activeLanguageProfile: LanguageProfileDoc?,
    val currentLevel: CefrLevel,
    val hasCompletedAssessment: Boolean,
    val latestAssessment: SpeakingAssessmentDoc?,
    val assessmentsForLanguage: List<SpeakingAssessmentDoc>,
    val activeCourse: CourseDoc?,
    val activeLessons: List<CourseLessonDoc>,
    val vocabularyForLanguage: List<VocabularyItemDoc>,
    val weaknessesForLanguage: List<GrammarWeaknessDoc>,
    val sessionsForLanguage: List<TutorSessionDoc>,
    val alternativeRecommendations: List<CourseRecommendationPlan>,
    val achievements: List<AchievementBadge>
)

data class NavigationState(
    val route: AppRoute = AppRoute.MAIN,
    val selectedTab: MainTab = MainTab.HOME,
    val latestAssessmentResult: SpeakingAssessmentResult? = null,
    val latestSessionFeedback: SessionFeedbackResult? = null,
    val activeLessonInTutor: CourseLessonDoc? = null,
    val activeSessionMode: TutorSessionMode = TutorSessionMode.FREE_PRACTICE,
    val activeScenarioTopic: String = "",
    val statusBanner: String? = null,
    val isSaving: Boolean = false
)

class AppViewModel(
    private val repository: TutorFirestoreRepository,
    private val currentUserId: String,
    displayName: String?,
    email: String?,
    photoUrl: String?
) : ViewModel() {

    private val _navState = MutableStateFlow(NavigationState())
    val navState: StateFlow<NavigationState> = _navState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, displayName, email, photoUrl)
        }
    }

    private fun unwrapFirestoreError(error: Throwable): Throwable? {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return null
        return firestoreError ?: error
    }

    private data class CoreStreams(
        val profile: UserProfileDoc?,
        val langProfiles: List<LanguageProfileDoc>,
        val assessments: List<SpeakingAssessmentDoc>,
        val courses: List<CourseDoc>
    )

    private data class PracticeStreams(
        val lessons: List<CourseLessonDoc>,
        val vocab: List<VocabularyItemDoc>,
        val weaknesses: List<GrammarWeaknessDoc>,
        val sessions: List<TutorSessionDoc>
    )

    private val coreStreamsFlow = combine(
        repository.observeUserProfile(currentUserId),
        repository.observeLanguageProfiles(currentUserId),
        repository.observeAssessments(currentUserId),
        repository.observeCourses(currentUserId)
    ) { profile, langProfiles, assessments, courses ->
        CoreStreams(profile, langProfiles, assessments, courses)
    }

    private val practiceStreamsFlow = combine(
        repository.observeLessons(currentUserId),
        repository.observeVocabulary(currentUserId),
        repository.observeGrammarWeaknesses(currentUserId),
        repository.observeTutorSessions(currentUserId)
    ) { lessons, vocab, weaknesses, sessions ->
        PracticeStreams(lessons, vocab, weaknesses, sessions)
    }

    val dashboardState: StateFlow<ProfileUiState> = combine(coreStreamsFlow, practiceStreamsFlow) { core, practice ->
        val profile = core.profile
        if (profile == null) {
            ProfileUiState.Loading
        } else {
            ProfileUiState.Ready(buildDashboardData(profile, core, practice))
        }
    }
        .catch { error ->
            val root = unwrapFirestoreError(error) ?: throw error
            Log.w(TAG, "Error observing dashboard state", root)
            emit(ProfileUiState.Error(root.message ?: "Unable to load your learning profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = ProfileUiState.Loading
        )

    private fun buildDashboardData(
        profile: UserProfileDoc,
        core: CoreStreams,
        practice: PracticeStreams
    ): AppDashboardData {
        val knownConfig = LanguageCatalog.getConfig(profile.knownLanguageCode)
        val targetConfig = LanguageCatalog.getConfig(profile.targetLanguageCode)
        val accent = LanguageCatalog.getAccent(targetConfig.code, profile.preferredAccentId)
        val goal = LearningGoal.fromId(profile.learningGoal)
        val mood = TutorMood.fromName(profile.tutorMood)

        val langProfile = core.langProfiles.firstOrNull { it.languageCode == targetConfig.code }
        val langAssessments = core.assessments.filter { it.targetLanguageCode == targetConfig.code }
        val latestAssessment = langAssessments.firstOrNull()
        val hasAssessment = (langProfile?.hasCompletedAssessment == true) || latestAssessment != null

        val level = CefrLevel.fromCode(
            langProfile?.estimatedLevel?.takeIf { it.isNotBlank() }
                ?: latestAssessment?.estimatedLevel
                ?: "A1"
        )

        val activeCourse = core.courses.firstOrNull {
            it.targetLanguageCode == targetConfig.code && it.status == "active"
        } ?: core.courses.firstOrNull {
            it.targetLanguageCode == targetConfig.code && it.id == langProfile?.activeCourseId
        }

        val activeLessons = if (activeCourse != null) {
            practice.lessons.filter { it.courseId == activeCourse.id }.sortedBy { it.orderIndex }
        } else {
            emptyList()
        }

        val vocabForLang = practice.vocab.filter { it.targetLanguageCode == targetConfig.code }
        val weaknessesForLang = practice.weaknesses.filter { it.targetLanguageCode == targetConfig.code }
        val sessionsForLang = practice.sessions.filter { it.targetLanguageCode == targetConfig.code }

        val baseOverall = (latestAssessment?.overallScore?.toInt() ?: when (level) {
            CefrLevel.A1 -> 38
            CefrLevel.A2 -> 56
            CefrLevel.B1 -> 70
            CefrLevel.B2 -> 80
            CefrLevel.C1 -> 90
            CefrLevel.C2 -> 95
        })
        val altRecommendations = CourseRecommendationEngine.buildAlternativeGoalRecommendations(
            language = targetConfig,
            accent = accent,
            cefrLevel = level,
            overallScore = baseOverall,
            grammarScore = latestAssessment?.grammarScore?.toInt() ?: baseOverall,
            vocabularyScore = latestAssessment?.vocabularyScore?.toInt() ?: baseOverall,
            fluencyScore = latestAssessment?.fluencyScore?.toInt() ?: baseOverall,
            pronunciationScore = latestAssessment?.pronunciationScore?.toInt(),
            dailyMinutes = profile.dailyMinutes.toInt().coerceAtLeast(10),
            weaknesses = latestAssessment?.weaknesses ?: weaknessesForLang.map { it.topic }
        )

        val achievements = listOf(
            AchievementBadge("first_step", "First Assessment", "Completed an AI speaking check", core.assessments.isNotEmpty()),
            AchievementBadge("streak_3", "3-Day Spark", "Maintained a 3-day speaking streak", profile.streakDays >= 3L),
            AchievementBadge("vocab_10", "Word Collector", "Saved or practiced 5+ vocabulary words", practice.vocab.size >= 5),
            AchievementBadge("xp_150", "Confident Speaker", "Earned 150+ total learning XP", profile.xp >= 150L)
        )

        return AppDashboardData(
            userProfile = profile,
            knownLanguageConfig = knownConfig,
            targetLanguageConfig = targetConfig,
            preferredAccent = accent,
            learningGoal = goal,
            tutorMood = mood,
            activeLanguageProfile = langProfile,
            currentLevel = level,
            hasCompletedAssessment = hasAssessment,
            latestAssessment = latestAssessment,
            assessmentsForLanguage = langAssessments,
            activeCourse = activeCourse,
            activeLessons = activeLessons,
            vocabularyForLanguage = vocabForLang,
            weaknessesForLanguage = weaknessesForLang,
            sessionsForLanguage = sessionsForLang,
            alternativeRecommendations = altRecommendations,
            achievements = achievements
        )
    }

    fun selectTab(tab: MainTab) {
        _navState.update { it.copy(selectedTab = tab, route = AppRoute.MAIN) }
    }

    fun returnToMain(tab: MainTab = _navState.value.selectedTab) {
        _navState.update {
            it.copy(
                route = AppRoute.MAIN,
                selectedTab = tab,
                activeLessonInTutor = null,
                activeScenarioTopic = ""
            )
        }
    }

    fun dismissStatusBanner() {
        _navState.update { it.copy(statusBanner = null) }
    }

    fun buildTutorContext(
        data: AppDashboardData,
        mode: TutorSessionMode,
        lesson: CourseLessonDoc? = null,
        scenarioPrompt: String = ""
    ): TutorContext {
        return TutorContext(
            knownLanguage = data.knownLanguageConfig.toLanguageOption(),
            targetLanguage = data.targetLanguageConfig.toLanguageOption(data.preferredAccent.id),
            accent = data.preferredAccent,
            mood = data.tutorMood,
            sessionMode = mode,
            cefrLevel = data.currentLevel,
            learningGoal = data.learningGoal,
            activeCourseTitle = data.activeCourse?.title.orEmpty(),
            currentLessonTitle = lesson?.title.orEmpty(),
            currentLessonTopic = lesson?.topic.orEmpty(),
            currentLessonObjective = lesson?.objective.orEmpty(),
            completedLessonTitles = data.activeLessons.filter { it.completed }.map { it.title },
            weaknesses = data.weaknessesForLanguage.filter { !it.resolved }.map { it.topic },
            learnedVocabulary = data.vocabularyForLanguage.map { it.word },
            scenarioPrompt = scenarioPrompt
        )
    }

    fun openTutorCall(
        mode: TutorSessionMode,
        lesson: CourseLessonDoc? = null,
        scenarioTopic: String = ""
    ) {
        _navState.update {
            it.copy(
                route = AppRoute.TUTOR_CALL,
                activeSessionMode = mode,
                activeLessonInTutor = lesson,
                activeScenarioTopic = scenarioTopic
            )
        }
    }

    fun savePreferences(
        knownLanguageCode: String,
        targetLanguageCode: String,
        preferredAccentId: String,
        learningGoal: LearningGoal,
        dailyMinutes: Int,
        tutorMood: TutorMood,
        markOnboardingComplete: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _navState.update { it.copy(isSaving = true, statusBanner = null) }
            val result = repository.savePreferences(
                userId = currentUserId,
                knownLanguageCode = knownLanguageCode,
                targetLanguageCode = targetLanguageCode,
                preferredAccentId = preferredAccentId,
                learningGoal = learningGoal,
                dailyMinutes = dailyMinutes,
                tutorMood = tutorMood,
                markOnboardingComplete = markOnboardingComplete
            )
            _navState.update {
                it.copy(
                    isSaving = false,
                    statusBanner = result.exceptionOrNull()?.localizedMessage
                )
            }
            if (result.isSuccess) {
                onComplete()
            }
        }
    }

    fun handleAssessmentCompleted(
        data: AppDashboardData,
        result: SpeakingAssessmentResult
    ) {
        viewModelScope.launch {
            _navState.update { it.copy(isSaving = true) }
            val saveRes = repository.saveAssessmentResult(
                userId = currentUserId,
                targetLanguageCode = data.targetLanguageConfig.code,
                knownLanguageCode = data.knownLanguageConfig.code,
                accentId = data.preferredAccent.id,
                result = result,
                currentProfile = data.userProfile
            )
            _navState.update {
                it.copy(
                    isSaving = false,
                    latestAssessmentResult = result,
                    route = AppRoute.ASSESSMENT_RESULT,
                    statusBanner = saveRes.exceptionOrNull()?.localizedMessage
                )
            }
        }
    }

    fun startRecommendedCourse(plan: CourseRecommendationPlan) {
        viewModelScope.launch {
            _navState.update { it.copy(isSaving = true, statusBanner = null) }
            val res = repository.activateRecommendedCourse(currentUserId, plan)
            _navState.update {
                it.copy(
                    isSaving = false,
                    route = AppRoute.MAIN,
                    selectedTab = MainTab.LEARN,
                    statusBanner = res.exceptionOrNull()?.localizedMessage ?: "Personalized roadmap started!"
                )
            }
        }
    }

    fun handleTutorSessionCompleted(
        data: AppDashboardData,
        mode: TutorSessionMode,
        lesson: CourseLessonDoc?,
        scenarioTopic: String,
        feedback: SessionFeedbackResult
    ) {
        viewModelScope.launch {
            _navState.update { it.copy(isSaving = true) }
            val topic = lesson?.topic?.ifBlank { lesson.title }
                ?: scenarioTopic.ifBlank { data.learningGoal.title }

            repository.saveTutorSessionFeedback(
                userId = currentUserId,
                targetLanguageCode = data.targetLanguageConfig.code,
                knownLanguageCode = data.knownLanguageConfig.code,
                accentId = data.preferredAccent.id,
                mode = mode,
                topic = topic,
                feedback = feedback,
                currentProfile = data.userProfile
            )

            if (lesson != null && !lesson.completed) {
                repository.completeLesson(
                    userId = currentUserId,
                    lesson = lesson,
                    activeCourse = data.activeCourse,
                    currentProfile = data.userProfile
                )
            }

            _navState.update {
                it.copy(
                    isSaving = false,
                    latestSessionFeedback = feedback,
                    route = AppRoute.SESSION_FEEDBACK
                )
            }
        }
    }

    fun markLessonCompleted(data: AppDashboardData, lesson: CourseLessonDoc) {
        viewModelScope.launch {
            repository.completeLesson(
                userId = currentUserId,
                lesson = lesson,
                activeCourse = data.activeCourse,
                currentProfile = data.userProfile
            )
        }
    }

    fun reviewVocabulary(item: VocabularyItemDoc, mastered: Boolean) {
        viewModelScope.launch {
            repository.updateVocabularyReview(currentUserId, item, mastered)
        }
    }

    fun addVocabulary(
        targetLanguageCode: String,
        word: String,
        phonetic: String,
        meaning: String,
        exampleSentence: String
    ) {
        viewModelScope.launch {
            repository.addVocabularyItem(
                userId = currentUserId,
                targetLanguageCode = targetLanguageCode,
                word = word,
                phonetic = phonetic,
                meaning = meaning,
                exampleSentence = exampleSentence
            )
        }
    }

    fun toggleWeaknessResolved(weakness: GrammarWeaknessDoc) {
        viewModelScope.launch {
            repository.toggleGrammarWeaknessResolved(
                userId = currentUserId,
                weakness = weakness,
                resolved = !weakness.resolved
            )
        }
    }

    fun awardPracticeXp(data: AppDashboardData, amount: Long) {
        viewModelScope.launch {
            repository.awardPracticeXp(
                userId = currentUserId,
                targetLanguageCode = data.targetLanguageConfig.code,
                xpAmount = amount,
                currentProfile = data.userProfile
            )
        }
    }
}

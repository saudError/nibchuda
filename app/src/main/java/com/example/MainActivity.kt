package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.configureAppCheck
import com.example.data.CourseLessonDoc
import com.example.data.TutorFirestoreRepository
import com.example.model.AppRoute
import com.example.model.MainTab
import com.example.model.MascotExpression
import com.example.model.TutorSessionMode
import com.example.ui.AppDashboardData
import com.example.ui.AppViewModel
import com.example.ui.ProfileUiState
import com.example.ui.TutorViewModel
import com.example.ui.components.MascotAvatar
import com.example.ui.screens.AssessmentResultScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeTabScreen
import com.example.ui.screens.LearnTabScreen
import com.example.ui.screens.MainShellScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PracticeTabScreen
import com.example.ui.screens.ProfileTabScreen
import com.example.ui.screens.SessionFeedbackScreen
import com.example.ui.screens.TutorCallScreen
import com.example.ui.screens.signOutFromApp
import com.example.ui.theme.BolBuddyTheme
import com.example.ui.theme.CoralRoast
import com.example.ui.theme.SkyMascotBlue
import com.example.ui.theme.StudioNavyCard
import com.example.ui.theme.StudioNavyDeep
import com.example.ui.theme.StudioNavySurface
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            BolBuddyTheme {
                val context = LocalContext.current
                val credentialManager = remember(context) { CredentialManager.create(context) }
                val authUser by remember { Firebase.auth.authStateFlow() }
                    .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

                val user = authUser
                if (user == null) {
                    AuthScreen(onAuthSuccess = {})
                } else {
                    key(user.uid) {
                        AuthenticatedAppRoot(
                            user = user,
                            credentialManager = credentialManager
                        )
                    }
                }
            }
        }
    }
}

private data class PendingTutorLaunch(
    val data: AppDashboardData,
    val mode: TutorSessionMode,
    val lesson: CourseLessonDoc? = null,
    val scenarioTopic: String = ""
)

@Composable
private fun AuthenticatedAppRoot(
    user: FirebaseUser,
    credentialManager: CredentialManager
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val appViewModel: AppViewModel = viewModel(
        key = "app_${user.uid}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[ViewModelProvider.AndroidViewModelFactory.APPLICATION_KEY])
                val firestore = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                AppViewModel(
                    repository = TutorFirestoreRepository(firestore),
                    currentUserId = user.uid,
                    displayName = user.displayName,
                    email = user.email,
                    photoUrl = user.photoUrl?.toString()
                )
            }
        }
    )

    val tutorViewModel: TutorViewModel = viewModel(key = "tutor_${user.uid}")

    val dashboardState by appViewModel.dashboardState.collectAsStateWithLifecycle()
    val navState by appViewModel.navState.collectAsStateWithLifecycle()
    val tutorUiState by tutorViewModel.uiState.collectAsStateWithLifecycle()

    var practiceInitialSection by remember { mutableIntStateOf(0) }
    var pendingLaunch by remember { mutableStateOf<PendingTutorLaunch?>(null) }

    val startTutorNow = { request: PendingTutorLaunch, hasMicPermission: Boolean ->
        val tutorContext = appViewModel.buildTutorContext(
            data = request.data,
            mode = request.mode,
            lesson = request.lesson,
            scenarioPrompt = request.scenarioTopic
        )
        tutorViewModel.startSession(
            tutorContext = tutorContext,
            hasMicPermission = hasMicPermission,
            dailyMinutes = request.data.userProfile.dailyMinutes.toInt().coerceAtLeast(10)
        )
        appViewModel.openTutorCall(
            mode = request.mode,
            lesson = request.lesson,
            scenarioTopic = request.scenarioTopic
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val request = pendingLaunch
        pendingLaunch = null
        if (request != null) {
            startTutorNow(request, granted)
        }
    }

    val launchTutorWithPermission = { data: AppDashboardData,
                                      mode: TutorSessionMode,
                                      lesson: CourseLessonDoc?,
                                      scenarioTopic: String ->
        val request = PendingTutorLaunch(data, mode, lesson, scenarioTopic)
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startTutorNow(request, true)
        } else {
            pendingLaunch = request
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val performSignOut = {
        tutorViewModel.endCall()
        signOutFromApp(credentialManager = credentialManager, scope = scope)
    }

    LaunchedEffect(navState.statusBanner) {
        if (navState.statusBanner != null) {
            delay(4000L)
            appViewModel.dismissStatusBanner()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val state = dashboardState) {
            ProfileUiState.Loading -> {
                FullScreenStatusBox(isError = false, message = "Loading your learning profile…", onSignOut = performSignOut)
            }

            is ProfileUiState.Error -> {
                FullScreenStatusBox(isError = true, message = state.message, onSignOut = performSignOut)
            }

            is ProfileUiState.Ready -> {
                val data = state.data
                if (!data.userProfile.onboardingCompleted) {
                    OnboardingScreen(
                        initialProfile = data.userProfile,
                        isSaving = navState.isSaving,
                        errorMessage = navState.statusBanner,
                        onCompleteOnboarding = { knownCode, targetCode, accentId, goal, dailyMinutes, mood ->
                            appViewModel.savePreferences(
                                knownLanguageCode = knownCode,
                                targetLanguageCode = targetCode,
                                preferredAccentId = accentId,
                                learningGoal = goal,
                                dailyMinutes = dailyMinutes,
                                tutorMood = mood,
                                markOnboardingComplete = true
                            )
                        }
                    )
                } else {
                    when (navState.route) {
                        AppRoute.AUTH, AppRoute.ONBOARDING -> Unit
                        AppRoute.MAIN -> {
                            MainShellScreen(
                                selectedTab = navState.selectedTab,
                                onSelectTab = { appViewModel.selectTab(it) },
                                onLaunchAiTutor = {
                                    launchTutorWithPermission(
                                        data,
                                        TutorSessionMode.FREE_PRACTICE,
                                        null,
                                        ""
                                    )
                                }
                            ) {
                                when (navState.selectedTab) {
                                    MainTab.HOME -> HomeTabScreen(
                                        data = data,
                                        onStartSpeakingTest = {
                                            launchTutorWithPermission(
                                                data,
                                                TutorSessionMode.SPEAKING_ASSESSMENT,
                                                null,
                                                "Speaking Level Assessment"
                                            )
                                        },
                                        onLaunchAiTutor = {
                                            launchTutorWithPermission(
                                                data,
                                                TutorSessionMode.FREE_PRACTICE,
                                                null,
                                                ""
                                            )
                                        },
                                        onOpenLearnTab = { appViewModel.selectTab(MainTab.LEARN) },
                                        onLaunchLesson = { lesson ->
                                            launchTutorWithPermission(
                                                data,
                                                TutorSessionMode.LESSON_PRACTICE,
                                                lesson,
                                                lesson.topic
                                            )
                                        },
                                        onOpenPracticeSection = { sectionIdx ->
                                            practiceInitialSection = sectionIdx
                                            appViewModel.selectTab(MainTab.PRACTICE)
                                        },
                                        onOpenProfileTab = { appViewModel.selectTab(MainTab.PROFILE) },
                                        onSelectRecommendedPlan = { plan ->
                                            appViewModel.startRecommendedCourse(plan)
                                        }
                                    )

                                    MainTab.LEARN -> LearnTabScreen(
                                        data = data,
                                        onPracticeLessonWithBuddy = { lesson ->
                                            launchTutorWithPermission(
                                                data,
                                                TutorSessionMode.LESSON_PRACTICE,
                                                lesson,
                                                lesson.topic
                                            )
                                        },
                                        onMarkLessonComplete = { lesson ->
                                            appViewModel.markLessonCompleted(data, lesson)
                                        },
                                        onActivatePlan = { plan ->
                                            appViewModel.startRecommendedCourse(plan)
                                        },
                                        onStartSpeakingTest = {
                                            launchTutorWithPermission(
                                                data,
                                                TutorSessionMode.SPEAKING_ASSESSMENT,
                                                null,
                                                "Speaking Level Assessment"
                                            )
                                        }
                                    )

                                    MainTab.AI_TUTOR -> HomeTabScreen(
                                        data = data,
                                        onStartSpeakingTest = {
                                            launchTutorWithPermission(
                                                data,
                                                TutorSessionMode.SPEAKING_ASSESSMENT,
                                                null,
                                                "Speaking Level Assessment"
                                            )
                                        },
                                        onLaunchAiTutor = {
                                            launchTutorWithPermission(
                                                data,
                                                TutorSessionMode.FREE_PRACTICE,
                                                null,
                                                ""
                                            )
                                        },
                                        onOpenLearnTab = { appViewModel.selectTab(MainTab.LEARN) },
                                        onLaunchLesson = { lesson ->
                                            launchTutorWithPermission(
                                                data,
                                                TutorSessionMode.LESSON_PRACTICE,
                                                lesson,
                                                lesson.topic
                                            )
                                        },
                                        onOpenPracticeSection = { sectionIdx ->
                                            practiceInitialSection = sectionIdx
                                            appViewModel.selectTab(MainTab.PRACTICE)
                                        },
                                        onOpenProfileTab = { appViewModel.selectTab(MainTab.PROFILE) },
                                        onSelectRecommendedPlan = { plan ->
                                            appViewModel.startRecommendedCourse(plan)
                                        }
                                    )

                                    MainTab.PRACTICE -> PracticeTabScreen(
                                        data = data,
                                        initialSection = practiceInitialSection,
                                        onStartScenarioWithBuddy = { scenario ->
                                            launchTutorWithPermission(
                                                data,
                                                TutorSessionMode.FREE_PRACTICE,
                                                null,
                                                "${scenario.title}: ${scenario.description}"
                                            )
                                        },
                                        onStartPronunciationWithBuddy = { prompt ->
                                            launchTutorWithPermission(
                                                data,
                                                TutorSessionMode.FREE_PRACTICE,
                                                null,
                                                prompt
                                            )
                                        },
                                        onSpeakSample = { phrase, locale ->
                                            tutorViewModel.speakSamplePhrase(phrase, locale)
                                        },
                                        onReviewVocab = { item, mastered ->
                                            appViewModel.reviewVocabulary(item, mastered)
                                        },
                                        onAddVocab = { word, phonetic, meaning, example ->
                                            appViewModel.addVocabulary(
                                                targetLanguageCode = data.targetLanguageConfig.code,
                                                word = word,
                                                phonetic = phonetic,
                                                meaning = meaning,
                                                exampleSentence = example
                                            )
                                        },
                                        onToggleWeaknessResolved = { weakness ->
                                            appViewModel.toggleWeaknessResolved(weakness)
                                        },
                                        onAwardGrammarQuizXp = { xp ->
                                            appViewModel.awardPracticeXp(data, xp)
                                        }
                                    )

                                    MainTab.PROFILE -> ProfileTabScreen(
                                        data = data,
                                        onUpdatePreferences = { knownCode, targetCode, accentId, goal, dailyMinutes, mood ->
                                            appViewModel.savePreferences(
                                                knownLanguageCode = knownCode,
                                                targetLanguageCode = targetCode,
                                                preferredAccentId = accentId,
                                                learningGoal = goal,
                                                dailyMinutes = dailyMinutes,
                                                tutorMood = mood,
                                                markOnboardingComplete = true
                                            )
                                        },
                                        onRetakeSpeakingTest = {
                                            launchTutorWithPermission(
                                                data,
                                                TutorSessionMode.SPEAKING_ASSESSMENT,
                                                null,
                                                "Speaking Level Assessment"
                                            )
                                        },
                                        onSignOut = performSignOut
                                    )
                                }
                            }
                        }

                        AppRoute.TUTOR_CALL -> TutorCallScreen(
                            uiState = tutorUiState,
                            onMicClick = tutorViewModel::onMicButtonPressed,
                            onMicPermissionGrantedForFallback = tutorViewModel::startVoiceInputAfterPermission,
                            onMicPermissionDenied = tutorViewModel::notifyMicPermissionDenied,
                            onSubmitTypedAttempt = tutorViewModel::submitTypedAttempt,
                            onRepeatPhrase = tutorViewModel::repeatTargetPhrase,
                            onToggleSubtitles = tutorViewModel::toggleSubtitles,
                            onToggleKeyboardInput = tutorViewModel::toggleKeyboardInput,
                            onRetry = tutorViewModel::retryLastAction,
                            onSwitchToTextMode = tutorViewModel::switchToFallbackTextMode,
                            onDismissBanner = tutorViewModel::dismissBanner,
                            onFinishAssessment = {
                                tutorViewModel.finishSpeakingAssessment { result ->
                                    appViewModel.handleAssessmentCompleted(data, result)
                                }
                            },
                            onEndCall = {
                                if (navState.activeSessionMode == TutorSessionMode.SPEAKING_ASSESSMENT) {
                                    tutorViewModel.endCall()
                                    appViewModel.returnToMain(MainTab.HOME)
                                } else {
                                    tutorViewModel.finishConversationWithFeedback(
                                        onEmptyExit = {
                                            tutorViewModel.endCall()
                                            appViewModel.returnToMain()
                                        },
                                        onFeedbackReady = { feedback ->
                                            appViewModel.handleTutorSessionCompleted(
                                                data = data,
                                                mode = navState.activeSessionMode,
                                                lesson = navState.activeLessonInTutor,
                                                scenarioTopic = navState.activeScenarioTopic,
                                                feedback = feedback
                                            )
                                        }
                                    )
                                }
                            }
                        )

                        AppRoute.ASSESSMENT_RESULT -> {
                            val result = navState.latestAssessmentResult
                            if (result != null) {
                                AssessmentResultScreen(
                                    data = data,
                                    result = result,
                                    isSaving = navState.isSaving,
                                    onStartCourse = { plan ->
                                        appViewModel.startRecommendedCourse(plan)
                                    },
                                    onDoneWithoutCourse = {
                                        appViewModel.returnToMain(MainTab.HOME)
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) { appViewModel.returnToMain(MainTab.HOME) }
                            }
                        }

                        AppRoute.SESSION_FEEDBACK -> {
                            val feedback = navState.latestSessionFeedback
                            if (feedback != null) {
                                SessionFeedbackScreen(
                                    data = data,
                                    feedback = feedback,
                                    onContinue = {
                                        appViewModel.returnToMain(
                                            if (navState.activeSessionMode == TutorSessionMode.LESSON_PRACTICE) {
                                                MainTab.LEARN
                                            } else {
                                                MainTab.HOME
                                            }
                                        )
                                    }
                                )
                            } else {
                                LaunchedEffect(Unit) { appViewModel.returnToMain(MainTab.HOME) }
                            }
                        }
                    }
                }
            }
        }

        // Transient status banner overlay
        navState.statusBanner?.let { banner ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioNavyCard,
                border = BorderStroke(1.dp, SkyMascotBlue),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = banner,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { appViewModel.dismissStatusBanner() }) {
                        Text("OK", color = SkyMascotBlue)
                    }
                }
            }
        }
    }
}

@Composable
private fun FullScreenStatusBox(
    isError: Boolean,
    message: String,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(StudioNavyDeep, Color(0xFF141D33), StudioNavySurface)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MascotAvatar(
                expression = if (isError) MascotExpression.SCOLDING else MascotExpression.THINKING,
                modifier = Modifier.size(140.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            if (!isError) {
                CircularProgressIndicator(color = SkyMascotBlue)
                Spacer(modifier = Modifier.height(14.dp))
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = if (isError) CoralRoast else MaterialTheme.colorScheme.onSurface
            )
            if (isError) {
                Spacer(modifier = Modifier.height(18.dp))
                OutlinedButton(onClick = onSignOut) {
                    Text("Sign Out", color = SkyMascotBlue)
                }
            }
        }
    }
}

fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth -> trySend(auth.currentUser) }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

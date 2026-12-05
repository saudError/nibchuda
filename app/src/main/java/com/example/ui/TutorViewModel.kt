package com.example.ui

import android.app.Application
import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiLiveTutorManager
import com.example.ai.GeminiTutorRepository
import com.example.audio.SpeechInputManager
import com.example.audio.SpeechSegment
import com.example.audio.TextToSpeechManager
import com.example.model.AiCallStatus
import com.example.model.LanguageCatalog
import com.example.model.LanguageOption
import com.example.model.MascotExpression
import com.example.model.SessionFeedbackResult
import com.example.model.SpeakingAssessmentResult
import com.example.model.TutorContext
import com.example.model.TutorMood
import com.example.model.TutorSessionMode
import com.example.model.TutorTurn
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "TutorViewModel"

data class TutorUiState(
    val sessionContext: TutorContext = TutorContext(
        knownLanguage = LanguageCatalog.getConfig("hi").toLanguageOption(),
        targetLanguage = LanguageCatalog.getConfig("en").toLanguageOption("en-US"),
        accent = LanguageCatalog.getAccent("en", "en-US"),
        mood = TutorMood.FRIENDLY_COACH
    ),
    val knownLanguage: LanguageOption = LanguageCatalog.getConfig("hi").toLanguageOption(),
    val targetLanguage: LanguageOption = LanguageCatalog.getConfig("en").toLanguageOption("en-US"),
    val tutorMood: TutorMood = TutorMood.FRIENDLY_COACH,
    val sessionMode: TutorSessionMode = TutorSessionMode.FREE_PRACTICE,
    val isLiveVoiceMode: Boolean = true,
    val isLiveConnected: Boolean = false,
    val isMicMuted: Boolean = false,
    val currentTurn: TutorTurn? = null,
    val liveBuddyTranscript: String = "",
    val lastUserTranscript: String = "",
    val partialTranscript: String = "",
    val streak: Int = 0,
    val userTurnCount: Int = 0,
    val audioInputUsed: Boolean = false,
    val subtitlesVisible: Boolean = true,
    val showKeyboardInput: Boolean = false,
    val isListening: Boolean = false,
    val isSpeaking: Boolean = false,
    val isEvaluatingReport: Boolean = false,
    val aiStatus: AiCallStatus = AiCallStatus.Idle,
    val bannerNotice: String? = null
) {
    val mascotExpression: MascotExpression
        get() = when {
            isEvaluatingReport || aiStatus is AiCallStatus.Loading -> MascotExpression.THINKING
            isSpeaking && currentTurn?.reactionMood == "SCOLD" -> MascotExpression.SCOLDING
            isSpeaking -> MascotExpression.SPEAKING
            isListening -> MascotExpression.LISTENING
            currentTurn?.reactionMood == "SCOLD" -> MascotExpression.SCOLDING
            currentTurn?.reactionMood == "PRAISE" -> MascotExpression.CELEBRATING
            else -> MascotExpression.IDLE
        }
}

class TutorViewModel @JvmOverloads constructor(
    application: Application,
    private val repository: GeminiTutorRepository = GeminiTutorRepository()
) : AndroidViewModel(application) {

    private val ttsManager = TextToSpeechManager(application)
    private val audioManager = application.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private var savedAudioMode: Int = AudioManager.MODE_NORMAL
    private var savedMicMute: Boolean = false
    private var savedSpeakerphone: Boolean = false
    private var audioConfigured: Boolean = false

    private val _uiState = MutableStateFlow(TutorUiState())
    val uiState: StateFlow<TutorUiState> = _uiState.asStateFlow()

    private val chatHistory = mutableListOf<Content>()
    private val transcriptLog = mutableListOf<Pair<String, String>>()
    private var lastLiveUserTranscript = ""
    private var lastLiveBuddyTranscript = ""
    private var lastSubmittedAttempt: String? = null
    private var preferredDailyMinutes: Int = 20

    private val liveManager = GeminiLiveTutorManager(
        scope = viewModelScope,
        onUserTranscript = { text, isNewTurn ->
            val cleaned = text.trim()
            if (cleaned.isNotBlank()) {
                lastLiveUserTranscript = cleaned
                _uiState.update { state ->
                    state.copy(
                        lastUserTranscript = cleaned,
                        audioInputUsed = true,
                        userTurnCount = if (isNewTurn) state.userTurnCount + 1 else maxOf(1, state.userTurnCount)
                    )
                }
            }
        },
        onBuddyTranscript = { text ->
            val cleaned = text.trim()
            if (cleaned.isNotBlank()) {
                if (lastLiveUserTranscript.isNotBlank() &&
                    transcriptLog.lastOrNull()?.let { it.first == "User" && it.second == lastLiveUserTranscript } != true
                ) {
                    transcriptLog.add("User" to lastLiveUserTranscript)
                }
                lastLiveBuddyTranscript = cleaned
                _uiState.update { it.copy(liveBuddyTranscript = cleaned) }
            }
        },
        onBuddySpeakingChanged = { speaking ->
            if (!speaking && lastLiveBuddyTranscript.isNotBlank() &&
                transcriptLog.lastOrNull()?.let { it.first == "Buddy" && it.second == lastLiveBuddyTranscript } != true
            ) {
                transcriptLog.add("Buddy" to lastLiveBuddyTranscript)
            }
            _uiState.update { it.copy(isSpeaking = speaking) }
        },
        onLessonCardUpdated = { turn ->
            _uiState.update { state ->
                val resolvedPhrase = turn.nextPhraseTarget.ifBlank {
                    state.currentTurn?.nextPhraseTarget.orEmpty()
                }
                val updatedTurn = turn.copy(nextPhraseTarget = resolvedPhrase)
                val nextStreak = when {
                    turn.reactionMood == "SCOLD" -> 0
                    turn.isCorrect -> state.streak + 1
                    else -> state.streak
                }
                state.copy(
                    currentTurn = updatedTurn,
                    streak = nextStreak
                )
            }
        },
        onConnected = {
            _uiState.update {
                it.copy(
                    isLiveConnected = true,
                    isListening = !it.isMicMuted,
                    aiStatus = AiCallStatus.Idle
                )
            }
        },
        onConnectionError = { errorMsg ->
            _uiState.update {
                it.copy(
                    isLiveConnected = false,
                    isListening = false,
                    aiStatus = AiCallStatus.Error(errorMsg)
                )
            }
        }
    )

    private val speechManager = SpeechInputManager(
        context = application,
        onPartialResult = { partial ->
            _uiState.update { it.copy(partialTranscript = partial) }
        },
        onFinalResult = { transcript ->
            _uiState.update {
                it.copy(
                    partialTranscript = "",
                    lastUserTranscript = transcript,
                    audioInputUsed = true
                )
            }
            submitUserAttempt(transcript, fromVoice = true)
        },
        onListeningChanged = { listening ->
            _uiState.update { it.copy(isListening = listening) }
        },
        onError = { errorMsg ->
            _uiState.update {
                it.copy(
                    isListening = false,
                    partialTranscript = "",
                    bannerNotice = errorMsg,
                    showKeyboardInput = true
                )
            }
        }
    )

    init {
        viewModelScope.launch {
            ttsManager.isSpeaking.collect { speaking ->
                if (!_uiState.value.isLiveVoiceMode) {
                    _uiState.update { it.copy(isSpeaking = speaking) }
                }
            }
        }
    }

    fun startSession(
        tutorContext: TutorContext,
        hasMicPermission: Boolean,
        dailyMinutes: Int = 20
    ) {
        if (tutorContext.knownLanguage.code == tutorContext.targetLanguage.code) {
            _uiState.update { it.copy(bannerNotice = "Pick two different languages to start.") }
            return
        }

        chatHistory.clear()
        transcriptLog.clear()
        lastLiveUserTranscript = ""
        lastLiveBuddyTranscript = ""
        lastSubmittedAttempt = null
        preferredDailyMinutes = dailyMinutes

        _uiState.update {
            it.copy(
                sessionContext = tutorContext,
                knownLanguage = tutorContext.knownLanguage,
                targetLanguage = tutorContext.targetLanguage,
                tutorMood = tutorContext.mood,
                sessionMode = tutorContext.sessionMode,
                isLiveVoiceMode = hasMicPermission,
                isLiveConnected = false,
                isMicMuted = false,
                currentTurn = null,
                liveBuddyTranscript = "",
                lastUserTranscript = "",
                partialTranscript = "",
                streak = 0,
                userTurnCount = 0,
                audioInputUsed = false,
                showKeyboardInput = !hasMicPermission,
                isEvaluatingReport = false,
                aiStatus = AiCallStatus.Loading,
                bannerNotice = if (!hasMicPermission) {
                    "Microphone permission off — using fast text & voice mode."
                } else {
                    null
                }
            )
        }

        if (hasMicPermission) {
            startLiveVoiceSession()
        } else {
            fetchInitialFallbackLesson()
        }
    }

    private fun startLiveVoiceSession() {
        val state = _uiState.value
        configureCallAudioRouting()
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLiveVoiceMode = true,
                    isLiveConnected = false,
                    aiStatus = AiCallStatus.Loading
                )
            }
            try {
                liveManager.startLiveCall(state.sessionContext)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Live voice connection timed out", e)
                _uiState.update {
                    it.copy(
                        isLiveConnected = false,
                        isListening = false,
                        aiStatus = AiCallStatus.Error("Live voice timed out. Tap Try Again or switch to Text Mode.")
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live voice connection failed", e)
                _uiState.update {
                    it.copy(
                        isLiveConnected = false,
                        isListening = false,
                        aiStatus = AiCallStatus.Error(formatFriendlyAiError(e))
                    )
                }
            }
        }
    }

    fun switchToFallbackTextMode() {
        liveManager.stopLiveCall()
        restoreAudioRouting()
        _uiState.update {
            it.copy(
                isLiveVoiceMode = false,
                isLiveConnected = false,
                isListening = false,
                isMicMuted = false,
                showKeyboardInput = true,
                bannerNotice = null,
                aiStatus = AiCallStatus.Loading
            )
        }
        fetchInitialFallbackLesson()
    }

    private fun fetchInitialFallbackLesson() {
        val state = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(aiStatus = AiCallStatus.Loading) }
            try {
                val turn = repository.startSession(state.sessionContext)
                val buddyLine = "${turn.spokenFeedback} ${turn.nextPhraseTarget}".trim()
                chatHistory.add(content("model") { text(buddyLine) })
                transcriptLog.add("Buddy" to buddyLine)
                _uiState.update {
                    it.copy(
                        currentTurn = turn,
                        aiStatus = AiCallStatus.Idle
                    )
                }
                speakTurn(turn, state.knownLanguage, state.targetLanguage)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Initial session timed out", e)
                _uiState.update {
                    it.copy(aiStatus = AiCallStatus.Error("Connection timed out. Check your internet and tap Try Again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start session", e)
                _uiState.update {
                    it.copy(aiStatus = AiCallStatus.Error(formatFriendlyAiError(e)))
                }
            }
        }
    }

    fun onMicButtonPressed() {
        val state = _uiState.value
        if (state.isLiveVoiceMode) {
            if (!state.isLiveConnected) {
                startLiveVoiceSession()
                return
            }
            val nextMuted = !state.isMicMuted
            try {
                audioManager.isMicrophoneMute = nextMuted
            } catch (e: Exception) {
                Log.w(TAG, "Unable to toggle mic mute", e)
            }
            _uiState.update {
                it.copy(
                    isMicMuted = nextMuted,
                    isListening = !nextMuted
                )
            }
        } else {
            if (state.isListening) {
                speechManager.stopListening()
            } else {
                ttsManager.stop()
                _uiState.update { it.copy(bannerNotice = null, partialTranscript = "") }
                speechManager.startListening(state.targetLanguage.bcp47Locale)
            }
        }
    }

    fun startVoiceInputAfterPermission() {
        val state = _uiState.value
        if (!state.isLiveVoiceMode) {
            ttsManager.stop()
            _uiState.update { it.copy(bannerNotice = null, partialTranscript = "") }
            speechManager.startListening(state.targetLanguage.bcp47Locale)
        }
    }

    fun notifyMicPermissionDenied() {
        _uiState.update {
            it.copy(
                isLiveVoiceMode = false,
                showKeyboardInput = true,
                bannerNotice = "Microphone permission denied — type your reply below instead."
            )
        }
    }

    fun submitTypedAttempt(input: String) {
        val cleaned = input.trim()
        if (cleaned.isEmpty()) return
        _uiState.update { it.copy(lastUserTranscript = cleaned, bannerNotice = null) }

        if (_uiState.value.isLiveVoiceMode && _uiState.value.isLiveConnected) {
            transcriptLog.add("User" to cleaned)
            _uiState.update { it.copy(userTurnCount = it.userTurnCount + 1) }
            liveManager.sendTextMessage(cleaned)
        } else {
            submitUserAttempt(cleaned, fromVoice = false)
        }
    }

    private fun submitUserAttempt(attempt: String, fromVoice: Boolean) {
        val state = _uiState.value
        val expected = state.currentTurn?.nextPhraseTarget.orEmpty()
        if (expected.isBlank()) {
            fetchInitialFallbackLesson()
            return
        }

        lastSubmittedAttempt = attempt
        ttsManager.stop()
        transcriptLog.add("User" to attempt)

        viewModelScope.launch {
            val nextTurnIndex = state.userTurnCount + 1
            _uiState.update {
                it.copy(
                    aiStatus = AiCallStatus.Loading,
                    userTurnCount = nextTurnIndex,
                    audioInputUsed = it.audioInputUsed || fromVoice
                )
            }
            try {
                val turn = repository.evaluateAttempt(
                    ctx = state.sessionContext,
                    expectedPhrase = expected,
                    userAttempt = attempt,
                    history = chatHistory.toList(),
                    turnIndex = nextTurnIndex
                )
                val buddyLine = "${turn.spokenFeedback} ${turn.nextPhraseTarget}".trim()
                chatHistory.add(content("user") { text("Prompt: $expected | Reply: $attempt") })
                chatHistory.add(content("model") { text(buddyLine) })
                while (chatHistory.size > 8) {
                    chatHistory.removeAt(0)
                }
                transcriptLog.add("Buddy" to buddyLine)

                _uiState.update { current ->
                    current.copy(
                        currentTurn = turn,
                        streak = if (turn.isCorrect) current.streak + 1 else 0,
                        aiStatus = AiCallStatus.Idle
                    )
                }
                speakTurn(turn, state.knownLanguage, state.targetLanguage)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Evaluate attempt timed out", e)
                _uiState.update {
                    it.copy(aiStatus = AiCallStatus.Error("Slow network timeout. Check internet and tap Try Again."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to evaluate attempt", e)
                _uiState.update {
                    it.copy(aiStatus = AiCallStatus.Error(formatFriendlyAiError(e)))
                }
            }
        }
    }

    fun finishSpeakingAssessment(onCompleted: (SpeakingAssessmentResult) -> Unit) {
        val state = _uiState.value
        if (state.isEvaluatingReport) return
        if (state.userTurnCount < 2) {
            _uiState.update {
                it.copy(bannerNotice = "Answer at least 2 questions with Buddy before scoring your assessment.")
            }
            return
        }

        stopActiveMedia()
        val snapshotTranscript = buildSnapshotTranscript()
        val audioUsed = state.audioInputUsed

        viewModelScope.launch {
            _uiState.update { it.copy(isEvaluatingReport = true, aiStatus = AiCallStatus.Loading) }
            try {
                val result = repository.evaluateSpeakingAssessment(
                    ctx = state.sessionContext,
                    transcript = snapshotTranscript,
                    audioUsed = audioUsed,
                    preferredDailyMinutes = preferredDailyMinutes
                )
                _uiState.update { it.copy(isEvaluatingReport = false, aiStatus = AiCallStatus.Idle) }
                onCompleted(result)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Failed to score speaking assessment", e)
                _uiState.update {
                    it.copy(
                        isEvaluatingReport = false,
                        aiStatus = AiCallStatus.Error(formatFriendlyAiError(e))
                    )
                }
            }
        }
    }

    fun finishConversationWithFeedback(
        onEmptyExit: () -> Unit,
        onFeedbackReady: (SessionFeedbackResult) -> Unit
    ) {
        val state = _uiState.value
        if (state.isEvaluatingReport) return

        val snapshotTranscript = buildSnapshotTranscript()
        val userTurns = snapshotTranscript.count { it.first == "User" }
        stopActiveMedia()

        if (userTurns == 0) {
            onEmptyExit()
            return
        }

        val audioUsed = state.audioInputUsed
        viewModelScope.launch {
            _uiState.update { it.copy(isEvaluatingReport = true, aiStatus = AiCallStatus.Loading) }
            try {
                val feedback = repository.generateSessionFeedback(
                    ctx = state.sessionContext,
                    transcript = snapshotTranscript,
                    audioUsed = audioUsed
                )
                _uiState.update { it.copy(isEvaluatingReport = false, aiStatus = AiCallStatus.Idle) }
                onFeedbackReady(feedback)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Feedback fallback after error", e)
                _uiState.update { it.copy(isEvaluatingReport = false, aiStatus = AiCallStatus.Idle) }
                onFeedbackReady(
                    SessionFeedbackResult(
                        overallPerformance = "Great effort practicing ${state.targetLanguage.name} with Buddy!",
                        mistakes = emptyList(),
                        correctedSentences = emptyList(),
                        newVocabulary = emptyList(),
                        pronunciationFeedback = null,
                        nextSuggestion = "Review one vocabulary word and try another short call tomorrow.",
                        xpEarned = 25,
                        audioUsed = audioUsed
                    )
                )
            }
        }
    }

    private fun buildSnapshotTranscript(): List<Pair<String, String>> {
        val list = transcriptLog.toMutableList()
        if (lastLiveUserTranscript.isNotBlank() &&
            list.lastOrNull()?.let { it.first == "User" && it.second == lastLiveUserTranscript } != true
        ) {
            list.add("User" to lastLiveUserTranscript)
        }
        if (lastLiveBuddyTranscript.isNotBlank() &&
            list.lastOrNull()?.let { it.first == "Buddy" && it.second == lastLiveBuddyTranscript } != true
        ) {
            list.add("Buddy" to lastLiveBuddyTranscript)
        }
        return list
    }

    fun retryLastAction() {
        val state = _uiState.value
        if (state.isLiveVoiceMode) {
            startLiveVoiceSession()
            return
        }
        val attempt = lastSubmittedAttempt
        if (state.currentTurn == null || attempt == null) {
            fetchInitialFallbackLesson()
        } else {
            submitUserAttempt(attempt, fromVoice = state.audioInputUsed)
        }
    }

    fun repeatTargetPhrase() {
        val state = _uiState.value
        if (state.isLiveVoiceMode && state.isLiveConnected) {
            liveManager.sendTextMessage("Please repeat that phrase slowly in ${state.sessionContext.accent.label}.")
            return
        }
        val phrase = state.currentTurn?.nextPhraseTarget ?: return
        ttsManager.speakSequence(
            listOf(
                SpeechSegment(
                    text = phrase,
                    bcp47Locale = state.sessionContext.accent.bcp47Locale,
                    rate = 0.80f
                )
            )
        )
    }

    fun speakSamplePhrase(phrase: String, bcp47Locale: String) {
        ttsManager.speakSequence(
            listOf(
                SpeechSegment(
                    text = phrase,
                    bcp47Locale = bcp47Locale,
                    rate = 0.86f
                )
            )
        )
    }

    fun toggleSubtitles() {
        _uiState.update { it.copy(subtitlesVisible = !it.subtitlesVisible) }
    }

    fun toggleKeyboardInput() {
        _uiState.update { it.copy(showKeyboardInput = !it.showKeyboardInput) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(bannerNotice = null) }
    }

    fun endCall() {
        stopActiveMedia()
        _uiState.update {
            it.copy(
                isLiveConnected = false,
                isMicMuted = false,
                isListening = false,
                isSpeaking = false,
                isEvaluatingReport = false,
                liveBuddyTranscript = "",
                partialTranscript = "",
                bannerNotice = null,
                aiStatus = AiCallStatus.Idle
            )
        }
    }

    private fun stopActiveMedia() {
        liveManager.stopLiveCall()
        speechManager.stopListening()
        ttsManager.stop()
        restoreAudioRouting()
    }

    private fun configureCallAudioRouting() {
        try {
            if (!audioConfigured) {
                savedAudioMode = audioManager.mode
                savedMicMute = audioManager.isMicrophoneMute
                @Suppress("DEPRECATION")
                savedSpeakerphone = audioManager.isSpeakerphoneOn
                audioConfigured = true
            }
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            audioManager.isMicrophoneMute = false

            val hasExternalHeadset = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any {
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                    it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                    it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                    it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
            }
            if (!hasExternalHeadset) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val speaker = audioManager.availableCommunicationDevices.firstOrNull {
                        it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                    }
                    if (speaker != null) {
                        audioManager.setCommunicationDevice(speaker)
                    }
                } else {
                    @Suppress("DEPRECATION")
                    audioManager.isSpeakerphoneOn = true
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Audio routing setup warning", e)
        }
    }

    private fun restoreAudioRouting() {
        if (!audioConfigured) return
        try {
            audioManager.isMicrophoneMute = savedMicMute
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                audioManager.isSpeakerphoneOn = savedSpeakerphone
            }
            audioManager.mode = savedAudioMode
        } catch (e: Exception) {
            Log.w(TAG, "Audio routing restore warning", e)
        } finally {
            audioConfigured = false
        }
    }

    private fun speakTurn(
        turn: TutorTurn,
        knownLanguage: LanguageOption,
        targetLanguage: LanguageOption
    ) {
        val segments = buildList {
            if (turn.spokenFeedback.isNotBlank()) {
                add(
                    SpeechSegment(
                        text = turn.spokenFeedback,
                        bcp47Locale = knownLanguage.bcp47Locale,
                        rate = 1.0f
                    )
                )
            }
            if (turn.nextPhraseTarget.isNotBlank()) {
                add(
                    SpeechSegment(
                        text = turn.nextPhraseTarget,
                        bcp47Locale = targetLanguage.bcp47Locale,
                        rate = 0.88f
                    )
                )
            }
        }
        if (segments.isNotEmpty()) {
            ttsManager.speakSequence(segments)
        }
    }

    private fun formatFriendlyAiError(e: Exception): String {
        val raw = e.localizedMessage.orEmpty()
        val lower = raw.lowercase()
        return when {
            "app check" in lower || "403" in lower ->
                "App Check verification failed (403). If running a debug APK outside AI Studio, launch via AI Studio."
            "unknownhost" in lower || "unable to resolve" in lower || "network" in lower ->
                "No internet connection detected. Check Wi-Fi or mobile data and tap Try Again."
            raw.isNotBlank() -> raw
            else -> "Could not reach Buddy. Tap Try Again."
        }
    }

    override fun onCleared() {
        super.onCleared()
        stopActiveMedia()
        ttsManager.shutdown()
    }
}

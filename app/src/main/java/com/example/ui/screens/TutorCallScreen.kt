package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.ClosedCaptionOff
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.AiCallStatus
import com.example.model.TutorSessionMode
import com.example.ui.TutorUiState
import com.example.ui.components.MascotAvatar
import com.example.ui.components.RtlAwareTargetText
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CallEndRed
import com.example.ui.theme.CoralRoast
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SkyMascotBlue
import com.example.ui.theme.StudioNavyCard
import com.example.ui.theme.StudioNavyDeep
import com.example.ui.theme.StudioNavyElevated
import com.example.ui.theme.StudioNavySurface

@Composable
fun TutorCallScreen(
    uiState: TutorUiState,
    onMicClick: () -> Unit,
    onMicPermissionGrantedForFallback: () -> Unit,
    onMicPermissionDenied: () -> Unit,
    onSubmitTypedAttempt: (String) -> Unit,
    onRepeatPhrase: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onToggleKeyboardInput: () -> Unit,
    onRetry: () -> Unit,
    onSwitchToTextMode: () -> Unit,
    onDismissBanner: () -> Unit,
    onFinishAssessment: () -> Unit,
    onEndCall: () -> Unit
) {
    BackHandler {
        if (!uiState.isEvaluatingReport) {
            onEndCall()
        }
    }

    val context = LocalContext.current
    var typedInput by remember { mutableStateOf("") }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onMicPermissionGrantedForFallback()
        } else {
            onMicPermissionDenied()
        }
    }

    val handleMicButton = {
        if (uiState.isLiveVoiceMode || uiState.isListening) {
            onMicClick()
        } else {
            val hasPermission = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasPermission) {
                onMicClick()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    val statusText = when {
        uiState.isEvaluatingReport ->
            if (uiState.sessionMode == TutorSessionMode.SPEAKING_ASSESSMENT) {
                "Scoring your speaking test…"
            } else {
                "Generating conversation feedback…"
            }
        uiState.aiStatus is AiCallStatus.Loading && !uiState.isLiveConnected ->
            stringResource(R.string.call_status_connecting)
        uiState.isSpeaking -> stringResource(R.string.call_status_speaking)
        uiState.isLiveVoiceMode && uiState.isMicMuted -> stringResource(R.string.call_status_muted)
        uiState.isLiveVoiceMode && uiState.isLiveConnected -> stringResource(R.string.call_status_listening)
        uiState.isListening -> stringResource(R.string.call_status_listening)
        uiState.aiStatus is AiCallStatus.Loading -> stringResource(R.string.call_status_thinking)
        else -> stringResource(R.string.call_status_ready)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF1D2C4D), StudioNavySurface, StudioNavyDeep)
                )
            )
            .statusBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // Top Call Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = StudioNavyCard.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val modeLabel = when (uiState.sessionMode) {
                            TutorSessionMode.SPEAKING_ASSESSMENT -> "Test"
                            TutorSessionMode.LESSON_PRACTICE -> "Lesson"
                            TutorSessionMode.FREE_PRACTICE -> "Tutor"
                        }
                        Text(
                            text = "$modeLabel • ${uiState.targetLanguage.name}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (uiState.isLiveVoiceMode && uiState.isLiveConnected) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MintSuccess,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.live_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MintSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (uiState.sessionMode == TutorSessionMode.SPEAKING_ASSESSMENT) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SkyMascotBlue.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, SkyMascotBlue.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "Replies: ${uiState.userTurnCount}/5",
                            style = MaterialTheme.typography.labelLarge,
                            color = SkyMascotBlue,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AmberStreak.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, AmberStreak.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Whatshot,
                                contentDescription = null,
                                tint = AmberStreak,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.streak_label, uiState.streak),
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberStreak
                            )
                        }
                    }
                }
            }

            // Center Stage: Mascot + Status + Subtitles
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                MascotAvatar(
                    expression = uiState.mascotExpression,
                    modifier = Modifier.size(196.dp)
                )

                Spacer(modifier = Modifier.height(6.dp))

                Surface(
                    shape = RoundedCornerShape(50),
                    color = StudioNavyCard.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (uiState.aiStatus is AiCallStatus.Loading || uiState.isEvaluatingReport) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = SkyMascotBlue
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelLarge,
                            color = when {
                                uiState.isMicMuted -> CoralRoast
                                uiState.isListening || uiState.isSpeaking -> SkyMascotBlue
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                // Finish Assessment CTA during SPEAKING_ASSESSMENT once >= 2 replies given
                if (uiState.sessionMode == TutorSessionMode.SPEAKING_ASSESSMENT && uiState.userTurnCount >= 2) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onFinishAssessment,
                        enabled = !uiState.isEvaluatingReport,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MintSuccess,
                            contentColor = StudioNavyDeep
                        ),
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("finish_assessment_button")
                    ) {
                        Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.userTurnCount >= 5) "Finish & Get Your Level" else "Finish & Score Early",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                val transcriptToShow = uiState.partialTranscript.ifBlank { uiState.lastUserTranscript }
                if (transcriptToShow.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "${stringResource(R.string.you_said_label)} \"$transcriptToShow\"",
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = SkyMascotBlue.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                val turn = uiState.currentTurn
                val liveSpeechText = uiState.liveBuddyTranscript.ifBlank { turn?.spokenFeedback.orEmpty() }
                val hasSubtitleContent = liveSpeechText.isNotBlank() || turn != null

                AnimatedVisibility(
                    visible = uiState.subtitlesVisible && hasSubtitleContent,
                    enter = fadeIn() + slideInVertically { it / 4 },
                    exit = fadeOut() + slideOutVertically { it / 4 }
                ) {
                    val accent = when (turn?.reactionMood) {
                        "SCOLD" -> CoralRoast
                        "PRAISE" -> MintSuccess
                        else -> SkyMascotBlue
                    }
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = StudioNavyCard.copy(alpha = 0.94f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("subtitle_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (liveSpeechText.isNotBlank()) {
                                Text(
                                    text = liveSpeechText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = accent,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }

                            if (turn != null && turn.nextPhraseTarget.isNotBlank()) {
                                if (liveSpeechText.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                }
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = StudioNavyElevated,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = if (uiState.sessionMode == TutorSessionMode.SPEAKING_ASSESSMENT) {
                                                "Reply naturally in ${uiState.targetLanguage.name}:"
                                            } else {
                                                stringResource(R.string.repeat_after_me_label)
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        RtlAwareTargetText(
                                            text = turn.nextPhraseTarget,
                                            isRtl = uiState.targetLanguage.isRtl,
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                        if (turn.romanizedGuide.isNotBlank() &&
                                            turn.romanizedGuide.lowercase() != turn.nextPhraseTarget.lowercase()
                                        ) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = turn.romanizedGuide,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = SkyMascotBlue,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                        if (turn.meaningInKnownLanguage.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "\"${turn.meaningInKnownLanguage}\"",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Error or notice banner
                val errorText = (uiState.aiStatus as? AiCallStatus.Error)?.message ?: uiState.bannerNotice
                if (errorText != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CoralRoast.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CoralRoast.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = errorText,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (uiState.aiStatus is AiCallStatus.Error) {
                                    if (uiState.isLiveVoiceMode) {
                                        TextButton(onClick = onSwitchToTextMode) {
                                            Text("Text Mode", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                    TextButton(
                                        onClick = onRetry,
                                        modifier = Modifier.testTag("retry_ai_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.retry_button),
                                            color = SkyMascotBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                } else {
                                    TextButton(onClick = onDismissBanner) {
                                        Text("OK", color = SkyMascotBlue)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Optional Text Reply Input Bar
            AnimatedVisibility(visible = uiState.showKeyboardInput) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = typedInput,
                        onValueChange = { typedInput = it },
                        placeholder = { Text(stringResource(R.string.type_reply_hint)) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                if (typedInput.isNotBlank() && uiState.aiStatus !is AiCallStatus.Loading && !uiState.isEvaluatingReport) {
                                    onSubmitTypedAttempt(typedInput)
                                    typedInput = ""
                                }
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SkyMascotBlue,
                            unfocusedBorderColor = OutlineSubtle,
                            focusedContainerColor = StudioNavyCard,
                            unfocusedContainerColor = StudioNavyCard
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("typed_reply_input")
                    )

                    Surface(
                        shape = CircleShape,
                        color = SkyMascotBlue
                    ) {
                        IconButton(
                            onClick = {
                                if (typedInput.isNotBlank() && uiState.aiStatus !is AiCallStatus.Loading && !uiState.isEvaluatingReport) {
                                    onSubmitTypedAttempt(typedInput)
                                    typedInput = ""
                                }
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("send_typed_reply_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = stringResource(R.string.send_reply_cd),
                                tint = StudioNavyDeep
                            )
                        }
                    }
                }
            }

            // Bottom Call Control Dock
            CallControlDock(
                isLiveVoiceMode = uiState.isLiveVoiceMode,
                isMicMuted = uiState.isMicMuted,
                isListening = uiState.isListening,
                isBusy = uiState.aiStatus is AiCallStatus.Loading || uiState.isEvaluatingReport,
                subtitlesVisible = uiState.subtitlesVisible,
                keyboardVisible = uiState.showKeyboardInput,
                onRepeatPhrase = onRepeatPhrase,
                onToggleSubtitles = onToggleSubtitles,
                onMicClick = handleMicButton,
                onToggleKeyboard = onToggleKeyboardInput,
                onEndCall = onEndCall
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CallControlDock(
    isLiveVoiceMode: Boolean,
    isMicMuted: Boolean,
    isListening: Boolean,
    isBusy: Boolean,
    subtitlesVisible: Boolean,
    keyboardVisible: Boolean,
    onRepeatPhrase: () -> Unit,
    onToggleSubtitles: () -> Unit,
    onMicClick: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onEndCall: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "mic_pulse")
    val micScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (isListening && !isMicMuted) 1.10f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mic_scale"
    )

    val centerColor = when {
        isLiveVoiceMode && isMicMuted -> StudioNavyElevated
        isLiveVoiceMode -> MintSuccess
        isListening -> CoralRoast
        else -> SkyMascotBlue
    }

    val centerIcon = when {
        isLiveVoiceMode && isMicMuted -> Icons.Rounded.MicOff
        isLiveVoiceMode -> Icons.Rounded.Mic
        isListening -> Icons.Rounded.Stop
        else -> Icons.Rounded.Mic
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = StudioNavyCard.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onRepeatPhrase,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("repeat_phrase_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.VolumeUp,
                    contentDescription = stringResource(R.string.repeat_phrase_cd),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            IconButton(
                onClick = onToggleSubtitles,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_subtitles_button")
            ) {
                Icon(
                    imageVector = if (subtitlesVisible) Icons.Rounded.ClosedCaption else Icons.Rounded.ClosedCaptionOff,
                    contentDescription = stringResource(R.string.toggle_subtitles_cd),
                    tint = if (subtitlesVisible) SkyMascotBlue else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = CircleShape,
                color = centerColor,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .size(64.dp)
                    .scale(micScale)
            ) {
                IconButton(
                    onClick = { if (!isBusy) onMicClick() },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("mic_button")
                ) {
                    Icon(
                        imageVector = centerIcon,
                        contentDescription = stringResource(
                            if (isMicMuted || !isListening) R.string.mic_listen_cd else R.string.mic_stop_cd
                        ),
                        tint = if (isLiveVoiceMode && isMicMuted) Color.White else StudioNavyDeep,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }

            IconButton(
                onClick = onToggleKeyboard,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("toggle_keyboard_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = stringResource(R.string.toggle_keyboard_cd),
                    tint = if (keyboardVisible) SkyMascotBlue else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = CircleShape,
                color = CallEndRed,
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(
                    onClick = { if (!isBusy) onEndCall() },
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("end_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CallEnd,
                        contentDescription = stringResource(R.string.end_call_cd),
                        tint = Color.White
                    )
                }
            }
        }
    }
}

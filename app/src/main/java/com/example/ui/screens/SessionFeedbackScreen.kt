package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.MascotExpression
import com.example.model.SessionFeedbackResult
import com.example.ui.AppDashboardData
import com.example.ui.components.MascotAvatar
import com.example.ui.components.RtlAwareTargetText
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CoralRoast
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SkyMascotBlue
import com.example.ui.theme.StudioNavyCard
import com.example.ui.theme.StudioNavyDeep
import com.example.ui.theme.StudioNavySurface

@Composable
fun SessionFeedbackScreen(
    data: AppDashboardData,
    feedback: SessionFeedbackResult,
    onContinue: () -> Unit
) {
    BackHandler { onContinue() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(StudioNavyDeep, Color(0xFF13203A), StudioNavySurface)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MascotAvatar(
                expression = MascotExpression.CELEBRATING,
                modifier = Modifier.size(120.dp)
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = AmberStreak.copy(alpha = 0.18f),
                border = BorderStroke(1.dp, AmberStreak)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Bolt, contentDescription = null, tint = AmberStreak, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "+${feedback.xpEarned} XP Earned",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = AmberStreak
                    )
                }
            }

            Text(
                text = "Conversation Feedback",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Text(
                text = feedback.overallPerformance,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (feedback.pronunciationFeedback != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioNavyCard,
                    border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Rounded.RecordVoiceOver, contentDescription = null, tint = MintSuccess)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Pronunciation (${data.preferredAccent.label})", style = MaterialTheme.typography.titleSmall, color = MintSuccess)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(feedback.pronunciationFeedback, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            if (feedback.mistakes.isNotEmpty() || feedback.correctedSentences.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioNavyCard,
                    border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (feedback.mistakes.isNotEmpty()) {
                            Text("Things to Watch", style = MaterialTheme.typography.titleSmall, color = CoralRoast)
                            feedback.mistakes.forEach { m ->
                                Text("• $m", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                        if (feedback.correctedSentences.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Better Ways to Say It", style = MaterialTheme.typography.titleSmall, color = MintSuccess)
                            feedback.correctedSentences.forEach { c ->
                                RtlAwareTargetText(
                                    text = "✓ $c",
                                    isRtl = data.targetLanguageConfig.isRtl,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            if (feedback.newVocabulary.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioNavyCard,
                    border = BorderStroke(1.dp, SkyMascotBlue.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SkyMascotBlue, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Added to Vocabulary Builder", style = MaterialTheme.typography.titleSmall, color = SkyMascotBlue)
                        }
                        feedback.newVocabulary.forEach { word ->
                            RtlAwareTargetText(
                                text = "• $word",
                                isRtl = data.targetLanguageConfig.isRtl,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = StudioNavyCard,
                border = BorderStroke(1.dp, AmberStreak.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Rounded.Lightbulb, contentDescription = null, tint = AmberStreak)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("Next Practice Tip", style = MaterialTheme.typography.titleSmall, color = AmberStreak)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(feedback.nextSuggestion, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Button(
                onClick = onContinue,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SkyMascotBlue,
                    contentColor = StudioNavyDeep
                ),
                contentPadding = PaddingValues(vertical = 16.dp, horizontal = 24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("feedback_done_button")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Continue Learning", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }
}

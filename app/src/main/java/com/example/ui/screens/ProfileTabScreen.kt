package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.LanguageCatalog
import com.example.model.LearningGoal
import com.example.model.MascotExpression
import com.example.model.TutorMood
import com.example.ui.AppDashboardData
import com.example.ui.components.LanguagePickerModal
import com.example.ui.components.MascotAvatar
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

private enum class ProfilePickerTarget {
    KNOWN, TARGET
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileTabScreen(
    data: AppDashboardData,
    onUpdatePreferences: (
        knownCode: String,
        targetCode: String,
        accentId: String,
        goal: LearningGoal,
        dailyMinutes: Int,
        mood: TutorMood
    ) -> Unit,
    onRetakeSpeakingTest: () -> Unit,
    onSignOut: () -> Unit
) {
    var pickerTarget by remember { mutableStateOf<ProfilePickerTarget?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(StudioNavyDeep, Color(0xFF131D33), StudioNavySurface)
                )
            )
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // User Header Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = StudioNavyCard,
                border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MascotAvatar(
                        expression = MascotExpression.IDLE,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = data.userProfile.displayName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!data.userProfile.email.isNullOrBlank()) {
                            Text(
                                text = data.userProfile.email,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(shape = RoundedCornerShape(8.dp), color = StudioNavyElevated) {
                                Text(
                                    text = "${data.userProfile.xp} XP",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SkyMascotBlue,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = StudioNavyElevated) {
                                Text(
                                    text = "${data.userProfile.streakDays}d Streak",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberStreak,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Surface(shape = RoundedCornerShape(8.dp), color = StudioNavyElevated) {
                                Text(
                                    text = "Level ${data.currentLevel.code}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintSuccess,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Language & Accent Preferences (switching target preserves history per language!)
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StudioNavyCard,
                border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Language & Accent Preferences",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Switching target languages keeps your saved assessments, courses, and vocabulary for each language.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    ProfilePickerRow(
                        label = "Native / Known Language",
                        value = "${data.knownLanguageConfig.name} (${data.knownLanguageConfig.nativeName})",
                        testTag = "profile_known_language",
                        onClick = { pickerTarget = ProfilePickerTarget.KNOWN }
                    )

                    ProfilePickerRow(
                        label = "Target Language",
                        value = "${data.targetLanguageConfig.name} (${data.targetLanguageConfig.nativeName})",
                        testTag = "profile_target_language",
                        onClick = { pickerTarget = ProfilePickerTarget.TARGET }
                    )

                    Text(
                        text = "Preferred Accent",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        data.targetLanguageConfig.supportedAccents.forEach { accent ->
                            FilterChip(
                                selected = accent.id == data.preferredAccent.id,
                                onClick = {
                                    onUpdatePreferences(
                                        data.knownLanguageConfig.code,
                                        data.targetLanguageConfig.code,
                                        accent.id,
                                        data.learningGoal,
                                        data.userProfile.dailyMinutes.toInt(),
                                        data.tutorMood
                                    )
                                },
                                label = { Text(accent.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SkyMascotBlue.copy(alpha = 0.22f),
                                    selectedLabelColor = SkyMascotBlue
                                )
                            )
                        }
                    }

                    Text(
                        text = "Learning Goal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LearningGoal.entries.forEach { goal ->
                            FilterChip(
                                selected = goal == data.learningGoal,
                                onClick = {
                                    onUpdatePreferences(
                                        data.knownLanguageConfig.code,
                                        data.targetLanguageConfig.code,
                                        data.preferredAccent.id,
                                        goal,
                                        data.userProfile.dailyMinutes.toInt(),
                                        data.tutorMood
                                    )
                                },
                                label = { Text(goal.shortTitle) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MintSuccess.copy(alpha = 0.22f),
                                    selectedLabelColor = MintSuccess
                                )
                            )
                        }
                    }

                    Text(
                        text = "Buddy Personality",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TutorMood.entries.forEach { mood ->
                            FilterChip(
                                selected = mood == data.tutorMood,
                                onClick = {
                                    onUpdatePreferences(
                                        data.knownLanguageConfig.code,
                                        data.targetLanguageConfig.code,
                                        data.preferredAccent.id,
                                        data.learningGoal,
                                        data.userProfile.dailyMinutes.toInt(),
                                        mood
                                    )
                                },
                                label = {
                                    Text(
                                        if (mood == TutorMood.FRIENDLY_COACH) "Gentle Coach" else "Playful Roast"
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (mood == TutorMood.PLAYFUL_ROAST) {
                                        CoralRoast.copy(alpha = 0.22f)
                                    } else {
                                        MintSuccess.copy(alpha = 0.22f)
                                    }
                                )
                            )
                        }
                    }
                }
            }

            // Assessment History & Retake
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StudioNavyCard,
                border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${data.targetLanguageConfig.name} Speaking Assessments (${data.assessmentsForLanguage.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (data.assessmentsForLanguage.isEmpty()) {
                        Text(
                            text = "No speaking assessment recorded for ${data.targetLanguageConfig.name} yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        data.assessmentsForLanguage.take(3).forEach { assess ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = StudioNavyElevated,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(shape = CircleShape, color = SkyMascotBlue.copy(alpha = 0.2f)) {
                                        Text(
                                            text = assess.estimatedLevel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SkyMascotBlue,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Score: ${assess.overallScore}/100 • ${assess.recommendedCourseDuration}-day roadmap",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = assess.assessmentSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onRetakeSpeakingTest,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SkyMascotBlue, contentColor = StudioNavyDeep),
                        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("profile_retake_test_button")
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Retake Speaking Test", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Sign Out
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CallEndRed.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = CallEndRed)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Sign Out", color = CallEndRed, fontWeight = FontWeight.Bold)
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    pickerTarget?.let { target ->
        LanguagePickerModal(
            title = if (target == ProfilePickerTarget.KNOWN) "Select Native Language" else "Select Target Language",
            selectedCode = if (target == ProfilePickerTarget.KNOWN) data.knownLanguageConfig.code else data.targetLanguageConfig.code,
            excludedCode = if (target == ProfilePickerTarget.KNOWN) data.targetLanguageConfig.code else data.knownLanguageConfig.code,
            onSelect = { chosen ->
                if (target == ProfilePickerTarget.KNOWN) {
                    onUpdatePreferences(
                        chosen.code,
                        data.targetLanguageConfig.code,
                        data.preferredAccent.id,
                        data.learningGoal,
                        data.userProfile.dailyMinutes.toInt(),
                        data.tutorMood
                    )
                } else {
                    val newAccent = LanguageCatalog.getAccent(chosen.code, null)
                    onUpdatePreferences(
                        data.knownLanguageConfig.code,
                        chosen.code,
                        newAccent.id,
                        data.learningGoal,
                        data.userProfile.dailyMinutes.toInt(),
                        data.tutorMood
                    )
                }
            },
            onDismiss = { pickerTarget = null }
        )
    }
}

@Composable
private fun ProfilePickerRow(
    label: String,
    value: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioNavyElevated,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            }
            Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, tint = SkyMascotBlue)
        }
    }
}

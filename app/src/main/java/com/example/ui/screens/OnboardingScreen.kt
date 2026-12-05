package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.UserProfileDoc
import com.example.model.LanguageCatalog
import com.example.model.LanguageConfig
import com.example.model.LearningGoal
import com.example.model.MascotExpression
import com.example.model.TutorMood
import com.example.ui.components.LanguagePickerModal
import com.example.ui.components.MascotAvatar
import com.example.ui.theme.CoralRoast
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SkyMascotBlue
import com.example.ui.theme.StudioNavyCard
import com.example.ui.theme.StudioNavyDeep
import com.example.ui.theme.StudioNavyElevated
import com.example.ui.theme.StudioNavySurface

private enum class OnboardingPicker {
    KNOWN, TARGET
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialProfile: UserProfileDoc,
    isSaving: Boolean,
    errorMessage: String?,
    onCompleteOnboarding: (
        knownCode: String,
        targetCode: String,
        accentId: String,
        goal: LearningGoal,
        dailyMinutes: Int,
        mood: TutorMood
    ) -> Unit
) {
    var knownConfig by remember(initialProfile.knownLanguageCode) {
        mutableStateOf(LanguageCatalog.getConfig(initialProfile.knownLanguageCode))
    }
    var targetConfig by remember(initialProfile.targetLanguageCode) {
        mutableStateOf(LanguageCatalog.getConfig(initialProfile.targetLanguageCode))
    }
    var selectedAccent by remember(targetConfig.code, initialProfile.preferredAccentId) {
        mutableStateOf(LanguageCatalog.getAccent(targetConfig.code, initialProfile.preferredAccentId))
    }
    var selectedGoal by remember { mutableStateOf(LearningGoal.fromId(initialProfile.learningGoal)) }
    var selectedMinutes by remember { mutableIntStateOf(initialProfile.dailyMinutes.toInt().coerceIn(10, 45)) }
    var selectedMood by remember { mutableStateOf(TutorMood.fromName(initialProfile.tutorMood)) }
    var activePicker by remember { mutableStateOf<OnboardingPicker?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(StudioNavyDeep, Color(0xFF141D33), StudioNavySurface)
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MascotAvatar(
                    expression = MascotExpression.IDLE,
                    modifier = Modifier.size(64.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.onboarding_title, initialProfile.displayName),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.onboarding_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Native & Target Language
            PreferenceDropdownCard(
                label = stringResource(R.string.known_language_label),
                config = knownConfig,
                testTag = "onboarding_known_language",
                onClick = { activePicker = OnboardingPicker.KNOWN }
            )
            Spacer(modifier = Modifier.height(10.dp))
            PreferenceDropdownCard(
                label = stringResource(R.string.target_language_label),
                config = targetConfig,
                testTag = "onboarding_target_language",
                onClick = { activePicker = OnboardingPicker.TARGET }
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Preferred Accent (dynamically loaded for Target Language)
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.preferred_accent_label, targetConfig.name),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    targetConfig.supportedAccents.forEach { accent ->
                        val isSelected = accent.id == selectedAccent.id
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedAccent = accent },
                            label = { Text(accent.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SkyMascotBlue.copy(alpha = 0.22f),
                                selectedLabelColor = SkyMascotBlue
                            ),
                            modifier = Modifier.testTag("accent_chip_${accent.id}")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Learning Goal
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.learning_goal_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                LearningGoal.entries.forEach { goal ->
                    val isSelected = goal == selectedGoal
                    val title = if (goal == LearningGoal.PROFESSIONAL) {
                        "Professional ${targetConfig.name}"
                    } else {
                        goal.title
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) SkyMascotBlue.copy(alpha = 0.16f) else StudioNavyCard,
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) SkyMascotBlue else OutlineSubtle.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedGoal = goal }
                            .minimumInteractiveComponentSize()
                            .testTag("goal_option_${goal.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSelected) SkyMascotBlue else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = goal.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Daily Study Commitment
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.daily_time_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(10, 15, 20, 30, 45).forEach { mins ->
                        FilterChip(
                            selected = selectedMinutes == mins,
                            onClick = { selectedMinutes = mins },
                            label = { Text("$mins min/day") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MintSuccess.copy(alpha = 0.22f),
                                selectedLabelColor = MintSuccess
                            ),
                            modifier = Modifier.testTag("minutes_chip_$mins")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Tutor Vibe
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.tutor_vibe_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OnboardingMoodCard(
                        title = stringResource(R.string.vibe_friendly_coach),
                        icon = Icons.Rounded.SentimentSatisfiedAlt,
                        accentColor = MintSuccess,
                        selected = selectedMood == TutorMood.FRIENDLY_COACH,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_mood_coach"),
                        onClick = { selectedMood = TutorMood.FRIENDLY_COACH }
                    )
                    OnboardingMoodCard(
                        title = stringResource(R.string.vibe_playful_roast),
                        icon = Icons.Rounded.Whatshot,
                        accentColor = CoralRoast,
                        selected = selectedMood == TutorMood.PLAYFUL_ROAST,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("onboarding_mood_roast"),
                        onClick = { selectedMood = TutorMood.PLAYFUL_ROAST }
                    )
                }
            }

            if (errorMessage != null) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CoralRoast
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    onCompleteOnboarding(
                        knownConfig.code,
                        targetConfig.code,
                        selectedAccent.id,
                        selectedGoal,
                        selectedMinutes,
                        selectedMood
                    )
                },
                enabled = !isSaving && knownConfig.code != targetConfig.code,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SkyMascotBlue,
                    contentColor = StudioNavyDeep
                ),
                contentPadding = PaddingValues(vertical = 16.dp, horizontal = 24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("complete_onboarding_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = StudioNavyDeep,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text(
                    text = stringResource(R.string.save_preferences_cta),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.width(8.dp))
                Icon(Icons.Rounded.ArrowForward, contentDescription = null)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    activePicker?.let { target ->
        LanguagePickerModal(
            title = stringResource(R.string.select_language_title),
            selectedCode = if (target == OnboardingPicker.KNOWN) knownConfig.code else targetConfig.code,
            excludedCode = if (target == OnboardingPicker.KNOWN) targetConfig.code else knownConfig.code,
            onSelect = { chosen ->
                if (target == OnboardingPicker.KNOWN) {
                    knownConfig = chosen
                } else {
                    targetConfig = chosen
                    selectedAccent = chosen.defaultAccent
                }
            },
            onDismiss = { activePicker = null }
        )
    }
}

@Composable
private fun PreferenceDropdownCard(
    label: String,
    config: LanguageConfig,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioNavyCard,
        border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StudioNavyElevated
            ) {
                Text(
                    text = config.badge,
                    style = MaterialTheme.typography.titleMedium,
                    color = SkyMascotBlue,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${config.name} (${config.nativeName})",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun OnboardingMoodCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (selected) accentColor.copy(alpha = 0.16f) else StudioNavyCard,
        border = BorderStroke(
            if (selected) 1.5.dp else 1.dp,
            if (selected) accentColor else OutlineSubtle.copy(alpha = 0.5f)
        ),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

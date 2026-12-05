package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CourseLessonDoc
import com.example.model.CourseRecommendationPlan
import com.example.model.LearningGoal
import com.example.model.MainTab
import com.example.model.MascotExpression
import com.example.ui.AppDashboardData
import com.example.ui.components.MascotAvatar
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CobaltCapBlue
import com.example.ui.theme.CoralRoast
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SkyMascotBlue
import com.example.ui.theme.StudioNavyCard
import com.example.ui.theme.StudioNavyDeep
import com.example.ui.theme.StudioNavyElevated
import com.example.ui.theme.StudioNavySurface

@Composable
fun HomeTabScreen(
    data: AppDashboardData,
    onStartSpeakingTest: () -> Unit,
    onLaunchAiTutor: () -> Unit,
    onOpenLearnTab: () -> Unit,
    onLaunchLesson: (CourseLessonDoc) -> Unit,
    onOpenPracticeSection: (Int) -> Unit,
    onOpenProfileTab: () -> Unit,
    onSelectRecommendedPlan: (CourseRecommendationPlan) -> Unit
) {
    var showNotificationsTip by remember { mutableStateOf(false) }

    val nextLesson = remember(data.activeLessons) {
        data.activeLessons.firstOrNull { !it.completed } ?: data.activeLessons.lastOrNull()
    }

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
            // 1. App Logo, Language Pill & User Profile Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenProfileTab)
                        .padding(vertical = 4.dp, horizontal = 2.dp)
                        .testTag("home_profile_chip")
                ) {
                    MascotAvatar(
                        expression = MascotExpression.IDLE,
                        modifier = Modifier.size(44.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${data.knownLanguageConfig.badge} → ${data.targetLanguageConfig.name} (${data.preferredAccent.label})",
                            style = MaterialTheme.typography.labelSmall,
                            color = SkyMascotBlue,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // 2. Daily Streak & Notifications
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = AmberStreak.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, AmberStreak.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Whatshot,
                                contentDescription = stringResource(R.string.daily_streak_cd),
                                tint = AmberStreak,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "${data.userProfile.streakDays}d",
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberStreak
                            )
                        }
                    }

                    IconButton(
                        onClick = { showNotificationsTip = !showNotificationsTip },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_notifications_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = stringResource(R.string.notifications_cd),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (showNotificationsTip) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = StudioNavyCard,
                    border = BorderStroke(1.dp, SkyMascotBlue.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (!data.hasCompletedAssessment) {
                            "Next up: Complete your 2-minute Speaking Test in ${data.targetLanguageConfig.name} to build your personalized roadmap."
                        } else {
                            "Daily reminder: Practice ${data.userProfile.dailyMinutes} minutes today to keep your ${data.userProfile.streakDays}-day streak going!"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            // 3. First-Time Speaking Assessment Card (or Retake badge once completed)
            if (!data.hasCompletedAssessment) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = CobaltCapBlue.copy(alpha = 0.24f),
                    border = BorderStroke(1.5.dp, SkyMascotBlue),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_speaking_test_card")
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = SkyMascotBlue.copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = "PERSONALIZED ASSESSMENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SkyMascotBlue,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Text(
                                text = data.targetLanguageConfig.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = AmberStreak
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.speaking_test_card_title, data.targetLanguageConfig.name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.speaking_test_card_desc, data.preferredAccent.label),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onStartSpeakingTest,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SkyMascotBlue,
                                contentColor = StudioNavyDeep
                            ),
                            contentPadding = PaddingValues(vertical = 14.dp, horizontal = 20.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("start_speaking_test_button")
                        ) {
                            Icon(Icons.Rounded.GraphicEq, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.start_speaking_test_cta),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioNavyCard,
                    border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MintSuccess.copy(alpha = 0.18f)
                        ) {
                            Text(
                                text = data.currentLevel.code,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MintSuccess,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${data.targetLanguageConfig.name} Level • ${data.currentLevel.title}",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Last score: ${data.latestAssessment?.overallScore ?: data.activeLanguageProfile?.lastAssessmentScore ?: 0}/100",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = onStartSpeakingTest,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, SkyMascotBlue.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("retake_speaking_test_home_button")
                        ) {
                            Text("Retake", color = SkyMascotBlue)
                        }
                    }
                }
            }

            // 4. AI Tutor Promo Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = StudioNavyCard,
                border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_ai_tutor_promo_card")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MascotAvatar(
                        expression = MascotExpression.CELEBRATING,
                        modifier = Modifier.size(68.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.ai_tutor_promo_title, data.targetLanguageConfig.name),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = "Live voice + instant feedback in ${data.preferredAccent.label}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = onLaunchAiTutor,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MintSuccess,
                                contentColor = StudioNavyDeep
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_talk_buddy_button")
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.talk_with_buddy_cta),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 5. Course Progress Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StudioNavyCard,
                border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.6f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_course_progress_card")
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.course_progress_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "View Roadmap",
                            style = MaterialTheme.typography.labelLarge,
                            color = SkyMascotBlue,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(onClick = onOpenLearnTab)
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))

                    val course = data.activeCourse
                    if (course != null) {
                        val total = maxOf(1, course.totalLessons.toInt())
                        val done = course.completedLessons.toInt().coerceIn(0, total)
                        val progress = done.toFloat() / total.toFloat()

                        Text(
                            text = course.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = SkyMascotBlue
                        )
                        Text(
                            text = course.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = MintSuccess,
                            trackColor = StudioNavyElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$done of $total lessons completed",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (nextLesson != null) {
                                Button(
                                    onClick = { onLaunchLesson(nextLesson) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SkyMascotBlue,
                                        contentColor = StudioNavyDeep
                                    ),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Next Lesson", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    } else {
                        Text(
                            text = "No active roadmap for ${data.targetLanguageConfig.name} yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        data.alternativeRecommendations.firstOrNull()?.let { firstPlan ->
                            OutlinedButton(
                                onClick = { onSelectRecommendedPlan(firstPlan) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Generate ${firstPlan.estimatedDurationDays}-Day Starter Roadmap", color = SkyMascotBlue)
                            }
                        }
                    }
                }
            }

            // 6. XP & Achievements Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StudioNavyCard,
                border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Bolt, contentDescription = null, tint = AmberStreak)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${data.userProfile.xp} Total XP",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${data.achievements.count { it.unlocked }}/${data.achievements.size} Badges",
                            style = MaterialTheme.typography.labelLarge,
                            color = MintSuccess
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(data.achievements, key = { it.id }) { badge ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (badge.unlocked) MintSuccess.copy(alpha = 0.14f) else StudioNavyElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (badge.unlocked) MintSuccess.copy(alpha = 0.6f) else OutlineSubtle.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.width(156.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Icon(
                                        imageVector = if (badge.unlocked) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                                        contentDescription = null,
                                        tint = if (badge.unlocked) MintSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = badge.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = badge.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 7, 8, 9, 10. Skill Practice Shortcuts (Daily Conversation, Pronunciation, Vocabulary, Grammar)
            Text(
                text = stringResource(R.string.daily_skill_hub_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PracticeShortcutTile(
                        title = "Daily Conversation",
                        subtitle = "Real-life roleplays",
                        icon = Icons.Rounded.ChatBubbleOutline,
                        accent = SkyMascotBlue,
                        modifier = Modifier.weight(1f).testTag("home_tile_conversation"),
                        onClick = { onOpenPracticeSection(0) }
                    )
                    PracticeShortcutTile(
                        title = "Pronunciation",
                        subtitle = data.preferredAccent.label,
                        icon = Icons.Rounded.RecordVoiceOver,
                        accent = MintSuccess,
                        modifier = Modifier.weight(1f).testTag("home_tile_pronunciation"),
                        onClick = { onOpenPracticeSection(1) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PracticeShortcutTile(
                        title = "Vocabulary Builder",
                        subtitle = "${data.vocabularyForLanguage.size} words saved",
                        icon = Icons.Rounded.MenuBook,
                        accent = AmberStreak,
                        modifier = Modifier.weight(1f).testTag("home_tile_vocabulary"),
                        onClick = { onOpenPracticeSection(2) }
                    )
                    PracticeShortcutTile(
                        title = "Grammar Practice",
                        subtitle = "${data.weaknessesForLanguage.count { !it.resolved }} focus items",
                        icon = Icons.Rounded.Spellcheck,
                        accent = CoralRoast,
                        modifier = Modifier.weight(1f).testTag("home_tile_grammar"),
                        onClick = { onOpenPracticeSection(3) }
                    )
                }
            }

            // 11. Personalized Course Recommendations
            Text(
                text = stringResource(R.string.recommended_paths_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(data.alternativeRecommendations, key = { it.goal.id }) { plan ->
                    val isCurrent = data.learningGoal == plan.goal && data.activeCourse?.goalId == plan.goal.id
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = StudioNavyCard,
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) MintSuccess else OutlineSubtle.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier
                            .width(248.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { onSelectRecommendedPlan(plan) }
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.School, contentDescription = null, tint = SkyMascotBlue, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${plan.estimatedDurationDays} days • ${plan.dailyMinutes}m/day",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AmberStreak
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = plan.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = plan.focusSkills.joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (isCurrent) "Active Roadmap" else "Start This Roadmap →",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isCurrent) MintSuccess else SkyMascotBlue
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))
        }
    }
}

@Composable
private fun PracticeShortcutTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioNavyCard,
        border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.55f)),
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.16f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(8.dp).size(20.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

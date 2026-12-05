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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CourseLessonDoc
import com.example.model.CourseRecommendationPlan
import com.example.ui.AppDashboardData
import com.example.ui.components.RtlAwareTargetText
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SkyMascotBlue
import com.example.ui.theme.StudioNavyCard
import com.example.ui.theme.StudioNavyDeep
import com.example.ui.theme.StudioNavyElevated
import com.example.ui.theme.StudioNavySurface

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LearnTabScreen(
    data: AppDashboardData,
    onPracticeLessonWithBuddy: (CourseLessonDoc) -> Unit,
    onMarkLessonComplete: (CourseLessonDoc) -> Unit,
    onActivatePlan: (CourseRecommendationPlan) -> Unit,
    onStartSpeakingTest: () -> Unit
) {
    var selectedLesson by remember { mutableStateOf<CourseLessonDoc?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(StudioNavyDeep, Color(0xFF121C32), StudioNavySurface)
                )
            )
            .statusBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 18.dp, vertical = 14.dp)
        ) {
            Text(
                text = stringResource(R.string.learn_roadmap_title, data.targetLanguageConfig.name),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = "${data.preferredAccent.label} • Level ${data.currentLevel.code}",
                style = MaterialTheme.typography.bodyMedium,
                color = SkyMascotBlue
            )

            Spacer(modifier = Modifier.height(14.dp))

            val course = data.activeCourse
            if (course == null || data.activeLessons.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = StudioNavyCard,
                    border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Icon(Icons.Rounded.Route, contentDescription = null, tint = SkyMascotBlue, modifier = Modifier.size(32.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Build Your Personalized Roadmap",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Take a quick speaking check so Buddy calibrates your CEFR level and lesson pace, or start with a recommended plan right away.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = onStartSpeakingTest,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SkyMascotBlue, contentColor = StudioNavyDeep),
                            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                        ) {
                            Text("Start Speaking Test", fontWeight = FontWeight.Bold)
                        }
                        data.alternativeRecommendations.firstOrNull()?.let { starter ->
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = { onActivatePlan(starter) },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                            ) {
                                Text("Start ${starter.estimatedDurationDays}-Day ${starter.goal.shortTitle} Plan", color = MintSuccess)
                            }
                        }
                    }
                }
            } else {
                val total = maxOf(1, course.totalLessons.toInt())
                val done = course.completedLessons.toInt().coerceIn(0, total)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StudioNavyCard,
                    border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = course.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${course.subtitle} • ${course.dailyMinutes} min/day",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { done.toFloat() / total.toFloat() },
                            color = MintSuccess,
                            trackColor = StudioNavyElevated,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 28.dp)
                ) {
                    itemsIndexed(data.activeLessons, key = { _, item -> item.id }) { idx, lesson ->
                        val isNext = !lesson.completed && data.activeLessons.take(idx).all { it.completed }
                        val borderColor = when {
                            lesson.completed -> MintSuccess.copy(alpha = 0.6f)
                            isNext -> SkyMascotBlue
                            else -> OutlineSubtle.copy(alpha = 0.45f)
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isNext) SkyMascotBlue.copy(alpha = 0.14f) else StudioNavyCard,
                            border = BorderStroke(if (isNext) 1.5.dp else 1.dp, borderColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { selectedLesson = lesson }
                                .minimumInteractiveComponentSize()
                                .testTag("learn_lesson_card_${lesson.orderIndex}")
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = when {
                                        lesson.completed -> MintSuccess
                                        isNext -> SkyMascotBlue
                                        else -> StudioNavyElevated
                                    },
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        if (lesson.completed) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = StudioNavyDeep)
                                        } else {
                                            Text(
                                                text = "${idx + 1}",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isNext) StudioNavyDeep else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Day ${lesson.dayNumber} • ${lesson.estimatedMinutes} min • +${lesson.xpReward} XP",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (lesson.completed) MintSuccess else AmberStreak
                                    )
                                    RtlAwareTargetText(
                                        text = lesson.title,
                                        isRtl = data.targetLanguageConfig.isRtl,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = lesson.grammarFocus,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = if (isNext) SkyMascotBlue else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    selectedLesson?.let { lesson ->
        ModalBottomSheet(
            onDismissRequest = { selectedLesson = null },
            containerColor = StudioNavySurface,
            contentColor = MaterialTheme.colorScheme.onSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .navigationBarsPadding()
            ) {
                Text(
                    text = "Day ${lesson.dayNumber} • ${lesson.title}",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = lesson.objective,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioNavyCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Grammar focus: ${lesson.grammarFocus}",
                            style = MaterialTheme.typography.labelLarge,
                            color = AmberStreak
                        )
                        lesson.keyPhrases.forEach { phrase ->
                            RtlAwareTargetText(
                                text = "• $phrase",
                                isRtl = data.targetLanguageConfig.isRtl,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = {
                        selectedLesson = null
                        onPracticeLessonWithBuddy(lesson)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SkyMascotBlue,
                        contentColor = StudioNavyDeep
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("lesson_practice_buddy_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Practice With AI Tutor", fontWeight = FontWeight.Bold)
                }

                if (!lesson.completed) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            onMarkLessonComplete(lesson)
                            selectedLesson = null
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("lesson_mark_complete_button")
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintSuccess)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Mark Lesson Completed (+${lesson.xpReward} XP)", color = MintSuccess)
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

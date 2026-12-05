package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.CourseRecommendationEngine
import com.example.model.CourseRecommendationPlan
import com.example.model.LearningGoal
import com.example.model.MascotExpression
import com.example.model.SpeakingAssessmentResult
import com.example.ui.AppDashboardData
import com.example.ui.components.MascotAvatar
import com.example.ui.components.ScoreRing
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CoralRoast
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SkyMascotBlue
import com.example.ui.theme.StudioNavyCard
import com.example.ui.theme.StudioNavyDeep
import com.example.ui.theme.StudioNavyElevated
import com.example.ui.theme.StudioNavySurface

@Composable
fun AssessmentResultScreen(
    data: AppDashboardData,
    result: SpeakingAssessmentResult,
    isSaving: Boolean,
    onStartCourse: (CourseRecommendationPlan) -> Unit,
    onDoneWithoutCourse: () -> Unit
) {
    BackHandler { onDoneWithoutCourse() }

    var selectedGoal by remember(result.recommendedLearningGoal) {
        mutableStateOf(result.recommendedLearningGoal)
    }

    val allGoalPlans = remember(result, data.targetLanguageConfig.code, data.preferredAccent.id) {
        LearningGoal.entries.associateWith { goal ->
            CourseRecommendationEngine.buildPlan(
                language = data.targetLanguageConfig,
                accent = data.preferredAccent,
                cefrLevel = result.estimatedLevel,
                overallScore = result.overallScore,
                grammarScore = result.grammarScore,
                vocabularyScore = result.vocabularyScore,
                fluencyScore = result.fluencyScore,
                pronunciationScore = result.pronunciationScore,
                goal = goal,
                dailyMinutes = result.recommendedDailyMinutes,
                weaknesses = result.weaknesses,
                recommendedTopics = result.learningTopics
            )
        }
    }

    val activePlan = allGoalPlans[selectedGoal] ?: allGoalPlans.values.first()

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            MascotAvatar(
                expression = MascotExpression.CELEBRATING,
                modifier = Modifier.size(120.dp)
            )

            Surface(
                shape = CircleShape,
                color = MintSuccess.copy(alpha = 0.18f),
                border = BorderStroke(1.5.dp, MintSuccess)
            ) {
                Text(
                    text = "CEFR Level ${result.estimatedLevel.code} • ${result.estimatedLevel.title}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MintSuccess,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }

            Text(
                text = "Great Job! Your speaking level is ${result.estimatedLevel.code}.",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )

            Text(
                text = result.assessmentSummary,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            // Skill Score Breakdown Card
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = StudioNavyCard,
                border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Speaking Skill Breakdown (${result.overallScore}/100 Overall)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ScoreRing("Grammar", result.grammarScore, SkyMascotBlue)
                        ScoreRing("Vocabulary", result.vocabularyScore, MintSuccess)
                        ScoreRing("Fluency", result.fluencyScore, AmberStreak)
                        ScoreRing(
                            label = if (result.pronunciationScore != null) "Pronunc." else "Text-only",
                            score = result.pronunciationScore,
                            accentColor = CoralRoast
                        )
                    }
                    if (result.pronunciationScore == null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Pronunciation score omitted because this check used text messages only. Speak via mic next time to score pronunciation!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            // Strengths & Weaknesses
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = StudioNavyCard,
                border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Strengths",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MintSuccess
                    )
                    result.strengths.forEach { s ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MintSuccess, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(s, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "Focus Areas to Improve",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AmberStreak
                    )
                    result.weaknesses.forEach { w ->
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = AmberStreak, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(w, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }

            // Personalized Learning Roadmap (dynamic duration, non-promissory copy)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = StudioNavyCard,
                border = BorderStroke(1.5.dp, SkyMascotBlue),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "YOUR PERSONALIZED LEARNING ROADMAP",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SkyMascotBlue
                    )
                    Text(
                        text = activePlan.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Estimated time to reach your learning goal: ${activePlan.estimatedDurationDays} days (${activePlan.dailyMinutes} min/day • ${activePlan.lessons.size} structured lessons)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = AmberStreak
                    )
                    Text(
                        text = "Focus skills: ${activePlan.focusSkills.joinToString(", ")}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Selectable Learning Goals with Dynamic Durations
            Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Explore Learning Goals",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                LearningGoal.entries.forEach { goal ->
                    val plan = allGoalPlans[goal] ?: return@forEach
                    val isSelected = goal == selectedGoal
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) SkyMascotBlue.copy(alpha = 0.16f) else StudioNavyElevated,
                        border = BorderStroke(
                            if (isSelected) 1.5.dp else 1.dp,
                            if (isSelected) SkyMascotBlue else OutlineSubtle.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { selectedGoal = goal }
                            .minimumInteractiveComponentSize()
                            .testTag("result_goal_${goal.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (goal == LearningGoal.PROFESSIONAL) {
                                        "Professional ${data.targetLanguageConfig.name}"
                                    } else {
                                        goal.title
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) SkyMascotBlue else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = goal.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "${plan.estimatedDurationDays}d",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = AmberStreak
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { onStartCourse(activePlan) },
                enabled = !isSaving,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MintSuccess,
                    contentColor = StudioNavyDeep
                ),
                contentPadding = PaddingValues(vertical = 16.dp, horizontal = 24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("start_course_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = StudioNavyDeep, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Start Course", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }

            OutlinedButton(
                onClick = onDoneWithoutCourse,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .testTag("back_home_from_result_button")
            ) {
                Text("Back to Home", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

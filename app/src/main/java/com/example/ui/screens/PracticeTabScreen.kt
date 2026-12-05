package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GrammarWeaknessDoc
import com.example.data.VocabularyItemDoc
import com.example.model.ConversationScenario
import com.example.ui.AppDashboardData
import com.example.ui.components.RtlAwareTargetText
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
fun PracticeTabScreen(
    data: AppDashboardData,
    initialSection: Int,
    onStartScenarioWithBuddy: (ConversationScenario) -> Unit,
    onStartPronunciationWithBuddy: (String) -> Unit,
    onSpeakSample: (phrase: String, locale: String) -> Unit,
    onReviewVocab: (VocabularyItemDoc, Boolean) -> Unit,
    onAddVocab: (word: String, phonetic: String, meaning: String, example: String) -> Unit,
    onToggleWeaknessResolved: (GrammarWeaknessDoc) -> Unit,
    onAwardGrammarQuizXp: (Long) -> Unit
) {
    var selectedSection by remember(initialSection) { mutableIntStateOf(initialSection.coerceIn(0, 3)) }
    var showAddVocabDialog by remember { mutableStateOf(false) }

    val sectionTitles = listOf("Conversation", "Pronunciation", "Vocabulary", "Grammar")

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
                .fillMaxSize()
                .widthIn(max = 620.dp)
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)) {
                Text(
                    text = "${data.targetLanguageConfig.name} Practice Lab",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Accent: ${data.preferredAccent.label}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SkyMascotBlue
                )
            }

            ScrollableTabRow(
                selectedTabIndex = selectedSection,
                containerColor = Color.Transparent,
                contentColor = SkyMascotBlue,
                edgePadding = 16.dp
            ) {
                sectionTitles.forEachIndexed { idx, title ->
                    Tab(
                        selected = selectedSection == idx,
                        onClick = { selectedSection = idx },
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (selectedSection == idx) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        modifier = Modifier.testTag("practice_subtab_$idx")
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedSection) {
                    0 -> ConversationPracticeSection(
                        data = data,
                        onStartScenario = onStartScenarioWithBuddy
                    )
                    1 -> PronunciationPracticeSection(
                        data = data,
                        onSpeakSample = onSpeakSample,
                        onPracticeWithBuddy = onStartPronunciationWithBuddy
                    )
                    2 -> VocabularyPracticeSection(
                        data = data,
                        onSpeakSample = onSpeakSample,
                        onReviewVocab = onReviewVocab,
                        onOpenAddDialog = { showAddVocabDialog = true }
                    )
                    3 -> GrammarPracticeSection(
                        data = data,
                        onToggleWeakness = onToggleWeaknessResolved,
                        onAwardQuizXp = onAwardGrammarQuizXp
                    )
                }
                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    if (showAddVocabDialog) {
        AddVocabDialog(
            languageName = data.targetLanguageConfig.name,
            onAdd = { w, p, m, ex ->
                onAddVocab(w, p, m, ex)
                showAddVocabDialog = false
            },
            onDismiss = { showAddVocabDialog = false }
        )
    }
}

@Composable
private fun ConversationPracticeSection(
    data: AppDashboardData,
    onStartScenario: (ConversationScenario) -> Unit
) {
    Text(
        text = "Choose a live roleplay scenario with Buddy",
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onBackground
    )
    data.targetLanguageConfig.scenarios.forEach { scenario ->
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = StudioNavyCard,
            border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = scenario.goal.shortTitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberStreak
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = scenario.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = scenario.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { onStartScenario(scenario) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyMascotBlue, contentColor = StudioNavyDeep),
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Start Roleplay", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PronunciationPracticeSection(
    data: AppDashboardData,
    onSpeakSample: (phrase: String, locale: String) -> Unit,
    onPracticeWithBuddy: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = StudioNavyCard,
        border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "${data.preferredAccent.label} Sound Guide",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MintSuccess
            )
            Text(
                text = data.preferredAccent.voiceHint,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            data.targetLanguageConfig.pronunciationTips.forEach { tip ->
                Text(
                    text = "• $tip",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    data.targetLanguageConfig.vocabSeeds.take(4).forEach { seed ->
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = StudioNavyCard,
            border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    RtlAwareTargetText(
                        text = seed.word,
                        isRtl = data.targetLanguageConfig.isRtl,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${seed.phonetic} • ${seed.meaning}",
                        style = MaterialTheme.typography.bodySmall,
                        color = SkyMascotBlue
                    )
                }
                IconButton(
                    onClick = { onSpeakSample(seed.word, data.preferredAccent.bcp47Locale) },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.VolumeUp, contentDescription = "Listen", tint = SkyMascotBlue)
                }
                IconButton(
                    onClick = { onPracticeWithBuddy("Pronunciation drill for '${seed.word}' (${seed.meaning})") },
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(Icons.Rounded.RecordVoiceOver, contentDescription = "Practice with Buddy", tint = MintSuccess)
                }
            }
        }
    }
}

@Composable
private fun VocabularyPracticeSection(
    data: AppDashboardData,
    onSpeakSample: (phrase: String, locale: String) -> Unit,
    onReviewVocab: (VocabularyItemDoc, Boolean) -> Unit,
    onOpenAddDialog: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${data.vocabularyForLanguage.size} Saved Words",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        OutlinedButton(
            onClick = onOpenAddDialog,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("add_vocab_button")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("Add Word", color = SkyMascotBlue)
        }
    }

    if (data.vocabularyForLanguage.isEmpty()) {
        data.targetLanguageConfig.vocabSeeds.forEach { seed ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioNavyCard,
                border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        RtlAwareTargetText(
                            text = seed.word,
                            isRtl = data.targetLanguageConfig.isRtl,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${seed.phonetic} — ${seed.meaning}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { onSpeakSample(seed.word, data.preferredAccent.bcp47Locale) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(Icons.Rounded.VolumeUp, contentDescription = "Listen", tint = SkyMascotBlue)
                    }
                }
            }
        }
    } else {
        data.vocabularyForLanguage.forEach { item ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (item.mastered) MintSuccess.copy(alpha = 0.10f) else StudioNavyCard,
                border = BorderStroke(1.dp, if (item.mastered) MintSuccess.copy(alpha = 0.5f) else OutlineSubtle.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            RtlAwareTargetText(
                                text = item.word,
                                isRtl = data.targetLanguageConfig.isRtl,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${item.phonetic.ifBlank { "" }}${if (item.phonetic.isNotBlank()) " • " else ""}${item.meaning}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SkyMascotBlue
                            )
                        }
                        IconButton(
                            onClick = { onSpeakSample(item.word, data.preferredAccent.bcp47Locale) },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = "Listen", tint = SkyMascotBlue)
                        }
                    }
                    if (item.exampleSentence.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        RtlAwareTargetText(
                            text = item.exampleSentence,
                            isRtl = data.targetLanguageConfig.isRtl,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Reviewed ${item.reviewCount}x",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { onReviewVocab(item, !item.mastered) }) {
                            Text(
                                text = if (item.mastered) "Mastered ✓ (+review)" else "Mark Mastered (+10 XP)",
                                color = if (item.mastered) MintSuccess else AmberStreak
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GrammarPracticeSection(
    data: AppDashboardData,
    onToggleWeakness: (GrammarWeaknessDoc) -> Unit,
    onAwardQuizXp: (Long) -> Unit
) {
    val seeds = data.targetLanguageConfig.grammarSeeds
    seeds.forEachIndexed { idx, seed ->
        var selectedOption by remember(seed.topic) { mutableIntStateOf(-1) }
        var awarded by remember(seed.topic) { mutableStateOf(false) }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = StudioNavyCard,
            border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.55f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = seed.topic,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = SkyMascotBlue
                )
                Text(
                    text = seed.explanation,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = seed.questionPrompt,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                seed.options.forEachIndexed { optIdx, option ->
                    val isPicked = selectedOption == optIdx
                    val isCorrect = optIdx == seed.correctOptionIndex
                    val bg = when {
                        !isPicked -> StudioNavyElevated
                        isCorrect -> MintSuccess.copy(alpha = 0.22f)
                        else -> CoralRoast.copy(alpha = 0.22f)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = bg,
                        border = BorderStroke(
                            1.dp,
                            when {
                                !isPicked -> OutlineSubtle.copy(alpha = 0.4f)
                                isCorrect -> MintSuccess
                                else -> CoralRoast
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedOption = optIdx
                                if (isCorrect && !awarded) {
                                    awarded = true
                                    onAwardQuizXp(15L)
                                }
                            }
                            .minimumInteractiveComponentSize()
                            .testTag("grammar_quiz_${idx}_opt_$optIdx")
                    ) {
                        RtlAwareTargetText(
                            text = option,
                            isRtl = data.targetLanguageConfig.isRtl,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                if (selectedOption >= 0) {
                    Text(
                        text = if (selectedOption == seed.correctOptionIndex) {
                            "Correct! +15 XP earned."
                        } else {
                            "Almost! Tip: ${seed.exampleCorrection}"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selectedOption == seed.correctOptionIndex) MintSuccess else CoralRoast
                    )
                }
            }
        }
    }

    if (data.weaknessesForLanguage.isNotEmpty()) {
        Text(
            text = "Your Tracked Grammar Focus Areas",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        data.weaknessesForLanguage.forEach { weakness ->
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = StudioNavyCard,
                border = BorderStroke(1.dp, if (weakness.resolved) MintSuccess.copy(alpha = 0.5f) else CoralRoast.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = weakness.topic,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (weakness.exampleCorrection.isNotBlank()) {
                            Text(
                                text = "Try: ${weakness.exampleCorrection}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MintSuccess
                            )
                        }
                    }
                    IconButton(
                        onClick = { onToggleWeakness(weakness) },
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Mark resolved",
                            tint = if (weakness.resolved) MintSuccess else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddVocabDialog(
    languageName: String,
    onAdd: (word: String, phonetic: String, meaning: String, example: String) -> Unit,
    onDismiss: () -> Unit
) {
    var word by remember { mutableStateOf("") }
    var phonetic by remember { mutableStateOf("") }
    var meaning by remember { mutableStateOf("") }
    var example by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioNavySurface,
        title = { Text("Add $languageName Word") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = word,
                    onValueChange = { word = it },
                    label = { Text("Word or phrase") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = phonetic,
                    onValueChange = { phonetic = it },
                    label = { Text("Phonetic guide (optional)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = meaning,
                    onValueChange = { meaning = it },
                    label = { Text("Meaning") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = example,
                    onValueChange = { example = it },
                    label = { Text("Example sentence (optional)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(word, phonetic, meaning, example) },
                enabled = word.isNotBlank() && meaning.isNotBlank()
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

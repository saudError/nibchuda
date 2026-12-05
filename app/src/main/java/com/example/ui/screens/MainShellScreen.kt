package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.MainTab
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SkyMascotBlue
import com.example.ui.theme.StudioNavyCard
import com.example.ui.theme.StudioNavyDeep
import com.example.ui.theme.StudioNavySurface

@Composable
fun MainShellScreen(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onLaunchAiTutor: () -> Unit,
    content: @Composable () -> Unit
) {
    Scaffold(
        containerColor = StudioNavyDeep,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            BolBuddyBottomBar(
                selectedTab = selectedTab,
                onSelectTab = onSelectTab,
                onLaunchAiTutor = onLaunchAiTutor
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            content()
        }
    }
}

@Composable
private fun BolBuddyBottomBar(
    selectedTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    onLaunchAiTutor: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Surface(
            color = StudioNavySurface.copy(alpha = 0.98f),
            border = BorderStroke(1.dp, OutlineSubtle.copy(alpha = 0.5f)),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavTabItem(
                    label = MainTab.HOME.label,
                    icon = Icons.Rounded.Home,
                    selected = selectedTab == MainTab.HOME,
                    testTag = "nav_tab_home",
                    onClick = { onSelectTab(MainTab.HOME) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavTabItem(
                    label = MainTab.LEARN.label,
                    icon = Icons.Rounded.MenuBook,
                    selected = selectedTab == MainTab.LEARN,
                    testTag = "nav_tab_learn",
                    onClick = { onSelectTab(MainTab.LEARN) },
                    modifier = Modifier.weight(1f)
                )

                // Spacer slot under center prominent AI Tutor button
                Box(
                    modifier = Modifier.weight(1.1f),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Text(
                        text = MainTab.AI_TUTOR.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = SkyMascotBlue,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 34.dp)
                    )
                }

                BottomNavTabItem(
                    label = MainTab.PRACTICE.label,
                    icon = Icons.Rounded.FitnessCenter,
                    selected = selectedTab == MainTab.PRACTICE,
                    testTag = "nav_tab_practice",
                    onClick = { onSelectTab(MainTab.PRACTICE) },
                    modifier = Modifier.weight(1f)
                )
                BottomNavTabItem(
                    label = MainTab.PROFILE.label,
                    icon = Icons.Rounded.Person,
                    selected = selectedTab == MainTab.PROFILE,
                    testTag = "nav_tab_profile",
                    onClick = { onSelectTab(MainTab.PROFILE) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Center Floating Prominent AI Tutor Button (no Leaderboard anywhere)
        Surface(
            shape = CircleShape,
            color = SkyMascotBlue,
            border = BorderStroke(3.dp, StudioNavyDeep),
            shadowElevation = 12.dp,
            modifier = Modifier
                .offset(y = (-24).dp)
                .size(62.dp)
                .clip(CircleShape)
                .clickable(onClick = onLaunchAiTutor)
                .testTag("nav_tab_ai_tutor")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = MainTab.AI_TUTOR.label,
                    tint = StudioNavyDeep,
                    modifier = Modifier.size(30.dp)
                )
            }
        }
    }
}

@Composable
private fun BottomNavTabItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (selected) MintSuccess else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .minimumInteractiveComponentSize()
            .padding(vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = if (selected) MintSuccess.copy(alpha = 0.14f) else StudioNavyCard.copy(alpha = 0f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier
                    .padding(horizontal = 10.dp, vertical = 4.dp)
                    .size(22.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = tint,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

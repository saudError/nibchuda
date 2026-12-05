package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val BolBuddyDarkColorScheme = darkColorScheme(
    primary = SkyMascotBlue,
    onPrimary = StudioNavyDeep,
    primaryContainer = CobaltCapBlue,
    onPrimaryContainer = TextPrimaryLight,
    secondary = AmberStreak,
    onSecondary = StudioNavyDeep,
    secondaryContainer = StudioNavyElevated,
    onSecondaryContainer = TextPrimaryLight,
    tertiary = CoralRoast,
    onTertiary = StudioNavyDeep,
    background = StudioNavyDeep,
    onBackground = TextPrimaryLight,
    surface = StudioNavySurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = StudioNavyCard,
    onSurfaceVariant = TextSecondaryMuted,
    outline = OutlineSubtle,
    error = CallEndRed,
    onError = TextPrimaryLight
)

private val BolBuddyLightColorScheme = lightColorScheme(
    primary = CobaltCapBlue,
    onPrimary = LightSurface,
    primaryContainer = LightCard,
    onPrimaryContainer = LightTextPrimary,
    secondary = AmberStreak,
    onSecondary = LightTextPrimary,
    tertiary = CoralRoast,
    onTertiary = LightSurface,
    background = LightCanvas,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightCard,
    onSurfaceVariant = LightTextSecondary,
    outline = OutlineSubtle,
    error = CallEndRed,
    onError = LightSurface
)

@Composable
fun BolBuddyTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BolBuddyDarkColorScheme else BolBuddyLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

package com.simplereminder.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = AccentBlue,
    secondary = AccentPurple,
    tertiary = AccentGreen,
    background = PrimaryBackground,
    surface = SecondaryBackground,
    surfaceVariant = CardBackground,
    onPrimary = PrimaryBackground,
    onSecondary = PrimaryBackground,
    onTertiary = PrimaryBackground,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary,
    outline = BorderColor,
    error = AccentRed,
    onError = PrimaryBackground
)

@Composable
fun SimpleReminderTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        content = content
    )
}

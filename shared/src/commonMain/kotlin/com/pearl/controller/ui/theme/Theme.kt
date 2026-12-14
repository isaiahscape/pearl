package com.pearl.controller.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color

object PearlColors {
    val Background = Color(0xFF000000)
    val Card = Color(0xFF121212)
    val CardRaised = Color(0xFF1C1C1C)
    val Control = Color(0xFF2A2A2A)
    val Outline = Color(0xFF333333)
    val Divider = Color(0xFF222222)
    val Text = Color(0xFFF2F2F2)
    val TextMuted = Color(0xFF9E9E9E)
    val Positive = Color(0xFF8BE0A8)
    val Negative = Color(0xFFF2B8B5)
    val Pending = Color(0xFFF2D58B)
}

private val PearlScheme = darkColorScheme(
    primary = PearlColors.Text,
    onPrimary = PearlColors.Background,
    primaryContainer = PearlColors.Control,
    onPrimaryContainer = PearlColors.Text,
    secondary = Color(0xFFBDBDBD),
    onSecondary = PearlColors.Background,
    secondaryContainer = PearlColors.Control,
    onSecondaryContainer = PearlColors.Text,
    tertiary = Color(0xFFBDBDBD),
    onTertiary = PearlColors.Background,
    background = PearlColors.Background,
    onBackground = PearlColors.Text,
    surface = PearlColors.Background,
    onSurface = PearlColors.Text,
    surfaceVariant = PearlColors.CardRaised,
    onSurfaceVariant = PearlColors.TextMuted,
    surfaceTint = PearlColors.Background,
    surfaceBright = PearlColors.Control,
    surfaceDim = PearlColors.Background,
    surfaceContainerLowest = PearlColors.Background,
    surfaceContainerLow = PearlColors.Card,
    surfaceContainer = PearlColors.CardRaised,
    surfaceContainerHigh = PearlColors.CardRaised,
    surfaceContainerHighest = PearlColors.Control,
    outline = PearlColors.Outline,
    outlineVariant = PearlColors.Divider,
    error = PearlColors.Negative,
    onError = PearlColors.Background,
    inverseSurface = PearlColors.Text,
    inverseOnSurface = PearlColors.Background,
    scrim = PearlColors.Background,
)

@Composable
fun PearlTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = PearlScheme) {
        CompositionLocalProvider(LocalContentColor provides PearlColors.Text, content = content)
    }
}

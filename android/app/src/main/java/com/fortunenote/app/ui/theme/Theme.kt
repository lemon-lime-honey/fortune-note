package com.fortunenote.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable

private val LightColorScheme = lightColorScheme(
    primary = LightAstroColors.accentPrimary,
    secondary = LightAstroColors.celestialBlue,
    tertiary = LightAstroColors.vedicGreen,
    background = LightAstroColors.background,
    surface = LightAstroColors.surface,
    surfaceVariant = LightAstroColors.card,
    outline = LightAstroColors.border,
    error = LightAstroColors.crimsonAlert,
    onPrimary = LightAstroColors.background,
    onSecondary = LightAstroColors.background,
    onBackground = LightAstroColors.textPrimary,
    onSurface = LightAstroColors.textPrimary,
    onSurfaceVariant = LightAstroColors.textSecondary
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkAstroColors.accentPrimary,
    secondary = DarkAstroColors.celestialBlue,
    tertiary = DarkAstroColors.vedicGreen,
    background = DarkAstroColors.background,
    surface = DarkAstroColors.surface,
    surfaceVariant = DarkAstroColors.card,
    outline = DarkAstroColors.border,
    error = DarkAstroColors.crimsonAlert,
    onPrimary = DarkAstroColors.background,
    onSecondary = DarkAstroColors.background,
    onBackground = DarkAstroColors.textPrimary,
    onSurface = DarkAstroColors.textPrimary,
    onSurfaceVariant = DarkAstroColors.textSecondary
)

object AstroTheme {
    val colors: AstroColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalAstroColors.current
}

@Composable
fun FortuneNoteTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val astroColors = if (darkTheme) DarkAstroColors else LightAstroColors
    val materialColors = if (darkTheme) DarkColorScheme else LightColorScheme

    CompositionLocalProvider(LocalAstroColors provides astroColors) {
        MaterialTheme(
            colorScheme = materialColors,
            content = content
        )
    }
}

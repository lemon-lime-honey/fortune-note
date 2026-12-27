package com.fortunenote.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Canonical Paper Light Palette (zero contradictory dark/gold aliases)
val BackgroundWhite = Color(0xFFFFFFFF)
val SurfaceLight = Color(0xFFF8FAFC)
val CardLight = Color(0xFFFFFFFF)
val AccentPrimary = Color(0xFF0F172A)
val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF475569)
val BorderColor = Color(0xFFE2E8F0)

// Semantic Astrological Accents
val CelestialBlue = Color(0xFF1D4ED8)
val AstrologicalRed = Color(0xFFB91C1C)
val CrimsonAlert = AstrologicalRed
val AstrologicalGreen = Color(0xFF15803D)
val VedicGreen = AstrologicalGreen
val SajuSlate = Color(0xFF334155)
val AccentWarning = AstrologicalRed

// Chart Canvas Tokens
val ChartFrameInk = Color(0xFF0F172A)
val ChartSubtleInk = Color(0xFF64748B)
val ChartMutedLine = Color(0xFFCBD5E1)
val ChartKendraFill = Color(0xFFF8FAFC)

@Immutable
data class AstroColorPalette(
    val background: Color = BackgroundWhite,
    val surface: Color = SurfaceLight,
    val card: Color = CardLight,
    val accentPrimary: Color = AccentPrimary,
    val textPrimary: Color = TextPrimary,
    val textSecondary: Color = TextSecondary,
    val border: Color = BorderColor,
    val celestialBlue: Color = CelestialBlue,
    val crimsonAlert: Color = CrimsonAlert,
    val vedicGreen: Color = VedicGreen,
    val sajuSlate: Color = SajuSlate,
    val chartFrameInk: Color = ChartFrameInk,
    val chartSubtleInk: Color = ChartSubtleInk,
    val chartMutedLine: Color = ChartMutedLine,
    val chartKendraFill: Color = ChartKendraFill
)

val LightAstroColors = AstroColorPalette()

val DarkAstroColors = AstroColorPalette(
    background = Color(0xFF0B1120),
    surface = Color(0xFF111827),
    card = Color(0xFF1E293B),
    accentPrimary = Color(0xFFF8FAFC),
    textPrimary = Color(0xFFF1F5F9),
    textSecondary = Color(0xFF94A3B8),
    border = Color(0xFF334155),
    celestialBlue = Color(0xFF60A5FA),
    crimsonAlert = Color(0xFFF87171),
    vedicGreen = Color(0xFF4ADE80),
    sajuSlate = Color(0xFFCBD5E1),
    chartFrameInk = Color(0xFFE2E8F0),
    chartSubtleInk = Color(0xFF94A3B8),
    chartMutedLine = Color(0xFF475569),
    chartKendraFill = Color(0xFF111827)
)

val LocalAstroColors = staticCompositionLocalOf { LightAstroColors }

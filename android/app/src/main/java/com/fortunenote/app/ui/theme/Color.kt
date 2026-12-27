package com.fortunenote.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Canonical Paper Light Palette (encapsulated behind AstroColorPalette / LocalAstroColors)
private val BackgroundWhite = Color(0xFFFFFFFF)
private val SurfaceLight = Color(0xFFF8FAFC)
private val CardLight = Color(0xFFFFFFFF)
private val AccentPrimary = Color(0xFF0F172A)
private val TextPrimary = Color(0xFF0F172A)
private val TextSecondary = Color(0xFF475569)
private val BorderColor = Color(0xFFE2E8F0)

// Semantic Astrological Accents
private val CelestialBlue = Color(0xFF1D4ED8)
private val AstrologicalRed = Color(0xFFB91C1C)
private val CrimsonAlert = AstrologicalRed
private val AstrologicalGreen = Color(0xFF15803D)
private val VedicGreen = AstrologicalGreen
private val SajuSlate = Color(0xFF334155)

// Chart Canvas Tokens
private val ChartFrameInk = Color(0xFF0F172A)
private val ChartSubtleInk = Color(0xFF64748B)
private val ChartMutedLine = Color(0xFFCBD5E1)
private val ChartKendraFill = Color(0xFFF8FAFC)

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

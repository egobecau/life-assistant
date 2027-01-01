package com.egobecau.lifeassistant.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Light Mode — Rhine Lab Ivory
val RhineLightCanvas = Color(0xFFF6F5F0)
val RhineLightSurface = Color(0xFFFFFFFF)
val RhineLightInset = Color(0xFFEBE8DF)
val RhineLightKeyOperator = Color(0xFFE3DFD3)
val RhineLightTextPrimary = Color(0xFF181816)
val RhineLightTextSecondary = Color(0xFF5A5851)
val RhineLightTextMuted = Color(0xFF6E6B62)
val RhineLightBorder = Color(0xFFD6D2C7)
val RhineLightBorderSubtle = Color(0xFFE6E3DA)
val RhineLightAccent = Color(0xFFD4672A)
val RhineLightAccentSoft = Color(0x1AD4672A)
val RhineLightAccentHighlight = Color(0x28D4672A)
val RhineLightPrimaryAction = Color(0xFF181816)
val RhineLightOnPrimaryAction = Color(0xFFF6F5F0)
val RhineLightSuccess = Color(0xFF246B4C)
val RhineLightSuccessBg = Color(0xFFE8F3ED)
val RhineLightWarning = Color(0xFF9C5C12)
val RhineLightWarningBg = Color(0xFFFAF0DF)
val RhineLightDanger = Color(0xFFA8342D)
val RhineLightDangerBg = Color(0xFFF9E9E7)
val RhineLightInfo = Color(0xFF2A5684)
val RhineLightInfoBg = Color(0xFFEAF0F7)

val RhineLightAccentText = Color(0xFFB9521A)
val RhineLightSlab = Color(0xFF181816)
val RhineLightOnSlab = Color(0xFFF6F5F0)
val RhineLightOnSlabMuted = Color(0xFFAAA699)

// Dark Mode — Warm Obsidian
val RhineDarkCanvas = Color(0xFF171715)
val RhineDarkSurface = Color(0xFF1F1F1C)
val RhineDarkInset = Color(0xFF292824)
val RhineDarkKeyOperator = Color(0xFF32312C)
val RhineDarkTextPrimary = Color(0xFFF2F0EA)
val RhineDarkTextSecondary = Color(0xFFA7A49B)
val RhineDarkTextMuted = Color(0xFFAAA699)
val RhineDarkBorder = Color(0xFF33322C)
val RhineDarkBorderSubtle = Color(0xFF272622)
val RhineDarkAccent = Color(0xFFE07A3F)
val RhineDarkAccentSoft = Color(0x24E07A3F)
val RhineDarkAccentHighlight = Color(0x38E07A3F)
val RhineDarkPrimaryAction = Color(0xFFF2F0EA)
val RhineDarkOnPrimaryAction = Color(0xFF171715)
val RhineDarkSuccess = Color(0xFF5EC293)
val RhineDarkSuccessBg = Color(0x2E2D7A56)
val RhineDarkWarning = Color(0xFFE3A84F)
val RhineDarkWarningBg = Color(0x2EB86B14)
val RhineDarkDanger = Color(0xFFE5736B)
val RhineDarkDangerBg = Color(0x2EB83A32)
val RhineDarkInfo = Color(0xFF7AAEE0)
val RhineDarkInfoBg = Color(0x332B5C8F)
val RhineDarkAccentText = Color(0xFFE98A52)
val RhineDarkSlab = Color(0xFF34322B)
val RhineDarkOnSlab = Color(0xFFF6F5F0)
val RhineDarkOnSlabMuted = Color(0xFFB5B1A5)

// Shared by both modes
val RhineSlabAccent = Color(0xFFEE8A50)
val RhineSlabNeutral = Color(0xFF8A867A)
val RhineOnAccent = Color(0xFF1B0D05)

@Immutable
data class RhineColors(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val inset: Color,
    val keyOperator: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val border: Color,
    val borderSubtle: Color,
    val accent: Color,
    val accentSoft: Color,
    val accentHighlight: Color,
    val primaryAction: Color,
    val onPrimaryAction: Color,
    val success: Color,
    val successBg: Color,
    val warning: Color,
    val warningBg: Color,
    val danger: Color,
    val dangerBg: Color,
    val info: Color,
    val infoBg: Color,
    val accentText: Color, // Accent dark or light enough for small text.
    val slab: Color, // Inverted block behind the entered amount and the total.
    val onSlab: Color,
    val onSlabMuted: Color,
    val slabAccent: Color = RhineSlabAccent,
    val slabNeutral: Color = RhineSlabNeutral,
    val onAccent: Color = RhineOnAccent,
)

val LightRhineColors = RhineColors(
    isDark = false,
    canvas = RhineLightCanvas,
    surface = RhineLightSurface,
    inset = RhineLightInset,
    keyOperator = RhineLightKeyOperator,
    textPrimary = RhineLightTextPrimary,
    textSecondary = RhineLightTextSecondary,
    textMuted = RhineLightTextMuted,
    border = RhineLightBorder,
    borderSubtle = RhineLightBorderSubtle,
    accent = RhineLightAccent,
    accentSoft = RhineLightAccentSoft,
    accentHighlight = RhineLightAccentHighlight,
    primaryAction = RhineLightPrimaryAction,
    onPrimaryAction = RhineLightOnPrimaryAction,
    success = RhineLightSuccess,
    successBg = RhineLightSuccessBg,
    warning = RhineLightWarning,
    warningBg = RhineLightWarningBg,
    danger = RhineLightDanger,
    dangerBg = RhineLightDangerBg,
    info = RhineLightInfo,
    infoBg = RhineLightInfoBg,
    accentText = RhineLightAccentText,
    slab = RhineLightSlab,
    onSlab = RhineLightOnSlab,
    onSlabMuted = RhineLightOnSlabMuted,
)

val DarkRhineColors = RhineColors(
    isDark = true,
    canvas = RhineDarkCanvas,
    surface = RhineDarkSurface,
    inset = RhineDarkInset,
    keyOperator = RhineDarkKeyOperator,
    textPrimary = RhineDarkTextPrimary,
    textSecondary = RhineDarkTextSecondary,
    textMuted = RhineDarkTextMuted,
    border = RhineDarkBorder,
    borderSubtle = RhineDarkBorderSubtle,
    accent = RhineDarkAccent,
    accentSoft = RhineDarkAccentSoft,
    accentHighlight = RhineDarkAccentHighlight,
    primaryAction = RhineDarkPrimaryAction,
    onPrimaryAction = RhineDarkOnPrimaryAction,
    success = RhineDarkSuccess,
    successBg = RhineDarkSuccessBg,
    warning = RhineDarkWarning,
    warningBg = RhineDarkWarningBg,
    danger = RhineDarkDanger,
    dangerBg = RhineDarkDangerBg,
    info = RhineDarkInfo,
    infoBg = RhineDarkInfoBg,
    accentText = RhineDarkAccentText,
    slab = RhineDarkSlab,
    onSlab = RhineDarkOnSlab,
    onSlabMuted = RhineDarkOnSlabMuted,
)

val LocalRhineColors = staticCompositionLocalOf { LightRhineColors }

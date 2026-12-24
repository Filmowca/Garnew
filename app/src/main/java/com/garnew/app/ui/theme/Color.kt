package com.garnew.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Ciepła, harmonijna paleta fallback Material You (gdy Dynamic Color jest niedostępne)
// Tryb jasny (ciepły szałwiowo-terakotowy akcent, miękkie kremowe powierzchnie)
val WarmPrimaryLight = Color(0xFF236657)
val WarmOnPrimaryLight = Color(0xFFFFFFFF)
val WarmPrimaryContainerLight = Color(0xFFB3F1DF)
val WarmOnPrimaryContainerLight = Color(0xFF002119)

val WarmSecondaryLight = Color(0xFF4B635B)
val WarmOnSecondaryLight = Color(0xFFFFFFFF)
val WarmSecondaryContainerLight = Color(0xFFCDE8DE)
val WarmOnSecondaryContainerLight = Color(0xFF072019)

val WarmTertiaryLight = Color(0xFF8B5028)
val WarmOnTertiaryLight = Color(0xFFFFFFFF)
val WarmTertiaryContainerLight = Color(0xFFFFDBC7)
val WarmOnTertiaryContainerLight = Color(0xFF321300)

val WarmBackgroundLight = Color(0xFFFBF9F5)
val WarmOnBackgroundLight = Color(0xFF1A1C1A)
val WarmSurfaceLight = Color(0xFFFBF9F5)
val WarmOnSurfaceLight = Color(0xFF1A1C1A)
val WarmSurfaceVariantLight = Color(0xFFE7ECE8)
val WarmOnSurfaceVariantLight = Color(0xFF414944)
val WarmSurfaceContainerLowestLight = Color(0xFFFFFFFF)
val WarmSurfaceContainerLowLight = Color(0xFFF5F3EE)
val WarmSurfaceContainerLight = Color(0xFFEFEDE7)
val WarmSurfaceContainerHighLight = Color(0xFFE9E7E1)
val WarmOutlineLight = Color(0xFF717974)
val WarmOutlineVariantLight = Color(0xFFC1C9C3)

// Tryb ciemny (przyjazny ekranom OLED — głębokie, spokojne powierzchnie)
val WarmPrimaryDark = Color(0xFF96D4C3)
val WarmOnPrimaryDark = Color(0xFF00382C)
val WarmPrimaryContainerDark = Color(0xFF005141)
val WarmOnPrimaryContainerDark = Color(0xFFB3F1DF)

val WarmSecondaryDark = Color(0xFFB2CCC2)
val WarmOnSecondaryDark = Color(0xFF1D352E)
val WarmSecondaryContainerDark = Color(0xFF344B44)
val WarmOnSecondaryContainerDark = Color(0xFFCDE8DE)

val WarmTertiaryDark = Color(0xFFFFB68B)
val WarmOnTertiaryDark = Color(0xFF512400)
val WarmTertiaryContainerDark = Color(0xFF6F3913)
val WarmOnTertiaryContainerDark = Color(0xFFFFDBC7)

val WarmBackgroundDark = Color(0xFF0D100F)
val WarmOnBackgroundDark = Color(0xFFE2E3DF)
val WarmSurfaceDark = Color(0xFF0D100F)
val WarmOnSurfaceDark = Color(0xFFE2E3DF)
val WarmSurfaceVariantDark = Color(0xFF282F2C)
val WarmOnSurfaceVariantDark = Color(0xFFBFC9C3)
val WarmSurfaceContainerLowestDark = Color(0xFF080A09)
val WarmSurfaceContainerLowDark = Color(0xFF141816)
val WarmSurfaceContainerDark = Color(0xFF1A1F1D)
val WarmSurfaceContainerHighDark = Color(0xFF232926)
val WarmOutlineDark = Color(0xFF8A938D)
val WarmOutlineVariantDark = Color(0xFF3F4944)

/**
 * Semantyczne kolory stanów zdrowia harmonizujące z Material You.
 */
@Immutable
data class GarnewSemanticColors(
    val good: Color,
    val goodContainer: Color,
    val onGoodContainer: Color,
    val caution: Color,
    val cautionContainer: Color,
    val onCautionContainer: Color,
    val alert: Color,
    val alertContainer: Color,
    val onAlertContainer: Color,
    val sleepDeep: Color,
    val sleepRem: Color,
    val sleepLight: Color,
    val sleepAwake: Color,
    val movementAccent: Color,
    val sleepAccent: Color,
)

val LightSemanticColors = GarnewSemanticColors(
    good = Color(0xFF1F7A54),
    goodContainer = Color(0xFFD6F4E4),
    onGoodContainer = Color(0xFF073623),
    caution = Color(0xFFB86B00),
    cautionContainer = Color(0xFFFFEBC8),
    onCautionContainer = Color(0xFF3D2100),
    alert = Color(0xFFC4423C),
    alertContainer = Color(0xFFFFDAD6),
    onAlertContainer = Color(0xFF410E0B),
    sleepDeep = Color(0xFF3456A1),
    sleepRem = Color(0xFF7251B5),
    sleepLight = Color(0xFF6BA3D6),
    sleepAwake = Color(0xFFE58C5A),
    movementAccent = Color(0xFFC46D2D),
    sleepAccent = Color(0xFF535FA8),
)

val DarkSemanticColors = GarnewSemanticColors(
    good = Color(0xFF6DD9A3),
    goodContainer = Color(0xFF143C2A),
    onGoodContainer = Color(0xFFC8F7DD),
    caution = Color(0xFFFFBE63),
    cautionContainer = Color(0xFF422C08),
    onCautionContainer = Color(0xFFFFE5BD),
    alert = Color(0xFFFF8A80),
    alertContainer = Color(0xFF4D1A18),
    onAlertContainer = Color(0xFFFFDAD6),
    sleepDeep = Color(0xFF7DA3F5),
    sleepRem = Color(0xFFB394F7),
    sleepLight = Color(0xFF8BC4F2),
    sleepAwake = Color(0xFFF3A77C),
    movementAccent = Color(0xFFFFB27D),
    sleepAccent = Color(0xFFA7B3F8),
)

val LocalGarnewSemanticColors = staticCompositionLocalOf { LightSemanticColors }

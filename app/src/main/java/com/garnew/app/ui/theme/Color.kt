package com.garnew.app.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.garnew.app.domain.model.ColorPaletteId

/**
 * Semantic health status colors harmonized across Light, Dark, and AMOLED True Black modes.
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
    caution = Color(0xFFB36200),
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

/**
 * Preview swatch color for each palette shown as circular color tokens in Settings.
 */
fun paletteSwatchColor(palette: ColorPaletteId): Color = when (palette) {
    ColorPaletteId.DYNAMIC -> Color(0xFF3E7B6A)
    ColorPaletteId.SAGE -> Color(0xFF2D6A5B)
    ColorPaletteId.LAVENDER -> Color(0xFF6750A4)
    ColorPaletteId.PEACH -> Color(0xFFB45B3E)
    ColorPaletteId.SKY -> Color(0xFF2B6CB0)
    ColorPaletteId.SAND -> Color(0xFF8C6B32)
    ColorPaletteId.BLUSH -> Color(0xFFA94A6B)
    ColorPaletteId.MONOCHROME -> Color(0xFF4A4D4E)
}

// 1. Sage (default warm fallback)
val SageLightScheme = lightColorScheme(
    primary = Color(0xFF236657),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB3F1DF),
    onPrimaryContainer = Color(0xFF002119),
    secondary = Color(0xFF4B635B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCDE8DE),
    onSecondaryContainer = Color(0xFF072019),
    tertiary = Color(0xFF8B5028),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDBC7),
    onTertiaryContainer = Color(0xFF321300),
    background = Color(0xFFFBF9F5),
    onBackground = Color(0xFF1A1C1A),
    surface = Color(0xFFFBF9F5),
    onSurface = Color(0xFF1A1C1A),
    surfaceVariant = Color(0xFFE4EBE6),
    onSurfaceVariant = Color(0xFF414944),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF4F3EE),
    surfaceContainer = Color(0xFFEEECE7),
    surfaceContainerHigh = Color(0xFFE7E6E0),
    outline = Color(0xFF707973),
    outlineVariant = Color(0xFFC0C9C3)
)

val SageDarkScheme = darkColorScheme(
    primary = Color(0xFF96D4C3),
    onPrimary = Color(0xFF00382C),
    primaryContainer = Color(0xFF005141),
    onPrimaryContainer = Color(0xFFB3F1DF),
    secondary = Color(0xFFB2CCC2),
    onSecondary = Color(0xFF1D352E),
    secondaryContainer = Color(0xFF344B44),
    onSecondaryContainer = Color(0xFFCDE8DE),
    tertiary = Color(0xFFFFB68B),
    onTertiary = Color(0xFF512400),
    tertiaryContainer = Color(0xFF6F3913),
    onTertiaryContainer = Color(0xFFFFDBC7),
    background = Color(0xFF0E1211),
    onBackground = Color(0xFFE2E4E0),
    surface = Color(0xFF0E1211),
    onSurface = Color(0xFFE2E4E0),
    surfaceVariant = Color(0xFF28302D),
    onSurfaceVariant = Color(0xFFBFC9C3),
    surfaceContainerLowest = Color(0xFF090C0B),
    surfaceContainerLow = Color(0xFF151A18),
    surfaceContainer = Color(0xFF1B211E),
    surfaceContainerHigh = Color(0xFF242B28),
    outline = Color(0xFF8A938D),
    outlineVariant = Color(0xFF3F4944)
)

// 2. Lavender
val LavenderLightScheme = lightColorScheme(
    primary = Color(0xFF5E4799),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8DEFF),
    onPrimaryContainer = Color(0xFF1E0B52),
    secondary = Color(0xFF615A71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE7DEF8),
    onSecondaryContainer = Color(0xFF1D182B),
    tertiary = Color(0xFF7D5266),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD8E8),
    onTertiaryContainer = Color(0xFF311022),
    background = Color(0xFFFCF9FF),
    onBackground = Color(0xFF1C1B20),
    surface = Color(0xFFFCF9FF),
    onSurface = Color(0xFF1C1B20),
    surfaceVariant = Color(0xFFE8E2F0),
    onSurfaceVariant = Color(0xFF494552),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF6F2FA),
    surfaceContainer = Color(0xFFF0EBF5),
    surfaceContainerHigh = Color(0xFFEAE4F0),
    outline = Color(0xFF7A7583),
    outlineVariant = Color(0xFFCBC4D4)
)

val LavenderDarkScheme = darkColorScheme(
    primary = Color(0xFFCEBDFF),
    onPrimary = Color(0xFF331C6C),
    primaryContainer = Color(0xFF493282),
    onPrimaryContainer = Color(0xFFE8DEFF),
    secondary = Color(0xFFCBC2DB),
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF494358),
    onSecondaryContainer = Color(0xFFE7DEF8),
    tertiary = Color(0xFFEFB8CF),
    onTertiary = Color(0xFF4A2537),
    tertiaryContainer = Color(0xFF633B4E),
    onTertiaryContainer = Color(0xFFFFD8E8),
    background = Color(0xFF110F15),
    onBackground = Color(0xFFE6E1EC),
    surface = Color(0xFF110F15),
    onSurface = Color(0xFFE6E1EC),
    surfaceVariant = Color(0xFF2D2936),
    onSurfaceVariant = Color(0xFFCAC4D4),
    surfaceContainerLowest = Color(0xFF0C0A0F),
    surfaceContainerLow = Color(0xFF191620),
    surfaceContainer = Color(0xFF201C28),
    surfaceContainerHigh = Color(0xFF2A2533),
    outline = Color(0xFF948E9E),
    outlineVariant = Color(0xFF484351)
)

// 3. Peach
val PeachLightScheme = lightColorScheme(
    primary = Color(0xFF9F4A2D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDBD0),
    onPrimaryContainer = Color(0xFF3B0D00),
    secondary = Color(0xFF77574D),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDBD0),
    onSecondaryContainer = Color(0xFF2C150E),
    tertiary = Color(0xFF6C5D2E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFF6E1A6),
    onTertiaryContainer = Color(0xFF241A00),
    background = Color(0xFFFFFAF7),
    onBackground = Color(0xFF211A17),
    surface = Color(0xFFFFFAF7),
    onSurface = Color(0xFF211A17),
    surfaceVariant = Color(0xFFF3E2DC),
    onSurfaceVariant = Color(0xFF53433E),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFDF2EC),
    surfaceContainer = Color(0xFFF7EAE4),
    surfaceContainerHigh = Color(0xFFF1E3DC),
    outline = Color(0xFF85736D),
    outlineVariant = Color(0xFFD8C2BA)
)

val PeachDarkScheme = darkColorScheme(
    primary = Color(0xFFFFB59D),
    onPrimary = Color(0xFF5E1D07),
    primaryContainer = Color(0xFF7F3319),
    onPrimaryContainer = Color(0xFFFFDBD0),
    secondary = Color(0xFFE7BDB0),
    onSecondary = Color(0xFF442A21),
    secondaryContainer = Color(0xFF5D4036),
    onSecondaryContainer = Color(0xFFFFDBD0),
    tertiary = Color(0xFFD9C58D),
    onTertiary = Color(0xFF3B2F05),
    tertiaryContainer = Color(0xFF534519),
    onTertiaryContainer = Color(0xFFF6E1A6),
    background = Color(0xFF15100E),
    onBackground = Color(0xFFEDE0DB),
    surface = Color(0xFF15100E),
    onSurface = Color(0xFFEDE0DB),
    surfaceVariant = Color(0xFF352A26),
    onSurfaceVariant = Color(0xFFD8C2BA),
    surfaceContainerLowest = Color(0xFF0F0B0A),
    surfaceContainerLow = Color(0xFF1E1715),
    surfaceContainer = Color(0xFF251D1A),
    surfaceContainerHigh = Color(0xFF2F2623),
    outline = Color(0xFFA08D86),
    outlineVariant = Color(0xFF53433E)
)

// 4. Sky
val SkyLightScheme = lightColorScheme(
    primary = Color(0xFF1E6091),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCDE5FF),
    onPrimaryContainer = Color(0xFF001D33),
    secondary = Color(0xFF506070),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD3E4F6),
    onSecondaryContainer = Color(0xFF0D1D2B),
    tertiary = Color(0xFF66587B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFECDCFF),
    onTertiaryContainer = Color(0xFF211634),
    background = Color(0xFFF8FAFD),
    onBackground = Color(0xFF181C20),
    surface = Color(0xFFF8FAFD),
    onSurface = Color(0xFF181C20),
    surfaceVariant = Color(0xFFDEE6EF),
    onSurfaceVariant = Color(0xFF424952),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF1F5FA),
    surfaceContainer = Color(0xFFEBEFF5),
    surfaceContainerHigh = Color(0xFFE4E9F0),
    outline = Color(0xFF727983),
    outlineVariant = Color(0xFFC2C9D2)
)

val SkyDarkScheme = darkColorScheme(
    primary = Color(0xFF96CCFF),
    onPrimary = Color(0xFF003354),
    primaryContainer = Color(0xFF004A76),
    onPrimaryContainer = Color(0xFFCDE5FF),
    secondary = Color(0xFFB7C8DA),
    onSecondary = Color(0xFF223240),
    secondaryContainer = Color(0xFF394857),
    onSecondaryContainer = Color(0xFFD3E4F6),
    tertiary = Color(0xFFD1BFE8),
    onTertiary = Color(0xFF372B4A),
    tertiaryContainer = Color(0xFF4E4162),
    onTertiaryContainer = Color(0xFFECDCFF),
    background = Color(0xFF0E1216),
    onBackground = Color(0xFFE0E4E9),
    surface = Color(0xFF0E1216),
    onSurface = Color(0xFFE0E4E9),
    surfaceVariant = Color(0xFF262E36),
    onSurfaceVariant = Color(0xFFC2C9D2),
    surfaceContainerLowest = Color(0xFF090D10),
    surfaceContainerLow = Color(0xFF151B21),
    surfaceContainer = Color(0xFF1B2229),
    surfaceContainerHigh = Color(0xFF242C34),
    outline = Color(0xFF8C939C),
    outlineVariant = Color(0xFF424952)
)

// 5. Sand
val SandLightScheme = lightColorScheme(
    primary = Color(0xFF7B5D22),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE0A3),
    onPrimaryContainer = Color(0xFF271900),
    secondary = Color(0xFF6B5D45),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF4E1C2),
    onSecondaryContainer = Color(0xFF241A08),
    tertiary = Color(0xFF4E654B),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFD0EBC9),
    onTertiaryContainer = Color(0xFF0C200C),
    background = Color(0xFFFDFBF6),
    onBackground = Color(0xFF1E1B16),
    surface = Color(0xFFFDFBF6),
    onSurface = Color(0xFF1E1B16),
    surfaceVariant = Color(0xFFECE5D8),
    onSurfaceVariant = Color(0xFF4D4639),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F3EA),
    surfaceContainer = Color(0xFFF1ECE1),
    surfaceContainerHigh = Color(0xFFEBE5D9),
    outline = Color(0xFF7F7667),
    outlineVariant = Color(0xFFD0C6B4)
)

val SandDarkScheme = darkColorScheme(
    primary = Color(0xFFEDC47A),
    onPrimary = Color(0xFF422E00),
    primaryContainer = Color(0xFF5F450B),
    onPrimaryContainer = Color(0xFFFFE0A3),
    secondary = Color(0xFFD7C5A7),
    onSecondary = Color(0xFF3A2F1B),
    secondaryContainer = Color(0xFF52452F),
    onSecondaryContainer = Color(0xFFF4E1C2),
    tertiary = Color(0xFFB4CFAE),
    onTertiary = Color(0xFF21361F),
    tertiaryContainer = Color(0xFF374D34),
    onTertiaryContainer = Color(0xFFD0EBC9),
    background = Color(0xFF13110D),
    onBackground = Color(0xFFE8E2D7),
    surface = Color(0xFF13110D),
    onSurface = Color(0xFFE8E2D7),
    surfaceVariant = Color(0xFF312C23),
    onSurfaceVariant = Color(0xFFD0C6B4),
    surfaceContainerLowest = Color(0xFF0E0C09),
    surfaceContainerLow = Color(0xFF1C1914),
    surfaceContainer = Color(0xFF221F19),
    surfaceContainerHigh = Color(0xFF2C2821),
    outline = Color(0xFF99907F),
    outlineVariant = Color(0xFF4D4639)
)

// 6. Blush
val BlushLightScheme = lightColorScheme(
    primary = Color(0xFF99405E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9E3),
    onPrimaryContainer = Color(0xFF3E001B),
    secondary = Color(0xFF74565F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD9E3),
    onSecondaryContainer = Color(0xFF2B151D),
    tertiary = Color(0xFF7C5635),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCC0),
    onTertiaryContainer = Color(0xFF2E1500),
    background = Color(0xFFFFF8F9),
    onBackground = Color(0xFF21191C),
    surface = Color(0xFFFFF8F9),
    onSurface = Color(0xFF21191C),
    surfaceVariant = Color(0xFFF2DFE4),
    onSurfaceVariant = Color(0xFF514347),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCF0F3),
    surfaceContainer = Color(0xFFF6E9EC),
    surfaceContainerHigh = Color(0xFFF0E2E6),
    outline = Color(0xFF837377),
    outlineVariant = Color(0xFFD6C2C7)
)

val BlushDarkScheme = darkColorScheme(
    primary = Color(0xFFFFB0C9),
    onPrimary = Color(0xFF5E1030),
    primaryContainer = Color(0xFF7B2846),
    onPrimaryContainer = Color(0xFFFFD9E3),
    secondary = Color(0xFFE3BDC7),
    onSecondary = Color(0xFF422931),
    secondaryContainer = Color(0xFF5B3F48),
    onSecondaryContainer = Color(0xFFFFD9E3),
    tertiary = Color(0xFFEFBD94),
    onTertiary = Color(0xFF48290C),
    tertiaryContainer = Color(0xFF623F20),
    onTertiaryContainer = Color(0xFFFFDCC0),
    background = Color(0xFF150F11),
    onBackground = Color(0xFFEDE0E3),
    surface = Color(0xFF150F11),
    onSurface = Color(0xFFEDE0E3),
    surfaceVariant = Color(0xFF35292D),
    onSurfaceVariant = Color(0xFFD6C2C7),
    surfaceContainerLowest = Color(0xFF0F0B0C),
    surfaceContainerLow = Color(0xFF1E1719),
    surfaceContainer = Color(0xFF251D20),
    surfaceContainerHigh = Color(0xFF2F2629),
    outline = Color(0xFF9F8C91),
    outlineVariant = Color(0xFF514347)
)

// 7. Monochrome
val MonochromeLightScheme = lightColorScheme(
    primary = Color(0xFF2B2D2F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE1E3E6),
    onPrimaryContainer = Color(0xFF111214),
    secondary = Color(0xFF52565A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6E8EA),
    onSecondaryContainer = Color(0xFF1A1C1E),
    tertiary = Color(0xFF42464A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFDFE2E5),
    onTertiaryContainer = Color(0xFF16181A),
    background = Color(0xFFFAFAFA),
    onBackground = Color(0xFF141516),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF141516),
    surfaceVariant = Color(0xFFE4E6E8),
    onSurfaceVariant = Color(0xFF45484B),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F4F5),
    surfaceContainer = Color(0xFFECEEEF),
    surfaceContainerHigh = Color(0xFFE5E7E9),
    outline = Color(0xFF74777A),
    outlineVariant = Color(0xFFC5C7CA)
)

val MonochromeDarkScheme = darkColorScheme(
    primary = Color(0xFFD9DCDE),
    onPrimary = Color(0xFF1A1C1E),
    primaryContainer = Color(0xFF35383B),
    onPrimaryContainer = Color(0xFFF0F2F4),
    secondary = Color(0xFFBFC3C7),
    onSecondary = Color(0xFF25282B),
    secondaryContainer = Color(0xFF3B3F42),
    onSecondaryContainer = Color(0xFFE6E8EA),
    tertiary = Color(0xFFC9CDD1),
    onTertiary = Color(0xFF222528),
    tertiaryContainer = Color(0xFF373B3E),
    onTertiaryContainer = Color(0xFFDFE2E5),
    background = Color(0xFF101112),
    onBackground = Color(0xFFE5E7E9),
    surface = Color(0xFF101112),
    onSurface = Color(0xFFE5E7E9),
    surfaceVariant = Color(0xFF292B2E),
    onSurfaceVariant = Color(0xFFC5C7CA),
    surfaceContainerLowest = Color(0xFF0A0B0C),
    surfaceContainerLow = Color(0xFF17181A),
    surfaceContainer = Color(0xFF1D1F21),
    surfaceContainerHigh = Color(0xFF26282B),
    outline = Color(0xFF8E9194),
    outlineVariant = Color(0xFF45484B)
)

/**
 * Applies AMOLED True Black surfaces (#000000 canvas + #121212 cards) on top of any dark color scheme.
 */
fun ColorScheme.withAmoledTrueBlack(): ColorScheme = copy(
    background = Color(0xFF000000),
    surface = Color(0xFF000000),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF121212),
    surfaceContainer = Color(0xFF151515),
    surfaceContainerHigh = Color(0xFF1C1C1C),
    surfaceVariant = Color(0xFF202020)
)

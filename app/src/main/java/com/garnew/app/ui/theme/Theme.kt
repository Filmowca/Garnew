package com.garnew.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalContext
import com.garnew.app.domain.model.ColorPaletteId
import com.garnew.app.domain.model.ThemeMode

object GarnewThemeExtras {
    val semantic: GarnewSemanticColors
        @Composable
        get() = LocalGarnewSemanticColors.current
}

@Composable
fun GarnewTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorPalette: ColorPaletteId = ColorPaletteId.DYNAMIC,
    amoledTrueBlack: Boolean = false,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val context = LocalContext.current
    val baseScheme = when (colorPalette) {
        ColorPaletteId.DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (useDark) SageDarkScheme else SageLightScheme
            }
        }
        ColorPaletteId.SAGE -> if (useDark) SageDarkScheme else SageLightScheme
        ColorPaletteId.LAVENDER -> if (useDark) LavenderDarkScheme else LavenderLightScheme
        ColorPaletteId.PEACH -> if (useDark) PeachDarkScheme else PeachLightScheme
        ColorPaletteId.SKY -> if (useDark) SkyDarkScheme else SkyLightScheme
        ColorPaletteId.SAND -> if (useDark) SandDarkScheme else SandLightScheme
        ColorPaletteId.BLUSH -> if (useDark) BlushDarkScheme else BlushLightScheme
        ColorPaletteId.MONOCHROME -> if (useDark) MonochromeDarkScheme else MonochromeLightScheme
    }

    val finalScheme = if (useDark && amoledTrueBlack) {
        baseScheme.withAmoledTrueBlack()
    } else {
        baseScheme
    }

    val semanticColors = if (useDark) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalGarnewSemanticColors provides semanticColors) {
        MaterialTheme(
            colorScheme = finalScheme,
            typography = GarnewTypography,
            content = content
        )
    }
}

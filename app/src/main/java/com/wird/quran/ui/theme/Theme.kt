package com.wird.quran.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.wird.quran.data.model.ReadingTheme

data class WirdExtraColors(
    val goldAccent: Color,
    val ayahHighlight: Color,
    val mushafFrame: Color,
    val subtleDivider: Color
)

val LocalWirdColors = staticCompositionLocalOf {
    WirdExtraColors(
        goldAccent = LightSecondary,
        ayahHighlight = LightHighlightAyah,
        mushafFrame = LightOutline,
        subtleDivider = LightOutline
    )
}

private val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = LightOnPrimary,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = LightOnSecondary,
    secondaryContainer = LightSecondaryContainer,
    background = LightBackground,
    onBackground = LightInk,
    surface = LightSurface,
    onSurface = LightInk,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightInkMuted,
    outline = LightOutline
)

private val SepiaColorScheme = lightColorScheme(
    primary = SepiaPrimary,
    onPrimary = SepiaOnPrimary,
    primaryContainer = SepiaPrimaryContainer,
    onPrimaryContainer = SepiaInk,
    secondary = SepiaSecondary,
    onSecondary = SepiaOnPrimary,
    secondaryContainer = SepiaSurfaceVariant,
    background = SepiaBackground,
    onBackground = SepiaInk,
    surface = SepiaSurface,
    onSurface = SepiaInk,
    surfaceVariant = SepiaSurfaceVariant,
    onSurfaceVariant = SepiaInkMuted,
    outline = SepiaOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    background = DarkBackground,
    onBackground = DarkInk,
    surface = DarkSurface,
    onSurface = DarkInk,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline
)

private val OledColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    background = OledBackground,
    onBackground = OledInk,
    surface = OledSurface,
    onSurface = OledInk,
    surfaceVariant = OledSurfaceVariant,
    onSurfaceVariant = OledInkMuted,
    outline = OledOutline
)

@Composable
fun WirdTheme(
    readingTheme: ReadingTheme = ReadingTheme.LIGHT,
    content: @Composable () -> Unit
) {
    val colorScheme = when (readingTheme) {
        ReadingTheme.LIGHT -> LightColorScheme
        ReadingTheme.SEPIA -> SepiaColorScheme
        ReadingTheme.DARK -> DarkColorScheme
        ReadingTheme.OLED_BLACK -> OledColorScheme
    }

    val extra = when (readingTheme) {
        ReadingTheme.LIGHT -> WirdExtraColors(
            goldAccent = LightSecondary,
            ayahHighlight = LightHighlightAyah,
            mushafFrame = LightOutline,
            subtleDivider = LightOutline
        )
        ReadingTheme.SEPIA -> WirdExtraColors(
            goldAccent = SepiaSecondary,
            ayahHighlight = SepiaHighlightAyah,
            mushafFrame = SepiaOutline,
            subtleDivider = SepiaOutline
        )
        ReadingTheme.DARK -> WirdExtraColors(
            goldAccent = DarkSecondary,
            ayahHighlight = DarkHighlightAyah,
            mushafFrame = DarkOutline,
            subtleDivider = DarkOutline
        )
        ReadingTheme.OLED_BLACK -> WirdExtraColors(
            goldAccent = DarkSecondary,
            ayahHighlight = DarkHighlightAyah,
            mushafFrame = OledOutline,
            subtleDivider = OledOutline
        )
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalWirdColors provides extra
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = WirdTypography,
            content = content
        )
    }
}

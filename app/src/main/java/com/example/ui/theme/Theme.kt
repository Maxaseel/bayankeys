package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.example.data.model.ThemeMode
import com.example.data.model.KeyboardFontStyle

private val BayanDarkColorScheme = darkColorScheme(
    primary = EmeraldGlow,
    onPrimary = DarkOnPrimary,
    primaryContainer = DarkPrimaryContainer,
    onPrimaryContainer = DarkOnPrimaryContainer,
    secondary = AmberGold,
    onSecondary = DarkOnSecondary,
    secondaryContainer = DarkSecondaryContainer,
    onSecondaryContainer = DarkOnSecondaryContainer,
    tertiary = DarkTertiary,
    onTertiary = DarkOnTertiary,
    tertiaryContainer = DarkTertiaryContainer,
    onTertiaryContainer = DarkOnTertiaryContainer,
    background = MidnightSlate,
    onBackground = DarkOnBackground,
    surface = DeepNavySurface,
    onSurface = DarkOnBackground,
    surfaceVariant = ElevatedSlate,
    onSurfaceVariant = LightMutedText,
    outline = DarkOutline,
    error = SoftErrorRed,
    onError = CrispWhite,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val BayanLightColorScheme = lightColorScheme(
    primary = CobaltAccent,
    onPrimary = CrispWhite,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = CrispWhite,
    secondaryContainer = Color(0xFFFEF3C7),
    onSecondaryContainer = LightOnSecondaryContainer,
    tertiary = LightTertiary,
    onTertiary = CrispWhite,
    tertiaryContainer = LightTertiaryContainer,
    onTertiaryContainer = LightOnTertiaryContainer,
    background = WarmSand,
    onBackground = DeepInk,
    surface = CrispWhite,
    onSurface = DeepInk,
    surfaceVariant = IvorySurface,
    onSurfaceVariant = MutedSlateText,
    outline = LightOutline,
    error = SoftErrorRed,
    onError = CrispWhite,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

@Composable
fun BayanTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    customAccentColor: Color? = null,
    fontStyle: KeyboardFontStyle = KeyboardFontStyle.CAIRO,
    content: @Composable () -> Unit
) {
    val fontFamily = fontFamilyFor(fontStyle)
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.CUSTOM -> systemDark
    }

    val baseScheme = if (useDark) BayanDarkColorScheme else BayanLightColorScheme
    val colorScheme = if (themeMode == ThemeMode.CUSTOM && customAccentColor != null) {
        baseScheme.copy(
            primary = customAccentColor,
            primaryContainer = customAccentColor.copy(alpha = 0.18f),
            onPrimaryContainer = if (useDark) Color.White else DeepInk
        )
    } else {
        baseScheme
    }

    CompositionLocalProvider(LocalBayanFontFamily provides fontFamily) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography(fontFamily),
            content = content
        )
    }
}

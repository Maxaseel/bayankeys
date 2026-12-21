package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import com.example.data.model.KeyboardFontStyle
import com.example.data.model.AppBackgroundStyle
import com.example.data.model.ThemeMode

private val BayanDarkColorScheme = darkColorScheme(
    primary = Color(0xFF659BF5),
    onPrimary = DarkOnPrimary,
    primaryContainer = Color(0xFF659BF5).copy(alpha = 0.22f),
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
    outline = Color(0xFF659BF5).copy(alpha = 0.68f),
    outlineVariant = Color(0xFF2A3C37),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val BayanLightColorScheme = lightColorScheme(
    primary = Color(0xFF386BC2),
    onPrimary = CrispWhite,
    primaryContainer = Color(0xFF659BF5).copy(alpha = 0.16f),
    onPrimaryContainer = LightOnPrimaryContainer,
    secondary = LightSecondary,
    onSecondary = CrispWhite,
    secondaryContainer = Color(0xFFF3E5C9),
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
    outline = Color(0xFF659BF5).copy(alpha = 0.72f),
    outlineVariant = LightOutline,
    error = Color(0xFFBA1A1A),
    onError = CrispWhite,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

private val BayanMaterialShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun BayanTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    customAccentColor: Color? = null,
    backgroundStyle: AppBackgroundStyle = AppBackgroundStyle.WARM,
    fontStyle: KeyboardFontStyle = KeyboardFontStyle.CAIRO,
    customFontPath: String? = null,
    content: @Composable () -> Unit
) {
    val fontFamily = androidx.compose.runtime.remember(fontStyle, customFontPath) { fontFamilyFor(fontStyle, customFontPath) }
    val systemDark = isSystemInDarkTheme()
    val colorScheme = resolveAppColorScheme(themeMode, systemDark, customAccentColor, backgroundStyle)

    CompositionLocalProvider(LocalBayanFontFamily provides fontFamily) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = appTypography(fontFamily),
            shapes = BayanMaterialShapes,
            content = content
        )
    }
}

internal fun resolveAppColorScheme(
    themeMode: ThemeMode,
    systemDark: Boolean,
    customAccentColor: Color?,
    backgroundStyle: AppBackgroundStyle
): ColorScheme {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM, ThemeMode.CUSTOM -> systemDark
    }

    var baseScheme = if (useDark) BayanDarkColorScheme else BayanLightColorScheme
    if (backgroundStyle == AppBackgroundStyle.NEUTRAL || (backgroundStyle == AppBackgroundStyle.BLACK && useDark)) {
        val black = backgroundStyle == AppBackgroundStyle.BLACK && useDark
        val background = if (black) Color.Black else if (useDark) Color(0xFF171717) else Color(0xFFF3F3F3)
        val surface = if (black) Color(0xFF111111) else if (useDark) Color(0xFF242424) else Color.White
        val variant = if (black) Color(0xFF262626) else if (useDark) Color(0xFF333333) else Color(0xFFE8E8E8)
        baseScheme = baseScheme.copy(
            background = background, surface = surface, surfaceVariant = variant,
            surfaceContainerLowest = background, surfaceContainerLow = surface,
            surfaceContainer = surface, surfaceContainerHigh = variant, surfaceContainerHighest = variant
        )
    }
    return if (customAccentColor != null) {
        val accentOnColor = if (customAccentColor.luminance() > 0.179f) Color.Black else CrispWhite
        val accentContainerOnColor = if (useDark) Color(0xFFE2F4EF) else Color(0xFF102D27)
        baseScheme.copy(
            primary = customAccentColor,
            onPrimary = accentOnColor,
            primaryContainer = customAccentColor.copy(alpha = 0.20f),
            onPrimaryContainer = accentContainerOnColor,
            outline = customAccentColor.copy(alpha = if (useDark) 0.68f else 0.72f)
        )
    } else {
        baseScheme
    }

}

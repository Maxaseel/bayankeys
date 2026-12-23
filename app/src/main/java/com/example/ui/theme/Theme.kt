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
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Density
import com.example.data.model.normalizeAppFontScale
import com.example.data.model.KeyboardFontStyle
import com.example.data.model.AppBackgroundStyle
import com.example.data.model.ThemeMode

internal fun appFontDensity(systemDensity: Density, appScale: Float): Density =
    Density(systemDensity.density, systemDensity.fontScale * normalizeAppFontScale(appScale))

private val BayanDarkColorScheme = darkColorScheme(
    primary = Color(0xFF4C9BFF),
    onPrimary = Color(0xFF092247),
    primaryContainer = Color(0xFF203F67),
    onPrimaryContainer = CrispWhite,
    secondary = Color(0xFFADC9DD),
    onSecondary = Color(0xFF173344),
    secondaryContainer = Color(0xFF253947),
    onSecondaryContainer = CrispWhite,
    tertiary = Color(0xFF69D8CD),
    onTertiary = Color(0xFF003731),
    tertiaryContainer = Color(0xFF005049),
    onTertiaryContainer = CrispWhite,
    background = Color(0xFF0B1220),
    onBackground = CrispWhite,
    surface = Color(0xFF162236),
    onSurface = CrispWhite,
    surfaceVariant = Color(0xFF26354B),
    onSurfaceVariant = CrispWhite,
    surfaceContainerLowest = Color(0xFF0B1220),
    surfaceContainerLow = Color(0xFF162236),
    surfaceContainer = Color(0xFF1B2A40),
    surfaceContainerHigh = Color(0xFF26354B),
    surfaceContainerHighest = Color(0xFF304158),
    outline = Color(0xFF899BB3),
    outlineVariant = Color(0xFF40516A),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val BayanLightColorScheme = lightColorScheme(
    primary = Color(0xFF245CB0),
    onPrimary = CrispWhite,
    primaryContainer = Color(0xFFD9E7FF),
    onPrimaryContainer = Color(0xFF102F59),
    secondary = Color(0xFF3A5D72),
    onSecondary = CrispWhite,
    secondaryContainer = Color(0xFFDCEBF3),
    onSecondaryContainer = Color(0xFF173445),
    tertiary = Color(0xFF006A62),
    onTertiary = CrispWhite,
    tertiaryContainer = Color(0xFF9CF2E5),
    onTertiaryContainer = Color(0xFF00201D),
    background = Color.White,
    onBackground = Color(0xFF1C1C1E),
    surface = CrispWhite,
    onSurface = Color(0xFF1C1C1E),
    surfaceVariant = Color(0xFFE6E6EA),
    onSurfaceVariant = Color(0xFF29292D),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF0F0F4),
    surfaceContainer = Color(0xFFECECF0),
    surfaceContainerHigh = Color(0xFFE6E6EA),
    surfaceContainerHighest = Color(0xFFDEDEE4),
    outline = Color(0xFF68686E),
    outlineVariant = Color(0xFFC8C8CE),
    surfaceTint = Color.White,
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFDEDEE4),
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
        val background = if (black) Color.Black else if (useDark) Color(0xFF171717) else Color(0xFFFCFCFC)
        val surface = if (black) Color(0xFF111111) else if (useDark) Color(0xFF242424) else Color.White
        val variant = if (black) Color(0xFF262626) else if (useDark) Color(0xFF333333) else Color(0xFFE8E8E8)
        baseScheme = baseScheme.copy(
            background = background, surface = surface, surfaceVariant = variant,
            surfaceContainerLowest = background, surfaceContainerLow = if (useDark) surface else Color(0xFFF0F0F0),
            surfaceContainer = if (useDark) surface else Color(0xFFF0F0F0), surfaceContainerHigh = variant, surfaceContainerHighest = variant
        )
    }
    return if (customAccentColor != null) {
        val accentOnColor = if (customAccentColor.luminance() > 0.179f) Color.Black else CrispWhite
        val accentContainer = customAccentColor.copy(alpha = 0.20f).compositeOver(baseScheme.surface)
        val accentContainerOnColor = if (accentContainer.luminance() > 0.179f) Color.Black else CrispWhite
        baseScheme.copy(
            primary = customAccentColor,
            onPrimary = accentOnColor,
            primaryContainer = accentContainer,
            onPrimaryContainer = accentContainerOnColor,
            outline = customAccentColor.copy(alpha = if (useDark) 0.68f else 0.72f)
        )
    } else {
        baseScheme
    }

}

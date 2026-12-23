package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.SettingsRepository
import com.example.data.model.AppBackgroundStyle
import com.example.data.model.ThemeMode
import com.example.ui.theme.resolveAppColorScheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AppAppearanceTest {
    @Test fun preferencesPersistAndRestoreFromBackup() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val settings = SettingsRepository(context)
        settings.setAppThemeMode(ThemeMode.DARK)
        settings.setAppAccentColor(0xFF4F8BFF)
        settings.setAppBackgroundStyle(AppBackgroundStyle.BLACK)
        settings.setAppFontScale(1.25f)
        val backup = settings.exportSettingsJson(JSONObject())
        settings.setAppThemeMode(ThemeMode.LIGHT)
        settings.setAppAccentColor(null)
        settings.setAppBackgroundStyle(AppBackgroundStyle.WARM)
        settings.setAppFontScale(0.85f)
        settings.importSettingsJson(backup)
        val reopened = SettingsRepository(context)
        assertEquals(ThemeMode.DARK, reopened.appThemeModeFlow.first())
        assertEquals(0xFF4F8BFF, reopened.appAccentColorFlow.first())
        assertEquals(AppBackgroundStyle.BLACK, reopened.appBackgroundStyleFlow.first())
        assertEquals(1.25f, reopened.appFontScaleFlow.first(), 0.001f)
    }

    @Test fun appFontSizeIsBoundedAndIndependentOfKeyboardFontSize() = runBlocking {
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext<Context>())
        val original = settings.appFontScaleFlow.first()
        val keyboardSize = settings.sizeConfigFlow.first().fontScale
        try {
            settings.setAppFontScale(2f)
            assertEquals(1.30f, settings.appFontScaleFlow.first(), 0.001f)
            assertEquals(keyboardSize, settings.sizeConfigFlow.first().fontScale, 0.001f)
            settings.setAppFontScale(Float.NaN)
            assertEquals(1f, settings.appFontScaleFlow.first(), 0.001f)
        } finally {
            settings.setAppFontScale(original)
        }
    }

    @Test fun colorsFollowModeAndBlackOnlyAppliesInDarkMode() {
        val accent = Color(0xFF4F8BFF)
        val dark = resolveAppColorScheme(ThemeMode.SYSTEM, true, accent, AppBackgroundStyle.BLACK)
        assertEquals(Color.Black, dark.background)
        assertEquals(accent, dark.primary)
        assertEquals(Color.Black, dark.onPrimary)
        val light = resolveAppColorScheme(ThemeMode.SYSTEM, false, accent, AppBackgroundStyle.BLACK)
        assertEquals(resolveAppColorScheme(ThemeMode.LIGHT, false, accent, AppBackgroundStyle.WARM).background, light.background)
        val neutral = resolveAppColorScheme(ThemeMode.DARK, false, null, AppBackgroundStyle.NEUTRAL)
        assertEquals(Color(0xFF171717), neutral.background)
        assertEquals(Color.White, resolveAppColorScheme(ThemeMode.DARK, false, Color(0xFF101010), AppBackgroundStyle.WARM).onPrimary)
    }

    @Test fun imageAccentIgnoresTransparencyAndChoosesDominantColor() {
        assertNull(dominantAccentFromPixels(intArrayOf(0x00112233)))
        assertEquals(0xFF4F8BFFL, dominantAccentFromPixels(intArrayOf(0xFF4F8BFF.toInt(), 0xFF4F8BFF.toInt(), 0xFFFFFFFF.toInt())))
        assertEquals(0xFF909090L, dominantAccentFromPixels(intArrayOf(0xFF909090.toInt())))
    }

    @Test fun readsAccentFromImageFile() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = kotlin.io.path.createTempFile(context.cacheDir.toPath(), "accent", ".png").toFile()
        try {
            val bitmap = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(0xFF4F8BFF.toInt())
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            bitmap.recycle()
            assertEquals(0xFF4F8BFFL, readAccentFromImage(context, Uri.fromFile(file)))
        } finally {
            file.delete()
        }
    }
}

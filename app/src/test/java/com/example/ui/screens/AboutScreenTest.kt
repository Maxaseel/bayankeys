package com.example.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AboutScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun arabicCreatorAndTelegramAreVisibleAndOpenTheChannel() {
        var opened: String? = null
        val handler = object : UriHandler { override fun openUri(uri: String) { opened = uri } }
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalUriHandler provides handler,
                LocalLayoutDirection provides LayoutDirection.Rtl,
                LocalDensity provides Density(density.density, 1.3f)
            ) {
                MaterialTheme(colorScheme = darkColorScheme()) {
                    Box(Modifier.size(width = 320.dp, height = 420.dp)) { AboutScreen(isAr = true) }
                }
            }
        }
        compose.onNodeWithText("قام بإنشاء هذا التطبيق: الحر عبدالحق").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("about_creator_icon", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("about_telegram").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("about_telegram_icon", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("قناتي على تيليجرام · @bayankeys").assertExists()
        compose.onNodeWithTag("about_telegram").performClick()
        compose.runOnIdle { assertEquals("https://t.me/bayankeys", opened) }
    }

    @Test fun englishAboutKeepsCreatorAndChannelAvailable() {
        compose.setContent { MaterialTheme { AboutScreen(isAr = false) } }
        compose.onNodeWithText("Created by الحر عبدالحق").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("Telegram channel · @bayankeys").performScrollTo().assertIsDisplayed()
    }
}

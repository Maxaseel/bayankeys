package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.performScrollTo
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.isLauncherIntent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class StartupScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun introProgressesAndFinishesAfterTenSeconds() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            MaterialTheme {
                StartupGate(true, false, true, now = { compose.mainClock.currentTime }) { Text("home content") }
            }
        }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("مساحتك للكتابة الذكية").assertExists()
        compose.onNodeWithText("عدسة بيان الذكية").assertExists()
        compose.onNodeWithText("قام بإنشاء هذا التطبيق: الحر عبدالحق").assertExists()
        compose.onNodeWithText("home content").assertDoesNotExist()
        compose.onNodeWithTag("startup_feature_0").assertIsSelected()
        compose.mainClock.advanceTimeBy(4_900)
        compose.onNodeWithTag("startup_feature_2").assertIsSelected()
        val progress = compose.onNodeWithTag("startup_progress").fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo].current
        assertTrue("progress=$progress", progress in 0.48f..0.52f)
        compose.mainClock.advanceTimeBy(4_850)
        compose.onNodeWithText("home content").assertDoesNotExist()
        compose.onNodeWithTag("startup_progress").assertExists()
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithText("home content").assertExists()
        compose.onNodeWithTag("startup_progress").assertDoesNotExist()
    }

    @Test fun restorationKeepsTheOriginalTenSecondDeadline() {
        compose.mainClock.autoAdvance = false
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MaterialTheme { StartupGate(true, false, false, now = { compose.mainClock.currentTime }) { Text("home content") } }
        }
        compose.mainClock.advanceTimeBy(4_000)
        restoration.emulateSavedInstanceStateRestore()
        compose.mainClock.advanceTimeBy(5_800)
        compose.onNodeWithText("home content").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(400)
        compose.onNodeWithText("home content").assertExists()
    }

    @Test fun skipAndNewDestinationBypassTheIntro() {
        val bypass = mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                StartupGate(true, bypass.value, false) { Text("destination") }
            }
        }
        compose.onNodeWithText("AI for your words").assertExists()
        compose.onNodeWithText("Created by الحر عبدالحق").assertExists()
        compose.runOnIdle { bypass.value = true }
        compose.onNodeWithText("destination").assertExists()
        compose.onNodeWithTag("startup_progress").assertDoesNotExist()
    }

    @Test fun skipRemainsDismissedAfterStateRestoration() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            MaterialTheme { StartupGate(true, false, false) { Text("home content") } }
        }
        compose.onNodeWithTag("startup_skip").performClick()
        compose.onNodeWithText("home content").assertExists()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("home content").assertExists()
        compose.onNodeWithTag("startup_progress").assertDoesNotExist()
    }

    @Test fun largeArabicTextRemainsScrollableWithFooterVisibleInDarkMode() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, 1.3f),
                LocalLayoutDirection provides LayoutDirection.Rtl
            ) {
                MaterialTheme(colorScheme = darkColorScheme()) {
                    Box(Modifier.size(width = 320.dp, height = 420.dp)) {
                        StartupGate(true, false, true) { Text("home content") }
                    }
                }
            }
        }
        compose.onNodeWithTag("startup_skip").assertIsDisplayed()
        compose.onNodeWithTag("startup_progress").assertIsDisplayed()
        compose.onNodeWithTag("startup_creator").assertIsDisplayed()
        compose.onNodeWithTag("startup_telegram").assertIsDisplayed()
        compose.onNodeWithText("من الصوت إلى النص").performScrollTo().assertIsDisplayed()
        compose.onNodeWithTag("startup_progress").assertIsDisplayed()
    }

    @Test fun telegramButtonOpensTheRequestedChannel() {
        var opened: String? = null
        val handler = object : UriHandler { override fun openUri(uri: String) { opened = uri } }
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                MaterialTheme { StartupGate(true, false, true, now = { compose.mainClock.currentTime }) { Text("home content") } }
            }
        }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("قناتي على تيليجرام · @bayankeys").assertExists()
        compose.onNodeWithTag("startup_telegram").performClick()
        compose.runOnIdle { assertEquals("https://t.me/bayankeys", opened) }
        compose.onNodeWithTag("startup_progress").assertExists()
    }

    @Test fun unavailableTelegramHandlerDoesNotCrashTheIntro() {
        val handler = object : UriHandler {
            override fun openUri(uri: String) { throw IllegalArgumentException("No app") }
        }
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                MaterialTheme { StartupGate(true, false, false, now = { compose.mainClock.currentTime }) { Text("home content") } }
            }
        }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithTag("startup_telegram").performClick()
        compose.onNodeWithText("Telegram channel · @bayankeys").assertExists()
        compose.onNodeWithTag("startup_progress").assertExists()
    }

    @Test fun onlyLauncherIntentRequestsTheIntro() {
        assertTrue(isLauncherIntent(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)))
        assertFalse(isLauncherIntent(Intent()))
        assertFalse(isLauncherIntent(Intent(Intent.ACTION_VIEW)))
        assertFalse(isLauncherIntent(null))
    }
}

package com.example.bubble

import android.content.Context
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import android.widget.TextView
import org.robolectric.Robolectric
import org.robolectric.shadow.api.Shadow
import org.robolectric.shadows.ShadowAccessibilityNodeInfo
import org.robolectric.shadows.ShadowLog
import org.robolectric.shadows.ShadowAccessibilityService
import org.robolectric.shadows.ShadowAccessibilityWindowInfo
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BubbleSizeSettingsTest {
    @get:Rule val compose = createComposeRule()
    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before fun reset() { BubblePreferences.get(context).edit().clear().commit() }
    @After fun cleanup() { BubblePreferences.get(context).edit().clear().commit() }

    @Test fun lensIconColorsCanReturnToDefault() {
        val prefs = BubblePreferences.get(context)
        compose.setContent {
            MaterialTheme {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    BubbleSettingsCard(isAr = false, bots = emptyList(), openBots = {})
                }
            }
        }
        compose.onNodeWithText("Bubble settings").performClick()
        compose.onNodeWithTag("lens_icons_colored").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(prefs.getBoolean(BubblePreferences.COLORED_CARD_ICONS, false)) }
        compose.onNodeWithTag("lens_icons_default").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(!prefs.contains(BubblePreferences.COLORED_CARD_ICONS)) }
    }

    @Test fun previewBotSelectionIsIndependentAndPersists() {
        val prefs = BubblePreferences.get(context)
        var visible by mutableStateOf(true)
        val bot = com.example.data.model.CustomBotItem(id = 52, name = "Preview helper", prompt = "Help")
        compose.setContent {
            MaterialTheme {
                if (visible) Column(Modifier.verticalScroll(rememberScrollState())) {
                    BubbleSettingsCard(isAr = false, bots = listOf(bot), openBots = {})
                }
            }
        }
        compose.onNodeWithText("Bubble settings").performClick()
        compose.onNodeWithTag("preview_bot_52").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(setOf("52"), prefs.getStringSet(BubblePreferences.PREVIEW_BOTS, emptySet()))
            assertTrue(prefs.getStringSet(BubblePreferences.CUSTOM_BOTS, emptySet()).orEmpty().isEmpty())
            visible = false
        }
        compose.runOnIdle { visible = true }
        compose.onNodeWithText("Bubble settings").performClick()
        compose.onNodeWithTag("preview_bot_52").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(prefs.getStringSet(BubblePreferences.PREVIEW_BOTS, emptySet()).orEmpty().isEmpty()) }
    }

    @Test fun bubbleToolsReadOnlyWindowTextOnRequest() {
        BubblePreferences.get(context).edit().putBoolean(BubblePreferences.ENABLED, true).commit()
        val controller = Robolectric.buildService(AiBubbleService::class.java).create()
        val service = controller.get()
        fun field(name: String) = service.javaClass.getDeclaredField(name)
            .apply { isAccessible = true }.get(service)
        fun labels(view: View): List<TextView> = when (view) {
            is TextView -> listOf(view)
            is ViewGroup -> (0 until view.childCount).flatMap { labels(view.getChildAt(it)) }
            else -> emptyList()
        }
        try {
            service.javaClass.getDeclaredMethod("onServiceConnected").apply { isAccessible = true }.invoke(service)
            (field("bubble") as View).performClick()
            assertEquals(null, field("capture"))
            val orbit = field("orbit") as ViewGroup
            val main = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
            main.idleFor(java.time.Duration.ofMillis(500))
            (0 until orbit.childCount).map { orbit.getChildAt(it) }.single {
                it.contentDescription?.toString() in listOf("Default mode", "الوضع الافتراضي")
            }.performClick()
            main.idleFor(java.time.Duration.ofMillis(350))
            assertEquals(null, field("capture"))
            val node = AccessibilityNodeInfo.obtain(TextView(context), 1).apply {
                packageName = context.packageName
                text = "window sample"
                isVisibleToUser = true
                setBoundsInScreen(Rect(20, 30, 200, 60))
            }
            val editor = AccessibilityNodeInfo.obtain(TextView(context), 2).apply {
                packageName = context.packageName
                text = "window sample"
                isVisibleToUser = true
                setBoundsInScreen(Rect(20, 30, 200, 60))
            }
            val password = AccessibilityNodeInfo.obtain(TextView(context), 3).apply {
                packageName = context.packageName
                text = "secret fixture"
                isPassword = true
            }
            // Make the root a container so suppressing its merged text does not hide the visible child.
            Shadow.extract<ShadowAccessibilityNodeInfo>(node).apply {
                addChild(editor)
                addChild(password)
            }
            ShadowLog.clear()
            val window = AccessibilityWindowInfo.obtain()
            Shadow.extract<ShadowAccessibilityWindowInfo>(window).apply {
                setType(AccessibilityWindowInfo.TYPE_APPLICATION)
                setFocused(true)
                setRoot(node)
            }
            Shadow.extract<ShadowAccessibilityService>(service).setWindows(listOf(window))
            labels(field("panel") as View).single {
                it.text.toString() in listOf("Read visible text", "قراءة النص الظاهر")
            }.performClick()
            compose.waitUntil(5000) {
                org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                field("capture") != null
            }
            val result = field("capture") as BubbleCapture
            assertEquals("window sample", result.text)
            assertTrue(!result.canApply)
            assertEquals(node.packageName, result.packageName)
            val logs = ShadowLog.getLogsForTag("BayanAccessibility")
            if (com.example.BuildConfig.DEBUG) {
                val summary = logs.single().msg.orEmpty()
                for (field in listOf("status=COMPLETE", "package=${context.packageName}", "visited=3", "withText=1",
                    "extracted=1", "inaccessibleBranches=1", "PROTECTED:1", "durationMs=")) {
                    assertTrue(summary, summary.contains(field))
                }
                assertTrue(!summary.contains("secret fixture"))
                assertTrue(!summary.contains("window sample"))
            } else {
                assertTrue(logs.isEmpty())
            }
        } finally {
            controller.destroy()
        }
    }

    @Test fun customSizeUpdatesPreviewAndSurvivesReopening() {
        val prefs = BubblePreferences.get(context)
        // Values saved by the existing preset selector remain valid.
        prefs.edit().putInt(BubblePreferences.SIZE, 64).commit()
        var visible by mutableStateOf(true)
        compose.setContent {
            MaterialTheme {
                if (visible) Column(Modifier.verticalScroll(rememberScrollState())) {
                    BubbleSettingsCard(isAr = false, bots = emptyList(), openBots = {})
                }
            }
        }
        compose.onNodeWithTag("overlay_permission_settings").assertDoesNotExist()
        compose.onNodeWithTag("bubble_battery_settings").assertDoesNotExist()
        compose.onNodeWithText("Bubble settings").performClick()
        compose.onNodeWithTag("overlay_permission_settings").assertExists()
        compose.onNodeWithTag("bubble_battery_settings").assertExists()
        compose.onNodeWithTag("bubble_size_preview").performScrollTo().assertWidthIsEqualTo(64.dp)
        compose.onNodeWithTag("bubble_size_slider").performScrollTo()
            .performSemanticsAction(SemanticsActions.SetProgress) { it(95f) }
        compose.onNodeWithTag("bubble_size_preview").performScrollTo().assertWidthIsEqualTo(95.dp)
        compose.runOnIdle {
            assertEquals(95, prefs.getInt(BubblePreferences.SIZE, -1))
            visible = false
        }
        compose.runOnIdle { visible = true }
        compose.onNodeWithText("Bubble settings").performClick()
        compose.onNodeWithTag("bubble_size_preview").performScrollTo().assertWidthIsEqualTo(95.dp)
        compose.onNodeWithText("Small").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(48, prefs.getInt(BubblePreferences.SIZE, -1)) }
        compose.onNodeWithTag("bubble_size_preview").performScrollTo().assertWidthIsEqualTo(48.dp)
        compose.onNodeWithText("Hide bubble settings").performScrollTo().performClick()
        compose.onNodeWithTag("bubble_battery_settings").assertDoesNotExist()
        compose.onNodeWithTag("bubble_size_preview").assertDoesNotExist()
    }

    @Test fun overlayStatusUpdatesAndButtonOpensSystemSettings() {
        var granted by mutableStateOf(false)
        var clicked = false
        compose.setContent {
            MaterialTheme {
                OverlayPermissionRow(isAr = false, granted = granted) { clicked = true }
            }
        }
        compose.onNodeWithTag("overlay_permission_status").assertTextContains("Not enabled")
        compose.onNodeWithTag("overlay_permission_settings").performClick()
        compose.runOnIdle {
            assertTrue(clicked)
            granted = true
        }
        compose.onNodeWithTag("overlay_permission_status").assertTextContains("Enabled")
        val intent = overlaySettingsIntent(context.packageName)
        assertEquals(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, intent.action)
        assertEquals("package", intent.data?.scheme)
        assertEquals(context.packageName, intent.data?.schemeSpecificPart)
        val requested = context.packageManager.getPackageInfo(
            context.packageName, android.content.pm.PackageManager.GET_PERMISSIONS
        ).requestedPermissions.orEmpty()
        assertTrue(android.Manifest.permission.SYSTEM_ALERT_WINDOW in requested)
    }

    @Test fun overlaySettingsLaunchesAppPageAndFallsBackToSystemList() {
        val started = mutableListOf<android.content.Intent>()
        var rejectAppPage = false
        val wrapper = object : android.content.ContextWrapper(context) {
            override fun startActivity(intent: android.content.Intent) {
                if (rejectAppPage && intent.data != null) throw android.content.ActivityNotFoundException()
                started += intent
            }
        }
        assertTrue(openOverlaySettings(wrapper))
        assertEquals(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, started.single().action)
        assertEquals(context.packageName, started.single().data?.schemeSpecificPart)
        started.clear()
        rejectAppPage = true
        assertTrue(openOverlaySettings(wrapper))
        assertEquals(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION, started.single().action)
        assertEquals(null, started.single().data)
    }

    @Test fun backgroundStatusAndSettingsAreControlledByTheUser() {
        var exempt by mutableStateOf(false)
        var opened = false
        compose.setContent {
            MaterialTheme {
                BubbleBackgroundRow(isAr = false, ignoringOptimizations = exempt) { opened = true }
            }
        }
        compose.onNodeWithTag("bubble_battery_status").assertTextContains("Battery optimization exemption not enabled")
        compose.onNodeWithTag("bubble_battery_settings").performClick()
        compose.runOnIdle {
            assertTrue(opened)
            exempt = true
        }
        compose.onNodeWithTag("bubble_battery_status").assertTextContains("Battery optimization exemption enabled")
    }

    @Test fun batterySettingsFallBackToThisAppsDetails() {
        val started = mutableListOf<android.content.Intent>()
        var reject = false
        var rejectAll = false
        val wrapper = object : android.content.ContextWrapper(context) {
            override fun startActivity(intent: android.content.Intent) {
                if (rejectAll || (reject && intent.action == android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                    throw android.content.ActivityNotFoundException()
                started += intent
            }
        }
        assertTrue(openBatterySettings(wrapper))
        assertEquals(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS, started.single().action)
        started.clear()
        reject = true
        assertTrue(openBatterySettings(wrapper))
        assertEquals(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, started.single().action)
        assertEquals(context.packageName, started.single().data?.schemeSpecificPart)
        rejectAll = true
        assertTrue(!openBatterySettings(wrapper))
    }

    @Test fun corruptSizesAreClampedAndFitWithinTheScreen() {
        val prefs = BubblePreferences.get(context)
        prefs.edit().putInt(BubblePreferences.SIZE, 9999).commit()
        assertEquals(120, BubblePreferences.size(prefs))
        prefs.edit().putInt(BubblePreferences.SIZE, -10).commit()
        assertEquals(48, BubblePreferences.size(prefs))
        assertEquals(85, fitBubbleSize(120, Rect(20, 30, 105, 230)))
        assertEquals(70, fitBubbleSize(70, Rect(20, 30, 105, 230)))
    }
}

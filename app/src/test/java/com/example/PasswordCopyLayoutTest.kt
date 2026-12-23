package com.example

import android.content.ClipboardManager
import android.content.Context
import android.content.res.Configuration
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.PasswordEntryItem
import com.example.ime.BayanKeyboardView
import com.example.ime.KeyboardPanel
import com.example.ime.KeyboardUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class PasswordCopyLayoutTest {
    @get:Rule val compose = createComposeRule()

    @Test fun passwordHeaderControlsStayOnRightAndKeepTheirActions() {
        var language by mutableStateOf("ar")
        var state by mutableStateOf(KeyboardUiState(panel = KeyboardPanel.PASSWORDS))
        var openCount = 0
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag(language)) }
            CompositionLocalProvider(LocalConfiguration provides config) {
                MaterialTheme {
                    BayanKeyboardView(
                        state = state, themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                        clipboardItems = emptyList(), passwordEntries = emptyList(), isPreviewMode = true,
                        onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                        onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                        onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {},
                        onPanelChange = { state = state.copy(panel = it) },
                        onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {},
                        onOpenPasswordVault = { openCount++ }
                    )
                }
            }
        }
        for (locale in listOf("ar", "en")) {
            compose.runOnIdle { language = locale; state = state.copy(panel = KeyboardPanel.PASSWORDS) }
            val title = compose.onNodeWithText("مدير كلمات المرور").fetchSemanticsNode().boundsInRoot
            val add = compose.onNodeWithContentDescription("Add Password").fetchSemanticsNode().boundsInRoot
            val close = compose.onNodeWithContentDescription("Close Passwords").fetchSemanticsNode().boundsInRoot
            assertTrue("Add should be right of the title in $locale", add.left >= title.right)
            assertTrue("Close should be right of add in $locale", close.left >= add.right)
            compose.onNodeWithContentDescription("Add Password").performClick()
            compose.onNodeWithContentDescription("Manage Passwords").performClick()
            compose.onNodeWithContentDescription("Close Passwords").performClick()
            compose.runOnIdle { assertEquals(KeyboardPanel.KEYS, state.panel) }
        }
        compose.runOnIdle { assertEquals(4, openCount) }
    }

    @Test fun copyButtonsFollowLayoutDirectionAndCopyTheirOwnValues() {
        var language by mutableStateOf("ar")
        var locked by mutableStateOf(true)
        var duration = 60
        var toggleRequests = 0
        var vaultForeground = androidx.compose.ui.graphics.Color.Unspecified
        var vaultBackground = androidx.compose.ui.graphics.Color.Unspecified
        val inserted = mutableListOf<String>()
        val entry = PasswordEntryItem(id = 1, siteName = "Example site", username = "sample-user", password = "sample-password")
        val clipboard = ApplicationProvider.getApplicationContext<Context>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        org.robolectric.Shadows.shadowOf(
            ApplicationProvider.getApplicationContext<Context>().getSystemService(android.app.KeyguardManager::class.java)
        ).setIsDeviceSecure(true)
        compose.setContent {
            val config = Configuration(LocalConfiguration.current).apply { setLocale(Locale.forLanguageTag(language)) }
            CompositionLocalProvider(LocalConfiguration provides config) {
                MaterialTheme {
                    BayanKeyboardView(
                        state = KeyboardUiState(panel = KeyboardPanel.PASSWORDS),
                        themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                        clipboardItems = emptyList(), passwordEntries = listOf(entry), isPreviewMode = true,
                        onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                        onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                        onTranslateClick = {}, onUndoAiClick = {}, onSelectTranslateTarget = {}, onPanelChange = {},
                        onClipboardPaste = {}, onClipboardPinToggle = {}, onClipboardDelete = {}, onOpenSettings = {},
                        vaultLock = locked,
                        vaultPanelOverride = if (locked) {
                            {
                                val colors = MaterialTheme.colorScheme
                                SideEffect { vaultForeground = colors.onBackground; vaultBackground = colors.background }
                                com.example.ui.components.common.VaultChallenge(
                                    com.example.util.VaultLock(true), language == "ar", {},
                                    onSystemPrompt = { disable, _ -> if (disable) toggleRequests++ else locked = false },
                                    onDisable = {},
                                    onApproved = { locked = false }
                                )
                            }
                        } else null,
                        vaultLockEnabled = true, onToggleVaultLock = { toggleRequests++ },
                        onSetVaultUnlockSeconds = { duration = it },
                        onInsertPasswordCredential = { inserted.add(it); true }
                    )
                }
            }
        }
        compose.runOnIdle {
            assertTrue("dark keyboard vault should use its dark palette", vaultBackground != androidx.compose.ui.graphics.Color.Unspecified &&
                vaultForeground != androidx.compose.ui.graphics.Color.Unspecified && vaultForeground != vaultBackground)
        }
        compose.onNodeWithText("Example site").assertDoesNotExist()
        compose.onNodeWithText("إلغاء القفل").performClick()
        compose.onNodeWithText("فتح بقفل الجهاز").performClick()
        compose.runOnIdle { assertEquals(1, toggleRequests) }
        compose.onNodeWithText("طلب إلغاء القفل ✓").performClick()
        compose.onNodeWithText("Example site").assertDoesNotExist()
        compose.onNodeWithText("فتح بقفل الجهاز").performClick()
        compose.onNodeWithText("مدة فتح الخزنة").performClick()
        compose.onNodeWithText("٥ دقائق").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(300, duration) }
        compose.onNodeWithText("Example site").performClick()

        fun assertCopySide(rtl: Boolean) {
            for ((copy, insert, value) in listOf(
                Triple("Copy username", "Insert Username", "vault_popup_username"),
                Triple("Copy password", "Insert Password", "vault_popup_password")
            )) {
                val copyX = compose.onNodeWithContentDescription(copy, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center.x
                val icon = compose.onNodeWithContentDescription(insert, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                val insertX = icon.center.x
                val valueBounds = compose.onNodeWithTag(value, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
                assertTrue("$copy should be on the opposite side in $language", if (rtl) copyX > insertX else copyX < insertX)
                assertTrue("$insert should be immediately left of its text in $language", icon.right <= valueBounds.left)
            }
            val eyeX = compose.onNodeWithContentDescription("Toggle password visibility", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center.x
            val lockX = compose.onNodeWithContentDescription("Insert Password", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.center.x
            assertTrue("Password visibility control should stay on its original side", if (rtl) eyeX < lockX else eyeX > lockX)
        }

        assertCopySide(rtl = true)
        compose.onNodeWithContentDescription("Toggle password visibility").performClick()
        compose.onNodeWithText(entry.password, useUnmergedTree = true).assertExists()
        assertCopySide(rtl = true)
        compose.onNodeWithContentDescription("Copy username").performClick()
        compose.runOnIdle {
            assertEquals(entry.username, clipboard.primaryClip?.getItemAt(0)?.text)
            assertTrue(clipboard.primaryClip?.description?.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true)
            assertTrue(inserted.isEmpty())
            language = "en"
        }
        assertCopySide(rtl = false)
        compose.onNodeWithContentDescription("Copy password").performClick()
        compose.runOnIdle {
            assertEquals(entry.password, clipboard.primaryClip?.getItemAt(0)?.text)
            assertTrue(clipboard.primaryClip?.description?.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true)
            assertTrue(inserted.isEmpty())
        }
    }
}

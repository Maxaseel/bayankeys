package com.example.ui.screens

import android.content.ClipboardManager
import android.content.Context
import android.graphics.Insets
import android.view.WindowInsets
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.PasswordEntryItem
import com.example.data.model.PasswordServiceBrand
import com.example.ui.components.common.VaultLockSetting
import com.example.util.VaultLock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w320dp-h640dp")
class PasswordManagerGridTest {
    @get:Rule val compose = createComposeRule()

    private val entries = listOf(
        PasswordEntryItem(id = 1, siteName = "Alpha", siteUrl = "alpha.example", username = "alice", password = "secret-alpha"),
        PasswordEntryItem(id = 2, siteName = "Beta", siteUrl = "beta.example", username = "bob", password = "secret-beta", notes = "work account"),
        PasswordEntryItem(id = 3, siteName = "Gamma", username = "charlie", password = "secret-gamma")
    )

    @Test fun editorKeepsFocusedFieldsVisibleWhenKeyboardInsetsChange() {
        var savedUsername = ""
        var savedPassword = ""
        compose.setContent {
            MaterialTheme {
                PasswordManagerScreen(isAr = false, entries = emptyList(),
                    onSaveEntry = { _, _, _, user, pass, _ -> savedUsername = user; savedPassword = pass },
                    onDeleteEntry = {})
            }
        }
        compose.onNodeWithTag("add_password_button").performClick()
        compose.onNodeWithTag("pw_user_input").performScrollTo().performClick()
        compose.onNodeWithTag("pw_user_input").performTextInput("alice")
        val before = compose.onNodeWithTag("pw_editor_viewport").fetchSemanticsNode().boundsInRoot
        val dialog = checkNotNull(ShadowDialog.getLatestDialog())
        val keyboardHeight = (260 * ApplicationProvider.getApplicationContext<Context>().resources.displayMetrics.density).toInt()
        compose.runOnUiThread {
            val insets = WindowInsets.Builder()
                .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, keyboardHeight))
                .setVisible(WindowInsets.Type.ime(), true).build()
            dialog.window!!.decorView.dispatchApplyWindowInsets(insets)
        }
        compose.waitForIdle()
        val viewport = compose.onNodeWithTag("pw_editor_viewport").fetchSemanticsNode().boundsInRoot
        val username = compose.onNodeWithTag("pw_user_input").fetchSemanticsNode().boundsInRoot
        assertTrue("The editor viewport must shrink for the keyboard", viewport.height < before.height)
        assertTrue("The focused username must stay visible", username.top >= viewport.top && username.bottom <= viewport.bottom)
        compose.onNodeWithTag("pw_secret_input").performScrollTo().performClick()
        compose.onNodeWithTag("pw_secret_input").performTextInput("secret")
        val password = compose.onNodeWithTag("pw_secret_input").fetchSemanticsNode().boundsInRoot
        assertTrue("The focused password must stay visible", password.top >= viewport.top && password.bottom <= viewport.bottom)
        compose.runOnUiThread {
            val larger = WindowInsets.Builder()
                .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, keyboardHeight + 60))
                .setVisible(WindowInsets.Type.ime(), true).build()
            dialog.window!!.decorView.dispatchApplyWindowInsets(larger)
        }
        compose.waitForIdle()
        val smallerViewport = compose.onNodeWithTag("pw_editor_viewport").fetchSemanticsNode().boundsInRoot
        val movedPassword = compose.onNodeWithTag("pw_secret_input").fetchSemanticsNode().boundsInRoot
        assertTrue("The editor must follow keyboard height changes", smallerViewport.height < viewport.height)
        assertTrue("The password must remain visible after the keyboard grows",
            movedPassword.top >= smallerViewport.top && movedPassword.bottom <= smallerViewport.bottom)
        compose.onNodeWithTag("pw_save_button").performClick()
        compose.runOnIdle { assertEquals("alice", savedUsername); assertEquals("secret", savedPassword) }
    }

    @Test fun arabicAccountEditorKeepsPasswordVisibleWhenKeyboardAppears() {
        var savedId = -1L
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                MaterialTheme {
                    PasswordManagerScreen(isAr = true, entries = entries,
                        onSaveEntry = { id, _, _, _, _, _ -> savedId = id }, onDeleteEntry = {})
                }
            }
        }
        compose.onNodeWithTag("password_card_2").performClick()
        compose.onNodeWithText("تعديل").performClick()
        compose.onNodeWithTag("pw_secret_input").performScrollTo().performClick()
        val dialog = checkNotNull(ShadowDialog.getLatestDialog())
        val keyboardHeight = (260 * ApplicationProvider.getApplicationContext<Context>().resources.displayMetrics.density).toInt()
        compose.runOnUiThread {
            val insets = WindowInsets.Builder()
                .setInsets(WindowInsets.Type.ime(), Insets.of(0, 0, 0, keyboardHeight))
                .setVisible(WindowInsets.Type.ime(), true).build()
            dialog.window!!.decorView.dispatchApplyWindowInsets(insets)
        }
        compose.waitForIdle()
        val viewport = compose.onNodeWithTag("pw_editor_viewport").fetchSemanticsNode().boundsInRoot
        val field = compose.onNodeWithTag("pw_secret_input").fetchSemanticsNode().boundsInRoot
        assertTrue("Password must remain visible in Arabic", field.top >= viewport.top && field.bottom <= viewport.bottom)
        compose.onNodeWithTag("pw_secret_input").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        compose.onNodeWithTag("pw_save_button").performClick()
        compose.runOnIdle { assertEquals(2L, savedId) }
    }

    @Test fun cardsAreTwoColumnsInBothDirectionsAndNeverShowSecrets() {
        var isAr by mutableStateOf(false)
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                MaterialTheme(colorScheme = darkColorScheme()) {
                    Box(Modifier.width(320.dp).height(600.dp)) {
                        PasswordManagerScreen(isAr = isAr, entries = entries,
                            onSaveEntry = { _, _, _, _, _, _ -> }, onDeleteEntry = {})
                    }
                }
            }
        }
        fun checkGrid(rtl: Boolean) {
            val first = compose.onNodeWithTag("password_card_1").fetchSemanticsNode().boundsInRoot
            val second = compose.onNodeWithTag("password_card_2").fetchSemanticsNode().boundsInRoot
            val third = compose.onNodeWithTag("password_card_3").fetchSemanticsNode().boundsInRoot
            assertEquals(first.top, second.top, 1f)
            assertTrue(third.top > first.top)
            assertTrue(if (rtl) first.left > second.left else first.left < second.left)
            compose.onNodeWithText("secret-alpha").assertDoesNotExist()
        }
        checkGrid(false)
        compose.runOnIdle { isAr = true }
        checkGrid(true)
    }

    @Test fun cardActionsAndSearchStillOperateOnTheCorrectAccount() {
        var savedId = -1L
        var deletedId = -1L
        compose.setContent {
            MaterialTheme {
                PasswordManagerScreen(isAr = false, entries = entries,
                    onSaveEntry = { id, _, _, _, _, _ -> savedId = id }, onDeleteEntry = { deletedId = it })
            }
        }
        compose.onNodeWithTag("password_card_2").performClick()
        compose.onNodeWithContentDescription("Copy username").performClick()
        val clipboard = ApplicationProvider.getApplicationContext<Context>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        assertEquals("bob", clipboard.primaryClip?.getItemAt(0)?.text.toString())
        compose.onNodeWithContentDescription("Copy password").performClick()
        assertEquals("secret-beta", clipboard.primaryClip?.getItemAt(0)?.text.toString())
        compose.onNodeWithText("Edit").performClick()
        compose.onNodeWithTag("pw_save_button").performClick()
        compose.runOnIdle { assertEquals(2L, savedId) }
        compose.onNodeWithTag("password_search").performTextInput("work account")
        compose.onNodeWithTag("password_card_1").assertDoesNotExist()
        compose.onNodeWithTag("password_card_2").performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.runOnIdle { assertEquals(2L, deletedId) }
    }

    @Test fun revealedPasswordRemainsMarkedPrivateToAccessibility() {
        compose.setContent {
            MaterialTheme {
                PasswordManagerScreen(isAr = false, entries = entries,
                    onSaveEntry = { _, _, _, _, _, _ -> }, onDeleteEntry = {})
            }
        }
        val password = SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)
        compose.onNodeWithTag("password_card_2").performClick()
        compose.onNodeWithContentDescription("Toggle visibility").performClick()
        compose.onNodeWithTag("vault_secret_container").assert(password)
        compose.onNodeWithText("Edit").performClick()
        compose.onNodeWithContentDescription("Show password").performClick()
        compose.onNodeWithTag("pw_secret_input").assert(password)
    }

    @Test fun lockSettingsOpenInBoundedDismissibleDialog() {
        compose.setContent {
            MaterialTheme {
                PasswordManagerScreen(isAr = false, entries = entries,
                    lockSettings = { VaultLockSetting(VaultLock(false), false, 60, {}, { _, _ -> }) },
                    onSaveEntry = { _, _, _, _, _, _ -> }, onDeleteEntry = {})
            }
        }
        compose.onNodeWithTag("vault_settings_dialog").assertDoesNotExist()
        compose.onNodeWithContentDescription("Vault lock settings").performClick()
        val dialog = compose.onNodeWithTag("vault_settings_dialog").fetchSemanticsNode().boundsInRoot
        val grid = compose.onNodeWithTag("password_grid").fetchSemanticsNode().boundsInRoot
        assertTrue("Settings should fit within the available width", dialog.width <= grid.width)
        assertTrue("Settings should fit within the available height", dialog.height <= grid.height)
        compose.onNodeWithText("Enable vault lock").performClick()
        compose.onNodeWithText("Password").performClick()
        compose.onNodeWithText("Enter at least 8 characters").assertExists()
        compose.onNodeWithTag("vault_settings_close").performClick()
        compose.onNodeWithTag("vault_settings_dialog").assertDoesNotExist()
    }

    @Test fun selectedServiceSuggestsUrlAndPreservesManualChanges() {
        var savedUrl = ""
        var savedBrand = PasswordServiceBrand.CUSTOM
        compose.setContent {
            MaterialTheme {
                PasswordManagerScreen(isAr = false, entries = emptyList(),
                    onSaveEntry = { _, _, url, _, _, brand -> savedUrl = url; savedBrand = brand },
                    onDeleteEntry = {})
            }
        }
        compose.onNodeWithTag("add_password_button").performClick()
        compose.onNodeWithTag("pw_brand_google").performScrollTo().performClick()
        compose.onNodeWithTag("pw_url_input").performScrollTo().assertTextContains("https://accounts.google.com")
        compose.onNodeWithTag("pw_brand_instagram").performScrollTo().performClick()
        compose.onNodeWithTag("pw_url_input").performScrollTo().assertTextContains("https://www.instagram.com")
        compose.onNodeWithTag("pw_url_input").performTextReplacement("https://example.org/custom")
        compose.onNodeWithTag("pw_brand_whatsapp").performScrollTo().performClick()
        compose.onNodeWithTag("pw_url_input").performScrollTo().assertTextContains("https://example.org/custom")
        compose.onNodeWithTag("pw_user_input").performScrollTo().performTextInput("alice")
        compose.onNodeWithTag("pw_secret_input").performScrollTo().performTextInput("secret")
        compose.onNodeWithTag("pw_save_button").performClick()
        compose.runOnIdle {
            assertEquals("https://example.org/custom", savedUrl)
            assertEquals(PasswordServiceBrand.WHATSAPP, savedBrand)
        }
    }

    @Test fun editingExistingAccountDoesNotReplaceItsUrlWhenChoosingAnIcon() {
        compose.setContent {
            MaterialTheme {
                PasswordManagerScreen(isAr = false, entries = entries,
                    onSaveEntry = { _, _, _, _, _, _ -> }, onDeleteEntry = {})
            }
        }
        compose.onNodeWithTag("password_card_1").performClick()
        compose.onNodeWithText("Edit").performClick()
        compose.onNodeWithTag("pw_brand_google").performScrollTo().performClick()
        compose.onNodeWithTag("pw_url_input").performScrollTo().assertTextContains("alpha.example")
    }

    @Test fun knownServicesHaveDistinctIdsAndHttpsDefaults() {
        val services = PasswordServiceBrand.entries.filter { it != PasswordServiceBrand.CUSTOM && it != PasswordServiceBrand.BANK }
        assertEquals(services.size, services.map { it.id }.toSet().size)
        services.forEach { brand ->
            assertTrue("Missing HTTPS URL for $brand", brand.defaultUrl.startsWith("https://"))
            assertEquals(brand, PasswordServiceBrand.fromId(brand.id))
        }
        assertEquals(PasswordServiceBrand.WHATSAPP, PasswordServiceBrand.detectFrom("", "https://web.whatsapp.com"))
        assertEquals(PasswordServiceBrand.TIKTOK, PasswordServiceBrand.detectFrom("TikTok", ""))
        assertEquals(PasswordServiceBrand.CUSTOM, PasswordServiceBrand.fromId("unknown"))
    }
}

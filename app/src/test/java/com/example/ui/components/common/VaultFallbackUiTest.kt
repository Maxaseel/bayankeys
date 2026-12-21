package com.example.ui.components.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.screens.PasswordManagerScreen
import com.example.util.LocalVaultCredential
import com.example.util.VaultLock
import com.example.util.VaultMethod
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class VaultFallbackUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun backupPasswordUnlocksBiometricVaultAndHidesInlineKeys() {
        val verifier = runBlocking { LocalVaultCredential.create(VaultMethod.PASSWORD, "12345678") }
        compose.setContent {
            MaterialTheme {
                VaultAccess(VaultLock(true, "BIOMETRIC:$verifier"), false, 60, {}) {
                    Text("Password cards")
                }
            }
        }
        compose.onNodeWithContentDescription("Close").assertIsDisplayed()
        compose.onNodeWithText("Or enter the backup password").assertIsDisplayed()
        compose.onNodeWithText("Password cards").assertDoesNotExist()
        compose.onNodeWithText("123").performClick()
        "12345678".forEach { compose.onNodeWithText(it.toString()).performClick() }
        compose.onNodeWithText("Confirm").performClick()
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithText("Password cards").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Password cards").assertIsDisplayed()
        compose.onNodeWithText("Or enter the backup password").assertDoesNotExist()
    }

    @Test fun passwordManagerCanShowLockSetupInsideItsScrollingList() {
        showPasswordManager(VaultLock(false))
        compose.onNodeWithTag("vault_settings_button").performClick()
        compose.onNodeWithText("Enable vault lock").performClick()
        compose.onNodeWithText("Password").performClick()
        compose.onNodeWithText("Enter at least 8 characters").assertIsDisplayed()
        compose.onNodeWithText("Confirm").performScrollTo().assertIsDisplayed()
    }

    @Test fun passwordManagerCanShowVerificationInsideItsScrollingList() {
        val verifier = runBlocking { LocalVaultCredential.create(VaultMethod.PASSWORD, "12345678") }
        showPasswordManager(VaultLock(true, "BIOMETRIC:$verifier"))
        compose.onNodeWithTag("vault_settings_button").performClick()
        compose.onNodeWithText("Change backup password").performClick()
        compose.onNodeWithText("Or enter the backup password").assertIsDisplayed()
        compose.onNodeWithText("Confirm").performScrollTo().assertIsDisplayed()
    }

    private fun showPasswordManager(lock: VaultLock) {
        compose.setContent {
            MaterialTheme {
                PasswordManagerScreen(
                    isAr = false,
                    entries = emptyList(),
                    lockSettings = { VaultLockSetting(lock, false, 60, {}, { _, _ -> }) },
                    onSaveEntry = { _, _, _, _, _, _ -> },
                    onDeleteEntry = {}
                )
            }
        }
    }

    @Test fun fallbackSetupRequiresConfirmation() {
        var saved = ""
        compose.setContent {
            MaterialTheme {
                VaultSetup(false, {}, initialMethod = VaultMethod.PASSWORD, isBiometricFallback = true) {
                    saved = it
                }
            }
        }
        compose.onNodeWithText("123").performClick()
        "12345678".forEach { compose.onNodeWithText(it.toString()).performClick() }
        compose.onNodeWithText("Confirm").performClick()
        assertEquals("", saved)
        compose.onNodeWithText("Enter again to confirm").assertIsDisplayed()
        "12345678".forEach { compose.onNodeWithText(it.toString()).performClick() }
        compose.onNodeWithText("Confirm").performClick()
        compose.waitUntil(timeoutMillis = 20_000) { saved.isNotEmpty() }
        assertEquals(VaultMethod.PASSWORD, VaultLock(true, saved).method)
    }
}

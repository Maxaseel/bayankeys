package com.example.ui.components.common

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.ui.screens.PasswordManagerScreen
import com.example.data.local.SettingsRepository
import com.example.util.LocalVaultCredential
import com.example.util.VaultLock
import com.example.util.VaultMethod
import com.example.util.VaultSession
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

    @Test fun freshInstallOpensWithoutAChallengeAndEnabledLockStillRequiresIt() {
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext())
        val defaultLock = settings.vaultLockFromPreferences(emptyPreferences())
        assertEquals(VaultLock(false, null), defaultLock)

        var lock by mutableStateOf<VaultLock?>(null)
        compose.setContent {
            MaterialTheme {
                VaultAccess(lock, false, 60, {}) { Text("Password cards") }
            }
        }
        compose.onNodeWithText("Loading vault settings…").assertIsDisplayed()
        compose.onNodeWithText("Password vault is locked").assertDoesNotExist()
        compose.onNodeWithText("Password cards").assertDoesNotExist()

        compose.runOnIdle { lock = defaultLock }
        compose.onNodeWithText("Password cards").assertIsDisplayed()
        compose.onNodeWithText("Password vault is locked").assertDoesNotExist()

        val enabledLock = settings.vaultLockFromPreferences(preferencesOf(booleanPreferencesKey("vault_lock") to true))
        compose.runOnIdle { lock = enabledLock }
        compose.onNodeWithText("Password vault is locked").assertIsDisplayed()
        compose.onNodeWithText("Password cards").assertDoesNotExist()
    }

    @Test fun durationPickerListsAndSavesRequestedOptions() {
        var duration by mutableStateOf(60)
        compose.setContent {
            MaterialTheme { VaultLockSetting(VaultLock(true, "test"), false, duration, { duration = it }, { _, _ -> }) }
        }
        compose.onNodeWithText("Unlock duration: 1 minute").performClick()
        for (label in listOf("Lock immediately", "1 minute", "5 minutes", "15 minutes", "30 minutes", "1 hour", "Until screen off")) {
            compose.onNodeWithText(label).assertExists()
        }
        compose.onNodeWithText("Until screen off").performClick()
        compose.runOnIdle { assertEquals(-1, duration) }
        compose.onNodeWithText("Unlock duration: Until screen off").performClick()
        compose.onNodeWithText("Lock immediately").performClick()
        compose.runOnIdle { assertEquals(0, duration) }
    }

    @Test fun returningToTheVaultHonorsTimeAwayAndScreenLock() {
        var time = 10_000L
        var showing by mutableStateOf(true)
        val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Unconfined)
        val session = VaultSession(scope) { time }
        val lock = VaultLock(true, "test")
        try {
            compose.setContent {
                MaterialTheme {
                    if (showing) VaultAccess(lock, false, 60, {}, session = session) { Text("Vault content") }
                    else Text("Other screen")
                }
            }
            compose.waitForIdle()
            compose.runOnIdle { session.approve() }
            compose.onNodeWithText("Vault content").assertIsDisplayed()
            compose.runOnIdle { time += 500_000 }
            compose.onNodeWithText("Vault content").assertIsDisplayed()
            compose.runOnIdle { showing = false }
            compose.waitForIdle()
            compose.runOnIdle { time += 59_999; showing = true }
            compose.onNodeWithText("Vault content").assertIsDisplayed()
            compose.runOnIdle { showing = false }
            compose.waitForIdle()
            compose.runOnIdle { time += 60_000; showing = true }
            compose.onNodeWithText("Password vault is locked").assertIsDisplayed()
            compose.runOnIdle { session.approve(); session.screenOff() }
            compose.onNodeWithText("Password vault is locked").assertIsDisplayed()
        } finally { scope.coroutineContext[kotlinx.coroutines.Job]?.cancel() }
    }

    @Test fun keyboardChallengeShowsLoadingWhileLockSettingsAreUnknown() {
        compose.setContent {
            MaterialTheme { VaultChallenge(null, false, {}, onApproved = {}) }
        }
        compose.onNodeWithText("Loading vault settings…").assertIsDisplayed()
        compose.onNodeWithText("Password vault is locked").assertDoesNotExist()
        compose.onNodeWithText("Unlock with device screen lock").assertDoesNotExist()
    }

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
        compose.onNodeWithText("Confirm").assertDoesNotExist()
        compose.onNodeWithContentDescription("Enter").performClick()
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithText("Password cards").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Password cards").assertIsDisplayed()
        compose.onNodeWithText("Or enter the backup password").assertDoesNotExist()
    }

    @Test fun recoveryCodeRequiresVerificationWithoutDeviceLock() {
        val code = "1234567812345678"
        val lock = runBlocking {
            val pattern = LocalVaultCredential.create(VaultMethod.PATTERN, "123654")
            val recovery = LocalVaultCredential.create(VaultMethod.PASSWORD, code)
            VaultLock(true, "$pattern|$recovery").also {
                org.junit.Assert.assertTrue(LocalVaultCredential.verify(it, "123654"))
            }
        }
        var recovered by androidx.compose.runtime.mutableStateOf(false)
        compose.setContent {
            MaterialTheme {
                VaultChallenge(lock, false, {}, onRecovered = { recovered = true },
                    onApproved = { error("Recovery should require setting a new lock") })
                if (recovered) Text("Ready to reset")
            }
        }
        val left = compose.onNodeWithContentDescription("Dot 1").fetchSemanticsNode().boundsInRoot
        val right = compose.onNodeWithContentDescription("Dot 3").fetchSemanticsNode().boundsInRoot
        org.junit.Assert.assertTrue(right.center.x - left.center.x > left.width)
        compose.onNodeWithText("Forgot your pattern or password?").performClick()
        "1111111111111111".forEach { compose.onNodeWithText(it.toString()).performClick() }
        compose.onNodeWithText("Confirm").assertDoesNotExist()
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithText("Could not verify. Check your entry or wait briefly and try again.")
                .fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("Ready to reset").assertDoesNotExist()
        code.forEach { compose.onNodeWithText(it.toString()).performClick() }
        compose.onNodeWithText("Confirm").assertDoesNotExist()
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithText("Ready to reset").fetchSemanticsNodes().isNotEmpty()
        }
    }

    @Test
    @Config(sdk = [25, 33, 35])
    fun fourDotPatternUnlocksTheVault() {
        val pattern = runBlocking { LocalVaultCredential.create(VaultMethod.PATTERN, "1236") }
        compose.setContent {
            MaterialTheme {
                VaultAccess(VaultLock(true, pattern), false, 60, {}) { Text("Unlocked accounts") }
            }
        }
        val origin = compose.onRoot().fetchSemanticsNode().boundsInRoot.topLeft
        val points = listOf(1, 2, 3, 6).map {
            compose.onNodeWithContentDescription("Dot $it").fetchSemanticsNode().boundsInRoot.center - origin
        }
        compose.onRoot().performTouchInput {
            down(points[0])
            points.drop(1).forEach { moveTo(it, delayMillis = 50L) }
            up()
        }
        compose.onNodeWithText("Confirm").assertDoesNotExist()
        val error = "Could not verify. Check your entry or wait briefly and try again."
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithText("Unlocked accounts").fetchSemanticsNodes().isNotEmpty() ||
                compose.onAllNodesWithText(error).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(error).assertDoesNotExist()
        compose.onNodeWithText("Unlocked accounts").assertIsDisplayed()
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
        compose.onNodeWithText("Change lock method").performClick()
        compose.onNodeWithText("Or enter the backup password").assertIsDisplayed()
        compose.onNodeWithContentDescription("Enter").performScrollTo().assertIsDisplayed()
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

    @Test fun setupOmitsBiometricsAndRequiresConfirmation() {
        var saved = ""
        compose.setContent {
            MaterialTheme {
                VaultSetup(false, {}) {
                    saved = it
                }
            }
        }
        compose.onNodeWithText("Biometrics").assertDoesNotExist()
        compose.onNodeWithText("Password").performClick()
        compose.onNodeWithText("123").performClick()
        "12345678".forEach { compose.onNodeWithText(it.toString()).performClick() }
        compose.onNodeWithText("Confirm").performClick()
        assertEquals("", saved)
        compose.onNodeWithText("Enter again to confirm").assertIsDisplayed()
        "12345678".forEach { compose.onNodeWithText(it.toString()).performClick() }
        compose.onNodeWithText("Confirm").performClick()
        compose.waitUntil(timeoutMillis = 20_000) {
            compose.onAllNodesWithText("Vault recovery code").fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals("", saved)
        compose.onNodeWithText("I saved the code — enable lock").performScrollTo().performClick()
        compose.waitUntil(timeoutMillis = 20_000) { saved.isNotEmpty() }
        org.junit.Assert.assertNotNull(VaultLock(true, saved).recoveryCredential)
        assertEquals(VaultMethod.PASSWORD, VaultLock(true, saved).method)
    }
}

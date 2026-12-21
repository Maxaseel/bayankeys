package com.example.ime

import org.junit.Assert.assertEquals
import org.junit.Test

class VaultReturnTest {
    @Test
    fun elapsedTimeRatherThanInsertionOrReopeningControlsRelock() {
        val openedAt = 13_000L
        assertEquals(30_000L, vaultRemainingMillis(openedAt, openedAt, 30))
        assertEquals(7_000L, vaultRemainingMillis(openedAt, 36_000L, 30))
        assertEquals(0L, vaultRemainingMillis(openedAt, 43_000L, 30))
        assertEquals(97_000L, vaultRemainingMillis(openedAt, 36_000L, 120))
    }

    @Test
    fun approvedRequestRestoresHiddenKeyboardBeforeOpeningVault() {
        assertEquals(VaultReturnAction.SHOW_KEYBOARD,
            vaultReturnAction(approved = true, expired = false, originalEditor = true, keyboardVisible = false))
        assertEquals(VaultReturnAction.OPEN_VAULT,
            vaultReturnAction(approved = true, expired = false, originalEditor = true, keyboardVisible = true))
    }

    @Test
    fun approvalDoesNotRestoreTheKeyboardInAnotherEditor() {
        for (visible in listOf(false, true)) {
            assertEquals(VaultReturnAction.WAIT,
                vaultReturnAction(approved = true, expired = false, originalEditor = false, keyboardVisible = visible))
        }
    }

    @Test
    fun pendingOrExpiredRequestCannotRestoreVault() {
        assertEquals(VaultReturnAction.WAIT,
            vaultReturnAction(approved = false, expired = false, originalEditor = true, keyboardVisible = false))
        assertEquals(VaultReturnAction.EXPIRE,
            vaultReturnAction(approved = true, expired = true, originalEditor = true, keyboardVisible = true))
    }
}

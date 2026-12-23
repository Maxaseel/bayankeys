package com.example.ime

import org.junit.Assert.assertEquals
import org.junit.Test

class VaultReturnTest {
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

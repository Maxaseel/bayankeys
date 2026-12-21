package com.example.ime

internal enum class VaultReturnAction { WAIT, EXPIRE, SHOW_KEYBOARD, OPEN_VAULT }

internal fun vaultReturnAction(
    approved: Boolean,
    expired: Boolean,
    originalEditor: Boolean,
    keyboardVisible: Boolean
): VaultReturnAction = when {
    !approved -> VaultReturnAction.WAIT
    expired -> VaultReturnAction.EXPIRE
    !originalEditor -> VaultReturnAction.WAIT
    !keyboardVisible -> VaultReturnAction.SHOW_KEYBOARD
    else -> VaultReturnAction.OPEN_VAULT
}

internal fun vaultRemainingMillis(openedAt: Long, now: Long, durationSeconds: Int): Long =
    (durationSeconds * 1_000L - (now - openedAt)).coerceAtLeast(0L)

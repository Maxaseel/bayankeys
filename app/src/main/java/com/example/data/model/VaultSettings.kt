package com.example.data.model

internal const val VAULT_LOCK_IMMEDIATELY = 0
internal const val VAULT_UNTIL_SCREEN_OFF = -1
internal val VAULT_UNLOCK_DURATIONS = listOf(VAULT_LOCK_IMMEDIATELY, 60, 300, 900, 1800, 3600, VAULT_UNTIL_SCREEN_OFF)

// Older choices must not silently extend the time left unlocked.
internal fun normalizeVaultDuration(seconds: Int?): Int = when (seconds) {
    30 -> VAULT_LOCK_IMMEDIATELY
    120 -> 60
    in VAULT_UNLOCK_DURATIONS -> seconds!!
    else -> 60
}

internal fun vaultDurationLabel(seconds: Int, isAr: Boolean): String = when (seconds) {
    VAULT_LOCK_IMMEDIATELY -> if (isAr) "القفل فورًا" else "Lock immediately"
    60 -> if (isAr) "دقيقة واحدة" else "1 minute"
    300 -> if (isAr) "٥ دقائق" else "5 minutes"
    900 -> if (isAr) "١٥ دقيقة" else "15 minutes"
    1800 -> if (isAr) "٣٠ دقيقة" else "30 minutes"
    3600 -> if (isAr) "ساعة واحدة" else "1 hour"
    VAULT_UNTIL_SCREEN_OFF -> if (isAr) "حتى إطفاء الشاشة" else "Until screen off"
    else -> vaultDurationLabel(normalizeVaultDuration(seconds), isAr)
}

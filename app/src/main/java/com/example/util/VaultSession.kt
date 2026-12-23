package com.example.util

import android.os.SystemClock
import com.example.data.model.VAULT_LOCK_IMMEDIATELY
import com.example.data.model.VAULT_UNTIL_SCREEN_OFF
import com.example.data.model.normalizeVaultDuration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** In-memory authorization. The timeout starts once the vault is no longer visible. */
internal class VaultSession(
    private val scope: CoroutineScope,
    private val now: () -> Long = SystemClock::elapsedRealtime
) {
    private val unlockedState = MutableStateFlow(false)
    val unlocked = unlockedState.asStateFlow()
    private val generationState = MutableStateFlow(0L)
    val generation = generationState.asStateFlow()
    private var screenAvailable = true
    private var restoreActive = false
    private var active = false
    private var leftAt: Long? = null
    private var timeout: Job? = null
    private var duration = 60
    private var credential: VaultLock? = null

    fun matches(lock: VaultLock?): Boolean = lock != null && lock == credential

    fun bind(newLock: VaultLock?) {
        if (credential != newLock) {
            generationState.value += 1
            lock()
            credential = newLock
        }
    }

    fun setDuration(value: Int) {
        duration = normalizeVaultDuration(value)
        if (!active && unlockedState.value) schedule()
    }

    fun enter() {
        if (!screenAvailable) { restoreActive = true; return }
        if (active) return
        if (leftAt != null && duration != VAULT_UNTIL_SCREEN_OFF && remaining() <= 0L) lock()
        timeout?.cancel()
        timeout = null
        leftAt = null
        active = true
    }

    fun leave() {
        if (!screenAvailable) { restoreActive = false; return }
        if (!active) return
        active = false
        if (!unlockedState.value) return
        leftAt = now()
        schedule()
    }

    fun approve() {
        if (!active || !screenAvailable) return
        timeout?.cancel()
        timeout = null
        leftAt = null
        unlockedState.value = true
    }

    fun screenOff() {
        if (!screenAvailable) return
        generationState.value += 1
        screenAvailable = false
        restoreActive = active
        active = false
        lock()
    }

    fun screenOn() {
        screenAvailable = true
        if (restoreActive) active = true
        restoreActive = false
    }

    fun lock() {
        timeout?.cancel()
        timeout = null
        leftAt = null
        unlockedState.value = false
    }

    private fun remaining(): Long = (duration * 1000L - (now() - (leftAt ?: now())).coerceAtLeast(0L)).coerceAtLeast(0L)

    private fun schedule() {
        timeout?.cancel()
        timeout = null
        if (duration == VAULT_UNTIL_SCREEN_OFF) return
        if (duration == VAULT_LOCK_IMMEDIATELY || remaining() == 0L) {
            lock()
        } else {
            val delayMillis = remaining()
            timeout = scope.launch {
                delay(delayMillis)
                if (!active && leftAt != null && remaining() == 0L) lock()
                else if (!active && leftAt != null) schedule()
            }
        }
    }
}

package com.example.util

import com.example.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.*
import org.junit.Test

class VaultSessionTest {
    private val credential = VaultLock(true, "test-lock")

    @Test fun eachDurationStartsWhenLeavingAndNeverExpiresWhileVisible() {
        for (duration in listOf(0, 60, 300, 900, 1800, 3600, -1)) {
            var time = 10_000L
            val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
            try {
                val session = VaultSession(scope) { time }
                session.bind(credential)
                session.setDuration(duration)
                session.enter()
                session.approve()
                time += 7_200_000
                assertTrue("active $duration", session.unlocked.value)
                session.leave()
                if (duration == 0) {
                    assertFalse(session.unlocked.value)
                } else {
                    time += if (duration == -1) 86_400_000 else duration * 1000L - 1
                    session.enter()
                    assertTrue("before expiry $duration", session.unlocked.value)
                    session.leave()
                    if (duration == -1) {
                        time += 86_400_000
                        session.screenOff()
                        session.enter()
                        session.approve()
                        assertFalse(session.unlocked.value)
                        session.screenOn()
                        session.enter()
                        assertFalse(session.unlocked.value)
                    } else {
                        time += duration * 1000L
                        session.enter()
                        assertFalse("at expiry $duration", session.unlocked.value)
                    }
                }
            } finally { scope.cancel() }
        }
    }

    @Test fun durationChangeAndCredentialChangeCannotExtendOldAuthorization() {
        var time = 1_000L
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val session = VaultSession(scope) { time }
            session.bind(credential)
            session.enter()
            session.approve()
            session.leave()
            time += 61_000
            session.setDuration(60)
            assertFalse(session.unlocked.value)
            session.enter()
            session.approve()
            val beforeChange = session.generation.value
            session.bind(VaultLock(true, "changed-lock"))
            assertEquals(beforeChange + 1, session.generation.value)
            assertFalse(session.unlocked.value)
            assertFalse(session.matches(credential))
            session.bind(credential)
            assertEquals(beforeChange + 2, session.generation.value)
            assertFalse(session.unlocked.value)
            session.leave()
            session.approve()
            assertFalse(session.unlocked.value)
        } finally { scope.cancel() }
    }

    @Test fun screenOffRejectsPendingApprovalsAndInvalidatesTheirGeneration() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val session = VaultSession(scope) { 10L }
            session.bind(credential)
            session.enter()
            session.approve()
            val before = session.generation.value
            session.screenOff()
            assertEquals(before + 1, session.generation.value)
            assertFalse(session.unlocked.value)
            session.enter()
            session.approve()
            assertFalse(session.unlocked.value)
            session.screenOn()
            assertFalse(session.unlocked.value)
            session.approve()
            assertTrue(session.unlocked.value) // Only a new approval may reopen it.
        } finally { scope.cancel() }
    }

    @Test fun resumingBeforeScreenOnAllowsOnlyANewApprovalAfterScreenOn() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val session = VaultSession(scope) { 10L }
            session.bind(credential)
            session.enter()
            session.approve()
            session.screenOff()
            session.leave()
            session.enter() // Lifecycle resumed before the screen-on broadcast.
            session.approve()
            assertFalse(session.unlocked.value)
            session.screenOn()
            assertFalse(session.unlocked.value)
            session.approve()
            assertTrue(session.unlocked.value)
        } finally { scope.cancel() }
    }

    @Test fun oldSavedValuesMapToAChoiceWithoutLongerWait() {
        assertEquals(0, normalizeVaultDuration(30))
        assertEquals(60, normalizeVaultDuration(120))
        assertEquals(60, normalizeVaultDuration(null))
        assertEquals(listOf(0, 60, 300, 900, 1800, 3600, -1), VAULT_UNLOCK_DURATIONS)
    }
}

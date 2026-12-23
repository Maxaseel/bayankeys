package com.example.ime

import com.example.util.LocalVaultCredential
import com.example.util.VaultLock
import com.example.util.VaultMethod
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class LocalVaultCredentialTest {
    @Test fun passwordVerifierUsesRandomSaltAndRejectsWrongPassword() = runBlocking {
        val password = "بيان1234!"
        val first = LocalVaultCredential.create(VaultMethod.PASSWORD, password)
        val second = LocalVaultCredential.create(VaultMethod.PASSWORD, password)
        assertNotEquals(first, second)
        assertFalse(first.contains(password))
        assertFalse(LocalVaultCredential.verify(VaultLock(true, first), "بيان1235!"))
        assertTrue(LocalVaultCredential.verify(VaultLock(true, first), password))
    }

    @Test fun patternRequiresDistinctDotsAndPreservesTheirOrder() = runBlocking {
        assertFalse(LocalVaultCredential.valid(VaultMethod.PATTERN, "1123456"))
        assertFalse(LocalVaultCredential.valid(VaultMethod.PATTERN, "123"))
        assertTrue(LocalVaultCredential.valid(VaultMethod.PATTERN, "1234"))
        assertTrue(LocalVaultCredential.valid(VaultMethod.PATTERN, "12345"))
        val lock = VaultLock(true, LocalVaultCredential.create(VaultMethod.PATTERN, "147852"))
        assertFalse(LocalVaultCredential.verify(lock, "258741"))
        assertTrue(LocalVaultCredential.verify(lock, "147852"))
    }

    @Test fun biometricFallbackRetainsLegacyAndRejectsIncorrectPassword() = runBlocking {
        val password = LocalVaultCredential.create(VaultMethod.PASSWORD, "secure123")
        val biometric = VaultLock(true, "BIOMETRIC:$password")
        assertEquals(VaultMethod.BIOMETRIC, biometric.method)
        assertEquals(password, biometric.biometricFallback)
        assertFalse(LocalVaultCredential.verify(VaultLock(true, biometric.biometricFallback), "incorrect"))
        assertTrue(LocalVaultCredential.verify(VaultLock(true, biometric.biometricFallback), "secure123"))
        assertNull(VaultLock(true, "BIOMETRIC").biometricFallback)
    }

    @Test fun previousDeviceLockIsStillRecognized() {
        assertEquals(VaultMethod.DEVICE, VaultLock(true).method)
    }
}

package com.example.util

import android.os.Build
import android.os.SystemClock
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal enum class VaultMethod { DEVICE, BIOMETRIC, PASSWORD, PATTERN }

internal data class VaultLock(val enabled: Boolean, val encoded: String? = null) {
    val primaryEncoded: String? get() = encoded?.substringBefore('|')
    val recoveryCredential: VaultLock?
        get() = encoded?.substringAfter('|', "")?.takeIf { it.startsWith("PASSWORD:") }
            ?.let { VaultLock(true, it) }

    val method: VaultMethod
        get() = if (encoded == null) VaultMethod.DEVICE
        else VaultMethod.entries.firstOrNull { it.name == encoded.substringBefore(':') } ?: VaultMethod.PASSWORD

    val biometricFallback: String?
        get() = primaryEncoded?.removePrefix("BIOMETRIC:")
            ?.takeIf { method == VaultMethod.BIOMETRIC && it.startsWith("PASSWORD:") }
}

internal object LocalVaultCredential {
    private val gate = Mutex()
    private var failures = 0
    private var retryAfter = 0L

    fun valid(method: VaultMethod, value: String): Boolean = when (method) {
        VaultMethod.PASSWORD -> value.length in 8..64 && value.isNotBlank()
        VaultMethod.PATTERN -> value.length in 6..9 && value.all { it in '1'..'9' } && value.toSet().size == value.length
        else -> false
    }

    suspend fun create(method: VaultMethod, value: String): String = withContext(Dispatchers.Default) {
        require(valid(method, value))
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val modern = Build.VERSION.SDK_INT >= 26
        "${method.name}:${if (modern) 2 else 1}:${encode(salt)}:${encode(derive(value, salt, modern))}"
    }

    fun newRecoveryCode(): String {
        val random = SecureRandom()
        return buildString { repeat(16) { append(random.nextInt(10)) } }
    }

    suspend fun verify(lock: VaultLock, value: String): Boolean = withContext(Dispatchers.Default) {
        gate.withLock {
            if (SystemClock.elapsedRealtime() < retryAfter || !valid(lock.method, value)) return@withLock false
            val match = runCatching {
                val parts = checkNotNull(lock.primaryEncoded).split(':')
                check(parts.size == 4 && parts[1] in listOf("1", "2"))
                val salt = Base64.decode(parts[2], Base64.NO_WRAP)
                val digest = Base64.decode(parts[3], Base64.NO_WRAP)
                check(salt.size == 16 && digest.size == 32)
                MessageDigest.isEqual(digest, derive(value, salt, parts[1] == "2"))
            }.getOrDefault(false)
            if (match) failures = 0
            else if (++failures >= 5) {
                failures = 0
                retryAfter = SystemClock.elapsedRealtime() + 30_000
            }
            match
        }
    }

    private fun encode(data: ByteArray) = Base64.encodeToString(data, Base64.NO_WRAP)

    private fun derive(value: String, salt: ByteArray, modern: Boolean): ByteArray {
        val chars = value.toCharArray()
        val spec = PBEKeySpec(chars, salt, if (modern) 600_000 else 1_400_000, 256)
        chars.fill('\u0000')
        return try {
            SecretKeyFactory.getInstance(if (modern) "PBKDF2WithHmacSHA256" else "PBKDF2WithHmacSHA1")
                .generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

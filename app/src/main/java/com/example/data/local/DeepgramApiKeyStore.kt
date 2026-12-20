package com.example.data.local

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface BackupApiKeyStore {
    fun read(): String?
    fun save(apiKey: String)
    fun delete()
}

/** Stores only an AES-GCM ciphertext and its random IV in private preferences. */
class DeepgramApiKeyStore(context: Context) : BackupApiKeyStore {
    private val prefs = context.applicationContext.getSharedPreferences("deepgram_credentials", Context.MODE_PRIVATE)
    private val alias = "bayan_deepgram_api_key_aes_v1"
    private val lock = Any()

    fun hasKey(): Boolean = prefs.contains(KEY_BLOB)

    @Synchronized
    override fun save(apiKey: String) {
        require(apiKey.isNotBlank()) { "Enter a Deepgram API key." }
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val encrypted = cipher.doFinal(apiKey.trim().toByteArray(Charsets.UTF_8))
            val blob = Base64.encodeToString(cipher.iv, Base64.NO_WRAP) + ":" +
                Base64.encodeToString(encrypted, Base64.NO_WRAP)
            check(prefs.edit().putString(KEY_BLOB, blob).commit()) { "Unable to save the encrypted API key." }
        } catch (e: Exception) {
            throw IllegalStateException("Secure API key storage is unavailable on this device.", e)
        }
    }

    @Synchronized
    override fun read(): String? {
        val blob = prefs.getString(KEY_BLOB, null) ?: return null
        return try {
            val pieces = blob.split(":", limit = 2)
            require(pieces.size == 2)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, Base64.decode(pieces[0], Base64.NO_WRAP)))
            String(cipher.doFinal(Base64.decode(pieces[1], Base64.NO_WRAP)), Charsets.UTF_8)
        } catch (e: Exception) {
            throw IllegalStateException("Unable to unlock the saved API key securely. Save it again.", e)
        }
    }

    @Synchronized
    override fun delete() {
        prefs.edit().remove(KEY_BLOB).apply()
    }

    private fun getOrCreateKey(): SecretKey = synchronized(lock) {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(alias, null) as? SecretKey)?.let { return@synchronized it }
        KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build())
            generateKey()
        }
    }

    private companion object {
        const val KEY_BLOB = "api_key_ciphertext"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

package com.example.util

import android.util.Base64
import org.json.JSONObject
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Portable, password-protected backup envelope. */
object BackupCrypto {
    private const val FORMAT = "bayan-keys-encrypted-backup"
    private const val ITERATIONS = 600_000
    private val aad = "$FORMAT:1".toByteArray(Charsets.UTF_8)

    fun isEncrypted(text: String): Boolean = JSONObject(text).optString("format") == FORMAT

    fun encrypt(plaintext: String, password: String): String {
        require(password.isNotEmpty())
        val random = SecureRandom()
        val salt = ByteArray(16).also(random::nextBytes)
        val iv = ByteArray(12).also(random::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        cipher.updateAAD(aad)
        val ciphertext = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return JSONObject().put("format", FORMAT).put("version", 1)
            .put("salt", encode(salt)).put("iv", encode(iv)).put("ciphertext", encode(ciphertext)).toString()
    }

    fun decrypt(text: String, password: String): String {
        val root = JSONObject(text)
        require(root.getString("format") == FORMAT && root.getInt("version") == 1)
        val salt = decode(root.getString("salt"))
        val iv = decode(root.getString("iv"))
        val ciphertext = decode(root.getString("ciphertext"))
        require(salt.size == 16 && iv.size == 12 && ciphertext.size >= 16)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        cipher.updateAAD(aad)
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, 256)
        return try {
            SecretKeySpec(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private fun encode(bytes: ByteArray) = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(text: String) = Base64.decode(text, Base64.NO_WRAP)
}

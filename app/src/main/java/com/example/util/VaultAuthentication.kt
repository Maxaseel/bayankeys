package com.example.util

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat

internal fun requestVaultAuthentication(
    context: Context,
    arabic: Boolean,
    method: VaultMethod = VaultMethod.DEVICE,
    onResult: (Boolean) -> Unit
): CancellationSignal? {
    if (Build.VERSION.SDK_INT < 28) {
        onResult(false)
        return null
    }
    return try {
        authenticateVault(context, arabic, method, onResult)
    } catch (_: RuntimeException) {
        onResult(false)
        null
    }
}

@RequiresApi(28)
private fun authenticateVault(context: Context, arabic: Boolean, method: VaultMethod, onResult: (Boolean) -> Unit): CancellationSignal {
    val signal = CancellationSignal()
    val executor = ContextCompat.getMainExecutor(context)
    val builder = BiometricPrompt.Builder(context)
        .setTitle(if (arabic) "فتح خزنة كلمات المرور" else "Unlock password vault")
    val deviceCredential = method == VaultMethod.DEVICE && Build.VERSION.SDK_INT >= 30 &&
        context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true
    if (deviceCredential && Build.VERSION.SDK_INT >= 30) {
        builder.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL)
    } else {
        builder.setNegativeButton(if (arabic) "إلغاء" else "Cancel", executor) { _, _ -> onResult(false) }
    }
    builder.build().authenticate(signal, executor, object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
            if (!signal.isCanceled) onResult(true)
        }
        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
            if (!signal.isCanceled) onResult(false)
        }
    })
    return signal
}

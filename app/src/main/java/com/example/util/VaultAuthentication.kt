package com.example.util

import android.app.KeyguardManager
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat

internal fun canUseVaultDeviceCredential(context: Context): Boolean =
    Build.VERSION.SDK_INT >= 30 && context.getSystemService(KeyguardManager::class.java)?.isDeviceSecure == true

internal fun requestVaultDeviceCredential(context: Context, arabic: Boolean, result: (Boolean) -> Unit): CancellationSignal? {
    if (Build.VERSION.SDK_INT < 30 || !canUseVaultDeviceCredential(context)) {
        result(false)
        return null
    }
    return try {
        promptForDeviceCredential(context, arabic, result)
    } catch (_: RuntimeException) {
        result(false)
        null
    }
}

@RequiresApi(30)
private fun promptForDeviceCredential(context: Context, arabic: Boolean, result: (Boolean) -> Unit): CancellationSignal {
    val signal = CancellationSignal()
    BiometricPrompt.Builder(context)
        .setTitle(if (arabic) "التحقق من قفل الجهاز" else "Verify device screen lock")
        .setAllowedAuthenticators(BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        .build()
        .authenticate(signal, ContextCompat.getMainExecutor(context), object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(auth: BiometricPrompt.AuthenticationResult) {
                if (!signal.isCanceled) result(auth.authenticationType == BiometricPrompt.AUTHENTICATION_RESULT_TYPE_DEVICE_CREDENTIAL)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                if (!signal.isCanceled) result(false)
            }
        })
    return signal
}

package com.example.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.CancellationSignal

/** In-process handoff: no authentication result or callback is accepted from an Intent. */
internal object VaultPromptHandoff {
    private var pending: ((Boolean) -> Unit)? = null
    private var activity: VaultPromptActivity? = null

    fun launch(context: Context, method: VaultMethod, result: (Boolean) -> Unit): Boolean {
        if (pending != null) return false
        pending = result
        return try {
            context.startActivity(Intent(context, VaultPromptActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra("method", method.name))
            true
        } catch (_: RuntimeException) {
            pending = null
            false
        }
    }

    fun attach(owner: VaultPromptActivity): Boolean {
        if (pending == null || activity != null) return false
        activity = owner
        return true
    }

    fun complete(owner: VaultPromptActivity, success: Boolean) {
        if (activity !== owner) return
        val callback = pending
        pending = null
        activity = null
        callback?.invoke(success)
    }

    fun cancel() {
        pending = null
        val owner = activity
        activity = null
        owner?.finish()
    }
}

class VaultPromptActivity : Activity() {
    private var signal: CancellationSignal? = null

    private var started = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!VaultPromptHandoff.attach(this)) finish()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || started || isFinishing || isDestroyed) return
        started = true
        val method = if (intent.getStringExtra("method") == VaultMethod.BIOMETRIC.name) VaultMethod.BIOMETRIC else VaultMethod.DEVICE
        signal = requestVaultAuthentication(this, resources.configuration.locales[0].language == "ar", method) {
            VaultPromptHandoff.complete(this, it)
            finish()
        }
    }

    override fun onDestroy() {
        signal?.cancel()
        VaultPromptHandoff.complete(this, false)
        super.onDestroy()
    }
}

package com.example.bubble

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.ResultReceiver
import android.speech.RecognizerIntent

/** Invisible host for system pickers, which require an Activity result callback. */
@Suppress("DEPRECATION")
class LensInputActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        if (state != null) return
        val picker = if (intent.getBooleanExtra("voice", false)) {
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, intent.getStringExtra("language"))
        } else Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
        try {
            startActivityForResult(picker, 1)
        } catch (_: Exception) {
            deliverUnavailable()
        }
    }

    private fun deliverUnavailable() {
        intent.getParcelableExtra<ResultReceiver>("receiver")?.send(1, null)
        finish()
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val result = Bundle()
        if (resultCode == RESULT_OK) {
            if (intent.getBooleanExtra("voice", false)) {
                result.putString("text", data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull())
            } else data?.data?.takeIf { it.scheme == "content" }?.let { uri ->
                runCatching { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                result.putParcelable("uri", uri)
            }
        }
        intent.getParcelableExtra<ResultReceiver>("receiver")?.send(resultCode, result)
        finish()
    }
}

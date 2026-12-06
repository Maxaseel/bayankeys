package com.example.data.local

import android.content.Context

data class TranscriptionSettings(
    val languageCode: String? = null,
    val smartFormatEnabled: Boolean = true,
    val punctuateEnabled: Boolean = true,
    val paragraphsEnabled: Boolean = true
)

/** Persists non-secret transcription preferences; credentials belong in DeepgramApiKeyStore. */
class TranscriptionSettingsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("transcription_settings", Context.MODE_PRIVATE)

    fun read(): TranscriptionSettings = TranscriptionSettings(
        languageCode = prefs.getString(KEY_LANGUAGE, null)?.takeIf { it.isNotBlank() },
        smartFormatEnabled = prefs.getBoolean(KEY_SMART_FORMAT, true),
        punctuateEnabled = prefs.getBoolean(KEY_PUNCTUATE, true),
        paragraphsEnabled = prefs.getBoolean(KEY_PARAGRAPHS, true)
    )

    fun setLanguage(value: String?) { prefs.edit().putString(KEY_LANGUAGE, value).apply() }
    fun setSmartFormat(value: Boolean) { prefs.edit().putBoolean(KEY_SMART_FORMAT, value).apply() }
    fun setPunctuate(value: Boolean) { prefs.edit().putBoolean(KEY_PUNCTUATE, value).apply() }
    fun setParagraphs(value: Boolean) { prefs.edit().putBoolean(KEY_PARAGRAPHS, value).apply() }

    private companion object {
        const val KEY_LANGUAGE = "language_code"
        const val KEY_SMART_FORMAT = "smart_format"
        const val KEY_PUNCTUATE = "punctuate"
        const val KEY_PARAGRAPHS = "paragraphs"
    }
}

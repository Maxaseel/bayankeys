package com.example.data.local

import android.app.Application
import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.AiProviderType
import com.example.data.model.TargetTranslateLanguage
import com.example.data.model.TranslationProviderType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SettingsRestoreTest {
    private lateinit var context: Context

    @Before
    fun resetPreferences() {
        context = ApplicationProvider.getApplicationContext()
        clearPreferences()
    }

    @After
    fun clearPreferences() {
        runBlocking { context.bayanDataStore.edit { it.clear() } }
    }

    private fun settings() = SettingsRepository(context)

    private fun backup(vararg values: Pair<String, String>) = JSONArray().apply {
        for ((name, value) in values) {
            put(JSONObject().put("name", name).put("type", "string").put("value", value))
        }
    }

    @Test
    fun `changing the keyboard endpoint clears its key and the key inherited by chat`() = runBlocking {
        val settings = settings()
        settings.updateAiCredentials(AiProviderType.CUSTOM, "keyboard-key", "model", "https://ai.example/v1")
        assertEquals("keyboard-key", settings.chatAiConfigFlow.first().aiApiKey)

        settings.importSettingsJson(backup("ai_custom_base_url" to "https://restored.example/v1"))

        val ai = settings.aiConfigFlow.first()
        val chat = settings.chatAiConfigFlow.first()
        assertEquals("https://restored.example/v1", ai.aiCustomBaseUrl)
        assertEquals(ai.aiCustomBaseUrl, chat.aiCustomBaseUrl)
        assertEquals("", ai.aiApiKey)
        assertEquals("", chat.aiApiKey)
    }

    @Test
    fun `changing the chat endpoint blocks local chat keys and keyboard fallback`() = runBlocking {
        val settings = settings()
        settings.updateAiCredentials(AiProviderType.CUSTOM, "keyboard-key", "model", "https://ai.example/v1")
        settings.updateChatAiCredentials(AiProviderType.CUSTOM, "chat-key", "model", "https://chat.example/v1")

        settings.importSettingsJson(backup("chat_custom_base_url" to "https://restored.example/v1"))

        val chat = settings.chatAiConfigFlow.first()
        assertEquals("https://restored.example/v1", chat.aiCustomBaseUrl)
        assertEquals("", chat.aiApiKey)
        assertEquals("keyboard-key", settings.aiConfigFlow.first().aiApiKey)
    }

    @Test
    fun `changing translation endpoint or provider clears an omitted key`() = runBlocking {
        val settings = settings()
        val provider = TranslationProviderType.DEEPL
        settings.updateTranslationConfig(provider, "translation-key", provider.defaultEndpoint, TargetTranslateLanguage.ENGLISH)

        settings.importSettingsJson(backup("translation_endpoint" to "https://restored.example/translate"))
        val translated = settings.aiConfigFlow.first()
        assertEquals("https://restored.example/translate", translated.translationEndpoint)
        assertEquals("", translated.translationApiKey)

        settings.updateTranslationConfig(provider, "other-key", "", TargetTranslateLanguage.ENGLISH)
        settings.importSettingsJson(backup("translation_provider" to TranslationProviderType.LIBRE_TRANSLATE.id))
        val switched = settings.aiConfigFlow.first()
        assertEquals(TranslationProviderType.LIBRE_TRANSLATE, switched.translationProvider)
        assertEquals("", switched.translationApiKey)
    }

    @Test
    fun `restore keeps a supplied legacy key and preserves keys for unchanged endpoints`() = runBlocking {
        val settings = settings()
        val aiEndpoint = "https://ai.example/v1"
        val provider = TranslationProviderType.DEEPL
        settings.updateAiCredentials(AiProviderType.CUSTOM, "keyboard-key", "model", aiEndpoint)
        settings.updateChatAiCredentials(AiProviderType.CUSTOM, "old-chat-key", "model", "https://chat.example/v1")
        settings.updateTranslationConfig(provider, "translation-key", provider.defaultEndpoint, TargetTranslateLanguage.ENGLISH)

        settings.importSettingsJson(backup(
            "ai_custom_base_url" to "  $aiEndpoint  ",
            "chat_custom_base_url" to "https://restored.example/v1",
            "chat_ai_key_custom" to "restored-chat-key",
            "translation_endpoint" to ""
        ))

        assertEquals("restored-chat-key", settings.chatAiConfigFlow.first().aiApiKey)
        val ai = settings.aiConfigFlow.first()
        assertEquals("keyboard-key", ai.aiApiKey)
        assertEquals("translation-key", ai.translationApiKey)
    }
}

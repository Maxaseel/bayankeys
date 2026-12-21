package com.example

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import com.example.data.model.AiProviderConfig
import com.example.data.model.AiProviderType
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.TargetTranslateLanguage
import com.example.data.model.TranslationProviderType
import com.example.data.remote.AiTranslationService
import com.example.ime.BayanKeyboardView
import com.example.ime.KeyboardPanel
import com.example.ime.KeyboardUiState
import com.example.ime.translationTargetIsRtl
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetSocketAddress
import java.util.concurrent.atomic.AtomicReference

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class CustomTranslationLanguageTest {
    @get:Rule val compose = createComposeRule()

    @Test fun createAndSelectLanguageUsingInlineKeyboard() {
        var state by mutableStateOf(KeyboardUiState(panel = KeyboardPanel.TRANSLATE_TARGET))
        var selected: TargetTranslateLanguage? = null
        compose.setContent {
            MaterialTheme {
                BayanKeyboardView(
                    state = state, themeConfig = KeyboardThemeConfig(), sizeConfig = KeyboardSizeConfig(),
                    clipboardItems = emptyList(), isPreviewMode = false,
                    onKeyText = {}, onBackspace = {}, onShiftToggle = {}, onSymbolsToggle = {},
                    onSwitchLanguage = {}, onEnter = {}, onSuggestionClick = {}, onProofreadClick = {},
                    onTranslateClick = {}, onUndoAiClick = {},
                    onSelectTranslateTarget = { selected = it },
                    onAddCustomTranslationLanguage = { language, replacing ->
                        val list = state.customTranslationLanguages
                        state = state.copy(customTranslationLanguages = if (replacing)
                            list.map { if (it.code == language.code) language else it } else list + language)
                    },
                    onPanelChange = {}, onClipboardPaste = {}, onClipboardPinToggle = {},
                    onClipboardDelete = {}, onOpenSettings = {}
                )
            }
        }
        compose.onNodeWithTag("translation_add_custom").performClick()
        compose.onNodeWithTag("custom_language_save").performClick()
        compose.onNodeWithText("Enter both names and an unused code, and choose a country.").assertExists()
        "test".forEach { compose.onNodeWithTag("custom_language_key_$it").performClick() }
        compose.onNodeWithTag("custom_language_name_ar").performClick()
        "كت".forEach { compose.onNodeWithTag("custom_language_key_$it").performClick() }
        compose.onNodeWithTag("custom_language_code").performClick()
        "qaa-001".forEach { compose.onNodeWithTag("custom_language_key_$it").performClick() }
        compose.onNodeWithTag("custom_language_country").performClick()
        compose.onNodeWithTag("custom_country_grid").performScrollToNode(hasTestTag("custom_country_US"))
        compose.onNodeWithTag("custom_country_US").performClick()
        compose.onNodeWithTag("custom_language_save").performClick()
        compose.runOnIdle { assertEquals("qaa-001", state.customTranslationLanguages.single().code); assertEquals(null, selected) }
        compose.runOnIdle { state = state.copy(targetTranslateLang = state.customTranslationLanguages.single()) }
        compose.onNodeWithTag("translation_targets_grid").performScrollToNode(hasTestTag("translation_target_qaa-001"))
        compose.onNode(hasText("كت") and hasAnyAncestor(hasTestTag("translation_target_qaa-001")), useUnmergedTree = true).assertExists()
        compose.onNode(hasText("test") and hasAnyAncestor(hasTestTag("translation_target_qaa-001")), useUnmergedTree = true).assertExists()
        compose.onNode(hasText("🇺🇸") and hasAnyAncestor(hasTestTag("translation_target_qaa-001")), useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("edit_translation_target_qaa-001").performClick()
        compose.onNodeWithTag("custom_language_country").performClick()
        compose.onNodeWithTag("custom_country_grid").performScrollToNode(hasTestTag("custom_country_FR"))
        compose.onNodeWithTag("custom_country_FR").performClick()
        compose.onNodeWithTag("custom_language_save").performClick()
        compose.runOnIdle {
            assertEquals("🇫🇷", state.customTranslationLanguages.single().flagEmoji)
            // Settings and selected-target flows may update in separate frames.
            state = state.copy(targetTranslateLang = state.customTranslationLanguages.single())
        }
        compose.onNodeWithTag("translation_targets_grid").performScrollToNode(hasTestTag("translation_target_qaa-001"))
        compose.onNodeWithTag("translation_target_qaa-001").performClick()
        compose.runOnIdle { assertEquals("test", selected?.labelEn); assertEquals("كت", selected?.labelAr); assertEquals("🇫🇷", selected?.flagEmoji); assertEquals("qaa-001", selected?.code) }
    }

    @Test fun customLanguageResultFollowsTextDirection() {
        val target = requireNotNull(TargetTranslateLanguage.custom("Example", "qaa"))
        assertTrue(translationTargetIsRtl(target, "مرحبا بالعالم"))
        org.junit.Assert.assertFalse(translationTargetIsRtl(target, "Hello world"))
        assertTrue(translationTargetIsRtl(TargetTranslateLanguage.ARABIC, "123"))
    }

    @Test fun sendsCustomCodeToTranslationProviders() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val captured = AtomicReference<String>()
        server.createContext("/translate") { exchange ->
            captured.set(exchange.requestBody.bufferedReader().use { it.readText() })
            val response = """{"data":{"translations":[{"translatedText":"ok"}]},"translations":[{"text":"ok"}],"translatedText":"ok"}""".toByteArray()
            exchange.sendResponseHeaders(200, response.size.toLong())
            exchange.responseBody.use { it.write(response) }
        }
        server.start()
        try {
            val target = requireNotNull(TargetTranslateLanguage.custom("Klingon", "tlh"))
            for ((provider, field, expected) in listOf(
                Triple(TranslationProviderType.GOOGLE_TRANSLATE, "target", "tlh"),
                Triple(TranslationProviderType.DEEPL, "target_lang", "TLH"),
                Triple(TranslationProviderType.LIBRE_TRANSLATE, "target", "tlh")
            )) {
                val config = AiProviderConfig(translationProvider = provider, translationApiKey = "synthetic",
                    translationEndpoint = "http://127.0.0.1:${server.address.port}/translate")
                assertEquals("ok", AiTranslationService().translateText("hello", target, config).getOrThrow())
                assertEquals(expected, JSONObject(captured.get()).getString(field))
            }
        } finally { server.stop(0) }
    }

    @Test fun sendsCustomLanguageNameToAiProvider() = runBlocking {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val captured = AtomicReference<String>()
        server.createContext("/v1/chat/completions") { exchange ->
            captured.set(exchange.requestBody.bufferedReader().use { it.readText() })
            val reply = """{"choices":[{"message":{"content":"ok"}}]}""".toByteArray()
            exchange.sendResponseHeaders(200, reply.size.toLong())
            exchange.responseBody.use { it.write(reply) }
        }
        server.start()
        try {
            val config = AiProviderConfig(aiProvider = AiProviderType.CUSTOM,
                aiCustomBaseUrl = "http://127.0.0.1:${server.address.port}/v1", aiApiKey = "synthetic",
                aiModel = "test-model", translationProvider = TranslationProviderType.USE_AI)
            val target = requireNotNull(TargetTranslateLanguage.custom("Klingon", "tlh"))
            assertEquals("ok", AiTranslationService().translateText("hello", target, config).getOrThrow())
            val prompt = JSONObject(captured.get()).getJSONArray("messages").getJSONObject(0).getString("content")
            assertTrue(prompt.contains("Klingon"))
            assertTrue(prompt.contains("tlh"))
        } finally { server.stop(0) }
    }
}

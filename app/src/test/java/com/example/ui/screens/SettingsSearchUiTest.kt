package com.example.ui.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import com.example.ui.TranscriptionUiState
import com.example.ui.ConnectionTestState
import com.example.ui.FetchedModelsState
import com.example.data.model.AiProviderConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.UserKeyboardTheme
import com.example.data.model.ThemeMode
import com.example.ui.theme.BayanTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SettingsSearchUiTest {
    @get:Rule val compose = createComposeRule()

    @Test fun darkToolCardsKeepTheirActionsAndFollowReadingDirection() {
        var isAr by mutableStateOf(true)
        var opened = 0
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                BayanTheme(themeMode = ThemeMode.DARK) {
                    ExtensionsScreen(
                        isAr = isAr, onOpenAiSettings = { opened++ }, onOpenTheme = {}, onOpenAppAppearance = {},
                        onOpenClipboard = {}, onOpenBackup = {}, onOpenPasswords = {}, onOpenBots = {},
                        onOpenAbout = {}, onOpenTranscription = {}, transcriptionState = TranscriptionUiState(),
                        onSaveAudioApiKey = {}, onTestAudioApiKey = {}, onDeleteAudioApiKey = {},
                        onSetAudioLanguage = {}, onSetAudioSmartFormat = {}, onSetAudioPunctuate = {}, onSetAudioParagraphs = {}
                    )
                }
            }
        }
        for (arabic in listOf(true, false)) {
            compose.runOnIdle { isAr = arabic }
            val icon = compose.onNodeWithTag("extension_icon_Settings & AI", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val label = compose.onNodeWithText(if (arabic) "الإعدادات والذكاء" else "Settings & AI", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertTrue(if (arabic) icon.left >= label.right else icon.right <= label.left)
            compose.onNodeWithTag("extension_card_Settings & AI").performClick()
        }
        compose.runOnIdle { assertEquals(2, opened) }
    }

    @Test fun lightToolCardsKeepTheirLabelsAndActions() {
        var opened = 0
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                BayanTheme(themeMode = ThemeMode.LIGHT) {
                    ExtensionsScreen(
                        isAr = true, onOpenAiSettings = { opened++ }, onOpenTheme = {}, onOpenAppAppearance = {},
                        onOpenClipboard = {}, onOpenBackup = {}, onOpenPasswords = {}, onOpenBots = {},
                        onOpenAbout = {}, onOpenTranscription = {}, transcriptionState = TranscriptionUiState(),
                        onSaveAudioApiKey = {}, onTestAudioApiKey = {}, onDeleteAudioApiKey = {},
                        onSetAudioLanguage = {}, onSetAudioSmartFormat = {}, onSetAudioPunctuate = {}, onSetAudioParagraphs = {}
                    )
                }
            }
        }
        compose.onNodeWithText("الإعدادات والذكاء", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithTag("extension_icon_Settings & AI", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("extension_card_Settings & AI").performClick()
        compose.runOnIdle { assertEquals(1, opened) }
    }

    @Test fun groupedSettingsStillOpenTheAudioProvider() {
        compose.setContent {
            MaterialTheme {
                ExtensionsScreen(
                    isAr = false, onOpenAiSettings = {}, onOpenTheme = {}, onOpenAppAppearance = {},
                    onOpenClipboard = {}, onOpenBackup = {}, onOpenPasswords = {}, onOpenBots = {},
                    onOpenAbout = {}, onOpenTranscription = {}, transcriptionState = TranscriptionUiState(),
                    onSaveAudioApiKey = {}, onTestAudioApiKey = {}, onDeleteAudioApiKey = {},
                    onSetAudioLanguage = {}, onSetAudioSmartFormat = {}, onSetAudioPunctuate = {}, onSetAudioParagraphs = {}
                )
            }
        }
        compose.onNodeWithText("AI & audio").assertExists()
        compose.onNodeWithTag("settings_search_list").performScrollToNode(hasText("Data & privacy"))
        compose.onNodeWithText("Data & privacy").assertExists()
        compose.onNodeWithTag("settings_search_list").performScrollToNode(hasText("Audio Transcription"))
        // The pinned search bar covers the top of a scrolled-to card; bring its centre into view.
        compose.onNodeWithTag("settings_search_list").performTouchInput { swipeDown(startY = height * 0.5f, endY = height * 0.8f) }
        compose.onNodeWithText("Audio Transcription").performClick()
        compose.onNodeWithText("Deepgram API key").assertExists()
    }

    @Test fun searchingAnInnerSettingOpensItsActualGroup() {
        var target = ""
        compose.setContent {
            MaterialTheme {
                ExtensionsScreen(
                    isAr = true, onOpenAiSettings = {}, onOpenTheme = {}, onOpenAppAppearance = {},
                    onOpenClipboard = {}, onOpenBackup = {}, onOpenPasswords = {}, onOpenBots = {},
                    onOpenAbout = {}, onOpenTranscription = {}, transcriptionState = TranscriptionUiState(),
                    onSaveAudioApiKey = {}, onTestAudioApiKey = {}, onDeleteAudioApiKey = {},
                    onSetAudioLanguage = {}, onSetAudioSmartFormat = {}, onSetAudioPunctuate = {}, onSetAudioParagraphs = {},
                    onOpenSetting = { dest, section, group, _ -> target = "$dest/$section/$group" }
                )
            }
        }
        compose.onNodeWithText("ابحث في الإعدادات").performTextInput("سرعة الكلمات")
        val title = compose.onAllNodesWithText("سرعة الكلمات", useUnmergedTree = true)
            .fetchSemanticsNodes().single { !it.config.contains(SemanticsProperties.EditableText) }
            .config[SemanticsProperties.Text].single()
        assertEquals("سرعة الكلمات", title.text)
        assertEquals(listOf("سرعة", "الكلمات"), title.spanStyles.map { title.text.substring(it.start, it.end) })
        compose.onNodeWithTag("settings_result_theme_paste2").performClick()
        compose.runOnIdle { assertEquals("THEME/KEYBOARD/paste", target) }
    }

    @Test fun searchesSavedThemeAndSendsItsIdToTheDestination() {
        var result = ""
        var themes by mutableStateOf(emptyList<UserKeyboardTheme>())
        compose.setContent {
            MaterialTheme {
                ExtensionsScreen(
                    isAr = false, onOpenAiSettings = {}, onOpenTheme = {}, onOpenAppAppearance = {},
                    onOpenClipboard = {}, onOpenBackup = {}, onOpenPasswords = {}, onOpenBots = {},
                    onOpenAbout = {}, onOpenTranscription = {}, transcriptionState = TranscriptionUiState(),
                    onSaveAudioApiKey = {}, onTestAudioApiKey = {}, onDeleteAudioApiKey = {},
                    onSetAudioLanguage = {}, onSetAudioSmartFormat = {}, onSetAudioPunctuate = {}, onSetAudioParagraphs = {},
                    userThemes = themes,
                    onOpenSetting = { dest, section, group, target -> result = "$dest/$section/$group/$target" }
                )
            }
        }
        compose.onNodeWithText("Search settings").performTextInput("Work violet")
        compose.onNodeWithTag("settings_result_user_theme_abc").assertDoesNotExist()
        compose.runOnIdle {
            themes = listOf(UserKeyboardTheme(id = "abc", name = "Work violet", config = KeyboardThemeConfig()))
        }
        compose.onNodeWithTag("settings_result_user_theme_abc").performClick()
        compose.runOnIdle { assertEquals("THEME/MY_THEMES/saved_themes/user_theme:abc", result) }
    }

    @Test fun searchFieldRemainsAccessibleWhileScrollingManyThemeResults() {
        compose.setContent {
            MaterialTheme {
                ExtensionsScreen(
                    isAr = true, onOpenAiSettings = {}, onOpenTheme = {}, onOpenAppAppearance = {},
                    onOpenClipboard = {}, onOpenBackup = {}, onOpenPasswords = {}, onOpenBots = {},
                    onOpenAbout = {}, onOpenTranscription = {}, transcriptionState = TranscriptionUiState(),
                    onSaveAudioApiKey = {}, onTestAudioApiKey = {}, onDeleteAudioApiKey = {},
                    onSetAudioLanguage = {}, onSetAudioSmartFormat = {}, onSetAudioPunctuate = {}, onSetAudioParagraphs = {}
                )
            }
        }
        compose.onNodeWithText("ابحث في الإعدادات").performTextInput("ثيم")
        compose.onNodeWithTag("settings_search_list").performScrollToIndex(25)
        compose.onNodeWithText("ابحث في الإعدادات").assertIsDisplayed()
    }

    @Test fun audioSearchOpensProviderSettingsInline() {
        compose.setContent {
            MaterialTheme {
                ExtensionsScreen(
                    isAr = false, onOpenAiSettings = {}, onOpenTheme = {}, onOpenAppAppearance = {},
                    onOpenClipboard = {}, onOpenBackup = {}, onOpenPasswords = {}, onOpenBots = {},
                    onOpenAbout = {}, onOpenTranscription = {}, transcriptionState = TranscriptionUiState(),
                    onSaveAudioApiKey = {}, onTestAudioApiKey = {}, onDeleteAudioApiKey = {},
                    onSetAudioLanguage = {}, onSetAudioSmartFormat = {}, onSetAudioPunctuate = {}, onSetAudioParagraphs = {}
                )
            }
        }
        compose.onNodeWithText("Search settings").performTextInput("Deepgram")
        compose.onNodeWithTag("settings_result_AUDIO__0").performClick()
        compose.onNodeWithText("Deepgram API key").assertExists()
        compose.onNodeWithTag("audio_api_key_input").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        compose.onNodeWithContentDescription("Show or hide key").performClick()
        compose.onNodeWithTag("audio_api_key_input").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
    }

    @Test fun aiSearchScrollsToTheTranslationSection() {
        compose.setContent {
            MaterialTheme {
                AiSettingsScreen(
                    isAr = false, aiConfig = AiProviderConfig(), initialSearchGroup = "translation",
                    customProviders = emptyList(), aiTestState = ConnectionTestState.Idle,
                    translationTestState = ConnectionTestState.Idle, fetchedModelsState = FetchedModelsState.Idle,
                    onSelectAiProvider = {}, onSaveAiCredentials = { _, _, _, _ -> },
                    onTestAiConnection = { _, _, _, _ -> }, onFetchAvailableModels = { _, _, _ -> },
                    onResetFetchedModels = {}, onSaveAndActivateCustomProvider = { _, _, _, _, _, _ -> },
                    onActivateSavedCustomProvider = {}, onDeleteCustomProvider = {},
                    onSaveTranslationConfig = { _, _, _, _ -> }, onTestTranslationConnection = { _, _, _, _ -> },
                    onSaveYouSearchApiKey = {}
                )
            }
        }
        compose.onNodeWithText("Translation API Integration").assertIsDisplayed()
    }
}

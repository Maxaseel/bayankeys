package com.example.data.local

import android.content.Context
import android.net.Uri
import android.util.Base64
import com.example.util.readBackupBytes
import java.io.File
import java.util.UUID
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AiProviderConfig
import com.example.data.model.normalizeDecorationOrder
import com.example.data.model.moveDecorationStyle as reorderedDecorationStyle
import com.example.data.model.AiProviderType
import com.example.data.model.AppBackgroundStyle
import com.example.data.model.DEFAULT_APP_FONT_SCALE
import com.example.data.model.normalizeAppFontScale
import com.example.data.model.BuiltinBotAction
import com.example.data.model.KeyboardBackgroundMode
import com.example.data.model.KeyboardImageFit
import com.example.data.model.KeyboardImageOptions
import com.example.data.model.GradualPasteConfig
import com.example.data.model.GradualPasteMode
import com.example.data.model.KeyButtonShape
import com.example.data.model.KeyboardFontStyle
import com.example.data.model.ImportedFont
import com.example.data.model.KeyboardLanguage
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardToolbarButtonStyle
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.KeyboardThemePreset
import com.example.data.model.KeyboardThemePresets
import com.example.data.model.NumberRowStyle
import com.example.data.model.OneHandedMode
import com.example.data.model.TargetTranslateLanguage
import com.example.data.model.ThemeMode
import com.example.data.model.ToolbarAction
import com.example.data.model.ToolbarVisibilityConfig
import com.example.data.model.UserKeyboardTheme
import com.example.data.model.isQuickInputTool
import com.example.data.model.TranslationProviderType
import com.example.ui.ChatAttachment
import com.example.ui.ChatMessage
import com.example.ui.ChatSession
import com.example.data.model.VAULT_UNLOCK_DURATIONS
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.bayanDataStore: DataStore<Preferences> by preferencesDataStore(name = "bayan_settings")

class SettingsRepository(private val context: Context) {
    private val importedFontFiles = ImportedFonts(context)
    private fun fontFile(id: String?) = importedFontFiles.file(id)
    val importedFontsFlow = context.bayanDataStore.data.map { prefs -> importedFontFiles.decode(prefs[Keys.IMPORTED_FONTS]) }

    suspend fun importFont(uri: Uri): ImportedFont = importFontResult(uri).font

    private suspend fun importFontResult(uri: Uri): ImportedFonts.ImportResult {
        val existing = importedFontsFlow.first().filter { fontFile(it.id) != null }
        val initial = importedFontFiles.import(uri, existing)
        if (!initial.added) return initial
        val added = initial.font
        var result = initial
        try {
            context.bayanDataStore.edit { prefs ->
                val current = importedFontFiles.decode(prefs[Keys.IMPORTED_FONTS]).filter { fontFile(it.id) != null }
                val duplicate = importedFontFiles.findDuplicate(checkNotNull(fontFile(added.id)), current)
                if (duplicate != null) {
                    result = ImportedFonts.ImportResult(duplicate, false)
                    return@edit
                }
                require(current.size < ImportedFonts.MAX_FONTS)
                val total = (current + added).sumOf { font ->
                    (fontFile(font.id) ?: error("Missing font")).length()
                }
                require(total <= ImportedFonts.MAX_LIBRARY_BYTES)
                prefs[Keys.IMPORTED_FONTS] = importedFontFiles.encode(current + added)
                prefs[Keys.CUSTOM_FONT_ID] = added.id
                prefs[Keys.FONT_STYLE] = KeyboardFontStyle.CUSTOM.id
            }
            if (!result.added) fontFile(added.id)?.delete()
            return result
        } catch (error: Exception) {
            fontFile(added.id)?.delete()
            throw error
        }
    }

    suspend fun importFonts(uris: List<Uri>): com.example.data.model.FontImportSummary {
        var added = 0
        var duplicates = 0
        var failed = 0
        for (uri in uris) {
            try {
                if (importFontResult(uri).added) added++ else duplicates++
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (_: Exception) { failed++ }
        }
        return com.example.data.model.FontImportSummary(added, duplicates, failed)
    }

    suspend fun deleteImportedFont(id: String) {
        var removed = false
        context.bayanDataStore.edit { prefs ->
            val current = importedFontFiles.decode(prefs[Keys.IMPORTED_FONTS])
            if (current.none { it.id == id }) return@edit
            prefs[Keys.IMPORTED_FONTS] = importedFontFiles.encode(current.filterNot { it.id == id })
            if (prefs[Keys.CUSTOM_FONT_ID] == id) {
                prefs.remove(Keys.CUSTOM_FONT_ID)
                if (prefs[Keys.FONT_STYLE] == KeyboardFontStyle.CUSTOM.id) prefs[Keys.FONT_STYLE] = KeyboardFontStyle.CAIRO.id
            }
            val themes = decodeUserKeyboardThemes(prefs[Keys.USER_KEYBOARD_THEMES].orEmpty()).map { theme ->
                if (theme.config.customFontId != id) theme else theme.copy(config = theme.config.copy(
                    fontStyle = if (theme.config.fontStyle == KeyboardFontStyle.CUSTOM) KeyboardFontStyle.CAIRO else theme.config.fontStyle,
                    customFontId = null, customFontPath = null))
            }
            prefs[Keys.USER_KEYBOARD_THEMES] = encodeUserKeyboardThemes(themes)
            val profiles = readProfiles(prefs[Keys.KEYBOARD_PROFILES])
            profiles.forEach { profile ->
                val values = profile.optJSONArray("values") ?: return@forEach
                val referencesFont = (0 until values.length()).any { index ->
                    values.optJSONObject(index)?.let { it.optString("name") == Keys.CUSTOM_FONT_ID.name && it.optString("value") == id } == true
                }
                if (referencesFont) {
                    for (index in values.length() - 1 downTo 0) {
                        val entry = values.optJSONObject(index) ?: continue
                        if (entry.optString("name") == Keys.CUSTOM_FONT_ID.name) values.remove(index)
                        else if (entry.optString("name") == Keys.FONT_STYLE.name && entry.optString("value") == KeyboardFontStyle.CUSTOM.id)
                            entry.put("value", KeyboardFontStyle.CAIRO.id)
                    }
                }
            }
            prefs[Keys.KEYBOARD_PROFILES] = JSONArray(profiles).toString()
            removed = true
        }
        if (removed) fontFile(id)?.delete()
    }

    suspend fun selectImportedFont(id: String) {
        context.bayanDataStore.edit { prefs ->
            require(importedFontFiles.decode(prefs[Keys.IMPORTED_FONTS]).any { it.id == id } && fontFile(id) != null)
            prefs[Keys.CUSTOM_FONT_ID] = id
            prefs[Keys.FONT_STYLE] = KeyboardFontStyle.CUSTOM.id
        }
    }

    suspend fun exportImportedFonts(): JSONArray = importedFontFiles.export(importedFontsFlow.first())


    private companion object {
        const val MAX_BACKUP_IMAGE_BYTES = 8 * 1024 * 1024
    }

    private object Keys {
        val CLIPBOARD_RETENTION = intPreferencesKey("clipboard_retention_minutes")
        val CLIPBOARD_EXCLUDED = stringPreferencesKey("clipboard_excluded_editors")
        val KEYBOARD_PROFILES = stringPreferencesKey("keyboard_profiles")
        val VAULT_METHOD = stringPreferencesKey("vault_method_v1")
        val VAULT_LOCK = booleanPreferencesKey("vault_lock")
        val VAULT_UNLOCK_SECONDS = intPreferencesKey("vault_unlock_seconds")

        val APP_UI_LANG = stringPreferencesKey("app_ui_lang")
        val DICT_SEEDED = booleanPreferencesKey("dict_seeded_v1")

        // Theme
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val APP_THEME_MODE = stringPreferencesKey("app_theme_mode")
        val APP_ACCENT_COLOR = longPreferencesKey("app_accent_color")
        val APP_BACKGROUND_STYLE = stringPreferencesKey("app_background_style")
        val APP_FONT_SCALE = floatPreferencesKey("app_font_scale")
        val PRESET_ID = stringPreferencesKey("preset_id")
        val BG_ARGB = longPreferencesKey("bg_argb")
        val KEY_ARGB = longPreferencesKey("key_argb")
        val SPECIAL_KEY_ARGB = longPreferencesKey("special_key_argb")
        val ACCENT_ARGB = longPreferencesKey("accent_argb")
        val TEXT_ARGB = longPreferencesKey("text_argb")
        val KEY_CORNER_RADIUS = floatPreferencesKey("key_corner_radius")
        val SHOW_KEY_BORDERS = booleanPreferencesKey("show_key_borders")
        val KEY_SHAPE = stringPreferencesKey("key_shape")
        val FONT_STYLE = stringPreferencesKey("font_style")
        val CUSTOM_FONT_ID = stringPreferencesKey("custom_font_id")
        val IMPORTED_FONTS = stringPreferencesKey("imported_fonts")
        val BACKGROUND_MODE = stringPreferencesKey("keyboard_background_mode")
        val GRADIENT_END_ARGB = longPreferencesKey("keyboard_gradient_end_argb")
        val BACKGROUND_IMAGE_URI = stringPreferencesKey("keyboard_background_image_uri")
        val IMAGE_FIT = stringPreferencesKey("keyboard_image_fit")
        val IMAGE_ZOOM = floatPreferencesKey("keyboard_image_zoom")
        val IMAGE_X = floatPreferencesKey("keyboard_image_x")
        val IMAGE_Y = floatPreferencesKey("keyboard_image_y")
        val IMAGE_OPACITY = floatPreferencesKey("keyboard_image_opacity")
        val USER_KEYBOARD_THEMES = stringPreferencesKey("user_keyboard_themes")

        // Gradual Paste & Typing
        val GP_ENABLED = booleanPreferencesKey("gp_enabled")
        val GP_MODE = stringPreferencesKey("gp_mode")
        val GP_CHAR_SPEED = intPreferencesKey("gp_char_speed")
        val GP_WORD_SPEED = intPreferencesKey("gp_word_speed")
        val GP_SPACE_RHYTHM = intPreferencesKey("gp_space_rhythm")
        val GP_ARROW_SPEED = intPreferencesKey("gp_arrow_speed")
        val GP_NATURAL_PULSE = intPreferencesKey("gp_natural_pulse")
        val GP_BREATH_INTENSITY = intPreferencesKey("gp_breath_intensity")
        val GP_CHARS_BEFORE_BREATH = intPreferencesKey("gp_chars_before_breath")
        val GP_BREATH_DURATION = intPreferencesKey("gp_breath_duration")
        val GP_START_DELAY = intPreferencesKey("gp_start_delay")

        // Size & Behavior
        val HEIGHT_SCALE = floatPreferencesKey("height_scale")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val TOOLBAR_ICON_SCALE = floatPreferencesKey("toolbar_icon_scale")
        val QUICK_TOOLS_SECOND_ROW = booleanPreferencesKey("quick_tools_second_row")
        val QUICK_TOOLS_EXPANDED = booleanPreferencesKey("quick_tools_expanded")
        val BOTTOM_PADDING = floatPreferencesKey("bottom_padding")
        val SHOW_NUMBER_ROW = booleanPreferencesKey("show_number_row")
        val NUMBER_ROW_STYLE = stringPreferencesKey("number_row_style")
        val TOOLBAR_BUTTON_STYLE = stringPreferencesKey("toolbar_button_style")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val SOUND_FEEDBACK = booleanPreferencesKey("sound_feedback")
        val AUTO_CAPITALIZE = booleanPreferencesKey("auto_capitalize")
        val AUTO_SWITCH_LANG = booleanPreferencesKey("auto_switch_lang")
        val LEARNING_ENABLED = booleanPreferencesKey("learning_enabled")
        val ONE_HANDED_MODE = stringPreferencesKey("one_handed_mode")
        val SPLIT_KEYBOARD = booleanPreferencesKey("split_keyboard")
        val INCOGNITO_MODE = booleanPreferencesKey("incognito_mode")
        val AUTO_CORRECT_ENABLED = booleanPreferencesKey("auto_correct_enabled")
        val SHOW_SUGGESTIONS = booleanPreferencesKey("show_suggestions")
        val GLIDE_TYPING = booleanPreferencesKey("glide_typing")

        // Languages
        val ENABLED_LANGUAGES = stringPreferencesKey("enabled_languages")
        val ACTIVE_LANGUAGE = stringPreferencesKey("active_language")

        // AI & Translation Providers
        val AI_PROVIDER = stringPreferencesKey("ai_provider")
        val CHAT_AI_PROVIDER = stringPreferencesKey("chat_ai_provider")
        val CHAT_CUSTOM_ID = longPreferencesKey("chat_custom_provider_id")
        val CHAT_CUSTOM_NAME = stringPreferencesKey("chat_custom_provider_name")
        val CHAT_CUSTOM_API_KEY = stringPreferencesKey("chat_custom_api_key")
        val CHAT_CUSTOM_BASE_URL = stringPreferencesKey("chat_custom_base_url")
        val YOU_SEARCH_API_KEY = stringPreferencesKey("you_search_api_key")
        val ACTIVE_CUSTOM_ID = longPreferencesKey("active_custom_provider_id")
        val ACTIVE_CUSTOM_NAME = stringPreferencesKey("active_custom_provider_name")
        val AI_CUSTOM_BASE_URL = stringPreferencesKey("ai_custom_base_url")
        val TRANSLATION_PROVIDER = stringPreferencesKey("translation_provider")
        val TRANSLATION_API_KEY = stringPreferencesKey("translation_api_key")
        val TRANSLATION_ENDPOINT = stringPreferencesKey("translation_endpoint")
        fun translationKeyFor(id: String) = stringPreferencesKey("translation_saved_key_$id")
        fun translationEndpointFor(id: String) = stringPreferencesKey("translation_saved_endpoint_$id")
        val TARGET_TRANSLATE_LANG = stringPreferencesKey("target_translate_lang")
        val CUSTOM_TRANSLATION_LANGUAGES = stringPreferencesKey("custom_translation_languages")

        // Toolbar Icon Visibility & Order
        val TB_ORDER = stringPreferencesKey("tb_order")
        val TB_HIDDEN = stringPreferencesKey("tb_hidden")
        val TB_VISIBILITY_V2 = booleanPreferencesKey("tb_visibility_v2")
        val TB_HIDDEN_CONTROLS = stringPreferencesKey("tb_hidden_controls")
        val TB_ICON_OVERRIDES = stringPreferencesKey("tb_icon_overrides")
        val BOT_TOOLBAR_ORDER = stringPreferencesKey("bot_toolbar_order")
        val BOT_ACTION_ORDER = stringPreferencesKey("bot_action_order")
        val BOT_ACTION_HIDDEN = stringPreferencesKey("bot_action_hidden")
        val TB_SHOW_PROOFREAD = booleanPreferencesKey("tb_show_proofread")
        val TB_SHOW_BOTS = booleanPreferencesKey("tb_show_bots")
        val TB_SHOW_CLIPBOARD = booleanPreferencesKey("tb_show_clipboard")
        val TB_SHOW_QUICK_TOOLS = booleanPreferencesKey("tb_show_quick_tools")
        val TB_SHOW_VOICE = booleanPreferencesKey("tb_show_voice")
        val TB_SHOW_PASSWORDS = booleanPreferencesKey("tb_show_passwords")
        val TB_SHOW_TRANSLATE = booleanPreferencesKey("tb_show_translate")
        val TB_SHOW_EMOJI = booleanPreferencesKey("tb_show_emoji")
        val TB_SHOW_SETTINGS = booleanPreferencesKey("tb_show_settings")
        val DECORATION_STYLE_INDEX = intPreferencesKey("decoration_style_index")
        val DECORATION_ORDER = stringPreferencesKey("decoration_order")
        val DECORATION_ENABLED = booleanPreferencesKey("decoration_enabled")
        val CHAT_SESSIONS = stringPreferencesKey("chat_sessions")
        val CHAT_SHOW_REASONING = booleanPreferencesKey("chat_show_reasoning")

        fun aiKeyFor(providerId: String) = stringPreferencesKey("ai_key_$providerId")
        fun aiModelFor(providerId: String) = stringPreferencesKey("ai_model_$providerId")
        fun chatAiModelFor(providerId: String) = stringPreferencesKey("chat_ai_model_$providerId")
        fun chatAiKeyFor(providerId: String) = stringPreferencesKey("chat_ai_key_$providerId")
    }

    val appUiLanguageFlow: Flow<String> = context.bayanDataStore.data.map { prefs ->
        prefs[Keys.APP_UI_LANG] ?: "ar"
    }

    val appThemeModeFlow: Flow<ThemeMode> = context.bayanDataStore.data.map { prefs ->
        prefs[Keys.APP_THEME_MODE]?.let { id ->
            ThemeMode.entries.firstOrNull { it.id == id }
        } ?: ThemeMode.DARK
    }

    val appAccentColorFlow: Flow<Long?> = context.bayanDataStore.data.map { it[Keys.APP_ACCENT_COLOR] }
    val appBackgroundStyleFlow: Flow<AppBackgroundStyle> = context.bayanDataStore.data.map { AppBackgroundStyle.fromId(it[Keys.APP_BACKGROUND_STYLE]) }
    val appFontScaleFlow: Flow<Float> = context.bayanDataStore.data.map {
        normalizeAppFontScale(it[Keys.APP_FONT_SCALE] ?: DEFAULT_APP_FONT_SCALE)
    }

    suspend fun setAppAccentColor(argb: Long?) {
        context.bayanDataStore.edit { prefs ->
            if (argb == null) prefs.remove(Keys.APP_ACCENT_COLOR) else prefs[Keys.APP_ACCENT_COLOR] = (argb and 0xFFFFFFL) or 0xFF000000L
        }
    }

    suspend fun setAppBackgroundStyle(style: AppBackgroundStyle) {
        context.bayanDataStore.edit { it[Keys.APP_BACKGROUND_STYLE] = style.id }
    }

    suspend fun setAppFontScale(scale: Float) {
        context.bayanDataStore.edit { it[Keys.APP_FONT_SCALE] = normalizeAppFontScale(scale) }
    }

    val themeConfigFlow: Flow<KeyboardThemeConfig> = context.bayanDataStore.data.map { prefs ->
        val defaultPreset = KeyboardThemePresets.midnightEmerald
        KeyboardThemeConfig(
            themeMode = prefs[Keys.THEME_MODE]?.let { ThemeMode.fromId(it) } ?: ThemeMode.DARK,
            presetId = prefs[Keys.PRESET_ID] ?: defaultPreset.id,
            backgroundArgb = prefs[Keys.BG_ARGB] ?: defaultPreset.backgroundArgb,
            keyArgb = prefs[Keys.KEY_ARGB] ?: defaultPreset.keyArgb,
            specialKeyArgb = prefs[Keys.SPECIAL_KEY_ARGB] ?: defaultPreset.specialKeyArgb,
            accentArgb = prefs[Keys.ACCENT_ARGB] ?: defaultPreset.accentArgb,
            textArgb = prefs[Keys.TEXT_ARGB] ?: defaultPreset.textArgb,
            keyCornerRadiusDp = prefs[Keys.KEY_CORNER_RADIUS] ?: 9f,
            showKeyBorders = prefs[Keys.SHOW_KEY_BORDERS] ?: true,
            keyShape = KeyButtonShape.fromId(prefs[Keys.KEY_SHAPE]),
            fontStyle = KeyboardFontStyle.fromId(prefs[Keys.FONT_STYLE]),
            customFontId = prefs[Keys.CUSTOM_FONT_ID],
            customFontPath = fontFile(prefs[Keys.CUSTOM_FONT_ID])?.absolutePath,
            backgroundMode = KeyboardBackgroundMode.fromId(prefs[Keys.BACKGROUND_MODE]),
            gradientEndArgb = prefs[Keys.GRADIENT_END_ARGB] ?: defaultPreset.keyArgb,
            backgroundImageUri = prefs[Keys.BACKGROUND_IMAGE_URI],
            backgroundImageOptions = KeyboardImageOptions(
                fit = KeyboardImageFit.fromId(prefs[Keys.IMAGE_FIT]),
                zoom = prefs[Keys.IMAGE_ZOOM] ?: 1f,
                offsetX = prefs[Keys.IMAGE_X] ?: 0f,
                offsetY = prefs[Keys.IMAGE_Y] ?: 0f,
                opacity = prefs[Keys.IMAGE_OPACITY] ?: 1f
            ).normalized()
        )
    }

    val clipboardPrivacyFlow = context.bayanDataStore.data.map { prefs ->
        ClipboardPrivacy(
            prefs[Keys.CLIPBOARD_RETENTION]?.coerceIn(0, 10080) ?: 0,
            prefs[Keys.CLIPBOARD_EXCLUDED].orEmpty().split(',').filter(String::isNotBlank).toSet()
        )
    }

    suspend fun setClipboardPrivacy(minutes: Int, excluded: String) {
        val packages = excluded.split(Regex("[,\\s]+")).filter { it.matches(Regex("[a-zA-Z0-9_]+(\\.[a-zA-Z0-9_]+)+")) }.distinct()
        context.bayanDataStore.edit {
            it[Keys.CLIPBOARD_RETENTION] = minutes.coerceIn(0, 10080)
            it[Keys.CLIPBOARD_EXCLUDED] = packages.joinToString(",")
        }
    }

    internal fun vaultLockFromPreferences(preferences: Preferences) =
        com.example.util.VaultLock(preferences[Keys.VAULT_LOCK] ?: false, preferences[Keys.VAULT_METHOD])

    internal val vaultLockFlow = context.bayanDataStore.data.map(::vaultLockFromPreferences)

    internal suspend fun setVaultLock(enabled: Boolean, encoded: String?) {
        context.bayanDataStore.edit {
            it[Keys.VAULT_LOCK] = enabled
            if (enabled && encoded != null) it[Keys.VAULT_METHOD] = encoded else it.remove(Keys.VAULT_METHOD)
        }
    }

    val vaultUnlockSecondsFlow = context.bayanDataStore.data.map { prefs ->
        com.example.data.model.normalizeVaultDuration(prefs[Keys.VAULT_UNLOCK_SECONDS])
    }

    suspend fun setVaultUnlockSeconds(seconds: Int) {
        require(seconds in VAULT_UNLOCK_DURATIONS)
        context.bayanDataStore.edit { it[Keys.VAULT_UNLOCK_SECONDS] = seconds }
    }

    val userKeyboardThemesFlow: Flow<List<UserKeyboardTheme>> = context.bayanDataStore.data.map { prefs ->
        decodeUserKeyboardThemes(prefs[Keys.USER_KEYBOARD_THEMES].orEmpty())
    }

    val gradualPasteConfigFlow: Flow<GradualPasteConfig> = context.bayanDataStore.data.map { prefs ->
        GradualPasteConfig(
            enabled = prefs[Keys.GP_ENABLED] ?: true,
            mode = GradualPasteMode.fromId(prefs[Keys.GP_MODE]),
            charSpeed = (prefs[Keys.GP_CHAR_SPEED] ?: 10).coerceIn(1, 50),
            wordSpeed = (prefs[Keys.GP_WORD_SPEED] ?: 6).coerceIn(1, 50),
            spaceNewlineRhythm = (prefs[Keys.GP_SPACE_RHYTHM] ?: 8).coerceIn(1, 50),
            arrowNavSpeed = (prefs[Keys.GP_ARROW_SPEED] ?: 5).coerceIn(1, 50),
            naturalRhythmPulse = (prefs[Keys.GP_NATURAL_PULSE] ?: 42).coerceIn(1, 50),
            breathIntensity = (prefs[Keys.GP_BREATH_INTENSITY] ?: 26).coerceIn(1, 50),
            charsBeforeBreath = (prefs[Keys.GP_CHARS_BEFORE_BREATH] ?: 6).coerceIn(1, 50),
            breathPauseDuration = (prefs[Keys.GP_BREATH_DURATION] ?: 30).coerceIn(1, 50),
            startDelay = (prefs[Keys.GP_START_DELAY] ?: 20).coerceIn(1, 50)
        )
    }

    val sizeConfigFlow: Flow<KeyboardSizeConfig> = context.bayanDataStore.data.map { prefs ->
        KeyboardSizeConfig(
            heightScale = prefs[Keys.HEIGHT_SCALE] ?: 1.0f,
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            toolbarIconScale = (prefs[Keys.TOOLBAR_ICON_SCALE] ?: 1.0f).coerceIn(0.75f, 1.5f),
            quickToolsSecondRow = prefs[Keys.QUICK_TOOLS_SECOND_ROW] ?: false,
            quickToolsExpanded = prefs[Keys.QUICK_TOOLS_EXPANDED] ?: true,
            bottomPaddingDp = prefs[Keys.BOTTOM_PADDING] ?: 6f,
            showNumberRow = prefs[Keys.SHOW_NUMBER_ROW] ?: true,
            numberRowStyle = NumberRowStyle.fromId(prefs[Keys.NUMBER_ROW_STYLE]),
            toolbarButtonStyle = KeyboardToolbarButtonStyle.fromId(prefs[Keys.TOOLBAR_BUTTON_STYLE]),
            hapticFeedback = prefs[Keys.HAPTIC_FEEDBACK] ?: true,
            soundFeedback = prefs[Keys.SOUND_FEEDBACK] ?: false,
            autoCapitalize = prefs[Keys.AUTO_CAPITALIZE] ?: true,
            autoSwitchLanguage = prefs[Keys.AUTO_SWITCH_LANG] ?: true,
            learningEnabled = prefs[Keys.LEARNING_ENABLED] ?: true,
            oneHandedMode = OneHandedMode.fromId(prefs[Keys.ONE_HANDED_MODE]),
            splitKeyboard = prefs[Keys.SPLIT_KEYBOARD] ?: false,
            incognitoMode = prefs[Keys.INCOGNITO_MODE] ?: false,
            autoCorrectEnabled = prefs[Keys.AUTO_CORRECT_ENABLED] ?: false,
            showSuggestions = prefs[Keys.SHOW_SUGGESTIONS] ?: true,
            glideTyping = prefs[Keys.GLIDE_TYPING] ?: true
        )
    }

    val enabledLanguagesFlow: Flow<List<KeyboardLanguage>> = context.bayanDataStore.data.map { prefs ->
        val raw = prefs[Keys.ENABLED_LANGUAGES] ?: "ar,en"
        val parsed = raw.split(",").mapNotNull { code ->
            KeyboardLanguage.entries.firstOrNull { it.code == code.trim() }
        }.distinct()
        parsed.ifEmpty { listOf(KeyboardLanguage.ARABIC, KeyboardLanguage.ENGLISH) }
    }

    val activeLanguageFlow: Flow<KeyboardLanguage> = context.bayanDataStore.data.map { prefs ->
        KeyboardLanguage.fromCode(prefs[Keys.ACTIVE_LANGUAGE])
    }

    private fun readCustomTranslationLanguages(raw: String?): List<TargetTranslateLanguage> = runCatching {
        val array = JSONArray(raw ?: "[]")
        (0 until array.length()).mapNotNull { index ->
            array.optJSONObject(index)?.let {
                val name = it.optString("name")
                TargetTranslateLanguage.custom(name, it.optString("code"), it.optString("nameAr", name), it.optString("country"))
            }
        }.distinctBy { it.code.lowercase(java.util.Locale.ROOT) }
    }.getOrDefault(emptyList())

    val customTranslationLanguagesFlow: Flow<List<TargetTranslateLanguage>> = context.bayanDataStore.data.map {
        readCustomTranslationLanguages(it[Keys.CUSTOM_TRANSLATION_LANGUAGES])
    }

    suspend fun addCustomTranslationLanguage(name: String, code: String): Boolean {
        val language = TargetTranslateLanguage.custom(name, code) ?: return false
        return saveCustomTranslationLanguage(language, replaceExisting = false)
    }

    suspend fun saveCustomTranslationLanguage(language: TargetTranslateLanguage, replaceExisting: Boolean = false): Boolean {
        val validated = TargetTranslateLanguage.custom(language.labelEn, language.code, language.labelAr, language.countryCode) ?: return false
        var added = false
        context.bayanDataStore.edit { prefs ->
            val current = readCustomTranslationLanguages(prefs[Keys.CUSTOM_TRANSLATION_LANGUAGES])
            val exists = current.any { it.code.equals(validated.code, ignoreCase = true) }
            if (!exists || replaceExisting) {
                val updated = if (exists) current.map { if (it.code.equals(validated.code, ignoreCase = true)) validated else it } else current + validated
                prefs[Keys.CUSTOM_TRANSLATION_LANGUAGES] = JSONArray(updated.map {
                    JSONObject().put("name", it.labelEn).put("nameAr", it.labelAr).put("code", it.code).put("country", it.countryCode)
                }).toString()
                added = true
            }
        }
        return added
    }

    val aiConfigFlow: Flow<AiProviderConfig> = context.bayanDataStore.data.map { prefs ->
        val provider = prefs[Keys.AI_PROVIDER]?.let { AiProviderType.fromId(it) } ?: AiProviderType.EXAM1
        val customId = prefs[Keys.ACTIVE_CUSTOM_ID]?.takeIf { it > 0L }
        val customName = prefs[Keys.ACTIVE_CUSTOM_NAME]
        val tProvider = TranslationProviderType.fromId(prefs[Keys.TRANSLATION_PROVIDER])
        val savedModel = prefs[Keys.aiModelFor(provider.id)]?.trim().orEmpty()
        val selectedModel = when (provider) {
            AiProviderType.EXAM1 -> AiProviderType.EXAM1.defaultModel
            AiProviderType.GROKCLOUD -> savedModel.takeIf { it.startsWith("grok-") } ?: AiProviderType.GROKCLOUD.defaultModel
            else -> savedModel.ifBlank { provider.defaultModel }
        }
        AiProviderConfig(
            aiProvider = provider,
            activeCustomProviderId = if (provider == AiProviderType.CUSTOM) customId else null,
            activeCustomProviderName = if (provider == AiProviderType.CUSTOM) customName else null,
            aiApiKey = prefs[Keys.aiKeyFor(provider.id)] ?: "",
            aiModel = selectedModel,
            aiCustomBaseUrl = prefs[Keys.AI_CUSTOM_BASE_URL] ?: AiProviderType.CUSTOM.defaultBaseUrl,
            translationProvider = tProvider,
            translationApiKey = prefs[Keys.TRANSLATION_API_KEY] ?: "",
            translationEndpoint = prefs[Keys.TRANSLATION_ENDPOINT] ?: tProvider.defaultEndpoint.ifBlank {
                TranslationProviderType.GOOGLE_TRANSLATE.defaultEndpoint
            },
            defaultTargetLanguage = TargetTranslateLanguage.fromCode(
                prefs[Keys.TARGET_TRANSLATE_LANG], readCustomTranslationLanguages(prefs[Keys.CUSTOM_TRANSLATION_LANGUAGES])
            ),
            youSearchApiKey = prefs[Keys.YOU_SEARCH_API_KEY].orEmpty()
        )
    }

    /** Subtitle fallback uses each provider's own saved key and endpoint. */
    internal suspend fun subtitleTranslationConfigs(): List<AiProviderConfig> {
        val primary = aiConfigFlow.first()
        val prefs = context.bayanDataStore.data.first()
        fun usableAi(config: AiProviderConfig) = config.keyFor().isNotBlank() ||
            config.aiProvider.isApiKeyOptional(config.aiCustomBaseUrl)
        val savedProviders = TranslationProviderType.entries.mapNotNull { provider ->
            if (provider == primary.translationProvider || provider == TranslationProviderType.USE_AI) return@mapNotNull null
            val endpoint = prefs[Keys.translationEndpointFor(provider.id)] ?: return@mapNotNull null
            val key = prefs[Keys.translationKeyFor(provider.id)].orEmpty()
            if (provider.requiresApiKey && key.isBlank()) return@mapNotNull null
            primary.copy(translationProvider = provider, translationApiKey = key, translationEndpoint = endpoint)
        }
        val alternateAi = chatAiConfigFlow.first()
        val aiRoutes = (if (primary.translationProvider == TranslationProviderType.USE_AI) listOf(alternateAi)
            else listOf(primary.copy(translationProvider = TranslationProviderType.USE_AI), alternateAi))
            .filter(::usableAi)
            .filterNot {
                primary.translationProvider == TranslationProviderType.USE_AI &&
                    it.aiProvider == primary.aiProvider && it.aiCustomBaseUrl == primary.aiCustomBaseUrl
            }
            .distinctBy { it.aiProvider to it.aiCustomBaseUrl }
        return listOf(primary) + savedProviders + aiRoutes
    }

    /** Chat provider/model are isolated from the keyboard provider and its saved selection. */
    val chatAiConfigFlow: Flow<AiProviderConfig> = context.bayanDataStore.data.map { prefs ->
        val provider = prefs[Keys.CHAT_AI_PROVIDER]?.let { AiProviderType.fromId(it) }
            ?: prefs[Keys.AI_PROVIDER]?.let { AiProviderType.fromId(it) }
            ?: AiProviderType.EXAM1
        val model = prefs[Keys.chatAiModelFor(provider.id)]?.trim().orEmpty()
            .ifBlank { prefs[Keys.aiModelFor(provider.id)]?.trim().orEmpty() }
        val selectedModel = when (provider) {
            AiProviderType.EXAM1 -> provider.defaultModel
            AiProviderType.GROKCLOUD -> model.takeIf { it.startsWith("grok-") } ?: provider.defaultModel
            else -> model.ifBlank { provider.defaultModel }
        }
        AiProviderConfig(
            aiProvider = provider,
            activeCustomProviderId = if (provider == AiProviderType.CUSTOM) {
                prefs[Keys.CHAT_CUSTOM_ID]?.takeIf { it > 0L } ?: prefs[Keys.ACTIVE_CUSTOM_ID]?.takeIf { it > 0L }
            } else null,
            activeCustomProviderName = if (provider == AiProviderType.CUSTOM) {
                prefs[Keys.CHAT_CUSTOM_NAME] ?: prefs[Keys.ACTIVE_CUSTOM_NAME]
            } else null,
            aiApiKey = if (provider == AiProviderType.CUSTOM) {
                prefs[Keys.CHAT_CUSTOM_API_KEY] ?: prefs[Keys.chatAiKeyFor(provider.id)] ?: prefs[Keys.aiKeyFor(provider.id)].orEmpty()
            } else prefs[Keys.chatAiKeyFor(provider.id)] ?: prefs[Keys.aiKeyFor(provider.id)] ?: "",
            aiModel = selectedModel,
            aiCustomBaseUrl = if (provider == AiProviderType.CUSTOM) {
                prefs[Keys.CHAT_CUSTOM_BASE_URL] ?: prefs[Keys.AI_CUSTOM_BASE_URL] ?: provider.defaultBaseUrl
            } else prefs[Keys.AI_CUSTOM_BASE_URL] ?: AiProviderType.CUSTOM.defaultBaseUrl,
            translationProvider = TranslationProviderType.USE_AI,
            translationApiKey = "",
            translationEndpoint = "",
            defaultTargetLanguage = TargetTranslateLanguage.ENGLISH,
            youSearchApiKey = prefs[Keys.YOU_SEARCH_API_KEY].orEmpty()
        )
    }

    val toolbarVisibilityFlow: Flow<ToolbarVisibilityConfig> = context.bayanDataStore.data.map(::readToolbarVisibility)

    val botToolbarOrderFlow: Flow<List<String>> = context.bayanDataStore.data.map { prefs ->
        prefs[Keys.BOT_TOOLBAR_ORDER].orEmpty().split(',').filter { it.isNotBlank() }.distinct()
    }

    suspend fun updateBotToolbarOrder(transform: (List<String>) -> List<String>) {
        context.bayanDataStore.edit { prefs ->
            val current = prefs[Keys.BOT_TOOLBAR_ORDER].orEmpty().split(',').filter { it.isNotBlank() }.distinct()
            prefs[Keys.BOT_TOOLBAR_ORDER] = transform(current).distinct().joinToString(",")
        }
    }

    suspend fun updateToolbarOrderAndActions(
        transform: (List<String>, ToolbarVisibilityConfig) -> Pair<List<String>, List<ToolbarAction>>
    ) {
        context.bayanDataStore.edit { prefs ->
            val current = prefs[Keys.BOT_TOOLBAR_ORDER].orEmpty().split(',').filter { it.isNotBlank() }.distinct()
            val config = readToolbarVisibility(prefs)
            val (order, actions) = transform(current, config)
            // On first use visibility may be inferred from missing legacy keys.
            // Persist it before writing an explicit order that includes quick tools.
            if (prefs[Keys.TB_HIDDEN] == null) {
                prefs[Keys.TB_HIDDEN] = config.hiddenActions.joinToString(",") { it.id }
                prefs[Keys.TB_SHOW_QUICK_TOOLS] = config.showQuickTools
                prefs[Keys.TB_VISIBILITY_V2] = true
            }
            prefs[Keys.BOT_TOOLBAR_ORDER] = order.distinct().joinToString(",")
            if (actions != config.order) {
                prefs[Keys.TB_ORDER] = actions.distinct().joinToString(",") { it.id }
            }
        }
    }

    private fun readToolbarVisibility(prefs: Preferences): ToolbarVisibilityConfig {
        val rawOrder = prefs[Keys.TB_ORDER]
        val savedOrder = rawOrder.orEmpty().split(",")
            .mapNotNull { ToolbarAction.fromId(it.trim()) }
            .distinct()
        // Preserve the user's saved order for all actions; append only actions
        // introduced in a newer version so upgrades remain backward compatible.
        val parsedOrder = if (savedOrder.isEmpty()) {
            ToolbarAction.defaultOrder() + ToolbarAction.entries.filter { it.isQuickInputTool }
        } else {
            val mergedOrder = savedOrder.toMutableList()
            val missingMainActions = ToolbarAction.defaultOrder().filter { it !in mergedOrder }
            val settingsPosition = mergedOrder.indexOf(ToolbarAction.SETTINGS)
                .takeIf { it >= 0 } ?: mergedOrder.size
            mergedOrder.addAll(settingsPosition, missingMainActions)
            mergedOrder + ToolbarAction.entries.filter { it !in mergedOrder }
        }
        val rawHidden = prefs[Keys.TB_HIDDEN]
        val hiddenSet = if (rawHidden != null) {
            rawHidden.split(",").mapNotNull { ToolbarAction.fromId(it.trim()) }.toSet()
        } else {
            buildSet {
                if (prefs[Keys.TB_SHOW_PROOFREAD] == false) add(ToolbarAction.PROOFREAD)
                if (prefs[Keys.TB_SHOW_BOTS] == false) add(ToolbarAction.BOTS)
                if (prefs[Keys.TB_SHOW_CLIPBOARD] == false) add(ToolbarAction.CLIPBOARD)
                if (prefs[Keys.TB_SHOW_QUICK_TOOLS] == false) add(ToolbarAction.QUICK_TOOLS)
                if (prefs[Keys.TB_SHOW_VOICE] == false) add(ToolbarAction.VOICE)
                if (prefs[Keys.TB_SHOW_PASSWORDS] == false) add(ToolbarAction.PASSWORDS)
                if (prefs[Keys.TB_SHOW_TRANSLATE] == false) add(ToolbarAction.TRANSLATE)
                if (prefs[Keys.TB_SHOW_EMOJI] == false) add(ToolbarAction.EMOJI)
                if (prefs[Keys.TB_SHOW_SETTINGS] == false) add(ToolbarAction.SETTINGS)
                ToolbarAction.entries.filter { it.isQuickInputTool && (rawOrder.isNullOrBlank() || !rawOrder.split(",").contains(it.id)) }
                    .forEach(::add)
            }
        }
        val migrated = prefs[Keys.TB_VISIBILITY_V2] == true
        return ToolbarVisibilityConfig(
            order = parsedOrder,
            hiddenActions = if (migrated) hiddenSet else hiddenSet.filterNot { ToolbarAction.wasPermanentInLegacyToolbar(it) }.toSet(),
            showQuickTools = if (migrated) prefs[Keys.TB_SHOW_QUICK_TOOLS] ?: true
                else ToolbarAction.QUICK_TOOLS !in hiddenSet,
            hiddenControls = prefs[Keys.TB_HIDDEN_CONTROLS].orEmpty().split(",").filter { it.isNotBlank() }.toSet(),
            iconOverrides = runCatching {
                val json = JSONObject(prefs[Keys.TB_ICON_OVERRIDES] ?: "{}")
                json.keys().asSequence().mapNotNull { key ->
                    json.optString(key).takeIf { it.isNotBlank() }?.let { key to it }
                }.toMap()
            }.getOrDefault(emptyMap())
        )
    }

    private val decorationStyleCount: Int by lazy {
        context.resources.getStringArray(com.example.R.array.arabic_decoration_list).size
    }

    private fun readDecorationOrder(raw: String?): List<Int> = normalizeDecorationOrder(
        raw.orEmpty().split(",").mapNotNull { it.trim().toIntOrNull() }, decorationStyleCount
    )

    val decorationOrderFlow: Flow<List<Int>> = context.bayanDataStore.data.map { prefs ->
        readDecorationOrder(prefs[Keys.DECORATION_ORDER])
    }

    suspend fun moveDecorationStyle(styleId: Int, position: Int) {
        context.bayanDataStore.edit { prefs ->
            val current = readDecorationOrder(prefs[Keys.DECORATION_ORDER])
            prefs[Keys.DECORATION_ORDER] = reorderedDecorationStyle(current, styleId, position).joinToString(",")
        }
    }

    val decorationStyleIndexFlow: Flow<Int> = context.bayanDataStore.data.map { prefs ->
        (prefs[Keys.DECORATION_STYLE_INDEX] ?: 0).coerceIn(0, 42)
    }

    suspend fun selectDecorationStyle(index: Int) {
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.DECORATION_STYLE_INDEX] = index.coerceIn(0, 42)
            prefs[Keys.DECORATION_ENABLED] = true
        }
    }

    val decorationEnabledFlow: Flow<Boolean> = context.bayanDataStore.data.map { prefs ->
        prefs[Keys.DECORATION_ENABLED] ?: true
    }

    suspend fun setDecorationEnabled(enabled: Boolean) {
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.DECORATION_ENABLED] = enabled
        }
    }

    val builtinBotOrderFlow: Flow<List<BuiltinBotAction>> = context.bayanDataStore.data.map { prefs ->
        val saved = prefs[Keys.BOT_ACTION_ORDER].orEmpty()
            .split(",")
            .mapNotNull { id -> BuiltinBotAction.entries.firstOrNull { it.id == id.trim() } }
            .distinct()
        saved + BuiltinBotAction.entries.filter { it !in saved }
    }

    val builtinBotHiddenFlow: Flow<Set<BuiltinBotAction>> = context.bayanDataStore.data.map { prefs ->
        prefs[Keys.BOT_ACTION_HIDDEN].orEmpty()
            .split(",")
            .mapNotNull { id -> BuiltinBotAction.entries.firstOrNull { it.id == id.trim() } }
            .toSet()
    }

    suspend fun updateBuiltinBotOrder(transform: (List<BuiltinBotAction>) -> List<BuiltinBotAction>) {
        context.bayanDataStore.edit { prefs ->
            val current = prefs[Keys.BOT_ACTION_ORDER].orEmpty()
                .split(",")
                .mapNotNull { id -> BuiltinBotAction.entries.firstOrNull { it.id == id.trim() } }
                .distinct()
            val base = current + BuiltinBotAction.entries.filter { it !in current }
            val next = transform(base).distinct()
            prefs[Keys.BOT_ACTION_ORDER] = next.joinToString(",") { it.id }
        }
    }

    suspend fun updateBuiltinBotHidden(transform: (Set<BuiltinBotAction>) -> Set<BuiltinBotAction>) {
        context.bayanDataStore.edit { prefs ->
            val current = prefs[Keys.BOT_ACTION_HIDDEN].orEmpty()
                .split(",")
                .mapNotNull { id -> BuiltinBotAction.entries.firstOrNull { it.id == id.trim() } }
                .toSet()
            prefs[Keys.BOT_ACTION_HIDDEN] = transform(current).joinToString(",") { it.id }
        }
    }

    suspend fun isDictionarySeeded(): Boolean =
        context.bayanDataStore.data.first()[Keys.DICT_SEEDED] == true

    suspend fun markDictionarySeeded() {
        context.bayanDataStore.edit { it[Keys.DICT_SEEDED] = true }
    }

    suspend fun setAppUiLanguage(lang: String) {
        context.bayanDataStore.edit { it[Keys.APP_UI_LANG] = lang }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.bayanDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setAppThemeMode(mode: ThemeMode) {
        context.bayanDataStore.edit { it[Keys.APP_THEME_MODE] = mode.id }
    }

    suspend fun applyThemePreset(preset: KeyboardThemePreset) {
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.PRESET_ID] = preset.id
            prefs[Keys.THEME_MODE] = if (preset.isDark) ThemeMode.DARK.id else ThemeMode.LIGHT.id
            prefs[Keys.BG_ARGB] = preset.backgroundArgb
            prefs[Keys.KEY_ARGB] = preset.keyArgb
            prefs[Keys.SPECIAL_KEY_ARGB] = preset.specialKeyArgb
            prefs[Keys.ACCENT_ARGB] = preset.accentArgb
            prefs[Keys.TEXT_ARGB] = preset.textArgb
            prefs[Keys.BACKGROUND_MODE] = KeyboardBackgroundMode.SOLID.id
            prefs[Keys.GRADIENT_END_ARGB] = preset.keyArgb
            prefs.remove(Keys.BACKGROUND_IMAGE_URI)
        }
    }

    suspend fun updateCustomThemeColors(
        backgroundArgb: Long? = null,
        keyArgb: Long? = null,
        specialKeyArgb: Long? = null,
        accentArgb: Long? = null,
        textArgb: Long? = null,
        cornerRadiusDp: Float? = null,
        showBorders: Boolean? = null
    ) {
        context.bayanDataStore.edit { prefs ->
            if (backgroundArgb != null || keyArgb != null || specialKeyArgb != null || accentArgb != null || textArgb != null) {
                prefs[Keys.THEME_MODE] = ThemeMode.CUSTOM.id
            }
            backgroundArgb?.let { prefs[Keys.BG_ARGB] = it }
            keyArgb?.let { prefs[Keys.KEY_ARGB] = it }
            specialKeyArgb?.let { prefs[Keys.SPECIAL_KEY_ARGB] = it }
            accentArgb?.let { prefs[Keys.ACCENT_ARGB] = it }
            textArgb?.let { prefs[Keys.TEXT_ARGB] = it }
            cornerRadiusDp?.let { prefs[Keys.KEY_CORNER_RADIUS] = it }
            showBorders?.let { prefs[Keys.SHOW_KEY_BORDERS] = it }
        }
    }

    suspend fun updateKeyboardBackground(
        mode: KeyboardBackgroundMode? = null,
        gradientEndArgb: Long? = null,
        imageUri: String? = null
    ) {
        context.bayanDataStore.edit { prefs ->
            mode?.let {
                prefs[Keys.THEME_MODE] = ThemeMode.CUSTOM.id
                prefs[Keys.BACKGROUND_MODE] = it.id
            }
            gradientEndArgb?.let {
                prefs[Keys.THEME_MODE] = ThemeMode.CUSTOM.id
                prefs[Keys.GRADIENT_END_ARGB] = it
            }
            imageUri?.let {
                if (prefs[Keys.BACKGROUND_IMAGE_URI] != it) {
                    writeImageOptions(prefs, KeyboardImageOptions())
                }
                prefs[Keys.THEME_MODE] = ThemeMode.CUSTOM.id
                prefs[Keys.BACKGROUND_IMAGE_URI] = it
                prefs[Keys.BACKGROUND_MODE] = KeyboardBackgroundMode.IMAGE.id
            }
        }
    }

    private fun writeImageOptions(prefs: androidx.datastore.preferences.core.MutablePreferences, options: KeyboardImageOptions) {
        val value = options.normalized()
        prefs[Keys.IMAGE_FIT] = value.fit.id
        prefs[Keys.IMAGE_ZOOM] = value.zoom
        prefs[Keys.IMAGE_X] = value.offsetX
        prefs[Keys.IMAGE_Y] = value.offsetY
        prefs[Keys.IMAGE_OPACITY] = value.opacity
    }

    suspend fun updateKeyboardImageOptions(options: KeyboardImageOptions) {
        context.bayanDataStore.edit { prefs -> writeImageOptions(prefs, options) }
    }

    suspend fun saveUserKeyboardTheme(name: String, config: KeyboardThemeConfig) {
        val cleanName = name.trim().take(40)
        if (cleanName.isBlank()) return
        val saved = UserKeyboardTheme(
            id = java.util.UUID.randomUUID().toString(),
            name = cleanName,
            config = config.copy(themeMode = ThemeMode.CUSTOM)
        )
        context.bayanDataStore.edit { prefs ->
            val current = decodeUserKeyboardThemes(prefs[Keys.USER_KEYBOARD_THEMES].orEmpty())
            prefs[Keys.USER_KEYBOARD_THEMES] = encodeUserKeyboardThemes((listOf(saved) + current).take(50))
        }
    }

    suspend fun deleteUserKeyboardTheme(id: String) {
        context.bayanDataStore.edit { prefs ->
            val remaining = decodeUserKeyboardThemes(prefs[Keys.USER_KEYBOARD_THEMES].orEmpty())
                .filterNot { it.id == id }
            prefs[Keys.USER_KEYBOARD_THEMES] = encodeUserKeyboardThemes(remaining)
        }
    }

    suspend fun applyUserKeyboardTheme(theme: UserKeyboardTheme) {
        val config = theme.config
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = ThemeMode.CUSTOM.id
            prefs[Keys.PRESET_ID] = config.presetId
            prefs[Keys.BG_ARGB] = config.backgroundArgb
            prefs[Keys.KEY_ARGB] = config.keyArgb
            prefs[Keys.SPECIAL_KEY_ARGB] = config.specialKeyArgb
            prefs[Keys.ACCENT_ARGB] = config.accentArgb
            prefs[Keys.TEXT_ARGB] = config.textArgb
            prefs[Keys.KEY_CORNER_RADIUS] = config.keyCornerRadiusDp
            prefs[Keys.SHOW_KEY_BORDERS] = config.showKeyBorders
            prefs[Keys.KEY_SHAPE] = config.keyShape.id
            prefs[Keys.FONT_STYLE] = config.fontStyle.id
            if (config.customFontId == null) prefs.remove(Keys.CUSTOM_FONT_ID)
            else prefs[Keys.CUSTOM_FONT_ID] = config.customFontId
            prefs[Keys.BACKGROUND_MODE] = config.backgroundMode.id
            prefs[Keys.GRADIENT_END_ARGB] = config.gradientEndArgb
            writeImageOptions(prefs, config.backgroundImageOptions)
            if (config.backgroundImageUri == null) {
                prefs.remove(Keys.BACKGROUND_IMAGE_URI)
            } else {
                prefs[Keys.BACKGROUND_IMAGE_URI] = config.backgroundImageUri
            }
        }
    }

    private fun encodeUserKeyboardThemes(themes: List<UserKeyboardTheme>): String = JSONArray().apply {
        themes.forEach { theme ->
            val config = theme.config
            put(JSONObject().apply {
                put("id", theme.id)
                put("name", theme.name)
                put("createdAt", theme.createdAt)
                put("presetId", config.presetId)
                put("backgroundArgb", config.backgroundArgb)
                put("keyArgb", config.keyArgb)
                put("specialKeyArgb", config.specialKeyArgb)
                put("accentArgb", config.accentArgb)
                put("textArgb", config.textArgb)
                put("keyCornerRadiusDp", config.keyCornerRadiusDp.toDouble())
                put("showKeyBorders", config.showKeyBorders)
                put("keyShape", config.keyShape.id)
                put("fontStyle", config.fontStyle.id)
                put("customFontId", config.customFontId ?: JSONObject.NULL)
                put("backgroundMode", config.backgroundMode.id)
                put("gradientEndArgb", config.gradientEndArgb)
                put("backgroundImageUri", config.backgroundImageUri ?: JSONObject.NULL)
                val image = config.backgroundImageOptions.normalized()
                put("imageFit", image.fit.id)
                put("imageZoom", image.zoom.toDouble())
                put("imageX", image.offsetX.toDouble())
                put("imageY", image.offsetY.toDouble())
                put("imageOpacity", image.opacity.toDouble())
            })
        }
    }.toString()

    private fun decodeUserKeyboardThemes(encoded: String): List<UserKeyboardTheme> = runCatching {
        val array = JSONArray(encoded)
        buildList {
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val createdAt = item.optLong("createdAt", 0L)
                val config = KeyboardThemeConfig(
                    themeMode = ThemeMode.CUSTOM,
                    presetId = item.optString("presetId", KeyboardThemePresets.midnightEmerald.id),
                    backgroundArgb = item.optLong("backgroundArgb", KeyboardThemePresets.midnightEmerald.backgroundArgb),
                    keyArgb = item.optLong("keyArgb", KeyboardThemePresets.midnightEmerald.keyArgb),
                    specialKeyArgb = item.optLong("specialKeyArgb", KeyboardThemePresets.midnightEmerald.specialKeyArgb),
                    accentArgb = item.optLong("accentArgb", KeyboardThemePresets.midnightEmerald.accentArgb),
                    textArgb = item.optLong("textArgb", KeyboardThemePresets.midnightEmerald.textArgb),
                    keyCornerRadiusDp = item.optDouble("keyCornerRadiusDp", 9.0).toFloat().coerceIn(2f, 18f),
                    showKeyBorders = item.optBoolean("showKeyBorders", true),
                    keyShape = KeyButtonShape.fromId(item.optString("keyShape")),
                    fontStyle = KeyboardFontStyle.fromId(item.optString("fontStyle")),
                    customFontId = item.optString("customFontId").takeUnless { it.isBlank() || it == "null" },
                    customFontPath = fontFile(item.optString("customFontId"))?.absolutePath,
                    backgroundMode = KeyboardBackgroundMode.fromId(item.optString("backgroundMode")),
                    gradientEndArgb = item.optLong("gradientEndArgb", KeyboardThemePresets.midnightEmerald.keyArgb),
                    backgroundImageUri = if (item.isNull("backgroundImageUri")) null else {
                        item.optString("backgroundImageUri").takeIf(String::isNotBlank)
                    },
                    backgroundImageOptions = KeyboardImageOptions(
                        fit = KeyboardImageFit.fromId(item.optString("imageFit")),
                        zoom = item.optDouble("imageZoom", 1.0).toFloat(),
                        offsetX = item.optDouble("imageX", 0.0).toFloat(),
                        offsetY = item.optDouble("imageY", 0.0).toFloat(),
                        opacity = item.optDouble("imageOpacity", 1.0).toFloat()
                    ).normalized()
                )
                add(
                    UserKeyboardTheme(
                        id = item.optString("id").ifBlank { "legacy-$createdAt-$index" },
                        name = item.optString("name").ifBlank { "My Theme" },
                        config = config,
                        createdAt = createdAt
                    )
                )
            }
        }.sortedByDescending { it.createdAt }
    }.getOrDefault(emptyList())

    suspend fun updateSizeConfig(transform: (KeyboardSizeConfig) -> KeyboardSizeConfig) {
        val current = sizeConfigFlow.first()
        val next = transform(current)
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.HEIGHT_SCALE] = next.heightScale.coerceIn(0.78f, 1.35f)
            prefs[Keys.FONT_SCALE] = next.fontScale.coerceIn(0.85f, 1.30f)
            prefs[Keys.TOOLBAR_ICON_SCALE] = next.toolbarIconScale.coerceIn(0.75f, 1.5f)
            prefs[Keys.QUICK_TOOLS_SECOND_ROW] = next.quickToolsSecondRow
            prefs[Keys.QUICK_TOOLS_EXPANDED] = next.quickToolsExpanded
            prefs[Keys.BOTTOM_PADDING] = next.bottomPaddingDp.coerceIn(0f, 32f)
            prefs[Keys.SHOW_NUMBER_ROW] = next.showNumberRow
            prefs[Keys.NUMBER_ROW_STYLE] = next.numberRowStyle.id
            prefs[Keys.TOOLBAR_BUTTON_STYLE] = next.toolbarButtonStyle.id
            prefs[Keys.HAPTIC_FEEDBACK] = next.hapticFeedback
            prefs[Keys.SOUND_FEEDBACK] = next.soundFeedback
            prefs[Keys.AUTO_CAPITALIZE] = next.autoCapitalize
            prefs[Keys.AUTO_SWITCH_LANG] = next.autoSwitchLanguage
            prefs[Keys.LEARNING_ENABLED] = next.learningEnabled
            prefs[Keys.ONE_HANDED_MODE] = next.oneHandedMode.id
            prefs[Keys.SPLIT_KEYBOARD] = next.splitKeyboard
            prefs[Keys.INCOGNITO_MODE] = next.incognitoMode
            prefs[Keys.AUTO_CORRECT_ENABLED] = next.autoCorrectEnabled
            prefs[Keys.SHOW_SUGGESTIONS] = next.showSuggestions
            prefs[Keys.GLIDE_TYPING] = next.glideTyping
        }
    }

    suspend fun toggleLanguageEnabled(language: KeyboardLanguage) {
        val current = enabledLanguagesFlow.first().toMutableList()
        if (current.contains(language)) {
            if (current.size > 1) {
                current.remove(language)
            }
        } else {
            current.add(language)
        }
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.ENABLED_LANGUAGES] = current.joinToString(",") { it.code }
            val active = KeyboardLanguage.fromCode(prefs[Keys.ACTIVE_LANGUAGE])
            if (!current.contains(active)) {
                prefs[Keys.ACTIVE_LANGUAGE] = current.first().code
            }
        }
    }

    suspend fun setActiveLanguage(language: KeyboardLanguage) {
        context.bayanDataStore.edit { it[Keys.ACTIVE_LANGUAGE] = language.code }
    }

    suspend fun selectAiProvider(provider: AiProviderType) {
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.AI_PROVIDER] = provider.id
            if (provider != AiProviderType.CUSTOM) {
                prefs[Keys.ACTIVE_CUSTOM_ID] = -1L
                prefs[Keys.ACTIVE_CUSTOM_NAME] = ""
            }
        }
    }

    suspend fun selectChatAiProvider(provider: AiProviderType) {
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.CHAT_AI_PROVIDER] = provider.id
            if (provider == AiProviderType.CUSTOM && prefs[Keys.CHAT_CUSTOM_BASE_URL].isNullOrBlank()) {
                prefs[Keys.CHAT_CUSTOM_ID] = prefs[Keys.ACTIVE_CUSTOM_ID] ?: -1L
                prefs[Keys.CHAT_CUSTOM_NAME] = prefs[Keys.ACTIVE_CUSTOM_NAME].orEmpty()
                prefs[Keys.CHAT_CUSTOM_API_KEY] = prefs[Keys.aiKeyFor(provider.id)].orEmpty()
                prefs[Keys.CHAT_CUSTOM_BASE_URL] = prefs[Keys.AI_CUSTOM_BASE_URL] ?: provider.defaultBaseUrl
            }
            if (prefs[Keys.chatAiModelFor(provider.id)].isNullOrBlank()) {
                val existing = prefs[Keys.aiModelFor(provider.id)].orEmpty().trim()
                prefs[Keys.chatAiModelFor(provider.id)] = existing.ifBlank { provider.defaultModel }
            }
        }
    }

    suspend fun activateChatCustomProvider(
        customId: Long,
        name: String,
        baseUrl: String,
        apiKey: String,
        model: String
    ) {
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.CHAT_AI_PROVIDER] = AiProviderType.CUSTOM.id
            prefs[Keys.CHAT_CUSTOM_ID] = customId
            prefs[Keys.CHAT_CUSTOM_NAME] = name.trim()
            prefs[Keys.CHAT_CUSTOM_BASE_URL] = baseUrl.trim()
            prefs[Keys.CHAT_CUSTOM_API_KEY] = apiKey.trim()
            prefs[Keys.chatAiKeyFor(AiProviderType.CUSTOM.id)] = apiKey.trim()
            prefs[Keys.chatAiModelFor(AiProviderType.CUSTOM.id)] = model.trim().ifBlank { AiProviderType.CUSTOM.defaultModel }
        }
    }

    suspend fun selectChatAiModel(provider: AiProviderType, model: String) {
        context.bayanDataStore.edit {
            it[Keys.chatAiModelFor(provider.id)] = model.trim().ifBlank { provider.defaultModel }
        }
    }

    suspend fun updateChatAiCredentials(
        provider: AiProviderType,
        apiKey: String,
        model: String,
        customBaseUrl: String? = null
    ) {
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.CHAT_AI_PROVIDER] = provider.id
            prefs[Keys.chatAiKeyFor(provider.id)] = apiKey.trim()
            prefs[Keys.chatAiModelFor(provider.id)] = model.trim().ifBlank { provider.defaultModel }
            if (provider == AiProviderType.CUSTOM) {
                prefs[Keys.CHAT_CUSTOM_API_KEY] = apiKey.trim()
                customBaseUrl?.takeIf { it.isNotBlank() }?.let { prefs[Keys.CHAT_CUSTOM_BASE_URL] = it.trim() }
            }
        }
    }

    suspend fun activateCustomProvider(
        customId: Long,
        name: String,
        baseUrl: String,
        apiKey: String,
        model: String
    ) {
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.AI_PROVIDER] = AiProviderType.CUSTOM.id
            prefs[Keys.ACTIVE_CUSTOM_ID] = customId
            prefs[Keys.ACTIVE_CUSTOM_NAME] = name.trim()
            prefs[Keys.AI_CUSTOM_BASE_URL] = baseUrl.trim()
            prefs[Keys.aiKeyFor(AiProviderType.CUSTOM.id)] = apiKey.trim()
            prefs[Keys.aiModelFor(AiProviderType.CUSTOM.id)] = model.trim()
        }
    }

    suspend fun updateAiCredentials(
        provider: AiProviderType,
        apiKey: String,
        model: String,
        customBaseUrl: String? = null
    ) {
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.AI_PROVIDER] = provider.id
            prefs[Keys.aiKeyFor(provider.id)] = apiKey.trim()
            prefs[Keys.aiModelFor(provider.id)] = model.trim().ifBlank { provider.defaultModel }
            customBaseUrl?.let { prefs[Keys.AI_CUSTOM_BASE_URL] = it.trim() }
        }
    }

    suspend fun updateTranslationConfig(
        provider: TranslationProviderType,
        apiKey: String,
        endpoint: String,
        targetLanguage: TargetTranslateLanguage
    ) {
        context.bayanDataStore.edit { prefs ->
            val prior = TranslationProviderType.fromId(prefs[Keys.TRANSLATION_PROVIDER])
            if (prior != provider && prior != TranslationProviderType.USE_AI) {
                prefs[Keys.translationKeyFor(prior.id)] = prefs[Keys.TRANSLATION_API_KEY].orEmpty()
                prefs[Keys.translationEndpointFor(prior.id)] =
                    prefs[Keys.TRANSLATION_ENDPOINT]?.takeIf(String::isNotBlank) ?: prior.defaultEndpoint
            }
            prefs[Keys.TRANSLATION_PROVIDER] = provider.id
            prefs[Keys.TRANSLATION_API_KEY] = apiKey.trim()
            prefs[Keys.TRANSLATION_ENDPOINT] = endpoint.trim().ifBlank { provider.defaultEndpoint }
            if (provider != TranslationProviderType.USE_AI) {
                prefs[Keys.translationKeyFor(provider.id)] = apiKey.trim()
                prefs[Keys.translationEndpointFor(provider.id)] = endpoint.trim().ifBlank { provider.defaultEndpoint }
            }
            prefs[Keys.TARGET_TRANSLATE_LANG] = targetLanguage.code
        }
    }

    suspend fun saveYouSearchApiKey(apiKey: String) {
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.YOU_SEARCH_API_KEY] = apiKey.trim()
        }
    }

    suspend fun setTargetTranslateLanguage(targetLanguage: TargetTranslateLanguage) {
        context.bayanDataStore.edit { it[Keys.TARGET_TRANSLATE_LANG] = targetLanguage.code }
    }

    suspend fun setKeyShape(shape: KeyButtonShape) {
        context.bayanDataStore.edit { it[Keys.KEY_SHAPE] = shape.id }
    }

    suspend fun setKeyboardFontStyle(style: KeyboardFontStyle) {
        context.bayanDataStore.edit { it[Keys.FONT_STYLE] = style.id }
    }

    suspend fun updateGradualPasteConfig(transform: (GradualPasteConfig) -> GradualPasteConfig) {
        val current = gradualPasteConfigFlow.first()
        val next = transform(current)
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.GP_ENABLED] = next.enabled
            prefs[Keys.GP_MODE] = next.mode.id
            prefs[Keys.GP_CHAR_SPEED] = next.charSpeed.coerceIn(1, 50)
            prefs[Keys.GP_WORD_SPEED] = next.wordSpeed.coerceIn(1, 50)
            prefs[Keys.GP_SPACE_RHYTHM] = next.spaceNewlineRhythm.coerceIn(1, 50)
            prefs[Keys.GP_ARROW_SPEED] = next.arrowNavSpeed.coerceIn(1, 50)
            prefs[Keys.GP_NATURAL_PULSE] = next.naturalRhythmPulse.coerceIn(1, 50)
            prefs[Keys.GP_BREATH_INTENSITY] = next.breathIntensity.coerceIn(1, 50)
            prefs[Keys.GP_CHARS_BEFORE_BREATH] = next.charsBeforeBreath.coerceIn(1, 50)
            prefs[Keys.GP_BREATH_DURATION] = next.breathPauseDuration.coerceIn(1, 50)
            prefs[Keys.GP_START_DELAY] = next.startDelay.coerceIn(1, 50)
        }
    }


    val chatShowReasoningFlow: Flow<Boolean> = context.bayanDataStore.data.map { prefs ->
        prefs[Keys.CHAT_SHOW_REASONING] ?: true
    }

    suspend fun setChatShowReasoning(visible: Boolean) {
        context.bayanDataStore.edit { it[Keys.CHAT_SHOW_REASONING] = visible }
    }

    val chatSessionsFlow: Flow<List<ChatSession>> = context.bayanDataStore.data.map { prefs ->
        decodeChatSessions(prefs[Keys.CHAT_SESSIONS].orEmpty())
    }

    suspend fun saveChatSession(session: ChatSession) = editChatSessions { current ->
        val previous = current.firstOrNull { it.id == session.id }
        current.filterNot { it.id == session.id } + session.copy(pinned = previous?.pinned ?: session.pinned)
    }

    suspend fun setChatSessionPinned(id: Long, pinned: Boolean) = editChatSessions { current ->
        current.map { if (it.id == id) it.copy(pinned = pinned) else it }
    }

    suspend fun deleteChatSession(id: Long) = editChatSessions { current ->
        current.filterNot { it.id == id }
    }

    private suspend fun editChatSessions(update: (List<ChatSession>) -> List<ChatSession>) {
        context.bayanDataStore.edit { preferences ->
            val current = decodeChatSessions(preferences[Keys.CHAT_SESSIONS].orEmpty())
            preferences[Keys.CHAT_SESSIONS] = encodeChatSessions(update(current))
        }
    }

    private fun encodeChatSessions(sessions: List<ChatSession>): String = JSONArray().apply {
        sessions.forEach { session ->
            put(JSONObject().apply {
                put("id", session.id)
                put("title", session.title)
                put("pinned", session.pinned)
                put("updatedAt", session.updatedAt)
                put("messages", JSONArray().apply {
                    session.messages.forEach { message ->
                        put(JSONObject().apply {
                            put("id", message.id)
                            put("text", message.text)
                            put("user", message.isUser)
                            put("error", message.isError)
                            put("responseIncomplete", message.responseIncomplete)
                            if (!message.isUser && message.reasoning.isNotBlank()) put("reasoning", message.reasoning)
                            put("attachments", JSONArray().apply {
                                message.attachments.forEach { attachment ->
                                    put(JSONObject().apply {
                                        put("uri", attachment.uri.toString())
                                        put("name", attachment.name)
                                        put("mime", attachment.mimeType)
                                        put("size", attachment.sizeBytes)
                                        put("extracted", attachment.extractedText ?: JSONObject.NULL)
                                    })
                                }
                            })
                        })
                    }
                })
            })
        }
    }.toString()

    private fun decodeChatSessions(raw: String): List<ChatSession> = runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val messagesJson = item.optJSONArray("messages") ?: JSONArray()
                val messages = buildList {
                    for (j in 0 until messagesJson.length()) {
                        val message = messagesJson.optJSONObject(j) ?: continue
                        val attachmentsJson = message.optJSONArray("attachments") ?: JSONArray()
                        val attachments = buildList {
                            for (k in 0 until attachmentsJson.length()) {
                                val attachment = attachmentsJson.optJSONObject(k) ?: continue
                                add(ChatAttachment(
                                    uri = Uri.parse(attachment.optString("uri")),
                                    name = attachment.optString("name", "attachment"),
                                    mimeType = attachment.optString("mime", "application/octet-stream"),
                                    sizeBytes = attachment.optLong("size", 0L),
                                    extractedText = attachment.optString("extracted").takeIf { it.isNotBlank() }
                                ))
                            }
                        }
                        add(ChatMessage(
                            id = message.optLong("id"),
                            text = message.optString("text"),
                            isUser = message.optBoolean("user"),
                            attachments = attachments,
                            isError = message.optBoolean("error"),
                            responseIncomplete = message.optBoolean("responseIncomplete"),
                            reasoning = message.optString("reasoning")
                        ))
                    }
                }
                add(ChatSession(item.optLong("id"), item.optString("title", "محادثة"), messages, item.optBoolean("pinned"), item.optLong("updatedAt")))
            }
        }.sortedWith(compareByDescending<ChatSession> { it.pinned }.thenByDescending { it.updatedAt })
    }.getOrDefault(emptyList())

    suspend fun exportSettingsJson(themeImages: JSONObject): JSONArray {
        val snapshot = context.bayanDataStore.data.first()
        val profileImages = readProfiles(snapshot[Keys.KEYBOARD_PROFILES]).flatMap { profile ->
            val values = profile.optJSONArray("values") ?: JSONArray()
            (0 until values.length()).mapNotNull { values.optJSONObject(it)?.takeIf { value ->
                value.optString("name") == Keys.BACKGROUND_IMAGE_URI.name
            }?.optString("value") }
        }
        val paths = listOfNotNull(snapshot[Keys.BACKGROUND_IMAGE_URI]) + profileImages +
            decodeUserKeyboardThemes(snapshot[Keys.USER_KEYBOARD_THEMES].orEmpty())
                .mapNotNull { it.config.backgroundImageUri }
        var remaining = MAX_BACKUP_IMAGE_BYTES
        for (path in paths.filter { it.isNotBlank() }.distinct()) {
            val bytes = checkNotNull(context.contentResolver.openInputStream(Uri.parse(path))).use {
                it.readBackupBytes(remaining)
            }
            remaining -= bytes.size
            themeImages.put(path, Base64.encodeToString(bytes, Base64.NO_WRAP))
        }
        return JSONArray().apply {
            snapshot.asMap().forEach { (key, value) ->
                if (key == Keys.VAULT_LOCK || key == Keys.VAULT_METHOD || key == Keys.VAULT_UNLOCK_SECONDS || key == Keys.IMPORTED_FONTS) return@forEach
                val item = JSONObject().put("name", key.name)
                when (value) {
                    is Boolean -> item.put("type", "boolean").put("value", value)
                    is Int -> item.put("type", "int").put("value", value)
                    is Long -> item.put("type", "long").put("value", value)
                    is Float -> item.put("type", "float").put("value", value.toDouble())
                    is String -> item.put("type", "string").put("value", value)
                }
                put(item)
            }
        }
    }

    fun existingPasswordIcon(path: String?): File? {
        val library = File(context.filesDir, "password_icon_library").canonicalFile
        val file = path?.takeIf { it.isNotBlank() }?.let { File(it).canonicalFile } ?: return null
        return file.takeIf { it.toPath().startsWith(library.toPath()) && it.isFile }
    }

    fun exportPasswordIcons(paths: List<String>): JSONObject = JSONObject().apply {
        var remaining = MAX_BACKUP_IMAGE_BYTES
        for (path in paths.distinct()) {
            val file = existingPasswordIcon(path) ?: continue
            val bytes = file.inputStream().use { it.readBackupBytes(remaining) }
            remaining -= bytes.size
            put(path, Base64.encodeToString(bytes, Base64.NO_WRAP))
        }
    }

    fun restorePasswordIcons(images: JSONObject): Map<String, String> =
        restoreBackupImages(images, File(context.filesDir, "password_icon_library/Restored backup"))
            .mapValues { (_, file) -> file.absolutePath }

    private fun restoreBackupImages(images: JSONObject, folder: File): Map<String, File> {
        if (images.length() == 0) return emptyMap()
        check(folder.mkdirs() || folder.isDirectory)
        var remaining = MAX_BACKUP_IMAGE_BYTES
        return images.keys().asSequence().associateWith { path ->
            val encoded = images.getString(path)
            require(encoded.length <= ((remaining + 2) / 3) * 4)
            val bytes = Base64.decode(encoded, Base64.NO_WRAP)
            require(bytes.size <= remaining)
            remaining -= bytes.size
            File(folder, UUID.randomUUID().toString()).apply { writeBytes(bytes) }
        }
    }

    private val themeKeys = setOf(Keys.THEME_MODE, Keys.APP_THEME_MODE, Keys.APP_ACCENT_COLOR,
        Keys.APP_BACKGROUND_STYLE, Keys.APP_FONT_SCALE, Keys.PRESET_ID, Keys.BG_ARGB, Keys.KEY_ARGB, Keys.SPECIAL_KEY_ARGB,
        Keys.ACCENT_ARGB, Keys.TEXT_ARGB, Keys.KEY_CORNER_RADIUS, Keys.SHOW_KEY_BORDERS, Keys.KEY_SHAPE,
        Keys.FONT_STYLE, Keys.CUSTOM_FONT_ID, Keys.IMPORTED_FONTS, Keys.BACKGROUND_MODE, Keys.GRADIENT_END_ARGB, Keys.BACKGROUND_IMAGE_URI,
        Keys.IMAGE_FIT, Keys.IMAGE_ZOOM, Keys.IMAGE_X, Keys.IMAGE_Y, Keys.IMAGE_OPACITY,
        Keys.USER_KEYBOARD_THEMES, Keys.KEYBOARD_PROFILES)

    private val profileKeys get() = (themeKeys - setOf(Keys.APP_THEME_MODE, Keys.APP_ACCENT_COLOR, Keys.APP_BACKGROUND_STYLE, Keys.APP_FONT_SCALE,
        Keys.USER_KEYBOARD_THEMES, Keys.KEYBOARD_PROFILES, Keys.IMPORTED_FONTS)) + setOf(
        Keys.HEIGHT_SCALE, Keys.FONT_SCALE, Keys.BOTTOM_PADDING, Keys.TOOLBAR_ICON_SCALE, Keys.TOOLBAR_BUTTON_STYLE,
        Keys.QUICK_TOOLS_SECOND_ROW, Keys.QUICK_TOOLS_EXPANDED, Keys.SHOW_NUMBER_ROW, Keys.NUMBER_ROW_STYLE,
        Keys.SHOW_SUGGESTIONS, Keys.GLIDE_TYPING, Keys.AUTO_CORRECT_ENABLED, Keys.HAPTIC_FEEDBACK, Keys.SOUND_FEEDBACK,
        Keys.AUTO_CAPITALIZE, Keys.AUTO_SWITCH_LANG, Keys.LEARNING_ENABLED, Keys.ONE_HANDED_MODE, Keys.SPLIT_KEYBOARD,
        Keys.ENABLED_LANGUAGES, Keys.ACTIVE_LANGUAGE, Keys.TB_ORDER, Keys.TB_HIDDEN, Keys.TB_VISIBILITY_V2,
        Keys.TB_HIDDEN_CONTROLS, Keys.TB_ICON_OVERRIDES, Keys.TB_SHOW_PROOFREAD, Keys.TB_SHOW_BOTS,
        Keys.TB_SHOW_CLIPBOARD, Keys.TB_SHOW_QUICK_TOOLS, Keys.TB_SHOW_VOICE, Keys.TB_SHOW_PASSWORDS,
        Keys.TB_SHOW_TRANSLATE, Keys.TB_SHOW_EMOJI, Keys.TB_SHOW_SETTINGS, Keys.BOT_TOOLBAR_ORDER,
        Keys.BOT_ACTION_ORDER, Keys.BOT_ACTION_HIDDEN, Keys.DECORATION_ENABLED, Keys.DECORATION_STYLE_INDEX, Keys.DECORATION_ORDER,
        Keys.GP_ENABLED, Keys.GP_MODE, Keys.GP_CHAR_SPEED, Keys.GP_WORD_SPEED, Keys.GP_SPACE_RHYTHM,
        Keys.GP_ARROW_SPEED, Keys.GP_NATURAL_PULSE, Keys.GP_BREATH_INTENSITY, Keys.GP_CHARS_BEFORE_BREATH,
        Keys.GP_BREATH_DURATION, Keys.GP_START_DELAY
    )

    private fun readProfiles(raw: String?): List<JSONObject> = runCatching {
        val array = JSONArray(raw ?: "[]")
        (0 until array.length()).mapNotNull(array::optJSONObject)
    }.getOrDefault(emptyList())

    val keyboardProfilesFlow get() = context.bayanDataStore.data.map { prefs ->
        readProfiles(prefs[Keys.KEYBOARD_PROFILES]).map { it.getString("name") }
    }

    suspend fun saveKeyboardProfile(name: String) {
        val label = name.trim().take(50)
        if (label.isEmpty()) return
        context.bayanDataStore.edit { prefs ->
            val values = JSONArray()
            prefs.asMap().filterKeys { it in profileKeys }.forEach { (key, value) ->
                val type = when (value) {
                    is Boolean -> "boolean"
                    is Int -> "int"
                    is Long -> "long"
                    is Float -> "float"
                    is String -> "string"
                    else -> return@forEach
                }
                values.put(JSONObject().put("name", key.name).put("type", type)
                    .put("value", if (value is Float) value.toDouble() else value))
            }
            val profiles = readProfiles(prefs[Keys.KEYBOARD_PROFILES]).filterNot { it.optString("name") == label }
            prefs[Keys.KEYBOARD_PROFILES] = JSONArray(listOf(JSONObject().put("name", label).put("values", values)) + profiles).toString()
        }
    }

    suspend fun deleteKeyboardProfile(name: String) {
        context.bayanDataStore.edit { prefs ->
            prefs[Keys.KEYBOARD_PROFILES] = JSONArray(readProfiles(prefs[Keys.KEYBOARD_PROFILES])
                .filterNot { it.optString("name") == name }).toString()
        }
    }

    suspend fun applyKeyboardProfile(name: String) {
        context.bayanDataStore.edit { prefs ->
            val values = readProfiles(prefs[Keys.KEYBOARD_PROFILES]).find { it.optString("name") == name }
                ?.optJSONArray("values") ?: return@edit
            val allowed = profileKeys.mapTo(mutableSetOf()) { it.name }
            profileKeys.forEach { prefs.remove(it) }
            for (i in 0 until values.length()) {
                val row = values.optJSONObject(i) ?: continue
                val key = row.optString("name").takeIf { it in allowed } ?: continue
                when (row.optString("type")) {
                    "string" -> prefs[stringPreferencesKey(key)] = row.optString("value")
                    "int" -> prefs[intPreferencesKey(key)] = row.optInt("value")
                    "long" -> prefs[longPreferencesKey(key)] = row.optLong("value")
                    "float" -> prefs[floatPreferencesKey(key)] = row.optDouble("value").toFloat()
                    "boolean" -> prefs[booleanPreferencesKey(key)] = row.optBoolean("value")
                }
            }
        }
    }

    suspend fun importSettingsJson(settingsJson: JSONArray, themeImages: JSONObject? = null,
        themes: Boolean = true, settings: Boolean = true, replace: Boolean = themeImages != null,
        fontData: JSONArray? = null) {
        val restoredFonts = if (themes && fontData != null) importedFontFiles.restore(fontData) else null
        val themeNames = themeKeys.mapTo(mutableSetOf()) { it.name }
        fun included(name: String) = name !in setOf(Keys.VAULT_LOCK.name, Keys.VAULT_METHOD.name, Keys.VAULT_UNLOCK_SECONDS.name, Keys.IMPORTED_FONTS.name) && (if (name in themeNames) themes else settings)
        val localImages = themeImages?.let { images ->
            restoreBackupImages(images, File(context.filesDir, "restored-keyboard-backgrounds"))
                .mapValues { (_, file) -> Uri.fromFile(file).toString() }
        }
        context.bayanDataStore.edit { prefs ->
            if (restoredFonts != null) prefs[Keys.IMPORTED_FONTS] = importedFontFiles.encode(restoredFonts.fonts)
            if (replace) {
                prefs.asMap().keys.filter { included(it.name) }.forEach { prefs.remove(it) }
            }
            val importedNames = (0 until settingsJson.length()).mapNotNull {
                settingsJson.optJSONObject(it)?.optString("name")?.takeIf(String::isNotBlank)
            }.toSet()
            if (settings && Keys.TB_HIDDEN.name in importedNames && Keys.TB_VISIBILITY_V2.name !in importedNames) {
                prefs.remove(Keys.TB_VISIBILITY_V2)
                prefs.remove(Keys.TB_HIDDEN_CONTROLS)
            }
            for (index in 0 until settingsJson.length()) {
                val item = settingsJson.optJSONObject(index) ?: continue
                val name = item.optString("name").takeIf { it.isNotBlank() } ?: continue
                if (!included(name)) continue
                val type = item.optString("type")
                when (type) {
                    "boolean" -> prefs[booleanPreferencesKey(name)] = item.optBoolean("value")
                    "int" -> prefs[intPreferencesKey(name)] = item.optInt("value")
                    "long" -> prefs[longPreferencesKey(name)] = item.optLong("value")
                    "float" -> prefs[floatPreferencesKey(name)] = item.optDouble("value").toFloat()
                    "string" -> {
                        val value = item.optString("value")
                        when {
                            name == Keys.CUSTOM_FONT_ID.name && restoredFonts != null ->
                                restoredFonts.oldToNew[value]?.let { prefs[Keys.CUSTOM_FONT_ID] = it }
                            name == Keys.BACKGROUND_IMAGE_URI.name && localImages != null ->
                                localImages[value]?.let { prefs[Keys.BACKGROUND_IMAGE_URI] = it }
                            name == Keys.KEYBOARD_PROFILES.name -> {
                                val profiles = readProfiles(value)
                                profiles.forEach { profile ->
                                    val values = profile.optJSONArray("values") ?: JSONArray()
                                    for (i in values.length() - 1 downTo 0) {
                                        val entry = values.optJSONObject(i) ?: continue
                                        when (entry.optString("name")) {
                                            Keys.BACKGROUND_IMAGE_URI.name -> if (localImages != null) {
                                                val local = localImages[entry.optString("value")]
                                                if (local != null) entry.put("value", local) else values.remove(i)
                                            }
                                            Keys.CUSTOM_FONT_ID.name -> if (restoredFonts != null) {
                                                val local = restoredFonts.oldToNew[entry.optString("value")]
                                                if (local != null) entry.put("value", local) else values.remove(i)
                                            }
                                        }
                                    }
                                }
                                prefs[Keys.KEYBOARD_PROFILES] = JSONArray(profiles).toString()
                            }
                            name == Keys.USER_KEYBOARD_THEMES.name ->
                                prefs[Keys.USER_KEYBOARD_THEMES] = encodeUserKeyboardThemes(
                                    decodeUserKeyboardThemes(value).map { theme ->
                                        theme.copy(config = theme.config.copy(
                                            backgroundImageUri = if (localImages != null)
                                                theme.config.backgroundImageUri?.let(localImages::get) else theme.config.backgroundImageUri,
                                            customFontId = if (restoredFonts != null)
                                                theme.config.customFontId?.let(restoredFonts.oldToNew::get) else theme.config.customFontId,
                                            customFontPath = null
                                        ))
                                    }
                                )
                            else -> prefs[stringPreferencesKey(name)] = value
                        }
                    }
                }
            }
        }
    }

    suspend fun updateToolbarVisibility(transform: (ToolbarVisibilityConfig) -> ToolbarVisibilityConfig) {
        context.bayanDataStore.edit { prefs ->
            val current = readToolbarVisibility(prefs)
            val next = transform(current)
            if (next.order != current.order) {
                prefs[Keys.TB_ORDER] = next.order.joinToString(",") { it.id }
            }
            prefs[Keys.TB_HIDDEN] = next.hiddenActions.joinToString(",") { it.id }
            prefs[Keys.TB_VISIBILITY_V2] = true
            prefs[Keys.TB_HIDDEN_CONTROLS] = next.hiddenControls.joinToString(",")
            prefs[Keys.TB_ICON_OVERRIDES] = JSONObject(next.iconOverrides).toString()
            prefs[Keys.TB_SHOW_PROOFREAD] = next.showProofread
            prefs[Keys.TB_SHOW_BOTS] = next.showBots
            prefs[Keys.TB_SHOW_CLIPBOARD] = next.showClipboard
            prefs[Keys.TB_SHOW_QUICK_TOOLS] = next.showQuickTools
            prefs[Keys.TB_SHOW_VOICE] = next.showVoice
            prefs[Keys.TB_SHOW_PASSWORDS] = next.showPasswords
            prefs[Keys.TB_SHOW_TRANSLATE] = next.showTranslate
            prefs[Keys.TB_SHOW_EMOJI] = next.showEmoji
            prefs[Keys.TB_SHOW_SETTINGS] = next.showSettings
        }
    }
}

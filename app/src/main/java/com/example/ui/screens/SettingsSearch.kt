package com.example.ui.screens

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import com.example.data.model.BuiltinBotAction
import com.example.data.model.AiProviderType
import com.example.data.model.KeyboardLanguage
import com.example.data.model.ToolbarAction
import com.example.data.model.TranslationProviderType
import com.example.data.model.KeyboardThemePresets
import com.example.data.model.UserKeyboardTheme
import com.example.data.model.KeyButtonShape
import com.example.data.model.KeyboardFontStyle
import com.example.data.model.GradualPasteMode
import com.example.data.model.NumberRowStyle
import com.example.data.model.ThemeMode
import java.util.Locale

internal enum class SettingsDestination { THEME, AI, APP_APPEARANCE, AUDIO, CHAT, CLIPBOARD, BACKUP, PASSWORDS, BOTS, ABOUT, NOTES }

internal data class SettingsSearchEntry(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val destination: SettingsDestination,
    val section: String = "",
    val group: String = "",
    val keywords: String = "",
    val target: String = ""
)

// Each entry identifies the page and the expandable section that actually owns the setting.
internal val settingsSearchEntries: List<SettingsSearchEntry> = buildList {
    add(SettingsSearchEntry("page_ai", "الإعدادات والذكاء", "Settings & AI", SettingsDestination.AI, group = "provider"))
    add(SettingsSearchEntry("page_theme", "المظهر واللوحة", "Appearance & Keyboard", SettingsDestination.THEME, "APPEARANCE", "presets"))
    add(SettingsSearchEntry("page_app_appearance", "مظهر التطبيق", "App appearance", SettingsDestination.APP_APPEARANCE))
    add(SettingsSearchEntry("page_clipboard", "الحافظة والقاموس", "Clipboard & Dictionary", SettingsDestination.CLIPBOARD))
    add(SettingsSearchEntry("page_backup", "النسخ الاحتياطي", "Backup & Restore", SettingsDestination.BACKUP))
    add(SettingsSearchEntry("page_passwords", "مدير كلمات المرور", "Password Manager", SettingsDestination.PASSWORDS))
    add(SettingsSearchEntry("page_notes", "ملاحظاتي", "Notes", SettingsDestination.NOTES, keywords = "ملاحظة الملاحظات مجلدات notes folders"))
    add(SettingsSearchEntry("page_bots", "المساعد والروبوتات", "Bots & Assistant", SettingsDestination.BOTS))
    add(SettingsSearchEntry("page_audio", "التفريغ الصوتي", "Audio Transcription", SettingsDestination.AUDIO))
    add(SettingsSearchEntry("page_about", "حول بيان", "About Bayan", SettingsDestination.ABOUT))
    fun theme(section: String, group: String, vararg labels: Pair<String, String>) {
        labels.forEachIndexed { index, (ar, en) ->
            add(SettingsSearchEntry("theme_$group$index", ar, en, SettingsDestination.THEME, section, group))
        }
    }
    theme("APPEARANCE", "presets", "الوضع والثيمات الجاهزة" to "Theme mode and presets")
    theme("APPEARANCE", "background", "خلفية لوحة المفاتيح" to "Keyboard background",
        "صورة خلفية لوحة المفاتيح" to "Keyboard background image", "لون التدرج" to "Gradient color")
    theme("APPEARANCE", "colors", "ألوان المفاتيح والخلفية" to "Keyboard and key colors",
        "لون الحروف" to "Key letters color", "شكل المفاتيح" to "Key shape",
        "استدارة حواف المفاتيح" to "Key corner radius", "إظهار حدود المفاتيح" to "Show key borders")
    theme("APPEARANCE", "font", "خط لوحة المفاتيح" to "Keyboard font")
    theme("KEYBOARD", "size", "ارتفاع لوحة المفاتيح" to "Keyboard height",
        "حجم خط المفاتيح" to "Key font size", "المسافة السفلية" to "Bottom padding")
    theme("KEYBOARD", "input", "إظهار صف الأرقام بالأعلى" to "Show top number row",
        "نوع أرقام صف الأرقام" to "Number row numerals", "إظهار شريط الاقتراحات" to "Show suggestion strip",
        "اهتزاز اللمس عند الضغط" to "Haptic feedback", "الكتابة بحروف كبيرة تلقائياً" to "Auto capitalize")
    theme("KEYBOARD", "paste", "اللصق والإدخال التدريجي" to "Gradual paste and typing",
        "سرعة الحروف" to "Character speed", "سرعة الكلمات" to "Word speed",
        "إيقاع المسافات والأسطر" to "Space and newline rhythm", "سرعة التنقل بالأسهم" to "Arrow navigation speed",
        "النبض الإيقاعي الطبيعي" to "Natural rhythm pulse", "شدة الأنفاس" to "Breath intensity",
        "عدد الحروف قبل النفس" to "Characters before breath", "مدة وقفة النفس" to "Breath pause duration",
        "التأخير قبل البدء" to "Start delay")
    theme("KEYBOARD", "languages", "اللغات والتعلم" to "Languages and learning",
        "التبديل التلقائي للغة أثناء الكتابة" to "Auto switch language while typing",
        "التعلم المستمر من كتاباتك للاقتراحات" to "Continuous learning for suggestions")
    KeyboardLanguage.entries.forEach { language ->
        add(SettingsSearchEntry("language_${language.code}", language.labelAr, language.labelEn,
            SettingsDestination.THEME, "KEYBOARD", "languages", "لغة لغات language keyboard"))
    }
    theme("TOOLBAR", "toolbar", "حجم أيقونات شريط اللوحة" to "Toolbar icon size",
        "تغيير أيقونة تخصيص الشريط" to "Change toolbar customization icon",
        "إظهار الأدوات المحددة في صف ثانٍ" to "Show selected tools in a second row",
        "إظهار أدوات الإدخال والتحرير المحددة" to "Show selected input and editing tools",
        "ترتيب وإخفاء أزرار الشريط" to "Reorder and hide toolbar buttons",
        "تخصيص الشريط" to "Toolbar customization", "تراجع الذكاء الاصطناعي" to "AI undo",
        "مؤشر التصفح المتخفي" to "Incognito indicator")
    ToolbarAction.entries.forEach { action ->
        add(SettingsSearchEntry("toolbar_${action.id}", "زر ${action.labelAr}", "${action.labelEn} toolbar button",
            SettingsDestination.THEME, "TOOLBAR", "toolbar", "أيقونة ايقونة إظهار إخفاء ترتيب icon visibility order"))
    }
    theme("TOOLBAR", "bots", "ترتيب بوتات التصحيح والترجمة" to "Proofreading and translation bot order")
    BuiltinBotAction.entries.forEach { action ->
        add(SettingsSearchEntry("bot_${action.id}", "بوت ${action.labelAr}", "${action.labelEn} bot",
            SettingsDestination.THEME, "TOOLBAR", "bots", "إظهار إخفاء ترتيب reorder hide"))
    }
    theme("MY_THEMES", "save_theme", "حفظ مظهر" to "Save a theme")
    theme("MY_THEMES", "saved_themes", "المظاهر المحفوظة" to "Saved themes")
    theme("MY_THEMES", "keyboard_profiles", "ملفات تخصيص اللوحة" to "Keyboard profiles")
    fun other(destination: SettingsDestination, group: String = "", vararg labels: Pair<String, String>) {
        labels.forEachIndexed { index, (ar, en) ->
            add(SettingsSearchEntry("${destination.name}_${group}_$index", ar, en, destination, group = group))
        }
    }
    other(SettingsDestination.AI, "provider",
        "مزود الذكاء الاصطناعي والنماذج" to "AI provider and models", "اسم المزود المخصص" to "Custom provider name",
        "رابط المزود المخصص" to "Custom provider URL", "مفتاح API للمزود" to "Provider API key",
        "اسم النموذج" to "Model ID", "جلب النماذج" to "Fetch models", "اختبار اتصال النموذج" to "Test model connection")
    other(SettingsDestination.AI, "translation",
        "مزود الترجمة" to "Translation provider", "مفتاح API الترجمة" to "Translation API key",
        "رابط خدمة الترجمة" to "Translation endpoint", "لغة الترجمة الافتراضية" to "Default target language",
        "اختبار الترجمة" to "Test translation")
    other(SettingsDestination.AI, "web", "مفتاح API الخاص بـ You.com" to "You.com web search API key")
    AiProviderType.entries.forEach { provider ->
        add(SettingsSearchEntry("ai_provider_${provider.id}", "مزود ${provider.displayNameAr}",
            "${provider.displayNameEn} provider", SettingsDestination.AI, group = "provider"))
    }
    TranslationProviderType.entries.forEach { provider ->
        add(SettingsSearchEntry("translation_provider_${provider.id}", "ترجمة ${provider.displayNameAr}",
            "${provider.displayNameEn} translation", SettingsDestination.AI, group = "translation"))
    }
    other(SettingsDestination.APP_APPEARANCE, "", "وضع مظهر التطبيق" to "App appearance mode",
        "لون تمييز التطبيق" to "App accent color", "خلفية التطبيق" to "App background",
        "حجم خط التطبيق" to "App font size")
    other(SettingsDestination.AUDIO, "", "مفتاح Deepgram API" to "Deepgram API key",
        "لغة التفريغ" to "Transcription language", "تنسيق ذكي" to "Smart formatting",
        "علامات الترقيم" to "Punctuation", "تقسيم الفقرات" to "Paragraphs")
    other(SettingsDestination.CHAT, "providers", "مزود الدردشة والنموذج" to "Chat provider and model")
    other(SettingsDestination.CHAT, "settings", "التفكير المتأني" to "Careful response mode",
        "إظهار خانة التفكير" to "Show reasoning section", "بحث الويب للدردشة" to "Chat web search")
    other(SettingsDestination.CLIPBOARD, "privacy", "مدة الاحتفاظ بالحافظة" to "Clipboard retention",
        "معرّفات التطبيقات المستثناة" to "Excluded app package names")
    other(SettingsDestination.CLIPBOARD, "", "اختصارات النصوص المثبتة" to "Pinned text shortcuts",
        "الكلمات المتعلمة والقاموس" to "Learned words and dictionary")
    other(SettingsDestination.BACKUP, "", "تصدير نسخة احتياطية مشفرة" to "Export encrypted backup",
        "استعادة نسخة احتياطية" to "Restore backup")
    other(SettingsDestination.PASSWORDS, "", "قفل خزنة كلمات المرور" to "Password vault lock",
        "مدير كلمات المرور" to "Password manager")
    other(SettingsDestination.BOTS, "", "إدارة البوتات والمساعد" to "Manage bots and assistant")
    other(SettingsDestination.ABOUT, "", "حول التطبيق والتراخيص" to "About and licenses")
}

// Built-in choices are indexed from their source enums so new options appear automatically.
private val settingsOptionEntries: List<SettingsSearchEntry> = buildList {
    KeyboardThemePresets.all.forEach { preset ->
        add(SettingsSearchEntry("preset_${preset.id}", preset.nameAr, preset.nameEn,
            SettingsDestination.THEME, "APPEARANCE", "presets", "ثيم سمة مظهر theme preset", "preset:${preset.id}"))
    }
    KeyButtonShape.entries.forEach { shape ->
        add(SettingsSearchEntry("shape_${shape.id}", shape.labelAr, shape.labelEn,
            SettingsDestination.THEME, "APPEARANCE", "colors", "شكل مفاتيح key shape"))
    }
    KeyboardFontStyle.entries.forEach { font ->
        add(SettingsSearchEntry("font_${font.id}", font.labelAr, font.labelEn,
            SettingsDestination.THEME, "APPEARANCE", "font", "خط font"))
    }
    GradualPasteMode.entries.forEach { mode ->
        add(SettingsSearchEntry("paste_mode_${mode.id}", mode.labelAr, mode.labelEn,
            SettingsDestination.THEME, "KEYBOARD", "paste", "اللصق التدريجي gradual paste"))
    }
    NumberRowStyle.entries.forEach { style ->
        add(SettingsSearchEntry("number_style_${style.id}", style.labelAr, style.labelEn,
            SettingsDestination.THEME, "KEYBOARD", "input", "صف أرقام number row"))
    }
    ThemeMode.entries.forEach { mode ->
        add(SettingsSearchEntry("theme_mode_${mode.id}", mode.labelAr, mode.labelEn,
            SettingsDestination.THEME, "APPEARANCE", "presets", "وضع مظهر ثيم theme mode"))
    }
}

private fun normalizeSettingSearch(text: String): String =
    text.lowercase(Locale.ROOT).mapNotNull { ch ->
        when (ch) {
            in '\u064B'..'\u065F', '\u0670', '\u0640' -> null
            'أ', 'إ', 'آ', 'ٱ' -> 'ا'
            'ى' -> 'ي'
            'ة' -> 'ه'
            else -> ch
        }
    }.joinToString("")

// Map normalized search matches back to the original UTF-16 offsets used by Compose.
internal fun highlightSettingsMatches(text: String, query: String, color: Color): AnnotatedString {
    val normalized = normalizeSettingSearch(text)
    val terms = normalizeSettingSearch(query).split(Regex("\\s+")).filter(String::isNotBlank)
    if (normalized.isEmpty() || terms.isEmpty()) return AnnotatedString(text)

    val starts = mutableListOf<Int>()
    val ends = mutableListOf<Int>()
    var offset = 0
    while (offset < text.length) {
        val next = offset + Character.charCount(Character.codePointAt(text, offset))
        val length = normalizeSettingSearch(text.substring(offset, next)).length
        if (length == 0 && ends.isNotEmpty()) {
            // Keep Arabic vowel marks attached to the preceding highlighted character.
            ends[ends.lastIndex] = next
        } else {
            repeat(length) { starts.add(offset); ends.add(next) }
        }
        offset = next
    }
    // Case mappings can depend on context; never apply an invalid range.
    if (starts.size != normalized.length) return AnnotatedString(text)

    val ranges = mutableListOf<Pair<Int, Int>>()
    terms.distinct().forEach { term ->
        val match = if (normalized.contains(term)) term
            else if (term.startsWith("ال") && term.length > 3) term.drop(2) else term
        var from = 0
        while (from < normalized.length) {
            val index = normalized.indexOf(match, from)
            if (index < 0) break
            ranges.add(starts[index] to ends[index + match.length - 1])
            from = index + match.length
        }
    }
    return buildAnnotatedString {
        append(text)
        ranges.sortedBy { it.first }.fold(mutableListOf<Pair<Int, Int>>()) { merged, range ->
            val previous = merged.lastOrNull()
            if (previous != null && range.first <= previous.second) {
                merged[merged.lastIndex] = previous.first to maxOf(previous.second, range.second)
            } else merged.add(range)
            merged
        }.forEach { (start, end) ->
            addStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold), start, end)
        }
    }
}

internal fun searchSettings(
    query: String,
    userThemes: List<UserKeyboardTheme> = emptyList(),
    keyboardProfiles: List<String> = emptyList()
): List<SettingsSearchEntry> {
    val terms = normalizeSettingSearch(query).split(Regex("\\s+")).filter(String::isNotBlank)
    if (terms.isEmpty()) return emptyList()
    val userEntries = userThemes.map { theme ->
        SettingsSearchEntry("user_theme_${theme.id}", theme.name, theme.name,
            SettingsDestination.THEME, "MY_THEMES", "saved_themes", "ثيم سمة مظهر محفوظ theme", "user_theme:${theme.id}")
    } + keyboardProfiles.distinct().map { name ->
        SettingsSearchEntry("profile_$name", name, name, SettingsDestination.THEME,
            "MY_THEMES", "keyboard_profiles", "ملف تخصيص لوحة keyboard profile", "profile:$name")
    }
    return (settingsSearchEntries + settingsOptionEntries + userEntries).filter { entry ->
        val searchable = normalizeSettingSearch("${entry.titleAr} ${entry.titleEn} ${entry.keywords}")
        terms.all { term ->
            searchable.contains(term) ||
                (term.startsWith("ال") && term.length > 3 && searchable.contains(term.drop(2)))
        }
    }
}

package com.example.data.model

import androidx.compose.ui.graphics.Color
import com.example.R

enum class AiProviderType(
    val id: String,
    val displayNameEn: String,
    val displayNameAr: String,
    val defaultModel: String,
    val suggestedModels: List<String>,
    val defaultBaseUrl: String,
    val requiresApiKey: Boolean = true
) {
    GEMINI(
        id = "gemini",
        displayNameEn = "Google Gemini",
        displayNameAr = "Google Gemini",
        defaultModel = "gemini-2.5-flash",
        suggestedModels = listOf("gemini-2.5-flash", "gemini-2.5-pro", "gemini-2.0-flash"),
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta"
    ),
    OPENAI(
        id = "openai",
        displayNameEn = "OpenAI (ChatGPT)",
        displayNameAr = "OpenAI (ChatGPT)",
        defaultModel = "gpt-4o-mini",
        suggestedModels = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini"),
        defaultBaseUrl = "https://api.openai.com/v1/chat/completions"
    ),
    ANTHROPIC(
        id = "anthropic",
        displayNameEn = "Anthropic (Claude)",
        displayNameAr = "Anthropic (Claude)",
        defaultModel = "claude-3-5-haiku-latest",
        suggestedModels = listOf("claude-3-5-haiku-latest", "claude-3-7-sonnet-latest"),
        defaultBaseUrl = "https://api.anthropic.com/v1/messages"
    ),
    GROQ(
        id = "groq",
        displayNameEn = "Groq (Ultra Fast)",
        displayNameAr = "Groq (فائق السرعة)",
        defaultModel = "llama-3.3-70b-versatile",
        suggestedModels = listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant"),
        defaultBaseUrl = "https://api.groq.com/openai/v1/chat/completions"
    ),
    OPENROUTER(
        id = "openrouter",
        displayNameEn = "OpenRouter",
        displayNameAr = "OpenRouter",
        defaultModel = "google/gemini-2.0-flash-001",
        suggestedModels = listOf("google/gemini-2.0-flash-001", "openai/gpt-4o-mini", "anthropic/claude-3.5-haiku"),
        defaultBaseUrl = "https://openrouter.ai/api/v1/chat/completions"
    ),
    EXAM1(
        id = "exam1",
        displayNameEn = "Exam1 · api.live",
        displayNameAr = "Exam1 · api.live (بدون مفتاح)",
        defaultModel = "gpt-4o-mini",
        suggestedModels = listOf("gpt-4o-mini"),
        defaultBaseUrl = "https://us-central1-conquer-apps-2ad61.cloudfunctions.net/prod/api.live",
        requiresApiKey = false
    ),
    GROKCLOUD(
        id = "grokcloud",
        displayNameEn = "GrokCloud",
        displayNameAr = "GrokCloud (بدون مفتاح)",
        defaultModel = "grok-4.7",
        suggestedModels = listOf("grok-4.7", "grok-4.6", "grok-4.5", "grok-4.3"),
        defaultBaseUrl = "https://multimodelhandler-746036526161.us-central1.run.app",
        requiresApiKey = false
    ),
    CUSTOM(
        id = "custom",
        displayNameEn = "Custom (OpenAI-Compatible)",
        displayNameAr = "مزود مخصص (متوافق مع OpenAI)",
        defaultModel = "deepseek-chat",
        suggestedModels = listOf("deepseek-chat", "qwen-plus", "mistral-small-latest"),
        defaultBaseUrl = "https://api.deepseek.com/v1/chat/completions"
    );

    fun isApiKeyOptional(customBaseUrl: String? = null): Boolean =
        !requiresApiKey || (this == CUSTOM && customBaseUrl.orEmpty().trimEnd('/').endsWith("api.live", ignoreCase = true))

    fun supportsFeature(feature: String): Boolean = when (feature.lowercase()) {
        "chat" -> true
        else -> this !in setOf(EXAM1, GROKCLOUD)
    }

    companion object {
        fun fromId(id: String?): AiProviderType = entries.firstOrNull { it.id == id } ?: GEMINI
    }
}

enum class TranslationProviderType(
    val id: String,
    val displayNameEn: String,
    val displayNameAr: String,
    val defaultEndpoint: String,
    val requiresApiKey: Boolean
) {
    USE_AI(
        id = "ai",
        displayNameEn = "Active AI Provider",
        displayNameAr = "مزود الذكاء الاصطناعي النشط",
        defaultEndpoint = "",
        requiresApiKey = false
    ),
    GOOGLE_TRANSLATE(
        id = "google_translate",
        displayNameEn = "Google Cloud Translate API",
        displayNameAr = "Google Cloud Translate API",
        defaultEndpoint = "https://translation.googleapis.com/language/translate/v2",
        requiresApiKey = true
    ),
    DEEPL(
        id = "deepl",
        displayNameEn = "DeepL API",
        displayNameAr = "DeepL API",
        defaultEndpoint = "https://api-free.deepl.com/v2/translate",
        requiresApiKey = true
    ),
    LIBRE_TRANSLATE(
        id = "libre",
        displayNameEn = "LibreTranslate / Custom API",
        displayNameAr = "LibreTranslate / نقطة نهاية مخصصة",
        defaultEndpoint = "https://libretranslate.com/translate",
        requiresApiKey = false
    );

    companion object {
        fun fromId(id: String?): TranslationProviderType = entries.firstOrNull { it.id == id } ?: USE_AI
    }
}

enum class KeyboardLanguage(
    val code: String,
    val labelEn: String,
    val labelAr: String,
    val shortBadge: String,
    val spaceLabel: String,
    val isRtl: Boolean
) {
    ARABIC("ar", "Arabic", "العربية", "ع", "العربية", true),
    ENGLISH("en", "English", "الإنجليزية", "EN", "English", false),
    FRENCH("fr", "Français", "الفرنسية", "FR", "Français", false),
    SPANISH("es", "Español", "الإسبانية", "ES", "Español", false),
    TURKISH("tr", "Türkçe", "التركية", "TR", "Türkçe", false);

    companion object {
        fun fromCode(code: String?): KeyboardLanguage = entries.firstOrNull { it.code == code } ?: ARABIC
    }
}

enum class TargetTranslateLanguage(
    val code: String,
    val deepLCode: String,
    val flagEmoji: String,
    val labelEn: String,
    val labelAr: String
) {
    ARABIC("ar", "AR", "🇸🇦", "Arabic", "العربية"),
    ENGLISH("en", "EN", "🇺🇸", "English", "الإنجليزية"),
    FRENCH("fr", "FR", "🇫🇷", "French", "الفرنسية"),
    SPANISH("es", "ES", "🇪🇸", "Spanish", "الإسبانية"),
    GERMAN("de", "DE", "🇩🇪", "German", "الألمانية"),
    TURKISH("tr", "TR", "🇹🇷", "Turkish", "التركية"),
    ITALIAN("it", "IT", "🇮🇹", "Italian", "الإيطالية"),
    PORTUGUESE("pt", "PT", "🇵🇹", "Portuguese", "البرتغالية"),
    RUSSIAN("ru", "RU", "🇷🇺", "Russian", "الروسية"),
    CHINESE("zh", "ZH", "🇨🇳", "Chinese", "الصينية"),
    JAPANESE("ja", "JA", "🇯🇵", "Japanese", "اليابانية"),
    KOREAN("ko", "KO", "🇰🇷", "Korean", "الكورية"),
    URDU("ur", "UR", "🇵🇰", "Urdu", "الأردية"),
    HINDI("hi", "HI", "🇮🇳", "Hindi", "الهندية"),
    DUTCH("nl", "NL", "🇳🇱", "Dutch", "الهولندية"),
    GREEK("el", "EL", "🇬🇷", "Greek", "اليونانية"),
    SWEDISH("sv", "SV", "🇸🇪", "Swedish", "السويدية"),
    NORWEGIAN("no", "NB", "🇳🇴", "Norwegian", "النرويجية"),
    DANISH("da", "DA", "🇩🇰", "Danish", "الدنماركية"),
    FINNISH("fi", "FI", "🇫🇮", "Finnish", "الفنلندية"),
    POLISH("pl", "PL", "🇵🇱", "Polish", "البولندية"),
    CZECH("cs", "CS", "🇨🇿", "Czech", "التشيكية"),
    SLOVAK("sk", "SK", "🇸🇰", "Slovak", "السلوفاكية"),
    UKRAINIAN("uk", "UK", "🇺🇦", "Ukrainian", "الأوكرانية"),
    BULGARIAN("bg", "BG", "🇧🇬", "Bulgarian", "البلغارية"),
    ROMANIAN("ro", "RO", "🇷🇴", "Romanian", "الرومانية"),
    HUNGARIAN("hu", "HU", "🇭🇺", "Hungarian", "الهنغارية"),
    CROATIAN("hr", "HR", "🇭🇷", "Croatian", "الكرواتية"),
    SERBIAN("sr", "SR", "🇷🇸", "Serbian", "الصربية"),
    SLOVENIAN("sl", "SL", "🇸🇮", "Slovenian", "السلوفينية"),
    HEBREW("he", "HE", "🇮🇱", "Hebrew", "العبرية"),
    THAI("th", "TH", "🇹🇭", "Thai", "التايلندية"),
    VIETNAMESE("vi", "VI", "🇻🇳", "Vietnamese", "الفيتنامية"),
    INDONESIAN("id", "ID", "🇮🇩", "Indonesian", "الإندونيسية"),
    MALAY("ms", "MS", "🇲🇾", "Malay", "الملايوية"),
    FILIPINO("tl", "TL", "🇵🇭", "Filipino", "الفلبينية"),
    BENGALI("bn", "BN", "🇧🇩", "Bengali", "البنغالية"),
    PERSIAN("fa", "FA", "🇮🇷", "Persian", "الفارسية"),
    SWAHILI("sw", "SW", "🇰🇪", "Swahili", "السواحيلية"),
    AFRIKAANS("af", "AF", "🇿🇦", "Afrikaans", "الأفريقانية"),
    AZERBAIJANI("az", "AZ", "🇦🇿", "Azerbaijani", "الأذربيجانية"),
    CATALAN("ca", "CA", "🇪🇸", "Catalan", "الكتالونية"),
    ICELANDIC("is", "IS", "🇮🇸", "Icelandic", "الآيسلندية"),
    MACEDONIAN("mk", "MK", "🇲🇰", "Macedonian", "المقدونية"),
    NEPALI("ne", "NE", "🇳🇵", "Nepali", "النيبالية"),
    TAMIL("ta", "TA", "🇮🇳", "Tamil", "التاميلية"),
    TELUGU("te", "TE", "🇮🇳", "Telugu", "التيلوغوية"),
    MARATHI("mr", "MR", "🇮🇳", "Marathi", "الماراثية"),
    KANNADA("kn", "KN", "🇮🇳", "Kannada", "الكانادا"),
    PUNJABI("pa", "PA", "🇮🇳", "Punjabi", "البنجابية"),
    BURMESE("my", "MY", "🇲🇲", "Burmese", "البورمية"),
    KHMER("km", "KM", "🇰🇭", "Khmer", "الخميرية"),
    GEORGIAN("ka", "KA", "🇬🇪", "Georgian", "الجورجية"),
    ARMENIAN("hy", "HY", "🇦🇲", "Armenian", "الأرمنية"),
    UZBEK("uz", "UZ", "🇺🇿", "Uzbek", "الأوزبكية"),
    KAZAKH("kk", "KK", "🇰🇿", "Kazakh", "الكازاخية"),
    ALBANIAN("sq", "SQ", "🇦🇱", "Albanian", "الألبانية"),
    BOSNIAN("bs", "BS", "🇧🇦", "Bosnian", "البوسنية"),
    IRISH("ga", "GA", "🇮🇪", "Irish", "الأيرلندية"),
    SOMALI("so", "SO", "🇸🇴", "Somali", "الصومالية"),
    PASHTO("ps", "PS", "🇦🇫", "Pashto", "البشتوية"),
    WELSH("cy", "CY", "🏴", "Welsh", "الويلزية"),
    AMHARIC("am", "AM", "🇪🇹", "Amharic", "الأمهرية");

    companion object {
        val quickChoices: List<TargetTranslateLanguage> = listOf(
            ARABIC, ENGLISH, FRENCH, SPANISH, GERMAN, TURKISH, ITALIAN,
            PORTUGUESE, RUSSIAN, CHINESE, JAPANESE, KOREAN, URDU, HINDI
        )

        fun fromCode(code: String?): TargetTranslateLanguage =
            entries.firstOrNull { it.code == code } ?: ENGLISH
    }
}

enum class ThemeMode(val id: String, val labelEn: String, val labelAr: String) {
    SYSTEM("system", "System", "النظام"),
    LIGHT("light", "Light", "فاتح"),
    DARK("dark", "Dark", "داكن"),
    CUSTOM("custom", "Custom", "مخصص");

    companion object {
        fun fromId(id: String?): ThemeMode = entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}

/**
 * Optional asset package bundled under app/src/main/assets/themes.
 * The Compose color renderer remains the fallback, so older presets and
 * devices that cannot load an image can continue using the same theme data.
 */
data class ThemeAssetBundle(val rootPath: String) {
    val configPath: String get() = "$rootPath/config.json"
    val previewPath: String get() = "$rootPath/preview.png"
    val popupBackgroundPath: String get() = "$rootPath/popup_background.png"

    fun keyPath(keyName: String): String = "$rootPath/key/$keyName.png"
}

data class KeyboardThemePreset(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val isDark: Boolean,
    val backgroundArgb: Long,
    val keyArgb: Long,
    val specialKeyArgb: Long,
    val accentArgb: Long,
    val textArgb: Long,
    val toolbarArgb: Long? = null,
    val isNew: Boolean = false,
    val keyPaletteArgb: List<Long> = emptyList(),
    val previewResId: Int = 0,
    val assetBundle: ThemeAssetBundle? = null
)

object KeyboardThemePresets {
    val midnightEmerald = KeyboardThemePreset(
        id = "midnight_emerald",
        nameEn = "Midnight Emerald",
        nameAr = "زمرد الليل",
        isDark = true,
        backgroundArgb = 0xFF0B1120,
        keyArgb = 0xFF1E293B,
        specialKeyArgb = 0xFF151E30,
        accentArgb = 0xFF10B981,
        textArgb = 0xFFF8FAFC
    )

    val ivoryPaper = KeyboardThemePreset(
        id = "ivory_paper",
        nameEn = "Ivory Studio",
        nameAr = "عاجي أنيق",
        isDark = false,
        backgroundArgb = 0xFFEAEFF5,
        keyArgb = 0xFFFFFFFF,
        specialKeyArgb = 0xFFD8E1EC,
        accentArgb = 0xFF0D9488,
        textArgb = 0xFF0F172A
    )

    val obsidianViolet = KeyboardThemePreset(
        id = "obsidian_violet",
        nameEn = "Obsidian Pulse",
        nameAr = "أوبسيديان",
        isDark = true,
        backgroundArgb = 0xFF09090B,
        keyArgb = 0xFF18181B,
        specialKeyArgb = 0xFF121216,
        accentArgb = 0xFF8B5CF6,
        textArgb = 0xFFFAFAFA
    )

    val desertAmber = KeyboardThemePreset(
        id = "desert_amber",
        nameEn = "Warm Sandstone",
        nameAr = "رمال ذهبية",
        isDark = false,
        backgroundArgb = 0xFFF2ECE1,
        keyArgb = 0xFFFFFBF4,
        specialKeyArgb = 0xFFE4D9C5,
        accentArgb = 0xFFD97706,
        textArgb = 0xFF292524
    )

    val royalOcean = KeyboardThemePreset(
        id = "royal_ocean",
        nameEn = "Royal Ocean",
        nameAr = "محيط ملكي",
        isDark = true,
        backgroundArgb = 0xFF082032,
        keyArgb = 0xFF1A374D,
        specialKeyArgb = 0xFF112A3D,
        accentArgb = 0xFF38BDF8,
        textArgb = 0xFFF0F9FF
    )

    val bayanMidnightBlue = KeyboardThemePreset(
        id = "bayan_midnight_blue",
        nameEn = "Bayan Midnight Blue",
        nameAr = "بيان الأزرق الليلي",
        isDark = true,
        backgroundArgb = 0xFF101010,
        keyArgb = 0xFF252324,
        specialKeyArgb = 0xFF45689F,
        accentArgb = 0xFF6196EC,
        textArgb = 0xFFF5F5F7,
        toolbarArgb = 0xFF252324
    )

    val roseQuartz = KeyboardThemePreset(
        id = "rose_quartz",
        nameEn = "Rose Mist",
        nameAr = "وردي هادئ",
        isDark = false,
        backgroundArgb = 0xFFF9ECEF,
        keyArgb = 0xFFFFFFFF,
        specialKeyArgb = 0xFFEDD6DC,
        accentArgb = 0xFFE11D48,
        textArgb = 0xFF3B1520
    )

    val all = listOf(
        midnightEmerald,
        ivoryPaper,
        obsidianViolet,
        desertAmber,
        royalOcean,
        bayanMidnightBlue,
        roseQuartz,
        KeyboardThemePreset("darkmode_blur_glass", "Blur Glass", "زجاج ضبابي", true, 0xFF45464C, 0xFF686A72, 0xFF55565E, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, previewResId = R.drawable.theme_dark_blur_glass, assetBundle = ThemeAssetBundle("themes/darkmode_blur_glass")),
        KeyboardThemePreset("darkmode_classic_dark", "Classic Dark", "داكن كلاسيكي", true, 0xFF2D3139, 0xFF444852, 0xFF373C46, 0xFF8AA4FF, 0xFFFFFFFF, isNew = true, previewResId = R.drawable.theme_dark_classic_dark, assetBundle = ThemeAssetBundle("themes/darkmode_classic_dark")),
        KeyboardThemePreset("darkmode_forest", "Forest", "الغابة", true, 0xFF303232, 0xFF464847, 0xFF373A39, 0xFF16FF02, 0xFFFFFFFF, isNew = true, previewResId = R.drawable.theme_dark_forest, assetBundle = ThemeAssetBundle("themes/darkmode_forest")),
        KeyboardThemePreset("darkmode_glass_elegance", "Glass Elegance", "أناقة زجاجية", true, 0xFF595A5E, 0xFF77797D, 0xFF66686C, 0xFF9B9B9B, 0xFFE5E5E5, isNew = true, previewResId = R.drawable.theme_dark_glass_elegance, assetBundle = ThemeAssetBundle("themes/darkmode_glass_elegance")),
        KeyboardThemePreset("darkmode_highlight_pink", "Highlight Pink", "وردي مضيء", true, 0xFF4C4E53, 0xFF6D7078, 0xFF595B62, 0xFFF56DB9, 0xFFFFFFFF, isNew = true, previewResId = R.drawable.theme_dark_highlight_pink, assetBundle = ThemeAssetBundle("themes/darkmode_highlight_pink")),
        KeyboardThemePreset("darkmode_minimal_dark", "Minimal Dark", "داكن بسيط", true, 0xFF2A2F35, 0xFF424B55, 0xFF343C45, 0xFF61C9F0, 0xFFFFFFFF, isNew = true, previewResId = R.drawable.theme_dark_minimal_dark, assetBundle = ThemeAssetBundle("themes/darkmode_minimal_dark")),
        KeyboardThemePreset("darkmode_neptune_blue", "Neptune Blue", "أزرق نبتون", true, 0xFF30363A, 0xFF495258, 0xFF3A454B, 0xFF06B3F3, 0xFF06B3F3, isNew = true, previewResId = R.drawable.theme_dark_neptune_blue, assetBundle = ThemeAssetBundle("themes/darkmode_neptune_blue")),
        KeyboardThemePreset("darkmode_snowy_sky", "Snowy Sky", "سماء ثلجية", true, 0xFF1C2145, 0xFF303D70, 0xFF252D59, 0xFF80BFFF, 0xFFFFFFFF, isNew = true, previewResId = R.drawable.theme_dark_snowy_sky, assetBundle = ThemeAssetBundle("themes/darkmode_snowy_sky")),
        KeyboardThemePreset("darkmode_titanium_luster", "Titanium Luster", "بريق التيتانيوم", true, 0xFF3A3A3D, 0xFF606064, 0xFF4A4A4E, 0xFFC7C7C7, 0xFFFFFFFF, isNew = true, previewResId = R.drawable.theme_dark_titanium_luster, assetBundle = ThemeAssetBundle("themes/darkmode_titanium_luster")),
        KeyboardThemePreset("darkmode_vivid_lime", "Vivid Lime", "ليموني زاهٍ", true, 0xFF232628, 0xFF3D4144, 0xFF2D3234, 0xFFC7FF02, 0xFFFFFFFF, isNew = true, previewResId = R.drawable.theme_dark_vivid_lime, assetBundle = ThemeAssetBundle("themes/darkmode_vivid_lime")),
        KeyboardThemePreset("graphite_gray", "Graphite Gray", "رمادي الغرافيت", true, 0xFF20252B, 0xFF343B44, 0xFF292F36, 0xFF9BA8B5, 0xFFF2F5F7, isNew = true),
        KeyboardThemePreset("deep_black", "Deep Black", "أسود عميق", true, 0xFF090A0C, 0xFF191B1F, 0xFF111317, 0xFF7C9CFF, 0xFFF5F6F8, isNew = true),
        KeyboardThemePreset("os_premium_white", "OS Premium White", "أبيض فاخر", false, 0xFFE9EDF2, 0xFFFFFFFF, 0xFFD9E0E8, 0xFF2769C5, 0xFF182331, isNew = true),
        KeyboardThemePreset("os_glass_white", "OS Glass White", "زجاج أبيض", false, 0xFFE6EDF4, 0xFFF9FCFF, 0xFFD1DDE8, 0xFF397CA8, 0xFF172A39, isNew = true),
        KeyboardThemePreset("pearl_white", "Pearl White", "لؤلؤ أبيض", false, 0xFFF1F0ED, 0xFFFFFEFC, 0xFFE0DED8, 0xFF8A6B45, 0xFF292722, isNew = true),
        KeyboardThemePreset("crimson_night", "Crimson Night", "ليل قرمزي", true, 0xFF200D16, 0xFF381522, 0xFF2C101B, 0xFFFF5574, 0xFFFFF2F4, isNew = true),
        KeyboardThemePreset("silver_glass", "Silver Glass", "زجاج فضي", false, 0xFFDDE3E8, 0xFFF8FAFC, 0xFFC7D0D8, 0xFF496B88, 0xFF172431, isNew = true),
        KeyboardThemePreset("pink_shadow", "Pink Shadow", "ظل وردي", true, 0xFF261624, 0xFF3B2338, 0xFF301B2D, 0xFFF27DB5, 0xFFFFF2F8, isNew = true),
        KeyboardThemePreset("peach_glass", "Peach Glass", "زجاج خوخي", false, 0xFFF6E7DF, 0xFFFFF8F2, 0xFFEAD3C7, 0xFFB65D3E, 0xFF34221B, isNew = true),
        KeyboardThemePreset("mystic_purple", "Mystic Purple", "أرجوان غامض", true, 0xFF19132C, 0xFF2B2145, 0xFF221A39, 0xFFB69AFF, 0xFFF6F1FF, isNew = true),
        KeyboardThemePreset("colorpulse", "ColorPulse", "نبض الألوان", true, 0xFF101B27, 0xFF1D2D3B, 0xFF172431, 0xFF43E0C0, 0xFFF1FAFF, isNew = true, keyPaletteArgb = listOf(0xFFFF8393L, 0xFFFFC46B, 0xFF8ADE7D, 0xFF70D5E8, 0xFF9F9AFF, 0xFFFF8AD5)),
        KeyboardThemePreset("desert_gold", "Desert Gold", "ذهب الصحراء", false, 0xFFF0E6D4, 0xFFFFFAEF, 0xFFE0D0B2, 0xFF946019, 0xFF302517, isNew = true),
        KeyboardThemePreset("aquanova", "AquaNova", "أكوانوفا", true, 0xFF09232B, 0xFF123640, 0xFF0E2D37, 0xFF46D9D0, 0xFFE9FFFF, isNew = true),
        KeyboardThemePreset("berrypop", "BerryPop", "توت نابض", false, 0xFFF4E5EF, 0xFFFFF9FD, 0xFFE7CCDE, 0xFF9B3477, 0xFF32162A, isNew = true),
        KeyboardThemePreset("matcha_keys", "MatchaKeys", "ماتشا أخضر", false, 0xFFE7EBDD, 0xFFFAFCF5, 0xFFD0D9C3, 0xFF52723A, 0xFF20291A, isNew = true),
        KeyboardThemePreset("sunset_orange", "Sunset Orange", "برتقالي الغروب", true, 0xFF2B1913, 0xFF46271B, 0xFF382017, 0xFFFF9A55, 0xFFFFF4E9, isNew = true),
        KeyboardThemePreset("soft_sky", "SoftSky", "سماء هادئة", false, 0xFFE4F0F8, 0xFFF9FCFF, 0xFFCCDFED, 0xFF347BA8, 0xFF172B3B, isNew = true),
        KeyboardThemePreset("unicorn_nova", "UnicornNova", "نجمة قوس قزح", false, 0xFFF0E8F7, 0xFFFFFAFF, 0xFFE2D3F0, 0xFF7749AD, 0xFF291B37, isNew = true),
        KeyboardThemePreset("minimal_red", "Minimal Red", "أحمر بسيط", false, 0xFFF0E9E8, 0xFFFFFBFA, 0xFFE2D4D2, 0xFFB52B36, 0xFF2C1A1B, isNew = true),
        KeyboardThemePreset("flower_aura", "FlowerAura", "هالة الزهور", false, 0xFFF2E9EF, 0xFFFFFBFD, 0xFFE6D5E0, 0xFF9B4C78, 0xFF321C29, isNew = true),
        KeyboardThemePreset("bear_forest", "Bear Forest", "غابة هادئة", true, 0xFF17231D, 0xFF27372C, 0xFF1F2D24, 0xFF9BC77C, 0xFFF1F8ED, isNew = true),
        KeyboardThemePreset("elite_board", "EliteBoard", "لوحة النخبة", true, 0xFF111923, 0xFF202D3B, 0xFF192431, 0xFFD6B36A, 0xFFF8F5EC, isNew = true),
        KeyboardThemePreset("heart_glow", "HeartGlow", "وهج القلب", true, 0xFF29131E, 0xFF421D30, 0xFF351827, 0xFFFF759D, 0xFFFFF2F6, isNew = true),
        KeyboardThemePreset("bunny_bloom", "BunnyBloom", "زهر الأرنب", false, 0xFFF4EAF0, 0xFFFFFCFE, 0xFFEAD7E2, 0xFF98617D, 0xFF30202A, isNew = true),
        KeyboardThemePreset("reactor_glow", "ReactorGlow", "وهج المفاعل", true, 0xFF101C1B, 0xFF1C302D, 0xFF162623, 0xFF63E6A5, 0xFFEFFFF6, isNew = true),
        KeyboardThemePreset("cotton_keys", "CottonKeys", "قطن ناعم", false, 0xFFF0EDF0, 0xFFFFFCFF, 0xFFE0DAE2, 0xFF79627F, 0xFF29232D, isNew = true),
        KeyboardThemePreset("meow_mist", "MeowMist", "ضباب القطط", false, 0xFFE9EAF2, 0xFFFCFCFF, 0xFFD6D9E6, 0xFF5B6599, 0xFF202338, isNew = true),
        KeyboardThemePreset("leaf_flow", "LeafFlow", "انسياب الأوراق", false, 0xFFE8EFE7, 0xFFFAFCF8, 0xFFD2E0D0, 0xFF3D7952, 0xFF1D2D21, isNew = true),
        KeyboardThemePreset("halloween_keys", "Halloween Keys", "مفاتيح الهالوين", true, 0xFF21152C, 0xFF35223F, 0xFF2A1B34, 0xFFFF9D3D, 0xFFFFF5E9, isNew = true),
        KeyboardThemePreset("piano_keys", "Piano Keys", "مفاتيح البيانو", false, 0xFFE5E5E5, 0xFFFFFFFF, 0xFFCCCCCC, 0xFF30343B, 0xFF17191D, isNew = true),
        KeyboardThemePreset("captain_glow", "CaptainGlow", "وهج القبطان", true, 0xFF102033, 0xFF1B3450, 0xFF152A41, 0xFFFFC857, 0xFFF3F8FF, isNew = true),
        KeyboardThemePreset("cat_verse", "CatVerse", "عالم القطط", true, 0xFF201A2D, 0xFF332940, 0xFF292136, 0xFFCAA6FF, 0xFFF8F2FF, isNew = true),
        KeyboardThemePreset("kitty_nest", "KittyNest", "عش القطط", false, 0xFFF2EAE5, 0xFFFFFBF8, 0xFFE5D7CF, 0xFF9C6958, 0xFF30221D, isNew = true),
        KeyboardThemePreset("dragon_flight", "Dragon Flight", "تحليق التنين", true, 0xFF14221F, 0xFF243832, 0xFF1B2D28, 0xFFFF765F, 0xFFF5FFF9, isNew = true),
        KeyboardThemePreset("rainbow_dream", "RainbowDream", "حلم قوس قزح", false, 0xFFE8EDF5, 0xFFFCFDFF, 0xFFD4DCE9, 0xFF6556B3, 0xFF202137, isNew = true, keyPaletteArgb = listOf(0xFFFF9AA2L, 0xFFFFC98BL, 0xFFFFE895L, 0xFFA9DFA4L, 0xFF8CD7E8L, 0xFF9DB9F2L, 0xFFC5A6EAL)),
        KeyboardThemePreset("melody_pop", "MelodyPop", "لحن نابض", false, 0xFFF3E8F0, 0xFFFFFBFE, 0xFFE7D4E2, 0xFF9C477F, 0xFF321C2B, isNew = true, keyPaletteArgb = listOf(0xFFFF6E74L, 0xFFFFB44BL, 0xFFE8DF45L, 0xFF61D276L, 0xFF43C7D7L, 0xFF607BE5L, 0xFFC063D6L)),
        KeyboardThemePreset("happy_board", "HappyBoard", "لوحة مرحة", false, 0xFFE8F4EB, 0xFFFFFCF3, 0xFFD7E8DC, 0xFFEC719D, 0xFF28372D, isNew = true, keyPaletteArgb = listOf(0xFFFFF7E8L, 0xFFF3F7EAL, 0xFFE3F2EAL, 0xFFDFF0F5L, 0xFFFFE5EDL)),
        KeyboardThemePreset("music_nova", "MusicNova Keys", "موسيقى نوفا", false, 0xFFF4E8F3, 0xFFFFFCFF, 0xFFE4D5E7, 0xFFAA4DB5, 0xFF2A1930, isNew = true, keyPaletteArgb = listOf(0xFFFF7386L, 0xFFFFB65CL, 0xFF86CC67L, 0xFF55C7C3L, 0xFF608EEDL, 0xFFB167D9L)),
        KeyboardThemePreset("leaf_board", "LeafBoard", "لوحة الأوراق", false, 0xFFEAF0DD, 0xFFFFFDF6, 0xFFD6E1C1, 0xFF577B32, 0xFF263019, isNew = true),
        KeyboardThemePreset("carbon_blue", "Carbon Blue", "فحم أزرق", true, 0xFF141720, 0xFF323844, 0xFF252B35, 0xFF65A8FF, 0xFFEEF3FB, isNew = true),
        KeyboardThemePreset("chrome_silver", "Chrome Silver", "كروم فضي", true, 0xFF25272B, 0xFF5B5E63, 0xFF46494E, 0xFFAAC6E3, 0xFFF5F7FA, isNew = true),
        KeyboardThemePreset("ringed_chrome", "Ringed Chrome", "كروم دائري", true, 0xFF191B1E, 0xFF34373B, 0xFF24272A, 0xFFE7ECEF, 0xFFF5F6F7, isNew = true),
        KeyboardThemePreset("matrix_green", "Matrix Green", "مصفوفة خضراء", true, 0xFF050806, 0xFF101512, 0xFF0B0F0D, 0xFF34F06F, 0xFFE7FFEE, isNew = true),
        KeyboardThemePreset("cobalt_night", "Cobalt Night", "ليل الكوبالت", true, 0xFF0A1230, 0xFF14264A, 0xFF1A2D58, 0xFF5DA8FF, 0xFFEFF5FF, isNew = true),
        KeyboardThemePreset("rose_graphite", "Rose Graphite", "غرافيت وردي", true, 0xFF19191E, 0xFF3F4046, 0xFF29292F, 0xFFEC6FA9, 0xFFFDF2F7, isNew = true),
        KeyboardThemePreset("indigo_glow", "Indigo Glow", "وهج نيلي", true, 0xFF111226, 0xFF232949, 0xFF171A38, 0xFF8294FF, 0xFFF0F1FF, isNew = true),
        KeyboardThemePreset("cyan_outline", "Cyan Outline", "حدود سماوية", true, 0xFF111719, 0xFF1B2427, 0xFF252C2F, 0xFF20DAE6, 0xFFE8FEFF, isNew = true),
        KeyboardThemePreset("lime_circuit", "Lime Circuit", "دوائر ليمونية", true, 0xFF111511, 0xFF262A25, 0xFF1B201A, 0xFFB8E526, 0xFFF4F8EA, isNew = true),
        KeyboardThemePreset("smoked_glass", "Smoked Glass", "زجاج مدخن", true, 0xFF1C1D20, 0xFF5C5E62, 0xFF3C3F43, 0xFF93A6BA, 0xFFF7FAFC, isNew = true),
        KeyboardThemePreset("candy_pop_keys", "CandyPop Keys", "مفاتيح الحلوى", false, 0xFFF0EFF3, 0xFFFFFCFF, 0xFFDDD8E8, 0xFFE748AE, 0xFF2B2433, isNew = true, keyPaletteArgb = listOf(0xFFFFA2B7L, 0xFFFFCA73L, 0xFFB7DB78L, 0xFF76D3DCL, 0xFF86A8F2L, 0xFFC18BE8L)),
        KeyboardThemePreset("asset_aesthetic_blue_sky", "Aesthetic · blue-sky", "جمالي · blue-sky", false, 0xFF9492A4, 0xFFCDCBE4, 0xFFB0AFC4, 0xFFFFFFFF, 0xFF393071, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_aesthetic_blue_sky")),
        KeyboardThemePreset("asset_aesthetic_buffter_violet", "Aesthetic · buffter-violet", "جمالي · buffter-violet", false, 0xFFB3B3B3, 0xFFF9F9F9, 0xFFD6D6D6, 0xFF443025, 0xFF443025, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_aesthetic_buffter_violet")),
        KeyboardThemePreset("asset_aesthetic_purple_galaxy", "Aesthetic · purple-galaxy", "جمالي · purple-galaxy", true, 0xFF543C80, 0xFF7553B2, 0xFF654799, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_aesthetic_purple_galaxy")),
        KeyboardThemePreset("asset_aesthetic_purple_vortex", "Aesthetic · purple-vortex", "جمالي · purple-vortex", true, 0xFF671BA6, 0xFF8F25E7, 0xFF7B20C7, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_aesthetic_purple_vortex")),
        KeyboardThemePreset("asset_aesthetic_sparkle_horse", "Aesthetic · sparkle-horse", "جمالي · sparkle-horse", false, 0xFFAEAEAF, 0xFFF2F2F3, 0xFFD0D0D1, 0xFFFFFFFF, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_aesthetic_sparkle_horse")),
        KeyboardThemePreset("asset_aesthetic_tropical_town", "Aesthetic · tropical-town", "جمالي · tropical-town", false, 0xFFAA7604, 0xFFECA406, 0xFFCB8D05, 0xFFFFFFFF, 0xFF873C00, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_aesthetic_tropical_town")),
        KeyboardThemePreset("asset_aesthetic_universe_fun", "Aesthetic · universe fun", "جمالي · universe fun", true, 0xFF306A70, 0xFF43939C, 0xFF3A7E86, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_aesthetic_universe_fun")),
        KeyboardThemePreset("asset_animal_autumn", "Animal · autumn", "حيوانات · autumn", true, 0xFF491C13, 0xFF65271A, 0xFF572216, 0xFFB6533F, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_animal_autumn")),
        KeyboardThemePreset("asset_animal_butterflies", "Animal · butterflies", "حيوانات · butterflies", false, 0xFFABA1A8, 0xFFEDDFEA, 0xFFCCC0C9, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_animal_butterflies")),
        KeyboardThemePreset("asset_animal_cat_drops", "Animal · cat-&-drops", "حيوانات · cat-&-drops", false, 0xFFB0B0B0, 0xFFF5F5F5, 0xFFD3D3D3, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_animal_cat_drops")),
        KeyboardThemePreset("asset_animal_cat_family", "Animal · cat-family", "حيوانات · cat-family", false, 0xFF686868, 0xFF919191, 0xFF7D7D7D, 0xFF000000, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_animal_cat_family")),
        KeyboardThemePreset("asset_animal_crystal_bubbles", "Animal · crystal-bubbles", "حيوانات · crystal-bubbles", true, 0xFF4C4C4C, 0xFF6A6A6A, 0xFF5B5B5B, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_animal_crystal_bubbles")),
        KeyboardThemePreset("asset_animal_fancy_horse", "Animal · fancy-horse", "حيوانات · fancy-horse", true, 0xFF474747, 0xFF636363, 0xFF555555, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_animal_fancy_horse")),
        KeyboardThemePreset("asset_animal_hungry_squirrel", "Animal · hungry-squirrel", "حيوانات · hungry-squirrel", false, 0xFFA27780, 0xFFE1A5B2, 0xFFC28E99, 0xFF91524B, 0xFF754342, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_animal_hungry_squirrel")),
        KeyboardThemePreset("asset_animal_lion_king", "Animal · lion-king", "حيوانات · lion-king", false, 0xFFB6B6B6, 0xFFFDFDFD, 0xFFDADADA, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_animal_lion_king")),
        KeyboardThemePreset("asset_business_classic_light", "Business · Classic Light", "أعمال · Classic Light", false, 0xFFB4B4B4, 0xFFFAFAFA, 0xFFD7D7D7, 0xFF1F1F1F, 0xFF1F1F1F, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_business_classic_light")),
        KeyboardThemePreset("asset_business_edge_blue", "Business · Edge Blue", "أعمال · Edge Blue", true, 0xFF313132, 0xFF444445, 0xFF3A3A3B, 0xFFFFFFFF, 0xFF36CDFC, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_business_edge_blue")),
        KeyboardThemePreset("asset_business_elegant_marble", "Business · Elegant Marble", "أعمال · Elegant Marble", false, 0xFFA6A39E, 0xFFE7E2DC, 0xFFC7C2BD, 0xFFFFFFFF, 0xFF927353, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_business_elegant_marble")),
        KeyboardThemePreset("asset_business_glossy_glass", "Business · Glossy Glass", "أعمال · Glossy Glass", true, 0xFF272B2D, 0xFF363C3E, 0xFF2E3435, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_business_glossy_glass")),
        KeyboardThemePreset("asset_business_material_light", "Business · Material Light", "أعمال · Material Light", false, 0xFFA6A39E, 0xFFE6E2DB, 0xFFC6C2BC, 0xFFFFFFFF, 0xFF4A79A0, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_business_material_light")),
        KeyboardThemePreset("asset_business_minimal_dark_pink", "Business · Minimal Dark Pink", "أعمال · Minimal Dark Pink", true, 0xFF25292E, 0xFF333940, 0xFF2C3137, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_business_minimal_dark_pink")),
        KeyboardThemePreset("asset_business_minimal_light_blue", "Business · Minimal Light Blue", "أعمال · Minimal Light Blue", false, 0xFFB4B4B4, 0xFFFAFAFA, 0xFFD7D7D7, 0xFF1F1F1F, 0xFF1F1F1F, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_business_minimal_light_blue")),
        KeyboardThemePreset("asset_business_minimal_light_red", "Business · Minimal Light Red", "أعمال · Minimal Light Red", false, 0xFFB4B4B4, 0xFFFAFAFA, 0xFFD7D7D7, 0xFFFFFFFF, 0xFF1F1F1F, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_business_minimal_light_red")),
        KeyboardThemePreset("asset_business_neon", "Business · Neon", "أعمال · Neon", true, 0xFF0E1516, 0xFF141D1F, 0xFF11191B, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_business_neon")),
        KeyboardThemePreset("asset_business_pitch", "Business · Pitch", "أعمال · Pitch", true, 0xFF131313, 0xFF1A1A1A, 0xFF161616, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_business_pitch")),
        KeyboardThemePreset("asset_christmas_christmas_season", "Christmas · Christmas season", "عيد الميلاد · Christmas season", true, 0xFF0C100E, 0xFF111613, 0xFF0F1310, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_christmas_christmas_season")),
        KeyboardThemePreset("asset_christmas_cold_day", "Christmas · cold-day", "عيد الميلاد · cold-day", false, 0xFF7F7576, 0xFFB1A3A4, 0xFF988C8D, 0xFFFFFFFF, 0xFFD90000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_christmas_cold_day")),
        KeyboardThemePreset("asset_christmas_merry_christmas", "Christmas · merry-christmas", "عيد الميلاد · merry-christmas", false, 0xFFB6B6B6, 0xFFFDFDFD, 0xFFDADADA, 0xFFED9535, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_christmas_merry_christmas")),
        KeyboardThemePreset("asset_christmas_santa_claus", "Christmas · santa-claus", "عيد الميلاد · santa-claus", false, 0xFFA7A19A, 0xFFE8E0D6, 0xFFC8C1B8, 0xFFED9535, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_christmas_santa_claus")),
        KeyboardThemePreset("asset_christmas_x_mas", "Christmas · x-mas", "عيد الميلاد · x-mas", false, 0xFFAC928F, 0xFFEFCBC7, 0xFFCEAFAB, 0xFFF05252, 0xFFF05252, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_christmas_x_mas")),
        KeyboardThemePreset("asset_dark_mode_blur_glass", "Dark Mode · Blur Glass", "الوضع الداكن · Blur Glass", true, 0xFF3B3C40, 0xFF525359, 0xFF47474D, 0xFF000000, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_dark_mode_blur_glass")),
        KeyboardThemePreset("asset_dark_mode_classic_dark", "Dark Mode · Classic Dark", "الوضع الداكن · Classic Dark", true, 0xFF232328, 0xFF303137, 0xFF292A2F, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_dark_mode_classic_dark")),
        KeyboardThemePreset("asset_dark_mode_forest", "Dark Mode · Forest", "الوضع الداكن · Forest", true, 0xFF141414, 0xFF1C1C1C, 0xFF181818, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_dark_mode_forest")),
        KeyboardThemePreset("asset_dark_mode_glass_elegance", "Dark Mode · Glass Elegance", "الوضع الداكن · Glass Elegance", true, 0xFF464547, 0xFF616062, 0xFF535354, 0xFFFFFFFF, 0xFFE5E5E5, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_dark_mode_glass_elegance")),
        KeyboardThemePreset("asset_dark_mode_highlight_pink", "Dark Mode · Highlight Pink", "الوضع الداكن · Highlight Pink", true, 0xFF4E4E4E, 0xFF6D6D6D, 0xFF5E5E5E, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_dark_mode_highlight_pink")),
        KeyboardThemePreset("asset_dark_mode_minimal_dark", "Dark Mode · Minimal Dark", "الوضع الداكن · Minimal Dark", true, 0xFF181B1E, 0xFF222529, 0xFF1D2023, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_dark_mode_minimal_dark")),
        KeyboardThemePreset("asset_dark_mode_neptune_blue", "Dark Mode · Neptune Blue", "الوضع الداكن · Neptune Blue", true, 0xFF1C1F20, 0xFF272B2D, 0xFF222527, 0xFFFFFFFF, 0xFF06B3F3, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_dark_mode_neptune_blue")),
        KeyboardThemePreset("asset_dark_mode_snowy_sky", "Dark Mode · Snowy Sky", "الوضع الداكن · Snowy Sky", true, 0xFF1C304C, 0xFF27426A, 0xFF22395B, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_dark_mode_snowy_sky")),
        KeyboardThemePreset("asset_dark_mode_titanium_luster", "Dark Mode · Titanium Luster", "الوضع الداكن · Titanium Luster", true, 0xFF0C0A0A, 0xFF100E0E, 0xFF0E0C0C, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_dark_mode_titanium_luster")),
        KeyboardThemePreset("asset_dark_mode_vivid_lime", "Dark Mode · Vivid Lime", "الوضع الداكن · Vivid Lime", true, 0xFF131416, 0xFF1A1C1E, 0xFF16181A, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_dark_mode_vivid_lime")),
        KeyboardThemePreset("asset_fun_boom", "Fun · boom", "مرح · boom", true, 0xFF4E0C25, 0xFF6C1034, 0xFF5D0E2D, 0xFFFFE112, 0xFFFFE112, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_fun_boom")),
        KeyboardThemePreset("asset_fun_free_day", "Fun · free-day", "مرح · free-day", true, 0xFF405D6B, 0xFF598195, 0xFF4D6F80, 0xFF0071D4, 0xFF0071D4, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_fun_free_day")),
        KeyboardThemePreset("asset_fun_fun1", "Fun · fun1", "مرح · fun1", false, 0xFFA79B9D, 0xFFE8D7DA, 0xFFC8B9BB, 0xFFFFFFFF, 0xFFFF6B8B, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_fun_fun1")),
        KeyboardThemePreset("asset_fun_fun2", "Fun · fun2", "مرح · fun2", true, 0xFF4D4D4D, 0xFF6B6B6B, 0xFF5C5C5C, 0xFF33BAC5, 0xFF33BAC5, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_fun_fun2")),
        KeyboardThemePreset("asset_fun_fun3", "Fun · fun3", "مرح · fun3", false, 0xFFB4B4B4, 0xFFFAFAFA, 0xFFD7D7D7, 0xFFFF6728, 0xFFFF6728, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_fun_fun3")),
        KeyboardThemePreset("asset_fun_gaming", "Fun · gaming", "مرح · gaming", false, 0xFF916D34, 0xFFC99748, 0xFFAD823E, 0xFF393071, 0xFF393071, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_fun_gaming")),
        KeyboardThemePreset("asset_fun_night_mood", "Fun · night-mood", "مرح · night-mood", true, 0xFF05799E, 0xFF07A8DC, 0xFF0690BD, 0xFFFFFFFF, 0xFF230B70, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_fun_night_mood")),
        KeyboardThemePreset("asset_fun_orange_bubbles", "Fun · orange-bubbles", "مرح · orange-bubbles", false, 0xFF9D846B, 0xFFDAB794, 0xFFBB9D7F, 0xFFFF7A7E, 0xFFFF7A7E, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_fun_orange_bubbles")),
        KeyboardThemePreset("asset_fun_presents", "Fun · presents", "مرح · presents", true, 0xFF5F2D66, 0xFF843F8D, 0xFF723679, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_fun_presents")),
        KeyboardThemePreset("asset_fun_red_girl", "Fun · red-girl", "مرح · red-girl", false, 0xFFB4A5A8, 0xFFFAE5E9, 0xFFD7C5C8, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_fun_red_girl")),
        KeyboardThemePreset("asset_fun_skeleton", "Fun · skeleton", "مرح · skeleton", false, 0xFF5383B3, 0xFF73B6F9, 0xFF639DD6, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_fun_skeleton")),
        KeyboardThemePreset("asset_fun_treasure", "Fun · treasure", "مرح · treasure", false, 0xFFB4B4B4, 0xFFFAFAFA, 0xFFD7D7D7, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_fun_treasure")),
        KeyboardThemePreset("asset_glitter_diamond", "Glitter · diamond", "بريق · diamond", true, 0xFF5C1C31, 0xFF802744, 0xFF6E223A, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_glitter_diamond")),
        KeyboardThemePreset("asset_glitter_diamond_heart", "Glitter · diamond-heart", "بريق · diamond-heart", true, 0xFF3C0909, 0xFF530C0C, 0xFF470A0A, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_glitter_diamond_heart")),
        KeyboardThemePreset("asset_glitter_fancy_lights", "Glitter · fancy-lights", "بريق · fancy-lights", false, 0xFF877B86, 0xFFBBABBA, 0xFFA193A0, 0xFFEF5DA8, 0xFFEF5DA8, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_glitter_fancy_lights")),
        KeyboardThemePreset("asset_glitter_fire_heart", "Glitter · fire-heart", "بريق · fire-heart", false, 0xFF9A7111, 0xFFD69D17, 0xFFB88714, 0xFFFFFFFF, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_glitter_fire_heart")),
        KeyboardThemePreset("asset_glitter_loyalty", "Glitter · loyalty", "بريق · loyalty", true, 0xFF431E5C, 0xFF5D2980, 0xFF50236E, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_glitter_loyalty")),
        KeyboardThemePreset("asset_glitter_modern_life", "Glitter · modern-life", "بريق · modern-life", false, 0xFF3B841A, 0xFF52B824, 0xFF479E1F, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_glitter_modern_life")),
        KeyboardThemePreset("asset_glitter_sparkling_bubbles", "Glitter · sparkling-bubbles", "بريق · sparkling-bubbles", false, 0xFFA16B2A, 0xFFE0943A, 0xFFC17F32, 0xFF000000, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_glitter_sparkling_bubbles")),
        KeyboardThemePreset("asset_glitter_sweet_beats", "Glitter · sweet-beats", "بريق · sweet-beats", true, 0xFF5D368A, 0xFF814BC0, 0xFF6F40A5, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_glitter_sweet_beats")),
        KeyboardThemePreset("asset_holiday_blossoms", "Holiday · blossoms", "مناسبات · blossoms", true, 0xFF1F1A16, 0xFF2B241E, 0xFF251F1A, 0xFFFFFFFF, 0xFFDE453A, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_holiday_blossoms")),
        KeyboardThemePreset("asset_holiday_halloween", "Holiday · halloween", "مناسبات · halloween", true, 0xFF804502, 0xFFB26003, 0xFF995303, 0xFFFFEBD0, 0xFFFFEBD0, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_holiday_halloween")),
        KeyboardThemePreset("asset_holiday_love", "Holiday · love", "مناسبات · love", false, 0xFF99958E, 0xFFD4CFC5, 0xFFB6B2A9, 0xFFFFFFFF, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_holiday_love")),
        KeyboardThemePreset("asset_holiday_summer", "Holiday · summer", "مناسبات · summer", false, 0xFFA97504, 0xFFEBA306, 0xFFCA8C05, 0xFF0D565B, 0xFF0D565B, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_holiday_summer")),
        KeyboardThemePreset("asset_holiday_summer_of_love", "Holiday · summer-of-love", "مناسبات · summer-of-love", true, 0xFF0C463C, 0xFF116153, 0xFF0F5347, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_holiday_summer_of_love")),
        KeyboardThemePreset("asset_holiday_wedding_day", "Holiday · wedding-day", "مناسبات · wedding-day", false, 0xFFA19D96, 0xFFDFDAD1, 0xFFC0BBB4, 0xFFED9535, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_holiday_wedding_day")),
        KeyboardThemePreset("asset_holiday_winter_bubble", "Holiday · winter bubble", "مناسبات · winter bubble", false, 0xFFB3B3B3, 0xFFF8F8F8, 0xFFD5D5D5, 0xFFFFFFFF, 0xFF0D565B, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_holiday_winter_bubble")),
        KeyboardThemePreset("asset_hot_buffter", "Hot · Buffter", "رائج · Buffter", true, 0xFF8E419E, 0xFFC55ADB, 0xFFA94DBC, 0xFFFF32DE, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_hot_buffter")),
        KeyboardThemePreset("asset_hot_horse_full_color", "Hot · Horse Full Color", "رائج · Horse Full Color", true, 0xFF8254A6, 0xFFB475E7, 0xFF9B65C7, 0xFFFF4DF8, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_hot_horse_full_color")),
        KeyboardThemePreset("asset_hot_noel", "Hot · Noel", "رائج · Noel", false, 0xFF8A7418, 0xFFBFA121, 0xFFA48A1C, 0xFFFFE301, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_hot_noel")),
        KeyboardThemePreset("asset_hot_sakura", "Hot · Sakura", "رائج · Sakura", true, 0xFF48213A, 0xFF642E51, 0xFF562846, 0xFFFF68C3, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_hot_sakura")),
        KeyboardThemePreset("asset_hot_treasureneon", "Hot · TreasureNeon", "رائج · TreasureNeon", true, 0xFF1B781E, 0xFF25A62A, 0xFF208F24, 0xFF21FF50, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_hot_treasureneon")),
        KeyboardThemePreset("asset_hot_astronaut", "Hot · astronaut", "رائج · astronaut", true, 0xFFB43882, 0xFFFA4EB5, 0xFFD7439C, 0xFFFF3895, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_hot_astronaut")),
        KeyboardThemePreset("asset_hot_golden_season", "Hot · golden-season", "رائج · golden-season", false, 0xFFAC976D, 0xFFEFD297, 0xFFCEB582, 0xFFF6D092, 0xFF9B0018, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_hot_golden_season")),
        KeyboardThemePreset("asset_kawaii_cute_cats", "Kawaii · cute-cats", "لطيف · cute-cats", false, 0xFFB4AAAB, 0xFFFAECED, 0xFFD7CBCC, 0xFFFFA2B2, 0xFF7C6365, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_kawaii_cute_cats")),
        KeyboardThemePreset("asset_kawaii_cute_lions", "Kawaii · cute-lions", "لطيف · cute-lions", false, 0xFFAEA189, 0xFFF2DFBE, 0xFFD0C0A3, 0xFFFFFFFF, 0xFF5B462B, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_kawaii_cute_lions")),
        KeyboardThemePreset("asset_kawaii_cute_sheep", "Kawaii · cute-sheep", "لطيف · cute-sheep", true, 0xFF130D06, 0xFF1A1209, 0xFF160F08, 0xFFED9535, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_kawaii_cute_sheep")),
        KeyboardThemePreset("asset_kawaii_dog_tracks", "Kawaii · dog-tracks", "لطيف · dog-tracks", false, 0xFFAEA189, 0xFFF2DFBE, 0xFFD0C0A3, 0xFF000000, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_kawaii_dog_tracks")),
        KeyboardThemePreset("asset_kawaii_flying_pig", "Kawaii · flying-pig", "لطيف · flying-pig", false, 0xFFACACAC, 0xFFEFEFEF, 0xFFCECECE, 0xFFFFFFFF, 0xFFFF5E7B, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_kawaii_flying_pig")),
        KeyboardThemePreset("asset_kawaii_horses_park", "Kawaii · horses-park", "لطيف · horses-park", false, 0xFFA45E70, 0xFFE4839C, 0xFFC47186, 0xFFF2315F, 0xFFF2315F, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_kawaii_horses_park")),
        KeyboardThemePreset("asset_kawaii_little_girl", "Kawaii · little-girl", "لطيف · little-girl", true, 0xFF141414, 0xFF1C1C1C, 0xFF181818, 0xFF000000, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_kawaii_little_girl")),
        KeyboardThemePreset("asset_kawaii_mars", "Kawaii · mars", "لطيف · mars", true, 0xFF825405, 0xFFB47507, 0xFF9B6506, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_kawaii_mars")),
        KeyboardThemePreset("asset_kawaii_penguin_family", "Kawaii · penguin-family", "لطيف · penguin-family", true, 0xFF52443A, 0xFF725F51, 0xFF625246, 0xFF000000, 0xFFD90000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_kawaii_penguin_family")),
        KeyboardThemePreset("asset_kawaii_pinky_bear", "Kawaii · pinky-bear", "لطيف · pinky-bear", true, 0xFF1B160C, 0xFF261E10, 0xFF211A0E, 0xFFFF5E7B, 0xFF4F4C4C, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_kawaii_pinky_bear")),
        KeyboardThemePreset("asset_kawaii_purple_dog", "Kawaii · purple-dog", "لطيف · purple-dog", true, 0xFF5B3668, 0xFF7E4B91, 0xFF6C407D, 0xFF000000, 0xFFFFFDFA, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_kawaii_purple_dog")),
        KeyboardThemePreset("asset_kawaii_sweets", "Kawaii · sweets", "لطيف · sweets", true, 0xFF8E4F54, 0xFFC56E75, 0xFFA95F65, 0xFFFF3049, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_kawaii_sweets")),
        KeyboardThemePreset("asset_kawaii_under_the_sea", "Kawaii · under-the-sea", "لطيف · under-the-sea", false, 0xFF518EAB, 0xFF70C5EE, 0xFF60A9CD, 0xFFFFFFFF, 0xFF407FF5, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_kawaii_under_the_sea")),
        KeyboardThemePreset("asset_nature_coconut", "Nature · coconut", "طبيعة · coconut", true, 0xFF5C6B2A, 0xFF80953B, 0xFF6E8033, 0xFF7EC706, 0xFF443025, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_nature_coconut")),
        KeyboardThemePreset("asset_nature_desert", "Nature · desert", "طبيعة · desert", true, 0xFF3F2C15, 0xFF573D1D, 0xFF4B3419, 0xFFA77822, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_nature_desert")),
        KeyboardThemePreset("asset_nature_flower", "Nature · flower", "طبيعة · flower", true, 0xFF14120B, 0xFF1C190F, 0xFF18160D, 0xFFA77822, 0xFFA77822, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_nature_flower")),
        KeyboardThemePreset("asset_nature_wood", "Nature · wood", "طبيعة · wood", true, 0xFF451A16, 0xFF60241F, 0xFF531F1B, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_nature_wood")),
        KeyboardThemePreset("asset_neon_noel", "Neon · Noel", "نيون · Noel", false, 0xFF8A7418, 0xFFBFA121, 0xFFA48A1C, 0xFFFFE301, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_neon_noel")),
        KeyboardThemePreset("asset_neon_sakura", "Neon · Sakura", "نيون · Sakura", true, 0xFF130612, 0xFF1A0919, 0xFF160816, 0xFFFF68C3, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_neon_sakura")),
        KeyboardThemePreset("asset_neon_treasureneon", "Neon · TreasureNeon", "نيون · TreasureNeon", true, 0xFF1B781E, 0xFF25A62A, 0xFF208F24, 0xFF21FF50, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_neon_treasureneon")),
        KeyboardThemePreset("asset_neon_electronic_circuit", "Neon · electronic-circuit", "نيون · electronic-circuit", false, 0xFF339492, 0xFF47CDCB, 0xFF3DB0AF, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_neon_electronic_circuit")),
        KeyboardThemePreset("asset_neon_glitter_feathers", "Neon · glitter-feathers", "نيون · glitter-feathers", true, 0xFF250D3F, 0xFF331257, 0xFF2C0F4B, 0xFFEF5DA8, 0xFFEF5DA8, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_neon_glitter_feathers")),
        KeyboardThemePreset("asset_neon_green_microchip", "Neon · green-microchip", "نيون · green-microchip", false, 0xFF339492, 0xFF47CDCB, 0xFF3DB0AF, 0xFF0AFFDC, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_neon_green_microchip")),
        KeyboardThemePreset("asset_neon_violet_city", "Neon · violet-city", "نيون · violet-city", true, 0xFF8A288B, 0xFFC037C1, 0xFFA52FA6, 0xFFFFFFFF, 0xFF440276, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_neon_violet_city")),
        KeyboardThemePreset("asset_romantic_balloons", "Romantic · balloons", "رومانسي · balloons", true, 0xFF680626, 0xFF900935, 0xFF7C082E, 0xFFFF5592, 0xFFFFDDE5, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_romantic_balloons")),
        KeyboardThemePreset("asset_romantic_crystal_heart", "Romantic · crystal-heart", "رومانسي · crystal-heart", false, 0xFFB4B4B4, 0xFFFAFAFA, 0xFFD7D7D7, 0xFFFF5DB0, 0xFFFF5DB0, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_romantic_crystal_heart")),
        KeyboardThemePreset("asset_romantic_galaxy", "Romantic · galaxy", "رومانسي · galaxy", true, 0xFF474747, 0xFF626262, 0xFF545454, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_romantic_galaxy")),
        KeyboardThemePreset("asset_romantic_glass_love", "Romantic · glass love", "رومانسي · glass love", true, 0xFF141414, 0xFF1C1C1C, 0xFF181818, 0xFF871082, 0xFF871082, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_romantic_glass_love")),
        KeyboardThemePreset("asset_romantic_glitter_keyboard", "Romantic · glitter-keyboard", "رومانسي · glitter-keyboard", false, 0xFFA38C8B, 0xFFE3C3C1, 0xFFC3A8A6, 0xFFFC6372, 0xFFFF6975, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_romantic_glitter_keyboard")),
        KeyboardThemePreset("asset_romantic_happy_valentine", "Romantic · happy-valentine", "رومانسي · happy-valentine", true, 0xFF5E1D30, 0xFF832843, 0xFF71223A, 0xFFFF2E6B, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_romantic_happy_valentine")),
        KeyboardThemePreset("asset_romantic_love_and_letters", "Romantic · love and letters", "رومانسي · love and letters", true, 0xFF85575B, 0xFFB9797F, 0xFF9F686D, 0xFFFF3049, 0xFFFF3049, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_romantic_love_and_letters")),
        KeyboardThemePreset("asset_romantic_pink_rose", "Romantic · pink-rose", "رومانسي · pink-rose", false, 0xFFB4B4B4, 0xFFFAFAFA, 0xFFD7D7D7, 0xFFFF5FA2, 0xFFFF5FA2, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_romantic_pink_rose")),
        KeyboardThemePreset("asset_simple_cute_pet", "Simple · Cute pet", "بسيط · Cute pet", true, 0xFF0C0B09, 0xFF110F0D, 0xFF0F0D0B, 0xFF000000, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_simple_cute_pet")),
        KeyboardThemePreset("asset_simple_bubble_soap", "Simple · bubble-soap", "بسيط · bubble-soap", true, 0xFF4C4C4C, 0xFF6A6A6A, 0xFF5B5B5B, 0xFF33BAC5, 0xFF33BAC5, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_simple_bubble_soap")),
        KeyboardThemePreset("asset_simple_christmas_tree", "Simple · christmas-tree", "بسيط · christmas-tree", false, 0xFFB2B3B3, 0xFFF7F8F9, 0xFFD4D5D6, 0xFF4E88D6, 0xFF4E88D6, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_simple_christmas_tree")),
        KeyboardThemePreset("asset_simple_crypto", "Simple · crypto", "بسيط · crypto", true, 0xFF604F17, 0xFF856E20, 0xFF725F1C, 0xFFFFD540, 0xFF443025, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_simple_crypto")),
        KeyboardThemePreset("asset_simple_fire_horse", "Simple · fire-horse", "بسيط · fire-horse", true, 0xFF442A1C, 0xFF5E3B27, 0xFF513322, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_simple_fire_horse")),
        KeyboardThemePreset("asset_simple_go_green", "Simple · go-green", "بسيط · go-green", true, 0xFF0D420C, 0xFF125C11, 0xFF0F4F0F, 0xFF0D9900, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_simple_go_green")),
        KeyboardThemePreset("asset_simple_heart_and_soul", "Simple · heart-and-soul", "بسيط · heart-and-soul", true, 0xFF2E2424, 0xFF403232, 0xFF372B2B, 0xFF000000, 0xFF383535, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_simple_heart_and_soul")),
        KeyboardThemePreset("asset_simple_ocean_eyes", "Simple · ocean-eyes", "بسيط · ocean-eyes", true, 0xFF0F4E63, 0xFF156C8A, 0xFF125D77, 0xFF000000, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_simple_ocean_eyes")),
        KeyboardThemePreset("asset_simple_simple_bubble", "Simple · simple bubble", "بسيط · simple bubble", false, 0xFFA3A5B0, 0xFFE3E5F5, 0xFFC3C5D3, 0xFF8588B7, 0xFF8588B7, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_simple_simple_bubble")),
        KeyboardThemePreset("asset_simple_smoke_of_love", "Simple · smoke of love", "بسيط · smoke of love", false, 0xFFB6B6B6, 0xFFFDFDFD, 0xFFDADADA, 0xFFEF5DA8, 0xFFEF5DA8, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_simple_smoke_of_love")),
        KeyboardThemePreset("asset_simple_tech_keyboard", "Simple · tech-keyboard", "بسيط · tech-keyboard", true, 0xFF08255E, 0xFF0B3382, 0xFF092C70, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_simple_tech_keyboard")),
        KeyboardThemePreset("asset_trending_butterflies", "Trending · butterflies", "رائج · butterflies", false, 0xFFABA1A8, 0xFFEDDFEA, 0xFFCCC0C9, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_trending_butterflies")),
        KeyboardThemePreset("asset_trending_fancy_lights", "Trending · fancy-lights", "رائج · fancy-lights", false, 0xFF877B86, 0xFFBBABBA, 0xFFA193A0, 0xFFEF5DA8, 0xFFEF5DA8, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_trending_fancy_lights")),
        KeyboardThemePreset("asset_trending_feel_the_beats", "Trending · feel-the-beats", "رائج · feel-the-beats", true, 0xFF84449C, 0xFFB75FD9, 0xFF9D52BB, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_trending_feel_the_beats")),
        KeyboardThemePreset("asset_trending_galaxy", "Trending · galaxy", "رائج · galaxy", true, 0xFF474747, 0xFF626262, 0xFF545454, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_trending_galaxy")),
        KeyboardThemePreset("asset_trending_little_girl", "Trending · little-girl", "رائج · little-girl", true, 0xFF141414, 0xFF1C1C1C, 0xFF181818, 0xFF000000, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_trending_little_girl")),
        KeyboardThemePreset("asset_trending_night_mood", "Trending · night-mood", "رائج · night-mood", true, 0xFF05799E, 0xFF07A8DC, 0xFF0690BD, 0xFFFFFFFF, 0xFF230B70, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_trending_night_mood")),
        KeyboardThemePreset("asset_trending_planet", "Trending · planet", "رائج · planet", false, 0xFFB4B4B4, 0xFFFAFAFA, 0xFFD7D7D7, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_trending_planet")),
        KeyboardThemePreset("asset_trending_secret_garden", "Trending · secret-garden", "رائج · secret-garden", false, 0xFFACA5A7, 0xFFEFE5E8, 0xFFCEC5C8, 0xFFEA3C59, 0xFFEA3C59, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_trending_secret_garden")),
        KeyboardThemePreset("asset_trending_sparkle_horse", "Trending · sparkle-horse", "رائج · sparkle-horse", false, 0xFFAEAEAF, 0xFFF2F2F3, 0xFFD0D0D1, 0xFFFFFFFF, 0xFF000000, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_trending_sparkle_horse")),
        KeyboardThemePreset("asset_trending_under_the_sea", "Trending · under-the-sea", "رائج · under-the-sea", false, 0xFF518EAB, 0xFF70C5EE, 0xFF60A9CD, 0xFFFFFFFF, 0xFF407FF5, isNew = true, assetBundle = ThemeAssetBundle("themes_catalog/asset_trending_under_the_sea")),
    )
}

enum class KeyButtonShape(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    ROUNDED("rounded", "مدور (قياسي)", "Rounded (Standard)"),
    SHARP_SQUARE("sharp", "مربع حاد", "Sharp Square"),
    NO_BACKGROUND("borderless", "بدون خلفية", "No Background"),
    SOFT_CIRCLE("circle", "دائري ناعم", "Soft Circle");

    companion object {
        fun fromId(id: String?): KeyButtonShape =
            entries.firstOrNull { it.id == id } ?: ROUNDED
    }
}

enum class KeyboardFontStyle(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    CAIRO("cairo", "كايرو", "Cairo"),
    IBM_PLEX("ibm_plex", "IBM Plex Sans Arabic", "IBM Plex Sans Arabic"),
    SYSTEM_SANS("system_sans", "خط الهاتف", "System sans"),
    SYSTEM_SERIF("system_serif", "نسخي النظام", "System serif");

    companion object {
        fun fromId(id: String?): KeyboardFontStyle = entries.firstOrNull { it.id == id } ?: CAIRO
    }
}

data class KeyboardThemeConfig(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val presetId: String = KeyboardThemePresets.midnightEmerald.id,
    val backgroundArgb: Long = KeyboardThemePresets.midnightEmerald.backgroundArgb,
    val keyArgb: Long = KeyboardThemePresets.midnightEmerald.keyArgb,
    val specialKeyArgb: Long = KeyboardThemePresets.midnightEmerald.specialKeyArgb,
    val accentArgb: Long = KeyboardThemePresets.midnightEmerald.accentArgb,
    val textArgb: Long = KeyboardThemePresets.midnightEmerald.textArgb,
    val keyCornerRadiusDp: Float = 9f,
    val showKeyBorders: Boolean = true,
    val keyShape: KeyButtonShape = KeyButtonShape.ROUNDED,
    val fontStyle: KeyboardFontStyle = KeyboardFontStyle.CAIRO
) {
    fun resolvePalette(isSystemDark: Boolean): ResolvedKeyboardPalette {
        val useDark = when (themeMode) {
            ThemeMode.SYSTEM -> isSystemDark
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.CUSTOM -> isColorDark(backgroundArgb)
        }
        return when (themeMode) {
            ThemeMode.CUSTOM -> ResolvedKeyboardPalette(
                background = Color(backgroundArgb),
                key = Color(keyArgb),
                specialKey = Color(specialKeyArgb),
                accent = Color(accentArgb),
                text = Color(textArgb),
                isDark = useDark,
                cornerRadiusDp = keyCornerRadiusDp,
                showBorders = showKeyBorders,
                keyShape = keyShape
            )
            ThemeMode.SYSTEM -> {
                val preset = if (isSystemDark) {
                    KeyboardThemePresets.all.firstOrNull { it.id == presetId && it.isDark }
                        ?: KeyboardThemePresets.midnightEmerald
                } else {
                    KeyboardThemePresets.all.firstOrNull { it.id == presetId && !it.isDark }
                        ?: KeyboardThemePresets.ivoryPaper
                }
                ResolvedKeyboardPalette(
                    background = Color(preset.backgroundArgb),
                    key = Color(preset.keyArgb),
                    specialKey = Color(preset.specialKeyArgb),
                    accent = Color(preset.accentArgb),
                    text = Color(preset.textArgb),
                    isDark = preset.isDark,
                    cornerRadiusDp = keyCornerRadiusDp,
                    showBorders = showKeyBorders,
                    keyShape = keyShape,
                    toolbarBackground = Color(preset.toolbarArgb ?: preset.backgroundArgb),
                    keyPalette = preset.keyPaletteArgb.map { Color(it) },
                    keyAssetRoot = preset.assetBundle?.rootPath
                )
            }
            ThemeMode.DARK, ThemeMode.LIGHT -> {
                val targetDark = themeMode == ThemeMode.DARK
                val preset = KeyboardThemePresets.all.firstOrNull { it.id == presetId && it.isDark == targetDark }
                    ?: if (targetDark) KeyboardThemePresets.midnightEmerald else KeyboardThemePresets.ivoryPaper
                ResolvedKeyboardPalette(
                    background = Color(preset.backgroundArgb),
                    key = Color(preset.keyArgb),
                    specialKey = Color(preset.specialKeyArgb),
                    accent = Color(preset.accentArgb),
                    text = Color(preset.textArgb),
                    isDark = preset.isDark,
                    cornerRadiusDp = keyCornerRadiusDp,
                    showBorders = showKeyBorders,
                    keyShape = keyShape,
                    toolbarBackground = Color(preset.toolbarArgb ?: preset.backgroundArgb),
                    keyPalette = preset.keyPaletteArgb.map { Color(it) },
                    keyAssetRoot = preset.assetBundle?.rootPath
                )
            }
        }
    }

    private fun isColorDark(argb: Long): Boolean {
        val r = ((argb shr 16) and 0xFF) / 255.0
        val g = ((argb shr 8) and 0xFF) / 255.0
        val b = (argb and 0xFF) / 255.0
        val luminance = 0.2126 * r + 0.7152 * g + 0.0722 * b
        return luminance < 0.5
    }
}

data class ResolvedKeyboardPalette(
    val background: Color,
    val key: Color,
    val specialKey: Color,
    val accent: Color,
    val text: Color,
    val isDark: Boolean,
    val cornerRadiusDp: Float,
    val showBorders: Boolean,
    val keyShape: KeyButtonShape = KeyButtonShape.ROUNDED,
    val toolbarBackground: Color = Color.Transparent,
    val keyPalette: List<Color> = emptyList(),
    val keyAssetRoot: String? = null
)

enum class NumberRowStyle(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val sampleDigits: String
) {
    ARABIC_EASTERN("arabic_eastern", "١٢٣ عربي", "١٢٣ Arabic", "١٢٣"),
    WESTERN("western", "123 إنجليزي", "123 English", "123");

    companion object {
        fun fromId(id: String?): NumberRowStyle =
            entries.firstOrNull { it.id == id } ?: WESTERN
    }
}

enum class OneHandedMode(val id: String, val labelAr: String, val labelEn: String) {
    OFF("off", "عادي", "Off"),
    RIGHT("right", "يمين", "Right"),
    LEFT("left", "يسار", "Left");

    companion object {
        fun fromId(id: String?): OneHandedMode =
            entries.firstOrNull { it.id == id } ?: OFF
    }
}

data class KeyboardSizeConfig(
    val heightScale: Float = 1.0f,
    val fontScale: Float = 1.0f,
    val toolbarIconScale: Float = 1.0f,
    val quickToolsSecondRow: Boolean = false,
    val bottomPaddingDp: Float = 6f,
    val showNumberRow: Boolean = true,
    val numberRowStyle: NumberRowStyle = NumberRowStyle.WESTERN,
    val hapticFeedback: Boolean = true,
    val soundFeedback: Boolean = false,
    val autoCapitalize: Boolean = true,
    val autoSwitchLanguage: Boolean = true,
    val learningEnabled: Boolean = true,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val splitKeyboard: Boolean = false,
    val incognitoMode: Boolean = false,
    val autoCorrectEnabled: Boolean = false,
    val showSuggestions: Boolean = true
)

data class AiProviderConfig(
    val aiProvider: AiProviderType = AiProviderType.EXAM1,
    val activeCustomProviderId: Long? = null,
    val activeCustomProviderName: String? = null,
    val aiApiKey: String = "",
    val aiModel: String = AiProviderType.EXAM1.defaultModel,
    val aiCustomBaseUrl: String = AiProviderType.CUSTOM.defaultBaseUrl,
    val translationProvider: TranslationProviderType = TranslationProviderType.USE_AI,
    val translationApiKey: String = "",
    val translationEndpoint: String = TranslationProviderType.GOOGLE_TRANSLATE.defaultEndpoint,
    val defaultTargetLanguage: TargetTranslateLanguage = TargetTranslateLanguage.ENGLISH,
    val stream: Boolean = false
) {
    fun keyFor(provider: AiProviderType = aiProvider): String =
        if (provider == AiProviderType.EXAM1 || provider == AiProviderType.GROKCLOUD) "no-key-needed" else aiApiKey

    val activeDisplayName: String
        get() = if (aiProvider == AiProviderType.CUSTOM && !activeCustomProviderName.isNullOrBlank()) {
            activeCustomProviderName
        } else {
            aiProvider.displayNameEn
        }
}

enum class ToolbarAction(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    PROOFREAD("proofread", "تصحيح الذكاء الاصطناعي", "AI Proofread"),
    BOTS("bots", "مساعد روبوت", "AI Bots"),
    CLIPBOARD("clipboard", "الحافظة", "Clipboard"),
    QUICK_TOOLS("quick_tools", "أدوات الإدخال", "Input Tools"),
    VOICE("voice", "الكتابة بالصوت", "Voice Typing"),
    PASSWORDS("passwords", "مدير كلمات المرور", "Passwords"),
    TRANSLATE("translate", "الترجمة", "Translate"),
    EMOJI("emoji", "الرموز التعبيرية", "Emoji"),
    SETTINGS("settings", "الإعدادات", "Settings"),
    TOOL_SELECT_ALL("quick_select_all", "تحديد الكل", "Select All"),
    TOOL_DESELECT_ALL("quick_deselect_all", "إلغاء تحديد الكل", "Deselect All"),
    TOOL_SELECT_WORD("quick_select_word", "اختيار كلمة", "Select Word"),
    TOOL_COPY("quick_copy", "نسخ", "Copy"),
    TOOL_CUT("quick_cut", "قصّ", "Cut"),
    TOOL_PASTE("quick_paste", "لصق", "Paste"),
    TOOL_UNDO("quick_undo", "تراجع", "Undo"),
    TOOL_REDO("quick_redo", "إعادة", "Redo"),
    TOOL_CLEAR_CLIPBOARD("quick_clear_clipboard", "مسح الحافظة", "Clear Clipboard"),
    TOOL_CURSOR_LEFT("quick_cursor_left", "المؤشر يسارًا", "Cursor Left"),
    TOOL_CURSOR_RIGHT("quick_cursor_right", "المؤشر يمينًا", "Cursor Right"),
    TOOL_CURSOR_UP("quick_cursor_up", "المؤشر للأعلى", "Cursor Up"),
    TOOL_CURSOR_DOWN("quick_cursor_down", "المؤشر للأسفل", "Cursor Down"),
    TOOL_WORD_LEFT("quick_word_left", "كلمة لليسار", "Word Left"),
    TOOL_WORD_RIGHT("quick_word_right", "كلمة لليمين", "Word Right"),
    TOOL_LINE_START("quick_line_start", "بداية السطر", "Line Start"),
    TOOL_LINE_END("quick_line_end", "نهاية السطر", "Line End"),
    TOOL_PAGE_UP("quick_page_up", "صفحة لأعلى", "Page Up"),
    TOOL_PAGE_DOWN("quick_page_down", "صفحة لأسفل", "Page Down"),
    TOOL_DOC_START("quick_doc_start", "بداية المستند", "Document Start"),
    TOOL_DOC_END("quick_doc_end", "نهاية المستند", "Document End"),
    TOOL_NUMPAD("quick_numpad", "لوحة الأرقام", "Number Pad"),
    TOOL_ONE_HANDED("quick_one_handed", "بيد واحدة", "One-Handed"),
    TOOL_SPLIT_KEYBOARD("quick_split_keyboard", "لوحة مقسمة", "Split Keyboard"),
    TOOL_INCOGNITO("quick_incognito", "الوضع المتخفي", "Incognito"),
    TOOL_AUTO_CORRECT("quick_auto_correct", "تصحيح تلقائي", "Auto-Correct"),
    TOOL_VOICE_INPUT("quick_voice_input", "إدخال صوتي", "Voice Input"),
    TOOL_CLIPBOARD("quick_clipboard", "الحافظة", "Clipboard"),
    TOOL_EMOJI("quick_emoji", "الإيموجي", "Emoji"),
    TOOL_SETTINGS("quick_settings", "إعدادات اللوحة", "Keyboard Settings");

    companion object {
        fun fromId(id: String?): ToolbarAction? = entries.firstOrNull { it.id == id }

        fun defaultOrder(): List<ToolbarAction> = listOf(
            PROOFREAD, TRANSLATE, CLIPBOARD, BOTS, EMOJI, QUICK_TOOLS, PASSWORDS, SETTINGS
        )
    }
}

fun ToolbarAction.quickInputTool(): QuickInputTool? =
    id.removePrefix("quick_").let { toolId ->
        QuickInputTool.entries.firstOrNull { it.id == toolId }
    }

val ToolbarAction.isQuickInputTool: Boolean
    get() = quickInputTool() != null

data class ToolbarVisibilityConfig(
    val order: List<ToolbarAction> = ToolbarAction.defaultOrder(),
    val hiddenActions: Set<ToolbarAction> = emptySet()
) {
    fun isVisible(action: ToolbarAction): Boolean = !hiddenActions.contains(action)

    val showProofread: Boolean get() = isVisible(ToolbarAction.PROOFREAD)
    val showBots: Boolean get() = isVisible(ToolbarAction.BOTS)
    val showClipboard: Boolean get() = isVisible(ToolbarAction.CLIPBOARD)
    val showQuickTools: Boolean get() = isVisible(ToolbarAction.QUICK_TOOLS)
    val showVoice: Boolean get() = isVisible(ToolbarAction.VOICE)
    val showPasswords: Boolean get() = isVisible(ToolbarAction.PASSWORDS)
    val showTranslate: Boolean get() = isVisible(ToolbarAction.TRANSLATE)
    val showEmoji: Boolean get() = isVisible(ToolbarAction.EMOJI)
    val showSettings: Boolean get() = isVisible(ToolbarAction.SETTINGS)

    fun withVisibility(action: ToolbarAction, visible: Boolean): ToolbarVisibilityConfig {
        val nextHidden = if (visible) hiddenActions - action else hiddenActions + action
        return copy(hiddenActions = nextHidden)
    }

    fun moveAction(action: ToolbarAction, delta: Int): ToolbarVisibilityConfig {
        val currentIdx = order.indexOf(action)
        if (currentIdx == -1) return this
        val targetIdx = (currentIdx + delta).coerceIn(0, order.lastIndex)
        return moveActionTo(action, targetIdx)
    }

    fun moveActionTo(action: ToolbarAction, targetIndex: Int): ToolbarVisibilityConfig {
        val currentIdx = order.indexOf(action)
        if (currentIdx == -1 || order.isEmpty()) return this
        val targetIdx = targetIndex.coerceIn(0, order.lastIndex)
        if (targetIdx == currentIdx) return this
        val mutable = order.toMutableList()
        val removed = mutable.removeAt(currentIdx)
        mutable.add(targetIdx, removed)
        return copy(order = mutable)
    }
}

data class ProofreadDiffReview(
    val originalText: String,
    val correctedText: String,
    val replaceWholeField: Boolean,
    val title: String = "نتيجة التصحيح",
    val isApplied: Boolean = false,
    val canRedo: Boolean = false,
    val targetLanguage: TargetTranslateLanguage? = null
)

enum class PasswordServiceBrand(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val badgeBgArgb: Long,
    val badgeFgArgb: Long
) {
    GOOGLE("google", "جوجل", "Google", 0xFFFFFFFF, 0xFF4285F4),
    X_TWITTER("x", "إكس", "X", 0xFF000000, 0xFFFFFFFF),
    GITHUB("github", "جيت هب", "GitHub", 0xFF111827, 0xFFFFFFFF),
    INSTAGRAM("instagram", "إنستغرام", "Instagram", 0xFFE1306C, 0xFFFFFFFF),
    FACEBOOK("facebook", "فيسبوك", "Facebook", 0xFF1877F2, 0xFFFFFFFF),
    MICROSOFT("microsoft", "مايكروسوفت", "Microsoft", 0xFF0F172A, 0xFF38BDF8),
    APPLE("apple", "أبل", "Apple", 0xFF1E293B, 0xFFFFFFFF),
    TELEGRAM("telegram", "تيليجرام", "Telegram", 0xFF229ED9, 0xFFFFFFFF),
    YOUTUBE("youtube", "يوتيوب", "YouTube", 0xFFFF0000, 0xFFFFFFFF),
    BANK("bank", "بنك / مالي", "Bank", 0xFF0F766E, 0xFFFFFFFF),
    CUSTOM("custom", "موقع / تطبيق", "Website", 0xFFF8FAFC, 0xFF94A3B8);

    companion object {
        fun fromId(id: String?): PasswordServiceBrand =
            entries.firstOrNull { it.id == id } ?: CUSTOM

        fun detectFrom(siteName: String, siteUrl: String): PasswordServiceBrand {
            val haystack = "$siteName $siteUrl".lowercase()
            return when {
                "google" in haystack || "gmail" in haystack -> GOOGLE
                "twitter" in haystack || "x.com" in haystack || haystack.trim() == "x" -> X_TWITTER
                "github" in haystack -> GITHUB
                "instagram" in haystack || "insta" in haystack -> INSTAGRAM
                "facebook" in haystack || "fb.com" in haystack -> FACEBOOK
                "microsoft" in haystack || "outlook" in haystack || "live.com" in haystack -> MICROSOFT
                "apple" in haystack || "icloud" in haystack -> APPLE
                "telegram" in haystack || "t.me" in haystack -> TELEGRAM
                "youtube" in haystack || "youtu.be" in haystack -> YOUTUBE
                "bank" in haystack || "بنك" in haystack || "مصرف" in haystack -> BANK
                else -> CUSTOM
            }
        }
    }
}

data class PasswordEntryItem(
    val id: Long = 0,
    val siteName: String,
    val siteUrl: String = "",
    val username: String,
    val password: String,
    val brand: PasswordServiceBrand = PasswordServiceBrand.CUSTOM,
    val localIconPath: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

enum class GradualPasteMode(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    CHAR_BY_CHAR("char", "النمط: حرف بحرف", "Mode: Character by Character"),
    WORD_BY_WORD("word", "النمط: كلمة بكلمة", "Mode: Word by Word");

    companion object {
        fun fromId(id: String?): GradualPasteMode =
            entries.firstOrNull { it.id == id } ?: CHAR_BY_CHAR
    }
}

data class GradualPasteConfig(
    val enabled: Boolean = true,
    val mode: GradualPasteMode = GradualPasteMode.CHAR_BY_CHAR,
    val charSpeed: Int = 10,
    val wordSpeed: Int = 6,
    val spaceNewlineRhythm: Int = 8,
    val arrowNavSpeed: Int = 5,
    val naturalRhythmPulse: Int = 42,
    val breathIntensity: Int = 26,
    val charsBeforeBreath: Int = 6,
    val breathPauseDuration: Int = 30,
    val startDelay: Int = 20
) {
    fun charDelayMs(): Int = (169 - (charSpeed.coerceIn(1, 50) - 1) * 3.333f).toInt().coerceAtLeast(8)
    fun wordDelayMs(): Int = (280 - (wordSpeed.coerceIn(1, 50) - 1) * 5.2f).toInt().coerceAtLeast(18)
    fun spaceDelayMs(): Int = (150 - (spaceNewlineRhythm.coerceIn(1, 50) - 1) * 3.21f).toInt().coerceAtLeast(10)
    fun arrowDelayMs(): Int = (151 - (arrowNavSpeed.coerceIn(1, 50) - 1) * 3.0f).toInt().coerceAtLeast(10)
    fun breathPauseMs(): Int = (40 + breathPauseDuration.coerceIn(1, 50) * 19.8f).toInt().coerceIn(50, 1100)
    fun startDelayMs(): Int = (26 + startDelay.coerceIn(1, 50) * 10).coerceIn(20, 600)
}

enum class QuickToolCategory(val labelAr: String, val labelEn: String) {
    EDIT_CLIPBOARD("التحرير والحافظة", "Edit & Clipboard"),
    CURSOR_NAV("التنقل والمؤشر", "Cursor & Navigation"),
    MODES_ACTIONS("الأوضاع والأدوات", "Modes & Tools")
}

enum class QuickInputTool(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val category: QuickToolCategory
) {
    // Edit & Clipboard
    SELECT_ALL("select_all", "تحديد الكل", "Select All", QuickToolCategory.EDIT_CLIPBOARD),
    DESELECT_ALL("deselect_all", "إلغاء تحديد الكل", "Deselect All", QuickToolCategory.EDIT_CLIPBOARD),
    SELECT_WORD("select_word", "اختر كلمة", "Select Word", QuickToolCategory.EDIT_CLIPBOARD),
    COPY("copy", "نسخ", "Copy", QuickToolCategory.EDIT_CLIPBOARD),
    CUT("cut", "قصّ", "Cut", QuickToolCategory.EDIT_CLIPBOARD),
    PASTE("paste", "لصق", "Paste", QuickToolCategory.EDIT_CLIPBOARD),
    UNDO("undo", "تراجع", "Undo", QuickToolCategory.EDIT_CLIPBOARD),
    REDO("redo", "إعادة", "Redo", QuickToolCategory.EDIT_CLIPBOARD),
    CLEAR_CLIPBOARD("clear_clipboard", "مسح الحافظة", "Clear Clip", QuickToolCategory.EDIT_CLIPBOARD),

    // Cursor & Navigation
    CURSOR_LEFT("cursor_left", "يسار", "Left", QuickToolCategory.CURSOR_NAV),
    CURSOR_RIGHT("cursor_right", "يمين", "Right", QuickToolCategory.CURSOR_NAV),
    CURSOR_UP("cursor_up", "أعلى", "Up", QuickToolCategory.CURSOR_NAV),
    CURSOR_DOWN("cursor_down", "أسفل", "Down", QuickToolCategory.CURSOR_NAV),
    WORD_LEFT("word_left", "كلمة لليسار", "Word Left", QuickToolCategory.CURSOR_NAV),
    WORD_RIGHT("word_right", "كلمة لليمين", "Word Right", QuickToolCategory.CURSOR_NAV),
    LINE_START("line_start", "أقصى اليسار", "Line Start", QuickToolCategory.CURSOR_NAV),
    LINE_END("line_end", "أقصى اليمين", "Line End", QuickToolCategory.CURSOR_NAV),
    PAGE_UP("page_up", "الصفحة السابقة", "Page Up", QuickToolCategory.CURSOR_NAV),
    PAGE_DOWN("page_down", "الصفحة التالية", "Page Down", QuickToolCategory.CURSOR_NAV),
    DOC_START("doc_start", "بداية الصفحة", "Top of Page", QuickToolCategory.CURSOR_NAV),
    DOC_END("doc_end", "نهاية الصفحة", "End of Page", QuickToolCategory.CURSOR_NAV),

    // Modes & Tools
    NUMPAD("numpad", "لوحة الأرقام", "Number Pad", QuickToolCategory.MODES_ACTIONS),
    ONE_HANDED("one_handed", "بيد واحدة", "One-Handed", QuickToolCategory.MODES_ACTIONS),
    SPLIT_KEYBOARD("split_keyboard", "لوحة مقسمة", "Split Keys", QuickToolCategory.MODES_ACTIONS),
    INCOGNITO("incognito", "تصفح متخفي", "Incognito", QuickToolCategory.MODES_ACTIONS),
    AUTO_CORRECT("auto_correct", "تصحيح تلقائي", "Auto-Correct", QuickToolCategory.MODES_ACTIONS),
    VOICE_INPUT("voice_input", "إدخال صوتي", "Voice Input", QuickToolCategory.MODES_ACTIONS),
    CLIPBOARD("clipboard", "الحافظة", "Clipboard", QuickToolCategory.MODES_ACTIONS),
    EMOJI("emoji", "إيموجي", "Emoji", QuickToolCategory.MODES_ACTIONS),
    SETTINGS("settings", "الإعدادات", "Settings", QuickToolCategory.MODES_ACTIONS)
}

enum class BotIconOption(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val accentArgb: Long
) {
    BOT_CHAT("bot_chat", "مساعد ذكي", "Smart Bot", 0xFF3B82F6),
    CONTENT_CREATOR("content_creator", "مُنشئ محتوى", "Content", 0xFF8B5CF6),
    CODE_DEV("code_dev", "مبرمج", "Developer", 0xFF10B981),
    SALES_PRO("sales_pro", "مبيعات", "Sales", 0xFFF59E0B),
    TEACHER("teacher", "معلم ومدقق", "Tutor", 0xFF06B6D4),
    TRANSLATOR("translator", "مترجم", "Translator", 0xFFEC4899),
    SUPPORT("support", "دعم فني", "Support", 0xFF14B8A6),
    SOCIAL("social", "تسويق ونشر", "Social", 0xFFEF4444),
    LEGAL("legal", "رسمي وقانوني", "Formal", 0xFF6366F1),
    IDEA_SPARK("idea_spark", "أفكار وإبداع", "Creative", 0xFFEAB308);

    companion object {
        fun fromId(id: String?): BotIconOption =
            entries.firstOrNull { it.id == id } ?: BOT_CHAT
    }
}

data class BotKnowledgeSource(
    val id: String,
    val title: String,
    val content: String,
    val sourceType: String = "text"
) {
    companion object {
        fun listFromJson(raw: String): List<BotKnowledgeSource> {
            if (raw.isBlank() || raw == "[]") return emptyList()
            return try {
                val arr = org.json.JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        val title = obj.optString("title").trim()
                        val content = obj.optString("content")
                        if (title.isNotBlank() && content.isNotBlank()) {
                            add(
                                BotKnowledgeSource(
                                    id = obj.optString("id").ifBlank { "src_$i" },
                                    title = title,
                                    content = content,
                                    sourceType = obj.optString("sourceType", "text")
                                )
                            )
                        }
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }

        fun listToJson(items: List<BotKnowledgeSource>): String {
            val arr = org.json.JSONArray()
            items.forEach { item ->
                arr.put(
                    org.json.JSONObject().apply {
                        put("id", item.id)
                        put("title", item.title)
                        put("content", item.content)
                        put("sourceType", item.sourceType)
                    }
                )
            }
            return arr.toString()
        }
    }
}

data class CustomBotItem(
    val id: Long = 0,
    val name: String,
    val prompt: String,
    val iconOption: BotIconOption = BotIconOption.BOT_CHAT,
    val accentArgb: Long = iconOption.accentArgb,
    val knowledgeSources: List<BotKnowledgeSource> = emptyList(),
    val isPinnedToToolbar: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

enum class BuiltinBotAction(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    GRAMMAR("grammar", "قواعد اللغة", "Grammar"),
    TRANSLATE("translate", "ترجمة", "Translate"),
    REPHRASE("rephrase", "إعادة صياغة", "Rephrase"),
    CHANGE_TONE("change_tone", "تغيير النبرة", "Change Tone"),
    ENHANCE_WORDS("enhance_words", "تعزيز الكلمات", "Enhance Words"),
    ASK_AI("ask_ai", "اسأل الذكاء الاصطناعي", "Ask AI"),
    TO_EMOJI("to_emoji", "تحويل إلى إيموجي", "To Emoji"),
    REPLY("reply", "الرد", "Reply"),
    PROOFREAD("proofread", "تصحيح", "Proofread"),
    CONTINUE_WRITING("continue_writing", "متابعة الكتابة", "Continue Writing")
}

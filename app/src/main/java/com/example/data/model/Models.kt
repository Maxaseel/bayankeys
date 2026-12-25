package com.example.data.model

import androidx.compose.ui.graphics.Color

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

data class TargetTranslateLanguage(
    val code: String,
    val deepLCode: String,
    val flagEmoji: String,
    val labelEn: String,
    val labelAr: String,
    val isCustom: Boolean = false,
    val countryCode: String = ""
) {
    companion object {
        val ARABIC = TargetTranslateLanguage("ar", "AR", "🇾🇪", "Arabic", "العربية")
        val ENGLISH = TargetTranslateLanguage("en", "EN", "🇺🇸", "English", "الإنجليزية")
        val FRENCH = TargetTranslateLanguage("fr", "FR", "🇫🇷", "French", "الفرنسية")
        val SPANISH = TargetTranslateLanguage("es", "ES", "🇪🇸", "Spanish", "الإسبانية")
        val GERMAN = TargetTranslateLanguage("de", "DE", "🇩🇪", "German", "الألمانية")
        val TURKISH = TargetTranslateLanguage("tr", "TR", "🇹🇷", "Turkish", "التركية")
        val ITALIAN = TargetTranslateLanguage("it", "IT", "🇮🇹", "Italian", "الإيطالية")
        val PORTUGUESE = TargetTranslateLanguage("pt", "PT", "🇵🇹", "Portuguese", "البرتغالية")
        val RUSSIAN = TargetTranslateLanguage("ru", "RU", "🇷🇺", "Russian", "الروسية")
        val CHINESE = TargetTranslateLanguage("zh", "ZH", "🇨🇳", "Chinese", "الصينية")
        val JAPANESE = TargetTranslateLanguage("ja", "JA", "🇯🇵", "Japanese", "اليابانية")
        val KOREAN = TargetTranslateLanguage("ko", "KO", "🇰🇷", "Korean", "الكورية")
        val URDU = TargetTranslateLanguage("ur", "UR", "🇵🇰", "Urdu", "الأردية")
        val HINDI = TargetTranslateLanguage("hi", "HI", "🇮🇳", "Hindi", "الهندية")
        val DUTCH = TargetTranslateLanguage("nl", "NL", "🇳🇱", "Dutch", "الهولندية")
        val GREEK = TargetTranslateLanguage("el", "EL", "🇬🇷", "Greek", "اليونانية")
        val SWEDISH = TargetTranslateLanguage("sv", "SV", "🇸🇪", "Swedish", "السويدية")
        val NORWEGIAN = TargetTranslateLanguage("no", "NB", "🇳🇴", "Norwegian", "النرويجية")
        val DANISH = TargetTranslateLanguage("da", "DA", "🇩🇰", "Danish", "الدنماركية")
        val FINNISH = TargetTranslateLanguage("fi", "FI", "🇫🇮", "Finnish", "الفنلندية")
        val POLISH = TargetTranslateLanguage("pl", "PL", "🇵🇱", "Polish", "البولندية")
        val CZECH = TargetTranslateLanguage("cs", "CS", "🇨🇿", "Czech", "التشيكية")
        val SLOVAK = TargetTranslateLanguage("sk", "SK", "🇸🇰", "Slovak", "السلوفاكية")
        val UKRAINIAN = TargetTranslateLanguage("uk", "UK", "🇺🇦", "Ukrainian", "الأوكرانية")
        val BULGARIAN = TargetTranslateLanguage("bg", "BG", "🇧🇬", "Bulgarian", "البلغارية")
        val ROMANIAN = TargetTranslateLanguage("ro", "RO", "🇷🇴", "Romanian", "الرومانية")
        val HUNGARIAN = TargetTranslateLanguage("hu", "HU", "🇭🇺", "Hungarian", "الهنغارية")
        val CROATIAN = TargetTranslateLanguage("hr", "HR", "🇭🇷", "Croatian", "الكرواتية")
        val SERBIAN = TargetTranslateLanguage("sr", "SR", "🇷🇸", "Serbian", "الصربية")
        val SLOVENIAN = TargetTranslateLanguage("sl", "SL", "🇸🇮", "Slovenian", "السلوفينية")
        val HEBREW = TargetTranslateLanguage("he", "HE", "🇮🇱", "Hebrew", "العبرية")
        val THAI = TargetTranslateLanguage("th", "TH", "🇹🇭", "Thai", "التايلندية")
        val VIETNAMESE = TargetTranslateLanguage("vi", "VI", "🇻🇳", "Vietnamese", "الفيتنامية")
        val INDONESIAN = TargetTranslateLanguage("id", "ID", "🇮🇩", "Indonesian", "الإندونيسية")
        val MALAY = TargetTranslateLanguage("ms", "MS", "🇲🇾", "Malay", "الملايوية")
        val FILIPINO = TargetTranslateLanguage("tl", "TL", "🇵🇭", "Filipino", "الفلبينية")
        val BENGALI = TargetTranslateLanguage("bn", "BN", "🇧🇩", "Bengali", "البنغالية")
        val PERSIAN = TargetTranslateLanguage("fa", "FA", "🇮🇷", "Persian", "الفارسية")
        val SWAHILI = TargetTranslateLanguage("sw", "SW", "🇰🇪", "Swahili", "السواحيلية")
        val AFRIKAANS = TargetTranslateLanguage("af", "AF", "🇿🇦", "Afrikaans", "الأفريقانية")
        val AZERBAIJANI = TargetTranslateLanguage("az", "AZ", "🇦🇿", "Azerbaijani", "الأذربيجانية")
        val CATALAN = TargetTranslateLanguage("ca", "CA", "🇪🇸", "Catalan", "الكتالونية")
        val ICELANDIC = TargetTranslateLanguage("is", "IS", "🇮🇸", "Icelandic", "الآيسلندية")
        val MACEDONIAN = TargetTranslateLanguage("mk", "MK", "🇲🇰", "Macedonian", "المقدونية")
        val NEPALI = TargetTranslateLanguage("ne", "NE", "🇳🇵", "Nepali", "النيبالية")
        val TAMIL = TargetTranslateLanguage("ta", "TA", "🇮🇳", "Tamil", "التاميلية")
        val TELUGU = TargetTranslateLanguage("te", "TE", "🇮🇳", "Telugu", "التيلوغوية")
        val MARATHI = TargetTranslateLanguage("mr", "MR", "🇮🇳", "Marathi", "الماراثية")
        val KANNADA = TargetTranslateLanguage("kn", "KN", "🇮🇳", "Kannada", "الكانادا")
        val PUNJABI = TargetTranslateLanguage("pa", "PA", "🇮🇳", "Punjabi", "البنجابية")
        val BURMESE = TargetTranslateLanguage("my", "MY", "🇲🇲", "Burmese", "البورمية")
        val KHMER = TargetTranslateLanguage("km", "KM", "🇰🇭", "Khmer", "الخميرية")
        val GEORGIAN = TargetTranslateLanguage("ka", "KA", "🇬🇪", "Georgian", "الجورجية")
        val ARMENIAN = TargetTranslateLanguage("hy", "HY", "🇦🇲", "Armenian", "الأرمنية")
        val UZBEK = TargetTranslateLanguage("uz", "UZ", "🇺🇿", "Uzbek", "الأوزبكية")
        val KAZAKH = TargetTranslateLanguage("kk", "KK", "🇰🇿", "Kazakh", "الكازاخية")
        val ALBANIAN = TargetTranslateLanguage("sq", "SQ", "🇦🇱", "Albanian", "الألبانية")
        val BOSNIAN = TargetTranslateLanguage("bs", "BS", "🇧🇦", "Bosnian", "البوسنية")
        val IRISH = TargetTranslateLanguage("ga", "GA", "🇮🇪", "Irish", "الأيرلندية")
        val SOMALI = TargetTranslateLanguage("so", "SO", "🇸🇴", "Somali", "الصومالية")
        val PASHTO = TargetTranslateLanguage("ps", "PS", "🇦🇫", "Pashto", "البشتوية")
        val WELSH = TargetTranslateLanguage("cy", "CY", "🏴", "Welsh", "الويلزية")
        val AMHARIC = TargetTranslateLanguage("am", "AM", "🇪🇹", "Amharic", "الأمهرية")
        val entries: List<TargetTranslateLanguage> = listOf(ARABIC, ENGLISH, FRENCH, SPANISH, GERMAN, TURKISH, ITALIAN, PORTUGUESE, RUSSIAN, CHINESE, JAPANESE, KOREAN, URDU, HINDI, DUTCH, GREEK, SWEDISH, NORWEGIAN, DANISH, FINNISH, POLISH, CZECH, SLOVAK, UKRAINIAN, BULGARIAN, ROMANIAN, HUNGARIAN, CROATIAN, SERBIAN, SLOVENIAN, HEBREW, THAI, VIETNAMESE, INDONESIAN, MALAY, FILIPINO, BENGALI, PERSIAN, SWAHILI, AFRIKAANS, AZERBAIJANI, CATALAN, ICELANDIC, MACEDONIAN, NEPALI, TAMIL, TELUGU, MARATHI, KANNADA, PUNJABI, BURMESE, KHMER, GEORGIAN, ARMENIAN, UZBEK, KAZAKH, ALBANIAN, BOSNIAN, IRISH, SOMALI, PASHTO, WELSH, AMHARIC)
        val quickChoices: List<TargetTranslateLanguage> = listOf(
            ARABIC, ENGLISH, FRENCH, SPANISH, GERMAN, TURKISH, ITALIAN,
            PORTUGUESE, RUSSIAN, CHINESE, JAPANESE, KOREAN, URDU, HINDI
        )
        private val codePattern = Regex("[A-Za-z]{2,8}(-[A-Za-z0-9]{2,8}){0,3}")
        private val namePattern = Regex("[\\p{L}\\p{M}\\p{N}\\p{Zs}.'’()_-]{1,60}")

        fun countryFlag(code: String): String? {
            val country = code.trim().uppercase(java.util.Locale.ROOT)
            if (country !in java.util.Locale.getISOCountries()) return null
            return country.map { 0x1F1E6 + (it - 'A') }.joinToString("") { String(Character.toChars(it)) }
        }

        fun custom(name: String, code: String, nameAr: String = name, countryCode: String = ""): TargetTranslateLanguage? {
            val cleanName = name.trim()
            val cleanNameAr = nameAr.trim()
            val cleanCode = code.trim()
            val country = countryCode.trim().uppercase(java.util.Locale.ROOT)
            if (!namePattern.matches(cleanName) || !namePattern.matches(cleanNameAr) || !codePattern.matches(cleanCode) ||
                (country.isNotEmpty() && countryFlag(country) == null) ||
                entries.any { it.code.equals(cleanCode, ignoreCase = true) }) return null
            val flag = if (country.isEmpty()) "🌐" else countryFlag(country)!!
            return TargetTranslateLanguage(cleanCode, cleanCode.uppercase(java.util.Locale.ROOT), flag, cleanName, cleanNameAr, true, country)
        }

        fun fromCode(code: String?, custom: List<TargetTranslateLanguage> = emptyList()): TargetTranslateLanguage =
            (entries + custom).firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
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

enum class KeyboardBackgroundMode(val id: String, val labelEn: String, val labelAr: String) {
    SOLID("solid", "Solid", "صلب"),
    GRADIENT("gradient", "Gradient", "متدرج"),
    IMAGE("image", "Image", "صورة");

    companion object {
        fun fromId(id: String?): KeyboardBackgroundMode =
            entries.firstOrNull { it.id == id } ?: SOLID
    }
}

data class UserKeyboardTheme(
    val id: String,
    val name: String,
    val config: KeyboardThemeConfig,
    val createdAt: Long = System.currentTimeMillis()
)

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
    val keyPaletteArgb: List<Long> = emptyList()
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

    val auroraFlow = KeyboardThemePreset(
        id = "aurora_flow",
        nameEn = "Aurora Flow",
        nameAr = "تدفق الشفق",
        isDark = true,
        backgroundArgb = 0xFF081826,
        keyArgb = 0xFF132B3A,
        specialKeyArgb = 0xFF1B3A48,
        accentArgb = 0xFF63E6BE,
        textArgb = 0xFFF0FAFF,
        toolbarArgb = 0xFF0D2231,
        isNew = true,
        keyPaletteArgb = listOf(
            0xFF17394A,
            0xFF1B4650,
            0xFF233F58,
            0xFF2A3D55,
            0xFF21474A
        )
    )

    val all = listOf(
        midnightEmerald,
        ivoryPaper,
        obsidianViolet,
        desertAmber,
        royalOcean,
        bayanMidnightBlue,
        roseQuartz,
        auroraFlow,
        KeyboardThemePreset("darkmode_blur_glass", "Blur Glass", "زجاج ضبابي", true, 0xFF45464C, 0xFF686A72, 0xFF55565E, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("darkmode_classic_dark", "Classic Dark", "داكن كلاسيكي", true, 0xFF2D3139, 0xFF444852, 0xFF373C46, 0xFF8AA4FF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("darkmode_forest", "Forest", "الغابة", true, 0xFF303232, 0xFF464847, 0xFF373A39, 0xFF16FF02, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("darkmode_glass_elegance", "Glass Elegance", "أناقة زجاجية", true, 0xFF595A5E, 0xFF77797D, 0xFF66686C, 0xFF9B9B9B, 0xFFE5E5E5, isNew = true),
        KeyboardThemePreset("darkmode_highlight_pink", "Highlight Pink", "وردي مضيء", true, 0xFF4C4E53, 0xFF6D7078, 0xFF595B62, 0xFFF56DB9, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("darkmode_minimal_dark", "Minimal Dark", "داكن بسيط", true, 0xFF2A2F35, 0xFF424B55, 0xFF343C45, 0xFF61C9F0, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("darkmode_neptune_blue", "Neptune Blue", "أزرق نبتون", true, 0xFF30363A, 0xFF495258, 0xFF3A454B, 0xFF06B3F3, 0xFF06B3F3, isNew = true),
        KeyboardThemePreset("darkmode_snowy_sky", "Snowy Sky", "سماء ثلجية", true, 0xFF1C2145, 0xFF303D70, 0xFF252D59, 0xFF80BFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("darkmode_titanium_luster", "Titanium Luster", "بريق التيتانيوم", true, 0xFF3A3A3D, 0xFF606064, 0xFF4A4A4E, 0xFFC7C7C7, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("darkmode_vivid_lime", "Vivid Lime", "ليموني زاهٍ", true, 0xFF232628, 0xFF3D4144, 0xFF2D3234, 0xFFC7FF02, 0xFFFFFFFF, isNew = true),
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
        KeyboardThemePreset("asset_aesthetic_blue_sky", "Aesthetic · blue-sky", "جمالي · blue-sky", false, 0xFF9492A4, 0xFFCDCBE4, 0xFFB0AFC4, 0xFFFFFFFF, 0xFF393071, isNew = true),
        KeyboardThemePreset("asset_aesthetic_buffter_violet", "Aesthetic · buffter-violet", "جمالي · buffter-violet", false, 0xFFB3B3B3, 0xFFF9F9F9, 0xFFD6D6D6, 0xFF443025, 0xFF443025, isNew = true),
        KeyboardThemePreset("asset_aesthetic_purple_galaxy", "Aesthetic · purple-galaxy", "جمالي · purple-galaxy", true, 0xFF543C80, 0xFF7553B2, 0xFF654799, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_aesthetic_purple_vortex", "Aesthetic · purple-vortex", "جمالي · purple-vortex", true, 0xFF671BA6, 0xFF8F25E7, 0xFF7B20C7, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_aesthetic_sparkle_horse", "Aesthetic · sparkle-horse", "جمالي · sparkle-horse", false, 0xFFAEAEAF, 0xFFF2F2F3, 0xFFD0D0D1, 0xFFFFFFFF, 0xFF000000, isNew = true),
        KeyboardThemePreset("asset_aesthetic_tropical_town", "Aesthetic · tropical-town", "جمالي · tropical-town", false, 0xFFAA7604, 0xFFECA406, 0xFFCB8D05, 0xFFFFFFFF, 0xFF873C00, isNew = true),
        KeyboardThemePreset("asset_aesthetic_universe_fun", "Aesthetic · universe fun", "جمالي · universe fun", true, 0xFF306A70, 0xFF43939C, 0xFF3A7E86, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_animal_autumn", "Animal · autumn", "حيوانات · autumn", true, 0xFF491C13, 0xFF65271A, 0xFF572216, 0xFFB6533F, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_animal_butterflies", "Animal · butterflies", "حيوانات · butterflies", false, 0xFFABA1A8, 0xFFEDDFEA, 0xFFCCC0C9, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_animal_cat_drops", "Animal · cat-&-drops", "حيوانات · cat-&-drops", false, 0xFFB0B0B0, 0xFFF5F5F5, 0xFFD3D3D3, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_animal_cat_family", "Animal · cat-family", "حيوانات · cat-family", false, 0xFF686868, 0xFF919191, 0xFF7D7D7D, 0xFF000000, 0xFF000000, isNew = true),
        KeyboardThemePreset("asset_animal_crystal_bubbles", "Animal · crystal-bubbles", "حيوانات · crystal-bubbles", true, 0xFF4C4C4C, 0xFF6A6A6A, 0xFF5B5B5B, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_animal_fancy_horse", "Animal · fancy-horse", "حيوانات · fancy-horse", true, 0xFF474747, 0xFF636363, 0xFF555555, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_animal_hungry_squirrel", "Animal · hungry-squirrel", "حيوانات · hungry-squirrel", false, 0xFFA27780, 0xFFE1A5B2, 0xFFC28E99, 0xFF91524B, 0xFF754342, isNew = true),
        KeyboardThemePreset("asset_animal_lion_king", "Animal · lion-king", "حيوانات · lion-king", false, 0xFFB6B6B6, 0xFFFDFDFD, 0xFFDADADA, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_business_classic_light", "Business · Classic Light", "أعمال · Classic Light", false, 0xFFB4B4B4, 0xFFFAFAFA, 0xFFD7D7D7, 0xFF1F1F1F, 0xFF1F1F1F, isNew = true),
        KeyboardThemePreset("asset_business_edge_blue", "Business · Edge Blue", "أعمال · Edge Blue", true, 0xFF313132, 0xFF444445, 0xFF3A3A3B, 0xFFFFFFFF, 0xFF36CDFC, isNew = true),
        KeyboardThemePreset("asset_business_elegant_marble", "Business · Elegant Marble", "أعمال · Elegant Marble", false, 0xFFA6A39E, 0xFFE7E2DC, 0xFFC7C2BD, 0xFFFFFFFF, 0xFF927353, isNew = true),
        KeyboardThemePreset("asset_business_glossy_glass", "Business · Glossy Glass", "أعمال · Glossy Glass", true, 0xFF272B2D, 0xFF363C3E, 0xFF2E3435, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_business_material_light", "Business · Material Light", "أعمال · Material Light", false, 0xFFA6A39E, 0xFFE6E2DB, 0xFFC6C2BC, 0xFFFFFFFF, 0xFF4A79A0, isNew = true),
        KeyboardThemePreset("asset_business_minimal_dark_pink", "Business · Minimal Dark Pink", "أعمال · Minimal Dark Pink", true, 0xFF25292E, 0xFF333940, 0xFF2C3137, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_business_minimal_light_blue", "Business · Minimal Light Blue", "أعمال · Minimal Light Blue", false, 0xFFB4B4B4, 0xFFFAFAFA, 0xFFD7D7D7, 0xFF1F1F1F, 0xFF1F1F1F, isNew = true),
        KeyboardThemePreset("asset_business_minimal_light_red", "Business · Minimal Light Red", "أعمال · Minimal Light Red", false, 0xFFB4B4B4, 0xFFFAFAFA, 0xFFD7D7D7, 0xFFFFFFFF, 0xFF1F1F1F, isNew = true),
        KeyboardThemePreset("asset_business_neon", "Business · Neon", "أعمال · Neon", true, 0xFF0E1516, 0xFF141D1F, 0xFF11191B, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_business_pitch", "Business · Pitch", "أعمال · Pitch", true, 0xFF131313, 0xFF1A1A1A, 0xFF161616, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_christmas_christmas_season", "Christmas · Christmas season", "عيد الميلاد · Christmas season", true, 0xFF0C100E, 0xFF111613, 0xFF0F1310, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_christmas_cold_day", "Christmas · cold-day", "عيد الميلاد · cold-day", false, 0xFF7F7576, 0xFFB1A3A4, 0xFF988C8D, 0xFFFFFFFF, 0xFFD90000, isNew = true),
        KeyboardThemePreset("asset_christmas_merry_christmas", "Christmas · merry-christmas", "عيد الميلاد · merry-christmas", false, 0xFFB6B6B6, 0xFFFDFDFD, 0xFFDADADA, 0xFFED9535, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_christmas_santa_claus", "Christmas · santa-claus", "عيد الميلاد · santa-claus", false, 0xFFA7A19A, 0xFFE8E0D6, 0xFFC8C1B8, 0xFFED9535, 0xFF000000, isNew = true),
        KeyboardThemePreset("asset_christmas_x_mas", "Christmas · x-mas", "عيد الميلاد · x-mas", false, 0xFFAC928F, 0xFFEFCBC7, 0xFFCEAFAB, 0xFFF05252, 0xFFF05252, isNew = true),
        KeyboardThemePreset("asset_dark_mode_blur_glass", "Dark Mode · Blur Glass", "الوضع الداكن · Blur Glass", true, 0xFF3B3C40, 0xFF525359, 0xFF47474D, 0xFF000000, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_dark_mode_classic_dark", "Dark Mode · Classic Dark", "الوضع الداكن · Classic Dark", true, 0xFF232328, 0xFF303137, 0xFF292A2F, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_dark_mode_forest", "Dark Mode · Forest", "الوضع الداكن · Forest", true, 0xFF141414, 0xFF1C1C1C, 0xFF181818, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_dark_mode_glass_elegance", "Dark Mode · Glass Elegance", "الوضع الداكن · Glass Elegance", true, 0xFF464547, 0xFF616062, 0xFF535354, 0xFFFFFFFF, 0xFFE5E5E5, isNew = true),
        KeyboardThemePreset("asset_dark_mode_highlight_pink", "Dark Mode · Highlight Pink", "الوضع الداكن · Highlight Pink", true, 0xFF4E4E4E, 0xFF6D6D6D, 0xFF5E5E5E, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_dark_mode_minimal_dark", "Dark Mode · Minimal Dark", "الوضع الداكن · Minimal Dark", true, 0xFF181B1E, 0xFF222529, 0xFF1D2023, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_dark_mode_neptune_blue", "Dark Mode · Neptune Blue", "الوضع الداكن · Neptune Blue", true, 0xFF1C1F20, 0xFF272B2D, 0xFF222527, 0xFFFFFFFF, 0xFF06B3F3, isNew = true),
        KeyboardThemePreset("asset_dark_mode_snowy_sky", "Dark Mode · Snowy Sky", "الوضع الداكن · Snowy Sky", true, 0xFF1C304C, 0xFF27426A, 0xFF22395B, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_dark_mode_titanium_luster", "Dark Mode · Titanium Luster", "الوضع الداكن · Titanium Luster", true, 0xFF0C0A0A, 0xFF100E0E, 0xFF0E0C0C, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_dark_mode_vivid_lime", "Dark Mode · Vivid Lime", "الوضع الداكن · Vivid Lime", true, 0xFF131416, 0xFF1A1C1E, 0xFF16181A, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_holiday_blossoms", "Holiday · blossoms", "مناسبات · blossoms", true, 0xFF1F1A16, 0xFF2B241E, 0xFF251F1A, 0xFFFFFFFF, 0xFFDE453A, isNew = true),
        KeyboardThemePreset("asset_holiday_halloween", "Holiday · halloween", "مناسبات · halloween", true, 0xFF804502, 0xFFB26003, 0xFF995303, 0xFFFFEBD0, 0xFFFFEBD0, isNew = true),
        KeyboardThemePreset("asset_holiday_love", "Holiday · love", "مناسبات · love", false, 0xFF99958E, 0xFFD4CFC5, 0xFFB6B2A9, 0xFFFFFFFF, 0xFF000000, isNew = true),
        KeyboardThemePreset("asset_holiday_summer", "Holiday · summer", "مناسبات · summer", false, 0xFFA97504, 0xFFEBA306, 0xFFCA8C05, 0xFF0D565B, 0xFF0D565B, isNew = true),
        KeyboardThemePreset("asset_holiday_summer_of_love", "Holiday · summer-of-love", "مناسبات · summer-of-love", true, 0xFF0C463C, 0xFF116153, 0xFF0F5347, 0xFFFFFFFF, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("asset_holiday_wedding_day", "Holiday · wedding-day", "مناسبات · wedding-day", false, 0xFFA19D96, 0xFFDFDAD1, 0xFFC0BBB4, 0xFFED9535, 0xFF000000, isNew = true),
        KeyboardThemePreset("asset_holiday_winter_bubble", "Holiday · winter bubble", "مناسبات · winter bubble", false, 0xFFB3B3B3, 0xFFF8F8F8, 0xFFD5D5D5, 0xFFFFFFFF, 0xFF0D565B, isNew = true),
        KeyboardThemePreset("zip_classic_graphite", "Archive · Classic Graphite", "الأرشيف · غرافيت كلاسيكي", true, 0xFF080808, 0xFF707070, 0xFF303030, 0xFFBDBDBD, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("zip_blush_candy", "Archive · Blush Candy", "الأرشيف · وردي كريمي", false, 0xFFFFF1DF, 0xFFFFF8EB, 0xFFE99AAF, 0xFFD4678B, 0xFF7A4057, isNew = true),
        KeyboardThemePreset("zip_prism_neon", "Archive · Prism Neon", "الأرشيف · طيف نيون", true, 0xFF071219, 0xFF123D43, 0xFF102A3A, 0xFF13C8C2, 0xFFF3FFFF, isNew = true, keyPaletteArgb = listOf(0xFF16492E, 0xFF0D5960, 0xFF14506A, 0xFF30214D, 0xFF1B3D50)),
        KeyboardThemePreset("zip_rose_edge", "Archive · Rose Edge", "الأرشيف · حواف وردية", true, 0xFF10030A, 0xFF0B080D, 0xFF24101C, 0xFFFF4D93, 0xFFFFF4FA, isNew = true),
        KeyboardThemePreset("zip_blue_steel", "Archive · Blue Steel", "الأرشيف · أزرق فولاذي", false, 0xFFC8CBE1, 0xFF2C416E, 0xFF1C315A, 0xFF639BF5, 0xFFFFFFFF, toolbarArgb = 0xFFBEC3DD, isNew = true),
        KeyboardThemePreset("zip_ocean_grid", "Archive · Ocean Grid", "الأرشيف · شبكة المحيط", true, 0xFF00649D, 0xFF5E646A, 0xFF292D32, 0xFF11A9D8, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("zip_soft_silver", "Archive · Soft Silver", "الأرشيف · فضي ناعم", false, 0xFFC9C9C9, 0xFFE5E5E5, 0xFFADADAD, 0xFF7D878A, 0xFF454545, isNew = true),
        KeyboardThemePreset("zip_obsidian_outline", "Archive · Obsidian Outline", "الأرشيف · إطار سبج", true, 0xFF030303, 0xFF080808, 0xFF181818, 0xFF858A90, 0xFFF5F5F5, isNew = true),
        KeyboardThemePreset("zip_urban_charcoal", "Archive · Urban Charcoal", "الأرشيف · فحم حضري", true, 0xFF030303, 0xFF414141, 0xFF1E1E1E, 0xFFA8A8A8, 0xFFFFFFFF, isNew = true),
        KeyboardThemePreset("zip_cyan_glow", "Archive · Cyan Glow", "الأرشيف · وهج سماوي", true, 0xFF303030, 0xFF414141, 0xFF343434, 0xFFA4F7FA, 0xFFE5FFFF, isNew = true),
    )
}

enum class KeyButtonShape(
    val id: String,
    val labelAr: String,
    val labelEn: String
) {
    SOFT_CIRCLE("circle", "دائري ناعم", "Soft Circle"),
    SHARP_SQUARE("sharp", "مربع حاد", "Sharp Square"),
    ROUNDED("rounded", "مدوّر (قياسي)", "Rounded (Standard)"),
    PILL("pill", "كبسولي", "Pill"),
    NO_BACKGROUND("borderless", "بدون خلفية", "No Background"),
    DOUBLE_CHAMFER("double_chamfer", "مشطوف مزدوج", "Double Chamfer"),
    DIAMOND_SLANTED("diamond_slanted", "ماسي / مائل", "Diamond / Slanted");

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
    SYSTEM_SERIF("system_serif", "نسخي النظام", "System serif"),
    CUSTOM("custom", "خط مستورد", "Imported font");

    companion object {
        fun fromId(id: String?): KeyboardFontStyle = entries.firstOrNull { it.id == id } ?: CAIRO
    }
}

enum class AppBackgroundStyle(val id: String, val labelAr: String, val labelEn: String) {
    WARM("warm", "دافئ", "Warm"),
    NEUTRAL("neutral", "محايد", "Neutral"),
    BLACK("black", "أسود", "Black");

    companion object {
        fun fromId(id: String?): AppBackgroundStyle = entries.firstOrNull { it.id == id } ?: WARM
    }
}

data class ImportedFont(val id: String, val name: String)
data class FontImportSummary(val added: Int, val duplicates: Int, val failed: Int)

enum class KeyboardImageFit(val id: String) {
    CROP("crop"), FIT("fit");

    companion object {
        fun fromId(id: String?): KeyboardImageFit = entries.firstOrNull { it.id == id } ?: CROP
    }
}

data class KeyboardImageOptions(
    val fit: KeyboardImageFit = KeyboardImageFit.CROP,
    val zoom: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val opacity: Float = 1f
) {
    fun normalized(): KeyboardImageOptions = copy(
        zoom = if (zoom.isFinite()) zoom.coerceIn(1f, 3f) else 1f,
        offsetX = if (offsetX.isFinite()) offsetX.coerceIn(-1f, 1f) else 0f,
        offsetY = if (offsetY.isFinite()) offsetY.coerceIn(-1f, 1f) else 0f,
        opacity = if (opacity.isFinite()) opacity.coerceIn(0.2f, 1f) else 1f
    )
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
    val fontStyle: KeyboardFontStyle = KeyboardFontStyle.CAIRO,
    val customFontId: String? = null,
    val customFontPath: String? = null,
    val backgroundMode: KeyboardBackgroundMode = KeyboardBackgroundMode.SOLID,
    val gradientEndArgb: Long = KeyboardThemePresets.midnightEmerald.keyArgb,
    val backgroundImageUri: String? = null,
    val backgroundImageOptions: KeyboardImageOptions = KeyboardImageOptions()
) {
    fun resolvePalette(isSystemDark: Boolean): ResolvedKeyboardPalette {
        val useDark = when (themeMode) {
            ThemeMode.SYSTEM -> isSystemDark
            ThemeMode.DARK -> true
            ThemeMode.LIGHT -> false
            ThemeMode.CUSTOM -> isColorDark(backgroundArgb)
        }
        // Applied presets store their five colors. Keep them usable after a preset is retired.
        val retiredDark = retiredKeyboardPresetDarkness(presetId)
        if (themeMode != ThemeMode.CUSTOM && retiredDark == useDark) {
            return ResolvedKeyboardPalette(
                background = Color(backgroundArgb),
                key = Color(keyArgb),
                specialKey = Color(specialKeyArgb),
                accent = Color(accentArgb),
                text = Color(textArgb),
                isDark = useDark,
                cornerRadiusDp = keyCornerRadiusDp,
                showBorders = showKeyBorders,
                keyShape = keyShape,
                toolbarBackground = Color(backgroundArgb)
            )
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
                keyShape = keyShape,
                backgroundGradientEnd = if (backgroundMode == KeyboardBackgroundMode.GRADIENT) {
                    Color(gradientEndArgb)
                } else null,
                backgroundImageUri = if (backgroundMode == KeyboardBackgroundMode.IMAGE) {
                    backgroundImageUri
                } else null,
                backgroundImageOptions = backgroundImageOptions.normalized()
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
                    keyPalette = preset.keyPaletteArgb.map { Color(it) }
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
                    keyPalette = preset.keyPaletteArgb.map { Color(it) }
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
    val backgroundGradientEnd: Color? = null,
    val backgroundImageUri: String? = null,
    val backgroundImageOptions: KeyboardImageOptions = KeyboardImageOptions()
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

enum class ToolbarStyleFamily { CIRCLE, SQUARE, CAPSULE, OUTLINE_CIRCLE, OUTLINE_ROUNDED, SOFT, DARK, LIGHT, VINTAGE, CHAMFER }
enum class ToolbarStyleCategory { CLASSIC, SOFT, MODERN }
data class ToolbarStyleAppearance(val colorArgb: Long, val family: ToolbarStyleFamily, val category: ToolbarStyleCategory)

enum class KeyboardToolbarButtonStyle(
    val id: String,
    val labelAr: String,
    val appearance: ToolbarStyleAppearance? = null
) {
    CLASSIC("classic", "التصميم السابق"),
    BLUE_CIRCLES("blue_circles", "دوائر زرقاء"),
    THEME_CIRCLES("theme_circles", "دوائر بلون السمة"),
    SOFT_KEYS("soft_keys", "مفاتيح ناعمة"),
    GLASS("glass", "زجاجي"),
    OUTLINE("outline", "إطار"),
    NEON("neon", "نيون"),
    GOLD_CHAMPAGNE("gold_champagne", "ذهب شامباني مطفأ"),
    GOLD_OUTLINE("gold_outline", "إطار ذهبي رفيع"),
    GOLD_CAPSULE("gold_capsule", "كبسولات ذهبية فاخرة"),
    GOLD_BRONZE("gold_bronze", "ذهب برونزي دافئ"),
    GOLD_MINIMAL("gold_minimal", "ذهب حديث بسيط"),
    CYBER_GLASS("cyber_glass", "سايبر جلاس"),
    TITANIUM_DECK("titanium_deck", "منصة التيتانيوم"),
    SWISS_MINIMAL("swiss_minimal", "الحد الأدنى السويسري"),
    HOLOGRAPHIC("holographic", "هولوغرافي"),
    SOFT_MORPH("soft_morph", "مورف ناعم"),
    INDUSTRIAL_CONTROL("industrial_control", "لوحة تحكم صناعية"),
    AURORA_FLOW("aurora_flow", "تدفق الشفق"),
    NEO_TERMINAL("neo_terminal", "نيو ترمينال"),
    INK_ROYAL("ink_royal", "حبر ملكي", ToolbarStyleAppearance(0xFF4058A5, ToolbarStyleFamily.CIRCLE, ToolbarStyleCategory.MODERN)),
    INK_OCEAN("ink_ocean", "حبر بحري", ToolbarStyleAppearance(0xFF007C91, ToolbarStyleFamily.CIRCLE, ToolbarStyleCategory.MODERN)),
    INK_MOSS("ink_moss", "حبر زمردي", ToolbarStyleAppearance(0xFF39755A, ToolbarStyleFamily.CIRCLE, ToolbarStyleCategory.MODERN)),
    INK_BERRY("ink_berry", "حبر توتي", ToolbarStyleAppearance(0xFF9B3E68, ToolbarStyleFamily.CIRCLE, ToolbarStyleCategory.MODERN)),
    INK_COPPER("ink_copper", "حبر نحاسي", ToolbarStyleAppearance(0xFFA05837, ToolbarStyleFamily.CIRCLE, ToolbarStyleCategory.MODERN)),
    SQUARE_CHARCOAL("square_charcoal", "مربع فحمي", ToolbarStyleAppearance(0xFF414850, ToolbarStyleFamily.SQUARE, ToolbarStyleCategory.CLASSIC)),
    SQUARE_NAVY("square_navy", "مربع كحلي", ToolbarStyleAppearance(0xFF35486D, ToolbarStyleFamily.SQUARE, ToolbarStyleCategory.CLASSIC)),
    SQUARE_OLIVE("square_olive", "مربع زيتوني", ToolbarStyleAppearance(0xFF647346, ToolbarStyleFamily.SQUARE, ToolbarStyleCategory.CLASSIC)),
    SQUARE_PLUM("square_plum", "مربع برقوقي", ToolbarStyleAppearance(0xFF70496B, ToolbarStyleFamily.SQUARE, ToolbarStyleCategory.CLASSIC)),
    SQUARE_RUST("square_rust", "مربع صدئي", ToolbarStyleAppearance(0xFF99503E, ToolbarStyleFamily.SQUARE, ToolbarStyleCategory.CLASSIC)),
    CAPSULE_SAPPHIRE("capsule_sapphire", "كبسولة ياقوتية", ToolbarStyleAppearance(0xFF245EA2, ToolbarStyleFamily.CAPSULE, ToolbarStyleCategory.CLASSIC)),
    CAPSULE_FOREST("capsule_forest", "كبسولة غابة", ToolbarStyleAppearance(0xFF376D55, ToolbarStyleFamily.CAPSULE, ToolbarStyleCategory.CLASSIC)),
    CAPSULE_CLARET("capsule_claret", "كبسولة عنابية", ToolbarStyleAppearance(0xFF853B52, ToolbarStyleFamily.CAPSULE, ToolbarStyleCategory.CLASSIC)),
    CAPSULE_SLATE("capsule_slate", "كبسولة أردوازية", ToolbarStyleAppearance(0xFF566676, ToolbarStyleFamily.CAPSULE, ToolbarStyleCategory.CLASSIC)),
    CAPSULE_WOOD("capsule_wood", "كبسولة خشبية", ToolbarStyleAppearance(0xFF805545, ToolbarStyleFamily.CAPSULE, ToolbarStyleCategory.CLASSIC)),
    RING_BLUE("ring_blue", "دائرة بإطار أزرق", ToolbarStyleAppearance(0xFF3976BD, ToolbarStyleFamily.OUTLINE_CIRCLE, ToolbarStyleCategory.MODERN)),
    RING_MINT("ring_mint", "دائرة بإطار نعناعي", ToolbarStyleAppearance(0xFF168476, ToolbarStyleFamily.OUTLINE_CIRCLE, ToolbarStyleCategory.MODERN)),
    RING_GOLD("ring_gold", "دائرة بإطار ذهبي", ToolbarStyleAppearance(0xFFA36D19, ToolbarStyleFamily.OUTLINE_CIRCLE, ToolbarStyleCategory.MODERN)),
    RING_ROSE("ring_rose", "دائرة بإطار وردي", ToolbarStyleAppearance(0xFFB44765, ToolbarStyleFamily.OUTLINE_CIRCLE, ToolbarStyleCategory.MODERN)),
    RING_LILAC("ring_lilac", "دائرة بإطار بنفسجي", ToolbarStyleAppearance(0xFF7656A8, ToolbarStyleFamily.OUTLINE_CIRCLE, ToolbarStyleCategory.MODERN)),
    FRAME_STEEL("frame_steel", "إطار فولاذي", ToolbarStyleAppearance(0xFF526E85, ToolbarStyleFamily.OUTLINE_ROUNDED, ToolbarStyleCategory.CLASSIC)),
    FRAME_SEA("frame_sea", "إطار بحري", ToolbarStyleAppearance(0xFF087987, ToolbarStyleFamily.OUTLINE_ROUNDED, ToolbarStyleCategory.CLASSIC)),
    FRAME_BRONZE("frame_bronze", "إطار برونزي", ToolbarStyleAppearance(0xFF9C6539, ToolbarStyleFamily.OUTLINE_ROUNDED, ToolbarStyleCategory.CLASSIC)),
    FRAME_PURPLE("frame_purple", "إطار أرجواني", ToolbarStyleAppearance(0xFF78499C, ToolbarStyleFamily.OUTLINE_ROUNDED, ToolbarStyleCategory.CLASSIC)),
    FRAME_BRICK("frame_brick", "إطار قرميدي", ToolbarStyleAppearance(0xFFA44C40, ToolbarStyleFamily.OUTLINE_ROUNDED, ToolbarStyleCategory.CLASSIC)),
    SOFT_SKY("soft_sky", "ناعم سماوي", ToolbarStyleAppearance(0xFF62A7D5, ToolbarStyleFamily.SOFT, ToolbarStyleCategory.SOFT)),
    SOFT_SAGE("soft_sage", "ناعم مريمي", ToolbarStyleAppearance(0xFF82A887, ToolbarStyleFamily.SOFT, ToolbarStyleCategory.SOFT)),
    SOFT_PEACH("soft_peach", "ناعم خوخي", ToolbarStyleAppearance(0xFFD99378, ToolbarStyleFamily.SOFT, ToolbarStyleCategory.SOFT)),
    SOFT_LAVENDER("soft_lavender", "ناعم لافندر", ToolbarStyleAppearance(0xFFA68AC9, ToolbarStyleFamily.SOFT, ToolbarStyleCategory.SOFT)),
    SOFT_SAND("soft_sand", "ناعم رملي", ToolbarStyleAppearance(0xFFC6A56D, ToolbarStyleFamily.SOFT, ToolbarStyleCategory.SOFT)),
    NIGHT_MIDNIGHT("night_midnight", "ليلي منتصف الليل", ToolbarStyleAppearance(0xFF405D9A, ToolbarStyleFamily.DARK, ToolbarStyleCategory.MODERN)),
    NIGHT_DEEP_SEA("night_deep_sea", "ليلي أعماق البحر", ToolbarStyleAppearance(0xFF168396, ToolbarStyleFamily.DARK, ToolbarStyleCategory.MODERN)),
    NIGHT_PINE("night_pine", "ليلي صنوبري", ToolbarStyleAppearance(0xFF3B8A65, ToolbarStyleFamily.DARK, ToolbarStyleCategory.MODERN)),
    NIGHT_WINE("night_wine", "ليلي خمري", ToolbarStyleAppearance(0xFFA74E74, ToolbarStyleFamily.DARK, ToolbarStyleCategory.MODERN)),
    NIGHT_GRAPHITE("night_graphite", "ليلي غرافيت", ToolbarStyleAppearance(0xFF75828E, ToolbarStyleFamily.DARK, ToolbarStyleCategory.MODERN)),
    PEARL_IVORY("pearl_ivory", "لؤلؤي عاجي", ToolbarStyleAppearance(0xFFD4AF7A, ToolbarStyleFamily.LIGHT, ToolbarStyleCategory.SOFT)),
    PEARL_ICE("pearl_ice", "لؤلؤي جليدي", ToolbarStyleAppearance(0xFF72A7C6, ToolbarStyleFamily.LIGHT, ToolbarStyleCategory.SOFT)),
    PEARL_MINT("pearl_mint", "لؤلؤي نعناعي", ToolbarStyleAppearance(0xFF78AD9B, ToolbarStyleFamily.LIGHT, ToolbarStyleCategory.SOFT)),
    PEARL_BLUSH("pearl_blush", "لؤلؤي وردي", ToolbarStyleAppearance(0xFFC88893, ToolbarStyleFamily.LIGHT, ToolbarStyleCategory.SOFT)),
    PEARL_LILAC("pearl_lilac", "لؤلؤي ليلكي", ToolbarStyleAppearance(0xFFA392C7, ToolbarStyleFamily.LIGHT, ToolbarStyleCategory.SOFT)),
    HERITAGE_BRASS("heritage_brass", "تراثي نحاسي", ToolbarStyleAppearance(0xFFB58A44, ToolbarStyleFamily.VINTAGE, ToolbarStyleCategory.CLASSIC)),
    HERITAGE_SEPIA("heritage_sepia", "تراثي بني", ToolbarStyleAppearance(0xFF8E684D, ToolbarStyleFamily.VINTAGE, ToolbarStyleCategory.CLASSIC)),
    HERITAGE_MAROON("heritage_maroon", "تراثي عنابي", ToolbarStyleAppearance(0xFF8F4A51, ToolbarStyleFamily.VINTAGE, ToolbarStyleCategory.CLASSIC)),
    HERITAGE_OLIVE("heritage_olive", "تراثي زيتوني", ToolbarStyleAppearance(0xFF7B8250, ToolbarStyleFamily.VINTAGE, ToolbarStyleCategory.CLASSIC)),
    HERITAGE_INDIGO("heritage_indigo", "تراثي نيلي", ToolbarStyleAppearance(0xFF5F658E, ToolbarStyleFamily.VINTAGE, ToolbarStyleCategory.CLASSIC)),
    FACET_STEEL("facet_steel", "هندسي فولاذي", ToolbarStyleAppearance(0xFF4E7188, ToolbarStyleFamily.CHAMFER, ToolbarStyleCategory.MODERN)),
    FACET_CYAN("facet_cyan", "هندسي سماوي", ToolbarStyleAppearance(0xFF158C9C, ToolbarStyleFamily.CHAMFER, ToolbarStyleCategory.MODERN)),
    FACET_AMBER("facet_amber", "هندسي كهرماني", ToolbarStyleAppearance(0xFFBE7A2D, ToolbarStyleFamily.CHAMFER, ToolbarStyleCategory.MODERN)),
    FACET_VIOLET("facet_violet", "هندسي بنفسجي", ToolbarStyleAppearance(0xFF7752A2, ToolbarStyleFamily.CHAMFER, ToolbarStyleCategory.MODERN)),
    FACET_EMERALD("facet_emerald", "هندسي زمردي", ToolbarStyleAppearance(0xFF27836B, ToolbarStyleFamily.CHAMFER, ToolbarStyleCategory.MODERN));

    companion object {
        fun fromId(id: String?): KeyboardToolbarButtonStyle = entries.firstOrNull { it.id == id } ?: BLUE_CIRCLES
    }
}

data class KeyboardSizeConfig(
    val heightScale: Float = 1.0f,
    val fontScale: Float = 1.0f,
    val toolbarIconScale: Float = 1.0f,
    val quickToolsSecondRow: Boolean = false,
    val quickToolsExpanded: Boolean = true,
    val bottomPaddingDp: Float = 6f,
    val showNumberRow: Boolean = true,
    val numberRowStyle: NumberRowStyle = NumberRowStyle.WESTERN,
    val toolbarButtonStyle: KeyboardToolbarButtonStyle = KeyboardToolbarButtonStyle.BLUE_CIRCLES,
    val hapticFeedback: Boolean = true,
    val soundFeedback: Boolean = false,
    val autoCapitalize: Boolean = true,
    val autoSwitchLanguage: Boolean = true,
    val learningEnabled: Boolean = true,
    val oneHandedMode: OneHandedMode = OneHandedMode.OFF,
    val splitKeyboard: Boolean = false,
    val incognitoMode: Boolean = false,
    val autoCorrectEnabled: Boolean = false,
    val showSuggestions: Boolean = true,
    val glideTyping: Boolean = true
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
    val stream: Boolean = false,
    val youSearchApiKey: String = ""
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
    QUICK_TOOLS("quick_tools", "أدوات الإدخال السريعة", "Quick input tools"),
    TEXT_EDIT("text_edit", "تعديل النص", "Text edit"),
    VOICE("voice", "الكتابة بالصوت", "Voice Typing"),
    PASSWORDS("passwords", "مدير كلمات المرور", "Passwords"),
    TRANSLATE("translate", "الترجمة", "Translate"),
    EMOJI("emoji", "الرموز التعبيرية", "Emoji"),
    SETTINGS("settings", "الإعدادات", "Settings"),
    TEXT_DECORATION("text_decoration", "زخرفة الكتابة", "Text decoration"),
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
    TOOL_VOICE_INPUT("quick_voice_input", "إدخال صوتي", "Voice Input");

    companion object {
        fun fromId(id: String?): ToolbarAction? = entries.firstOrNull { it.id == id }

        fun defaultOrder(): List<ToolbarAction> = listOf(
            PROOFREAD, TRANSLATE, CLIPBOARD, BOTS, EMOJI, QUICK_TOOLS, PASSWORDS, TEXT_DECORATION, TEXT_EDIT, SETTINGS
        )

        fun wasPermanentInLegacyToolbar(action: ToolbarAction): Boolean =
            action != TEXT_EDIT && action in defaultOrder()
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
    val hiddenActions: Set<ToolbarAction> = emptySet(),
    val iconOverrides: Map<String, String> = emptyMap(),
    val showQuickTools: Boolean = true,
    val hiddenControls: Set<String> = emptySet()
) {
    fun withIcon(key: String, iconId: String?): ToolbarVisibilityConfig = copy(
        iconOverrides = if (iconId == null) iconOverrides - key else iconOverrides + (key to iconId)
    )

    fun isVisible(action: ToolbarAction): Boolean =
        !hiddenActions.contains(action)

    fun isControlVisible(key: String): Boolean = key !in hiddenControls

    fun withControlVisibility(key: String, visible: Boolean): ToolbarVisibilityConfig =
        copy(hiddenControls = if (visible) hiddenControls - key else hiddenControls + key)

    fun visibleToolbarActions(): List<ToolbarAction> = order.filter { action ->
        isVisible(action) && (!action.isQuickInputTool || showQuickTools)
    }

    val showProofread: Boolean get() = isVisible(ToolbarAction.PROOFREAD)
    val showBots: Boolean get() = isVisible(ToolbarAction.BOTS)
    val showClipboard: Boolean get() = isVisible(ToolbarAction.CLIPBOARD)
    val showVoice: Boolean get() = isVisible(ToolbarAction.VOICE)
    val showPasswords: Boolean get() = isVisible(ToolbarAction.PASSWORDS)
    val showTranslate: Boolean get() = isVisible(ToolbarAction.TRANSLATE)
    val showEmoji: Boolean get() = isVisible(ToolbarAction.EMOJI)
    val showSettings: Boolean get() = isVisible(ToolbarAction.SETTINGS)

    fun withVisibility(action: ToolbarAction, visible: Boolean): ToolbarVisibilityConfig {
        val nextHidden = if (visible) hiddenActions - action else hiddenActions + action
        return copy(hiddenActions = nextHidden)
    }

    fun withQuickToolsVisibility(visible: Boolean): ToolbarVisibilityConfig {
        return copy(showQuickTools = visible)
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
    val targetLanguage: TargetTranslateLanguage? = null,
    val selectionStartInEditor: Int? = null,
    val selectionEndInEditor: Int? = null,
    val selectionStartInText: Int? = null,
    val selectionEndInText: Int? = null
)

enum class PasswordServiceBrand(
    val id: String,
    val labelAr: String,
    val labelEn: String,
    val badgeBgArgb: Long,
    val badgeFgArgb: Long,
    val defaultUrl: String = ""
) {
    GOOGLE("google", "جوجل", "Google", 0xFFFFFFFF, 0xFF4285F4, "https://accounts.google.com"),
    X_TWITTER("x", "إكس", "X", 0xFF000000, 0xFFFFFFFF, "https://x.com"),
    GITHUB("github", "جيت هب", "GitHub", 0xFF111827, 0xFFFFFFFF, "https://github.com"),
    INSTAGRAM("instagram", "إنستغرام", "Instagram", 0xFFE1306C, 0xFFFFFFFF, "https://www.instagram.com"),
    FACEBOOK("facebook", "فيسبوك", "Facebook", 0xFF1877F2, 0xFFFFFFFF, "https://www.facebook.com"),
    MICROSOFT("microsoft", "مايكروسوفت", "Microsoft", 0xFF0F172A, 0xFF38BDF8, "https://account.microsoft.com"),
    APPLE("apple", "أبل", "Apple", 0xFF1E293B, 0xFFFFFFFF, "https://account.apple.com"),
    TELEGRAM("telegram", "تيليجرام", "Telegram", 0xFF229ED9, 0xFFFFFFFF, "https://web.telegram.org"),
    YOUTUBE("youtube", "يوتيوب", "YouTube", 0xFFFF0000, 0xFFFFFFFF, "https://www.youtube.com"),
    WHATSAPP("whatsapp", "واتساب", "WhatsApp", 0xFF128C48, 0xFFFFFFFF, "https://web.whatsapp.com"),
    TIKTOK("tiktok", "تيك توك", "TikTok", 0xFF111111, 0xFFFFFFFF, "https://www.tiktok.com"),
    SNAPCHAT("snapchat", "سناب شات", "Snapchat", 0xFFFFFC00, 0xFF000000, "https://accounts.snapchat.com"),
    DISCORD("discord", "ديسكورد", "Discord", 0xFF5865F2, 0xFFFFFFFF, "https://discord.com"),
    REDDIT("reddit", "ريديت", "Reddit", 0xFFCB3700, 0xFFFFFFFF, "https://www.reddit.com"),
    LINKEDIN("linkedin", "لينكد إن", "LinkedIn", 0xFF0A66C2, 0xFFFFFFFF, "https://www.linkedin.com"),
    PINTEREST("pinterest", "بينترست", "Pinterest", 0xFFE60023, 0xFFFFFFFF, "https://www.pinterest.com"),
    THREADS("threads", "ثريدز", "Threads", 0xFF101010, 0xFFFFFFFF, "https://www.threads.com"),
    TWITCH("twitch", "تويتش", "Twitch", 0xFF9146FF, 0xFFFFFFFF, "https://www.twitch.tv"),
    SPOTIFY("spotify", "سبوتيفاي", "Spotify", 0xFF137A39, 0xFFFFFFFF, "https://www.spotify.com"),
    NETFLIX("netflix", "نتفليكس", "Netflix", 0xFF141414, 0xFFE50914, "https://www.netflix.com"),
    PAYPAL("paypal", "باي بال", "PayPal", 0xFF003087, 0xFFFFFFFF, "https://www.paypal.com"),
    STEAM("steam", "ستيم", "Steam", 0xFF171A21, 0xFFFFFFFF, "https://store.steampowered.com"),
    AMAZON("amazon", "أمازون", "Amazon", 0xFF232F3E, 0xFFFFFFFF, "https://www.amazon.com"),
    CHATGPT("chatgpt", "شات جي بي تي", "ChatGPT", 0xFF171717, 0xFFFFFFFF, "https://chatgpt.com"),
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
                "whatsapp" in haystack || "wa.me" in haystack -> WHATSAPP
                "tiktok" in haystack -> TIKTOK
                "snapchat" in haystack -> SNAPCHAT
                "discord" in haystack -> DISCORD
                "reddit" in haystack -> REDDIT
                "linkedin" in haystack -> LINKEDIN
                "pinterest" in haystack -> PINTEREST
                "threads" in haystack -> THREADS
                "twitch" in haystack -> TWITCH
                "spotify" in haystack -> SPOTIFY
                "netflix" in haystack -> NETFLIX
                "paypal" in haystack -> PAYPAL
                "steampowered" in haystack || "steamcommunity" in haystack || "steam" in haystack -> STEAM
                "amazon" in haystack -> AMAZON
                "chatgpt" in haystack || "openai" in haystack -> CHATGPT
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
    val notes: String = "",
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
    VOICE_INPUT("voice_input", "إدخال صوتي", "Voice Input", QuickToolCategory.MODES_ACTIONS)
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
    IDEA_SPARK("idea_spark", "أفكار وإبداع", "Creative", 0xFFEAB308),
    RESEARCH("research", "باحث", "Researcher", 0xFF14B8A6),
    PSYCHOLOGY("psychology", "مرشد نفسي", "Wellness", 0xFF818CF8),
    DESIGN("design", "مصمم", "Designer", 0xFFEC4899),
    FINANCE("finance", "مستشار مالي", "Finance", 0xFFF59E0B),
    DATA_ANALYST("data_analyst", "محلل بيانات", "Data Analyst", 0xFF38BDF8),
    HEALTH("health", "صحة وعافية", "Health", 0xFF22C55E),
    TRAVEL("travel", "سفر واستكشاف", "Travel", 0xFF0EA5E9),
    FITNESS("fitness", "لياقة", "Fitness", 0xFFF97316),
    CHEF("chef", "طاهٍ", "Chef", 0xFFEF4444),
    MUSIC("music", "موسيقى", "Music", 0xFFA855F7),
    GAMING("gaming", "ألعاب", "Gaming", 0xFF84CC16),
    SECURITY("security", "أمن رقمي", "Security", 0xFF64748B),
    PHOTOGRAPHY("photography", "تصوير", "Photography", 0xFFF472B6),
    NATURE("nature", "طبيعة", "Nature", 0xFF16A34A),
    SHOPPING("shopping", "تسوق", "Shopping", 0xFFD97706),
    PLANNER("planner", "منظم مهام", "Planner", 0xFF6366F1),
    CLOUD_TOOLS("cloud_tools", "خدمات سحابية", "Cloud Tools", 0xFF0284C7),
    SPACE("space", "علوم الفضاء", "Space", 0xFF7C3AED),
    HOME("home", "منزل ذكي", "Smart Home", 0xFF0D9488),
    CALCULATOR("calculator", "حسابات", "Calculator", 0xFF2563EB),
    CAREER("career", "تطوير مهني", "Career", 0xFF475569),
    PETS("pets", "رعاية الحيوانات", "Pets", 0xFFC026D3),
    AUTOMATION("automation", "أتمتة", "Automation", 0xFF0891B2);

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
    val groupId: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val isVisible: Boolean = true,
    val sortOrder: Int = 0
)

data class BotGroupItem(
    val id: Long = 0,
    val name: String,
    val accentArgb: Long = 0xFF659BF5,
    val updatedAt: Long = System.currentTimeMillis(),
    val isVisible: Boolean = true
)

fun visibleKeyboardBots(bots: List<CustomBotItem>, groups: List<BotGroupItem>): List<CustomBotItem> {
    val visibleGroups = groups.filter { it.isVisible }.map { it.id }.toSet()
    return bots.filter { it.isVisible && (it.groupId == null || it.groupId in visibleGroups) }
}

fun writingBotTemplates(isAr: Boolean): List<CustomBotItem> {
    val templates = listOf(
        listOf("إعادة صياغة", "Rephrase", "أعد صياغة النص لتحسينه مع الحفاظ على معناه الأصلي.", "Rewrite the text while preserving its meaning."),
        listOf("تقصير", "Shorten", "اختصر النص مع الحفاظ على أفكاره الأساسية.", "Shorten the text while preserving its main ideas."),
        listOf("التوسع", "Expand", "وسع النص بمزيد من التفاصيل مع الحفاظ على معناه.", "Expand the text with relevant detail while preserving its meaning."),
        listOf("التحقق من القواعد النحوية", "Grammar", "صحح القواعد النحوية والأخطاء الإملائية في النص.", "Correct grammar and spelling in the text."),
        listOf("تغيير النغمة", "Change tone", "حسّن نغمة النص مع الحفاظ على معناه.", "Improve the tone of the text while preserving its meaning."),
        listOf("ملخص", "Summarize", "لخص النص بإيجاز مع الحفاظ على النقاط الأساسية.", "Summarize the text concisely while retaining the key points.")
    )
    return templates.mapIndexed { index, value ->
        CustomBotItem(name = value[if (isAr) 0 else 1], prompt = value[if (isAr) 2 else 3], iconOption = BotIconOption.CONTENT_CREATOR, isPinnedToToolbar = false, sortOrder = index)
    }
}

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

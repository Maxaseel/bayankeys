package com.example.ocr

internal enum class OcrLanguage(val path: String, val ar: String, val en: String) {
    LATIN("script/Latin", "لاتيني (عدة لغات)", "Latin (multiple languages)"),
    ENGLISH("eng", "إنجليزي", "English"),
    PORTUGUESE("por", "برتغالي", "Portuguese"),
    CHINESE_SIMPLIFIED("chi_sim", "صيني مبسّط", "Chinese (simplified)"),
    CHINESE_TRADITIONAL("chi_tra", "صيني تقليدي", "Chinese (traditional)"),
    DEVANAGARI("script/Devanagari", "ديفاناغاري (الهندية…)", "Devanagari (Hindi…)"),
    JAPANESE("jpn", "ياباني", "Japanese"),
    KOREAN("kor", "كوري", "Korean"),
    CYRILLIC("script/Cyrillic", "سيريلي (الروسية، الأوكرانية…)", "Cyrillic (Russian, Ukrainian…)"),
    ARABIC("ara", "عربي", "Arabic");

    val code get() = path.substringAfterLast('/')
    fun label(isAr: Boolean) = if (isAr) ar else en
}

internal enum class OcrQuality(val source: String, val revision: String) {
    FAST("fast", "87416418657359cb625c412a48b6e1d6d41c29bd"),
    ACCURATE("best", "e12c65a915945e4c28e237a9b52bc4a8f39a0cec");

    fun label(isAr: Boolean) = when (this) {
        FAST -> if (isAr) "أخف وأسرع" else "Smaller and faster"
        ACCURATE -> if (isAr) "أكبر وأدق" else "Larger and more accurate"
    }
}

internal data class OcrModel(val language: OcrLanguage, val quality: OcrQuality, val size: Long, val sha256: String) {
    val url: String get() =
        "https://raw.githubusercontent.com/tesseract-ocr/tessdata_${quality.source}/${quality.revision}/${language.path}.traineddata"
}

// Exact byte lengths and SHA-256 digests from the two pinned Apache-2.0 model sources.
internal object OcrCatalog {
    val models = listOf(
        OcrModel(OcrLanguage.LATIN, OcrQuality.FAST, 89_384_811L,
            "6dbdaf8ecc6c40f025c2648bf3b3f3fbffe073e1fd2df2047fde2e2b2f020d53"),
        OcrModel(OcrLanguage.LATIN, OcrQuality.ACCURATE, 101_402_885L,
            "cf7216998bf7f363f18e3def04cc6b28ae954d2a5a3bdad09f743c9d3538ef35"),
        OcrModel(OcrLanguage.CHINESE_SIMPLIFIED, OcrQuality.FAST, 2_469_156L,
            "a5fcb6f0db1e1d6d8522f39db4e848f05984669172e584e8d76b6b3141e1f730"),
        OcrModel(OcrLanguage.CHINESE_SIMPLIFIED, OcrQuality.ACCURATE, 13_077_423L,
            "4fef2d1306c8e87616d4d3e4c6c67faf5d44be3342290cf8f2f0f6e3aa7e735b"),
        OcrModel(OcrLanguage.CHINESE_TRADITIONAL, OcrQuality.FAST, 2_366_642L,
            "529c5b5797d64b126065cd55f2bb4c7fd7b15790798091b1ff259941a829330b"),
        OcrModel(OcrLanguage.CHINESE_TRADITIONAL, OcrQuality.ACCURATE, 12_985_735L,
            "1aa60488574cafa69486d919284f079ca9b68fcc7f6ad8dc1ff1b318dfd97028"),
        OcrModel(OcrLanguage.DEVANAGARI, OcrQuality.FAST, 17_943_870L,
            "3bbb87c1de2a6a2ef0a97dc041e6eea2723a1c22d638f5e38157a5cd441c12b7"),
        OcrModel(OcrLanguage.DEVANAGARI, OcrQuality.ACCURATE, 28_561_664L,
            "7ffe34c3cf6d512d2713a83c1f7ca580ae19e2e17d2b71c3f70e225652f907ce"),
        OcrModel(OcrLanguage.JAPANESE, OcrQuality.FAST, 2_471_260L,
            "1f5de9236d2e85f5fdf4b3c500f2d4926f8d9449f28f5394472d9e8d83b91b4d"),
        OcrModel(OcrLanguage.JAPANESE, OcrQuality.ACCURATE, 14_330_109L,
            "36bdf9ac823f5911e624c30d0553e890b8abc7c31a65b3ef14da943658c40b79"),
        OcrModel(OcrLanguage.KOREAN, OcrQuality.FAST, 1_677_415L,
            "6b85e11d9bbf07863b97b3523b1b112844c43e713df8b66418a081fd1060b3b2"),
        OcrModel(OcrLanguage.KOREAN, OcrQuality.ACCURATE, 12_528_128L,
            "f888d4038348a0c3d25151e7f452bda0d74ca275b18cab146798bcbb94084fff"),
        OcrModel(OcrLanguage.CYRILLIC, OcrQuality.FAST, 29_252_466L,
            "a80325ebb1c7aa2dca5002ec05b15052a51dcb2e9e65373c264a3df7ac284358"),
        OcrModel(OcrLanguage.CYRILLIC, OcrQuality.ACCURATE, 36_730_735L,
            "4ad9e44d219e2c18ac1d7dccc79863408acde090d9875908517606942a951018"),
        OcrModel(OcrLanguage.ARABIC, OcrQuality.FAST, 1_432_056L,
            "e3206d3dc87fd50c24a0fb9f01838615911d25168f4e64415244b67d2bb3e729"),
        OcrModel(OcrLanguage.ARABIC, OcrQuality.ACCURATE, 12_603_724L,
            "ab9d157d8e38ca00e7e39c7d5363a5239e053f5b0dbdb3167dde9d8124335896"),
        OcrModel(OcrLanguage.ENGLISH, OcrQuality.FAST, 4_113_088L,
            "7d4322bd2a7749724879683fc3912cb542f19906c83bcc1a52132556427170b2"),
        OcrModel(OcrLanguage.ENGLISH, OcrQuality.ACCURATE, 15_400_601L,
            "8280aed0782fe27257a68ea10fe7ef324ca0f8d85bd2fd145d1c2b560bcb66ba"),
        OcrModel(OcrLanguage.PORTUGUESE, OcrQuality.FAST, 1_982_756L,
            "c4932b937207a9514b7514d518b931a99938c02a28a5a5a553f8599ed58b7deb"),
        OcrModel(OcrLanguage.PORTUGUESE, OcrQuality.ACCURATE, 8_159_939L,
            "711de9dbb8052067bd42f16b9119967f30bada80d57e2ef24f65d09f531adb04"),
    )

    fun model(language: OcrLanguage, quality: OcrQuality) =
        models.first { it.language == language && it.quality == quality }
}

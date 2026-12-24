package com.example.bubble

import android.content.Context
import com.example.data.model.BuiltinBotAction

internal object BubblePreferences {
    const val ENABLED = "enabled"
    const val COLOR = "color"
    const val SIZE = "size"
    const val OPACITY = "opacity"
    const val TOOLS = "tools"
    const val CUSTOM_BOTS = "custom_bots"
    const val COLORED_CARD_ICONS = "colored_card_icons"
    const val PREVIEW_BOTS = "preview_bots"
    const val TRANSLATION_TARGET = "translation_target"
    const val AUTO_TRANSLATE = "auto_translate"
    const val RIGHT = "right_edge"
    const val POSITION = "position"
    val colors = listOf(0xFF5069EF, 0xFF25B8E4, 0xFF4BBD91, 0xFFFF956B, 0xFFC18AFA, 0xFFFF8DB9)
    val sizes = listOf(48, 56, 64)
    const val minSize = 48
    const val maxSize = 120
    const val defaultColor = 0xFF5069EF.toInt()
    const val defaultSize = 56
    const val defaultOpacity = 100

    val defaultTools = setOf(
        BuiltinBotAction.PROOFREAD.id, BuiltinBotAction.TRANSLATE.id, BuiltinBotAction.REPHRASE.id,
        BuiltinBotAction.REPLY.id, BuiltinBotAction.ASK_AI.id, BubbleExtraTool.REVIEW_CLAIM.id,
        BubbleExtraTool.SUMMARIZE.id
    )

    fun get(context: Context) = context.getSharedPreferences("ai_bubble", Context.MODE_PRIVATE)

    fun size(prefs: android.content.SharedPreferences): Int =
        prefs.getInt(SIZE, defaultSize).coerceIn(minSize, maxSize)

}

internal enum class BubbleExtraTool(val id: String, val ar: String, val en: String, val prompt: String) {
    SUMMARIZE("summarize", "تلخيص", "Summarize",
        "Summarize the main points of the source in its original language. Do not add new facts."),
    EXPAND("expand", "توسيع النص", "Expand",
        "Expand the source in the same language and style. Clarify its ideas without inventing facts."),
    REVIEW_CLAIM("review_claim", "مراجعة ادّعاء", "Review a claim",
        "Review the factual claims in the source in its original language. Point out uncertainties and what should be checked against primary sources. Do not claim to have searched the internet or invent citations.")
}

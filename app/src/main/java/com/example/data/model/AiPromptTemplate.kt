package com.example.data.model

import android.content.Context
import org.json.JSONArray

/** A ready-made AI writing prompt loaded from the bundled template catalog. */
data class AiPromptTemplate(
    val id: Int,
    val category: String,
    val name: String,
    val description: String,
    val type: String,
    val title: String = "",
    val example: String = "",
    val hint: String = "",
    val showPlatform: Boolean = false,
    val showLanguage: Boolean = false,
    val showTextReference: Boolean = false,
    val backgroundColor: String = "#4F8FF7",
    val content: String = "",
    val askQuestion: String,
    val alternatePrompts: List<String> = emptyList()
) {
    fun promptFor(values: Map<String, String>): String {
        val source = values["_prompt"].orEmpty().ifBlank { askQuestion }
        return Regex("\\{([^{}]+)\\}").replace(source) { match ->
            val field = match.groupValues[1]
            if (field == "input") {
                "النص الموجود في لوحة الإدخال"
            } else {
                values[field].orEmpty().ifBlank { match.value }
            }
        }
    }

    fun fields(): List<String> = Regex("\\{([^{}]+)\\}")
        .findAll(askQuestion + " " + alternatePrompts.joinToString(" "))
        .map { it.groupValues[1] }
        .distinct()
        .toList()
}

object AiPromptTemplates {
    private const val ASSET_NAME = "ai_prompt_templates.json"

    @Volatile private var cached: List<AiPromptTemplate>? = null

    fun load(context: Context): List<AiPromptTemplate> {
        cached?.let { return it }
        val loaded = runCatching {
            context.applicationContext.assets.open(ASSET_NAME).bufferedReader().use { reader ->
                parse(JSONArray(reader.readText()))
            }
        }.getOrDefault(emptyList())
        cached = loaded
        return loaded
    }

    private fun parse(array: JSONArray): List<AiPromptTemplate> = buildList {
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val prompts = listOf("askQuestion1", "askQuestion2", "askQuestion3")
                .mapNotNull { key -> item.optString(key).takeIf(String::isNotBlank) }
            val prompt = item.optString("askQuestion").takeIf(String::isNotBlank) ?: continue
            add(
                AiPromptTemplate(
                    id = item.optInt("id", index + 1),
                    category = item.optString("category", "Others"),
                    name = item.optString("name", "قالب جديد"),
                    description = item.optString("desc"),
                    type = item.optString("type"),
                    title = item.optString("title"),
                    example = item.optString("example"),
                    hint = item.optString("hint"),
                    showPlatform = item.optBoolean("isShowPlatform"),
                    showLanguage = item.optBoolean("isShowLanguage"),
                    showTextReference = item.optBoolean("isShowTextReference"),
                    backgroundColor = item.optString("bgColor", "#4F8FF7"),
                    content = item.optString("content"),
                    askQuestion = prompt,
                    alternatePrompts = prompts
                )
            )
        }
    }
}

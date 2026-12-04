package com.example.data.remote

import com.example.data.model.AiModelCapabilities
import com.example.data.model.AiModelPricing
import com.example.data.model.AiProviderType
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

internal fun parseModelsDevPricing(
    rawJson: String,
    provider: AiProviderType,
    modelIds: List<String>
): Map<String, AiModelPricing> {
    val providerJson = findProvider(rawJson, provider)
        ?: return modelIds.associateWith { AiModelPricing() }
    val models = providerJson.optJSONObject("models")
        ?: return modelIds.associateWith { AiModelPricing() }
    val ids = modelIndex(models)
    return modelIds.associateWith { modelId ->
        val model = ids[modelId.trim().lowercase(Locale.ROOT)]?.let(models::optJSONObject)
        val cost = model?.optJSONObject("cost")
        if (cost == null || !cost.has("input") || !cost.has("output") || cost.isNull("input") || cost.isNull("output")) {
            AiModelPricing()
        } else {
            AiModelPricing(
                inputUsdPerMillion = cost.optDouble("input").takeIf { it.isFinite() },
                outputUsdPerMillion = cost.optDouble("output").takeIf { it.isFinite() },
                sourceAvailable = true
            )
        }
    }
}

internal fun parseModelsDevCapabilities(
    rawJson: String,
    provider: AiProviderType,
    modelIds: List<String>
): Map<String, AiModelCapabilities> {
    val providerJson = findProvider(rawJson, provider)
        ?: return modelIds.associateWith { AiModelCapabilities() }
    val models = providerJson.optJSONObject("models")
        ?: return modelIds.associateWith { AiModelCapabilities() }
    val ids = modelIndex(models)
    return modelIds.associateWith { modelId ->
        val model = ids[modelId.trim().lowercase(Locale.ROOT)]?.let(models::optJSONObject)
            ?: return@associateWith AiModelCapabilities()
        val modalities = model.optJSONObject("modalities")
        AiModelCapabilities(
            inputModalities = modalities?.optJSONArray("input").toStringList(),
            outputModalities = modalities?.optJSONArray("output").toStringList(),
            reasoning = model.optBoolean("reasoning").takeIf { model.has("reasoning") },
            toolCalling = model.optBoolean("tool_call").takeIf { model.has("tool_call") },
            metadataAvailable = modalities != null || model.has("reasoning") || model.has("tool_call")
        )
    }
}

private fun findProvider(rawJson: String, provider: AiProviderType): JSONObject? {
    val catalogProviderId = when (provider) {
        AiProviderType.GEMINI -> "google"
        AiProviderType.OPENAI -> "openai"
        AiProviderType.ANTHROPIC -> "anthropic"
        AiProviderType.GROQ -> "groq"
        AiProviderType.OPENROUTER -> "openrouter"
        else -> return null
    }
    return runCatching { JSONObject(rawJson).optJSONObject(catalogProviderId) }.getOrNull()
}

private fun modelIndex(models: JSONObject): Map<String, String> = buildMap {
    val keys = models.keys()
    while (keys.hasNext()) {
        val id = keys.next()
        put(id.trim().lowercase(Locale.ROOT), id)
    }
}

private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return (0 until length()).mapNotNull { optString(it).takeIf(String::isNotBlank) }
}

package com.example.ui

import com.example.data.model.AiProviderConfig
import com.example.data.model.AiProviderType

/** Stable identity for a model catalog, including separate saved custom-provider endpoints. */
internal fun chatModelProviderKey(config: AiProviderConfig): String = chatModelProviderKey(
    provider = config.aiProvider,
    customProviderId = config.activeCustomProviderId,
    baseUrl = config.aiCustomBaseUrl
)

internal fun chatModelProviderKey(
    provider: AiProviderType,
    customProviderId: Long?,
    baseUrl: String
): String {
    val endpoint = if (provider == AiProviderType.CUSTOM) {
        baseUrl.trim().trimEnd('/').ifBlank { provider.defaultBaseUrl.trimEnd('/') }
    } else {
        provider.defaultBaseUrl.trim().trimEnd('/')
    }
    val customId = if (provider == AiProviderType.CUSTOM) customProviderId?.toString() ?: "manual" else "-"
    return "${provider.id}|${provider.name}|$customId|$endpoint"
}

/** Drops all fetched status and models belonging to another provider or endpoint. */
internal fun chatModelsStateForProvider(
    config: AiProviderConfig,
    state: FetchedModelsState
): FetchedModelsState {
    val key = chatModelProviderKey(config)
    return when (state) {
        FetchedModelsState.Idle -> state
        is FetchedModelsState.Loading -> if (state.providerKey == key) state else FetchedModelsState.Idle
        is FetchedModelsState.Success -> if (state.providerKey == key) state else FetchedModelsState.Idle
        is FetchedModelsState.Info -> if (state.providerKey == key) state else FetchedModelsState.Idle
        is FetchedModelsState.Error -> if (state.providerKey == key) state else FetchedModelsState.Idle
    }
}

/** Fetched results replace defaults for that source; defaults are only used before any models arrive. */
internal fun chatModelsForProvider(config: AiProviderConfig, state: FetchedModelsState): List<String> {
    val scopedState = chatModelsStateForProvider(config, state)
    val fetched = when (scopedState) {
        is FetchedModelsState.Success -> scopedState.models
        is FetchedModelsState.Loading -> scopedState.cachedModels
        else -> emptyList()
    }.distinct()
    if (fetched.isNotEmpty()) return fetched

    val defaults = if (config.aiProvider == AiProviderType.CUSTOM) {
        emptyList()
    } else {
        config.aiProvider.suggestedModels
    }
    return (defaults + config.aiModel).filter(String::isNotBlank).distinct()
}

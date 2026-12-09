package com.example.ui

import com.example.data.model.AiProviderConfig
import com.example.data.model.AiProviderType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ChatModelCatalogTest {
    @Test
    fun fetchedModelsReplaceDefaultsForTheirProvider() {
        val config = AiProviderConfig(
            aiProvider = AiProviderType.OPENAI,
            aiModel = "gpt-4o-mini"
        )
        val state = FetchedModelsState.Success(
            models = listOf("gpt-5", "gpt-4.1"),
            providerKey = chatModelProviderKey(config)
        )

        assertEquals(listOf("gpt-5", "gpt-4.1"), chatModelsForProvider(config, state))
    }

    @Test
    fun staleResultsFromDifferentProviderAreHiddenAndOnlyCurrentProviderDefaultsRemain() {
        val openAiConfig = AiProviderConfig(aiProvider = AiProviderType.OPENAI, aiModel = "gpt-4o-mini")
        val groqConfig = AiProviderConfig(aiProvider = AiProviderType.GROQ, aiModel = "llama-3.3-70b-versatile")
        val staleOpenAiState = FetchedModelsState.Success(
            models = listOf("gpt-5-private"),
            providerKey = chatModelProviderKey(openAiConfig)
        )

        assertEquals(FetchedModelsState.Idle, chatModelsStateForProvider(groqConfig, staleOpenAiState))
        assertEquals(
            listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant"),
            chatModelsForProvider(groqConfig, staleOpenAiState)
        )
    }

    @Test
    fun refreshUsesOnlyTheCurrentProvidersCachedModels() {
        val openAiConfig = AiProviderConfig(aiProvider = AiProviderType.OPENAI, aiModel = "gpt-4o-mini")
        val groqConfig = AiProviderConfig(aiProvider = AiProviderType.GROQ, aiModel = "llama-3.3-70b-versatile")
        val openAiLoading = FetchedModelsState.Loading(
            providerKey = chatModelProviderKey(openAiConfig),
            cachedModels = listOf("gpt-5")
        )

        assertEquals(listOf("gpt-5"), chatModelsForProvider(openAiConfig, openAiLoading))
        assertEquals(
            listOf("llama-3.3-70b-versatile", "llama-3.1-8b-instant"),
            chatModelsForProvider(groqConfig, openAiLoading)
        )
    }

    @Test
    fun customProvidersAreScopedByBothSavedIdAndEndpointAndDoNotUseGenericCustomSuggestions() {
        val config = AiProviderConfig(
            aiProvider = AiProviderType.CUSTOM,
            activeCustomProviderId = 41L,
            aiCustomBaseUrl = "https://models.example/v1/",
            aiModel = "tenant-a-model"
        )
        val matchingState = FetchedModelsState.Success(
            models = listOf("tenant-a-model", "tenant-a-vision"),
            providerKey = chatModelProviderKey(config)
        )
        val otherTenantState = FetchedModelsState.Success(
            models = listOf("tenant-b-secret-model"),
            providerKey = chatModelProviderKey(AiProviderType.CUSTOM, 42L, "https://models.example/v1")
        )

        assertEquals(listOf("tenant-a-model", "tenant-a-vision"), chatModelsForProvider(config, matchingState))
        assertEquals(listOf("tenant-a-model"), chatModelsForProvider(config, otherTenantState))
        assertNotEquals(
            chatModelProviderKey(config),
            chatModelProviderKey(AiProviderType.CUSTOM, 41L, "https://other.example/v1")
        )
    }
}

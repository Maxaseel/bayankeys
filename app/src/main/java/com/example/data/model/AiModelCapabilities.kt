package com.example.data.model

/** Capabilities are tri-state where appropriate: null means the catalog has no assertion. */
data class AiModelCapabilities(
    val inputModalities: List<String> = emptyList(),
    val outputModalities: List<String> = emptyList(),
    val reasoning: Boolean? = null,
    val toolCalling: Boolean? = null,
    val metadataAvailable: Boolean = false
) {
    val supportsText: Boolean get() = inputModalities.any { it.equals("text", true) }
    val supportsImages: Boolean get() = inputModalities.any { it.startsWith("image", true) }
    val supportsAudio: Boolean get() = (inputModalities + outputModalities).any { it.startsWith("audio", true) }
    val supportsVideo: Boolean get() = (inputModalities + outputModalities).any { it.startsWith("video", true) }
    val supportsFiles: Boolean get() = inputModalities.any { it.contains("pdf", true) || it.startsWith("application/", true) }
}

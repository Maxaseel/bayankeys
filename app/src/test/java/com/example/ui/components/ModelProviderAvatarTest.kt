package com.example.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelProviderAvatarTest {
    @Test
    fun `recognizes model families case insensitively before provider branding`() {
        assertEquals(ModelBrand.DEEPSEEK, resolveModelBrand("DeepSeek-V3", "DeepSeek V3", "Custom OpenAI-Compatible"))
        assertEquals(ModelBrand.QWEN, resolveModelBrand("Qwen3.5-32B", "Qwen 3.5", "OpenAI-Compatible"))
        assertEquals(ModelBrand.MISTRAL, resolveModelBrand("Mistral-Large", "Mistral Large", "custom"))
        assertEquals(ModelBrand.GEMMA, resolveModelBrand("google/gemma-3", "Gemma 3", "custom"))
        assertEquals(ModelBrand.LLAMA, resolveModelBrand("meta-llama/Llama-4", "Llama 4", "custom"))
        assertEquals(ModelBrand.KOBOLDCPP, resolveModelBrand("KoboldCPP/UnknownModel", "Unknown model", "custom"))
    }

    @Test
    fun `recognizes provider families and OpenAI reasoning model ids`() {
        assertEquals(ModelBrand.OPENAI, resolveModelBrand("o3-mini", "o3 mini", "Custom"))
        assertEquals(ModelBrand.ANTHROPIC, resolveModelBrand("unknown", "Unknown", "Anthropic Claude"))
        assertEquals(ModelBrand.GOOGLE, resolveModelBrand("unknown", "Unknown", "Google Gemini"))
        assertEquals(ModelBrand.OPENAI, resolveModelBrand("unknown", "Unknown", "OpenAI"))
    }

    @Test
    fun `uses generic vector for unknown models on OpenAI-compatible custom providers`() {
        assertEquals(ModelBrand.DEFAULT, resolveModelBrand("acme-newmodel", "Acme New Model", "Custom OpenAI-Compatible"))
    }
}

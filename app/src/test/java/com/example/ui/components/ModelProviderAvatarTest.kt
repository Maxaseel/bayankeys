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
    fun `matches built-in provider aliases from id name and type`() {
        assertEquals(ModelBrand.GOOGLE, resolveProviderBrand("gemini", "Google Gemini", "BUILT_IN"))
        assertEquals(ModelBrand.OPENAI, resolveProviderBrand("openai", "OpenAI (ChatGPT)", "built-in"))
        assertEquals(ModelBrand.OPENAI, resolveProviderBrand("chatgpt", "ChatGPT", "provider"))
        assertEquals(ModelBrand.ANTHROPIC, resolveProviderBrand("anthropic", "Claude", "built-in"))
        assertEquals(ModelBrand.DEEPSEEK, resolveProviderBrand("deepseek", "DeepSeek", "provider"))
        assertEquals(ModelBrand.QWEN, resolveProviderBrand("qwen", "Qwen", "provider"))
        assertEquals(ModelBrand.KIMI, resolveProviderBrand("moonshot", "Kimi", "provider"))
        assertEquals(ModelBrand.MINIMAX, resolveProviderBrand("minimax", "MiniMax", "provider"))
        assertEquals(ModelBrand.SILICONFLOW, resolveProviderBrand("siliconflow", "SiliconFlow", "custom"))
        assertEquals(ModelBrand.GROK, resolveProviderBrand("xai", "Grok", "provider"))
    }

    @Test
    fun `custom providers use a generic logo unless their name is recognized`() {
        assertEquals(ModelBrand.KIMI, resolveProviderBrand("custom", "Kimi Compatible", "CUSTOM"))
        assertEquals(ModelBrand.DEFAULT, resolveProviderBrand("custom-42", "Acme Gateway", "CUSTOM"))
        assertEquals(ModelBrand.DEFAULT, resolveProviderBrand("openai-compatible", "OpenAI-Compatible", "CUSTOM"))
        assertEquals(ModelBrand.LLAMA, resolveModelBrand("llama-unknown", "Llama", "Acme Gateway"))
    }

    @Test
    fun `uses generic vector for unknown models on OpenAI-compatible custom providers`() {
        assertEquals(ModelBrand.DEFAULT, resolveModelBrand("acme-newmodel", "Acme New Model", "Custom OpenAI-Compatible"))
    }
    @Test
    fun `identifies authors across routing and hosting prefixes`() {
        assertEquals(ModelBrand.COHERE, resolveModelBrand("cohere/command-a-03-2025", "", "gateway"))
        assertEquals(ModelBrand.COHERE, resolveModelBrand("command-r-plus", "", "gateway"))
        assertEquals(ModelBrand.NVIDIA, resolveModelBrand("openrouter/nvidia/nemotron-3-ultra", "", "OpenRouter"))
        assertEquals(ModelBrand.NVIDIA, resolveModelBrand("nvidia/llama-nemotron", "", "OpenRouter"))
        assertEquals(ModelBrand.QWEN, resolveModelBrand("selfhosted/qwen3.5-4b", "", "OpenRouter"))
        assertEquals(ModelBrand.GOOGLE, resolveModelBrand("openrouter/google/gemini-2.5-flash", "", "OpenRouter"))
        assertEquals(ModelBrand.PERPLEXITY, resolveModelBrand("perplexity/sonar-pro", "", "gateway"))
        assertEquals(ModelBrand.MICROSOFT, resolveModelBrand("microsoft/phi-4", "", "gateway"))
        assertEquals(ModelBrand.IBM, resolveModelBrand("ibm/granite-3.3", "", "gateway"))
        assertEquals(ModelBrand.TENCENT, resolveModelBrand("tencent/hunyuan-a13b", "", "gateway"))
        assertEquals(ModelBrand.ZHIPU, resolveModelBrand("z-ai/glm-4.5", "", "gateway"))
        assertEquals(ModelBrand.KIMI, resolveModelBrand("moonshotai/moonshot-v1", "", "gateway"))
        assertEquals(ModelBrand.BAIDU, resolveModelBrand("baidu/ernie-4", "", "OpenRouter"))
        assertEquals(ModelBrand.BYTEDANCE, resolveModelBrand("bytedance/doubao-pro", "", "OpenRouter"))
        assertEquals(ModelBrand.YI, resolveModelBrand("01-ai/yi-large", "", "OpenRouter"))
        assertEquals(ModelBrand.AI21, resolveModelBrand("ai21/jamba-1.5", "", "OpenRouter"))
        assertEquals(ModelBrand.DEFAULT, resolveModelBrand("openrouter/unknown-author/new-model", "", "OpenRouter"))
        assertEquals(ModelBrand.DEFAULT, resolveModelBrand("selfhosted/unknown-author/new-model", "", "OpenAI"))
        assertEquals(ModelBrand.OPENAI, resolveModelBrand("gpt-4o", "", "OpenRouter"))
    }

    @Test
    fun `new provider aliases have recognizable identities`() {
        assertEquals(ModelBrand.DEEPINFRA, resolveProviderBrand("deepinfra", "", ""))
        assertEquals(ModelBrand.FIREWORKS, resolveProviderBrand("fireworks", "", ""))
        assertEquals(ModelBrand.REPLICATE, resolveProviderBrand("replicate", "", ""))
        assertEquals(ModelBrand.COHERE, resolveProviderBrand("cohere", "", ""))
        assertEquals(ModelBrand.NVIDIA, resolveProviderBrand("nvidia", "", ""))
        assertEquals(ModelBrand.PERPLEXITY, resolveProviderBrand("perplexity", "", ""))
        assertEquals(ModelBrand.MICROSOFT, resolveProviderBrand("microsoft", "", ""))
        assertEquals(ModelBrand.ZHIPU, resolveProviderBrand("z-ai", "", ""))
    }
}

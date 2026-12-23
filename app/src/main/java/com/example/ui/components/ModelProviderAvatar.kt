package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import java.util.Locale

internal enum class ModelBrand(
    val label: String,
    val accentArgb: Long,
    val drawableRes: Int = R.drawable.ic_brand_default_chip,
    val monochrome: Boolean = true,
    val wide: Boolean = false,
) {
    DEEPSEEK("DeepSeek", 0xFF4388D6, R.drawable.ic_brand_deepseek, monochrome = false),
    QWEN("Qwen", 0xFF7259D8, R.drawable.ic_brand_qwen, monochrome = false),
    MISTRAL("Mistral", 0xFFEA7047, R.drawable.ic_brand_mistral, monochrome = false),
    GEMMA("Gemma", 0xFF398A68, R.drawable.ic_brand_gemma, monochrome = false),
    LLAMA("Llama / Meta", 0xFF3478C4, R.drawable.ic_brand_meta, monochrome = false),
    COHERE("Cohere / Command", 0xFF39594D, R.drawable.ic_brand_cohere),
    NVIDIA("NVIDIA / Nemotron", 0xFF568A13, R.drawable.ic_brand_nvidia),
    PERPLEXITY("Perplexity / Sonar", 0xFF168A89, R.drawable.ic_brand_perplexity),
    MICROSOFT("Microsoft / Phi", 0xFF286EB5, R.drawable.ic_brand_microsoft),
    IBM("IBM / Granite", 0xFF1261A0, R.drawable.ic_brand_ibm),
    TENCENT("Tencent / Hunyuan", 0xFF1966C3, R.drawable.ic_brand_tencent),
    ZHIPU("Z.ai / GLM", 0xFF7552C4, R.drawable.ic_brand_zhipu),
    BAIDU("Baidu / ERNIE", 0xFF315EF6, R.drawable.ic_brand_baidu),
    BYTEDANCE("ByteDance / Doubao", 0xFF242F40, R.drawable.ic_brand_bytedance),
    YI("01.AI / Yi", 0xFF3553C9, R.drawable.ic_brand_yi),
    AI21("AI21 / Jamba", 0xFF8D4BDA, R.drawable.ic_brand_ai21),
    DEEPINFRA("DeepInfra", 0xFF315BD8, R.drawable.ic_brand_deepinfra),
    FIREWORKS("Fireworks AI", 0xFFF45D39, R.drawable.ic_brand_fireworks),
    REPLICATE("Replicate", 0xFF515C68, R.drawable.ic_brand_replicate),
    KOBOLDCPP("KoboldCPP", 0xFFC47A43),
    OPENAI("OpenAI / GPT", 0xFF16866C, R.drawable.ic_brand_openai),
    ANTHROPIC("Anthropic / Claude", 0xFFBD7547, R.drawable.ic_brand_claude, monochrome = false),
    GOOGLE("Google / Gemini", 0xFF4285F4, R.drawable.ic_brand_gemini, monochrome = false),
    KIMI("Kimi", 0xFF3478C4, R.drawable.ic_brand_kimi),
    MINIMAX("MiniMax", 0xFFE2167E, R.drawable.ic_brand_minimax, monochrome = false),
    SILICONFLOW("SiliconFlow", 0xFF6E29F5, R.drawable.ic_brand_siliconflow, monochrome = false, wide = true),
    GROK("xAI / Grok", 0xFF596574, R.drawable.ic_brand_grok),
    GROQ("Groq", 0xFFC64B3E, R.drawable.ic_brand_groq),
    OPENROUTER("OpenRouter", 0xFF5276C9, R.drawable.ic_brand_openrouter),
    DEFAULT("AI provider", 0xFF6750A4),
}

/** Resolves a model's own family first, then falls back to the provider identity. */
internal fun resolveModelBrand(modelId: String, modelName: String, providerName: String): ModelBrand {
    val modelIdentity = "$modelId $modelName".lowercase(Locale.ROOT)
    val metaToken = Regex("(^|[^a-z0-9])meta([^a-z0-9]|$)")
    val reasoningModelToken = Regex("(^|[^a-z0-9])o[134]([^a-z0-9]|$)")

    val modelBrand = when {
        "deepseek" in modelIdentity -> ModelBrand.DEEPSEEK
        "qwen" in modelIdentity -> ModelBrand.QWEN
        "mistral" in modelIdentity -> ModelBrand.MISTRAL
        "gemma" in modelIdentity -> ModelBrand.GEMMA
        "cohere" in modelIdentity || Regex("(^|[^a-z0-9])command[-_](r|a)([^a-z0-9]|$)").containsMatchIn(modelIdentity) -> ModelBrand.COHERE
        "nvidia" in modelIdentity || "nemotron" in modelIdentity -> ModelBrand.NVIDIA
        "perplexity" in modelIdentity || Regex("(^|[^a-z0-9])sonar([^a-z0-9]|$)").containsMatchIn(modelIdentity) -> ModelBrand.PERPLEXITY
        "microsoft" in modelIdentity || Regex("(^|[^a-z0-9])phi[-_.]?[0-9]").containsMatchIn(modelIdentity) -> ModelBrand.MICROSOFT
        "ibm" in modelIdentity || Regex("(^|[^a-z0-9])granite([^a-z0-9]|$)").containsMatchIn(modelIdentity) -> ModelBrand.IBM
        "tencent" in modelIdentity || "hunyuan" in modelIdentity -> ModelBrand.TENCENT
        "zhipu" in modelIdentity || "z-ai" in modelIdentity || Regex("(^|[^a-z0-9])glm[-_.]?[0-9]").containsMatchIn(modelIdentity) -> ModelBrand.ZHIPU
        "baidu" in modelIdentity || Regex("(^|[^a-z0-9])ernie([^a-z0-9]|$)").containsMatchIn(modelIdentity) -> ModelBrand.BAIDU
        "bytedance" in modelIdentity || "doubao" in modelIdentity -> ModelBrand.BYTEDANCE
        "01-ai" in modelIdentity || Regex("(^|[^a-z0-9])yi[-_.][0-9]").containsMatchIn(modelIdentity) -> ModelBrand.YI
        "ai21" in modelIdentity || "jamba" in modelIdentity -> ModelBrand.AI21
        "llama" in modelIdentity || metaToken.containsMatchIn(modelIdentity) -> ModelBrand.LLAMA
        "koboldcpp" in modelIdentity || "kobold" in modelIdentity -> ModelBrand.KOBOLDCPP
        "claude" in modelIdentity || "anthropic" in modelIdentity -> ModelBrand.ANTHROPIC
        "gemini" in modelIdentity || "google" in modelIdentity -> ModelBrand.GOOGLE
        "kimi" in modelIdentity || "moonshot" in modelIdentity -> ModelBrand.KIMI
        "minimax" in modelIdentity -> ModelBrand.MINIMAX
        "siliconflow" in modelIdentity -> ModelBrand.SILICONFLOW
        "grok" in modelIdentity || "xai" in modelIdentity -> ModelBrand.GROK
        Regex("(^|[^a-z0-9])groq([^a-z0-9]|$)").containsMatchIn(modelIdentity) -> ModelBrand.GROQ
        "gpt" in modelIdentity || "chatgpt" in modelIdentity || "openai" in modelIdentity || reasoningModelToken.containsMatchIn(modelIdentity) -> ModelBrand.OPENAI
        else -> null
    }
    if (modelBrand != null) return modelBrand

    // A qualified unknown publisher must not be mistaken for the gateway hosting it.
    val namespace = modelId.substringBeforeLast('/', "")
    if (namespace.isNotEmpty() && namespace.split('/').any {
            it.lowercase(Locale.ROOT) !in setOf("openrouter", "selfhosted", "models", "v1")
        }) return ModelBrand.DEFAULT
    return resolveProviderBrand(providerId = providerName, providerName = providerName)
}

/** Resolves a provider from its name, stable id, and provider type without inspecting model names. */
internal fun resolveProviderBrand(
    providerId: String,
    providerName: String,
    providerType: String = "",
): ModelBrand {
    val identity = "$providerId $providerName $providerType".lowercase(Locale.ROOT)
    val metaToken = Regex("(^|[^a-z0-9])meta([^a-z0-9]|$)")
    return when {
        "siliconflow" in identity -> ModelBrand.SILICONFLOW
        "deepinfra" in identity -> ModelBrand.DEEPINFRA
        "fireworks" in identity -> ModelBrand.FIREWORKS
        "replicate" in identity -> ModelBrand.REPLICATE
        "baidu" in identity -> ModelBrand.BAIDU
        "bytedance" in identity || "doubao" in identity -> ModelBrand.BYTEDANCE
        "01-ai" in identity -> ModelBrand.YI
        "ai21" in identity -> ModelBrand.AI21
        "cohere" in identity -> ModelBrand.COHERE
        "nvidia" in identity -> ModelBrand.NVIDIA
        "perplexity" in identity -> ModelBrand.PERPLEXITY
        "microsoft" in identity -> ModelBrand.MICROSOFT
        Regex("(^|[^a-z0-9])ibm([^a-z0-9]|$)").containsMatchIn(identity) -> ModelBrand.IBM
        "tencent" in identity -> ModelBrand.TENCENT
        "zhipu" in identity || "z-ai" in identity -> ModelBrand.ZHIPU
        "deepseek" in identity -> ModelBrand.DEEPSEEK
        "qwen" in identity -> ModelBrand.QWEN
        "mistral" in identity -> ModelBrand.MISTRAL
        "gemma" in identity -> ModelBrand.GEMMA
        "llama" in identity || metaToken.containsMatchIn(identity) -> ModelBrand.LLAMA
        "claude" in identity || "anthropic" in identity -> ModelBrand.ANTHROPIC
        "gemini" in identity || "google" in identity -> ModelBrand.GOOGLE
        "kimi" in identity || "moonshot" in identity -> ModelBrand.KIMI
        "minimax" in identity -> ModelBrand.MINIMAX
        "grok" in identity || "xai" in identity -> ModelBrand.GROK
        Regex("(^|[^a-z0-9])groq([^a-z0-9]|$)").containsMatchIn(identity) -> ModelBrand.GROQ
        "openrouter" in identity -> ModelBrand.OPENROUTER
        ("openai" in identity || "chatgpt" in identity) && "compatible" !in identity -> ModelBrand.OPENAI
        else -> ModelBrand.DEFAULT
    }
}

/** Shared icon tile used for both provider cards and model cards. */
@Composable
fun ProviderBrandIcon(
    providerId: String = "",
    providerName: String = "",
    providerType: String = "",
    modelId: String = "",
    modelName: String = "",
    preferProviderBrand: Boolean = true,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val brand = if (preferProviderBrand) {
        resolveProviderBrand(providerId, providerName, providerType)
    } else {
        resolveModelBrand(modelId, modelName, "$providerId $providerName $providerType")
    }
    val accent = if (brand == ModelBrand.DEFAULT) MaterialTheme.colorScheme.tertiary else Color(brand.accentArgb)
    val shape = RoundedCornerShape(size * 0.30f)
    // Logos retain contrast on both light and dark app themes.
    val backplate = Color(0xFFFAFBFC)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(backplate)
            .border(1.dp, accent.copy(alpha = 0.65f), shape)
            .semantics { contentDescription = brand.label },
        contentAlignment = Alignment.Center,
    ) {
        val iconModifier = if (brand.wide) {
            Modifier.width(size * 0.80f).height(size * 0.43f)
        } else {
            Modifier.fillMaxSize().padding(size * 0.17f)
        }
        Image(
            painter = painterResource(brand.drawableRes),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            colorFilter = if (brand.monochrome) ColorFilter.tint(Color(0xFF17212C)) else null,
            modifier = iconModifier,
        )
    }
}

/** Kept as a model-focused entry point; rendering delegates to the shared provider icon component. */
@Composable
fun ModelProviderAvatar(
    modelId: String,
    modelName: String,
    providerName: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    ProviderBrandIcon(
        providerId = providerName,
        providerName = providerName,
        modelId = modelId,
        modelName = modelName,
        preferProviderBrand = false,
        modifier = modifier,
        size = size,
    )
}

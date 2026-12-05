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
import androidx.compose.ui.graphics.luminance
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
        "llama" in modelIdentity || metaToken.containsMatchIn(modelIdentity) -> ModelBrand.LLAMA
        "koboldcpp" in modelIdentity || "kobold" in modelIdentity -> ModelBrand.KOBOLDCPP
        "claude" in modelIdentity || "anthropic" in modelIdentity -> ModelBrand.ANTHROPIC
        "gemini" in modelIdentity || "google" in modelIdentity -> ModelBrand.GOOGLE
        "kimi" in modelIdentity -> ModelBrand.KIMI
        "minimax" in modelIdentity -> ModelBrand.MINIMAX
        "siliconflow" in modelIdentity -> ModelBrand.SILICONFLOW
        "grok" in modelIdentity || "xai" in modelIdentity -> ModelBrand.GROK
        Regex("(^|[^a-z0-9])groq([^a-z0-9]|$)").containsMatchIn(modelIdentity) -> ModelBrand.GROQ
        "openrouter" in modelIdentity -> ModelBrand.OPENROUTER
        "gpt" in modelIdentity || "chatgpt" in modelIdentity || "openai" in modelIdentity || reasoningModelToken.containsMatchIn(modelIdentity) -> ModelBrand.OPENAI
        else -> null
    }
    if (modelBrand != null) return modelBrand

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
        "deepseek" in identity -> ModelBrand.DEEPSEEK
        "qwen" in identity -> ModelBrand.QWEN
        "mistral" in identity -> ModelBrand.MISTRAL
        "gemma" in identity -> ModelBrand.GEMMA
        "llama" in identity || metaToken.containsMatchIn(identity) -> ModelBrand.LLAMA
        "claude" in identity || "anthropic" in identity -> ModelBrand.ANTHROPIC
        "gemini" in identity || "google" in identity -> ModelBrand.GOOGLE
        "kimi" in identity -> ModelBrand.KIMI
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
    val darkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val surface = MaterialTheme.colorScheme.surfaceContainerHigh
    val backplate = surface.copy(
        red = surface.red * 0.72f + accent.red * 0.28f,
        green = surface.green * 0.72f + accent.green * 0.28f,
        blue = surface.blue * 0.72f + accent.blue * 0.28f,
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(backplate)
            .border(1.dp, accent.copy(alpha = if (darkSurface) 0.42f else 0.30f), shape)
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
            colorFilter = if (brand.monochrome) ColorFilter.tint(MaterialTheme.colorScheme.onSurface) else null,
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

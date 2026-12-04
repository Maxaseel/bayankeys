package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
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
    val drawableRes: Int? = null,
) {
    DEEPSEEK("DeepSeek", 0xFF4388D6, R.drawable.ic_brand_deepseek),
    QWEN("Qwen", 0xFF7259D8, R.drawable.ic_brand_qwen),
    MISTRAL("Mistral", 0xFFEA7047, R.drawable.ic_brand_mistral),
    GEMMA("Gemma", 0xFF398A68, R.drawable.ic_brand_gemma),
    LLAMA("Llama / Meta", 0xFF3478C4, R.drawable.ic_brand_meta),
    KOBOLDCPP("KoboldCPP", 0xFFC47A43),
    OPENAI("OpenAI / GPT", 0xFF16866C, R.drawable.ic_brand_openai),
    ANTHROPIC("Anthropic / Claude", 0xFFBD7547, R.drawable.ic_brand_claude),
    GOOGLE("Google / Gemini", 0xFF4285F4, R.drawable.ic_brand_gemini),
    DEFAULT("AI model", 0xFF6750A4),
}

internal fun resolveModelBrand(modelId: String, modelName: String, providerName: String): ModelBrand {
    val modelIdentity = "$modelId $modelName".lowercase(Locale.ROOT)
    val providerIdentity = providerName.lowercase(Locale.ROOT)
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
        "gpt" in modelIdentity || "openai" in modelIdentity || reasoningModelToken.containsMatchIn(modelIdentity) -> ModelBrand.OPENAI
        else -> null
    }
    if (modelBrand != null) return modelBrand

    val providerBrand = when {
        "deepseek" in providerIdentity -> ModelBrand.DEEPSEEK
        "qwen" in providerIdentity -> ModelBrand.QWEN
        "mistral" in providerIdentity -> ModelBrand.MISTRAL
        "gemma" in providerIdentity -> ModelBrand.GEMMA
        "llama" in providerIdentity || metaToken.containsMatchIn(providerIdentity) -> ModelBrand.LLAMA
        "koboldcpp" in providerIdentity || "kobold" in providerIdentity -> ModelBrand.KOBOLDCPP
        "claude" in providerIdentity || "anthropic" in providerIdentity -> ModelBrand.ANTHROPIC
        "gemini" in providerIdentity || "google" in providerIdentity -> ModelBrand.GOOGLE
        ("openai" in providerIdentity && "compatible" !in providerIdentity) -> ModelBrand.OPENAI
        else -> null
    }
    return providerBrand ?: ModelBrand.DEFAULT
}

/** Shows the official LobeHub brand mark when a model/provider family is recognized. */
@Composable
fun ModelProviderAvatar(
    modelId: String,
    modelName: String,
    providerName: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
) {
    val brand = resolveModelBrand(modelId, modelName, providerName)
    val accent = if (brand == ModelBrand.DEFAULT) {
        MaterialTheme.colorScheme.tertiary
    } else {
        Color(brand.accentArgb)
    }
    val shape = RoundedCornerShape(size * 0.30f)
    val darkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val backplate = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
        red = MaterialTheme.colorScheme.surfaceContainerHigh.red * 0.72f + accent.red * 0.28f,
        green = MaterialTheme.colorScheme.surfaceContainerHigh.green * 0.72f + accent.green * 0.28f,
        blue = MaterialTheme.colorScheme.surfaceContainerHigh.blue * 0.72f + accent.blue * 0.28f,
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
        val resourceId = brand.drawableRes
        if (resourceId != null) {
            Image(
                painter = painterResource(resourceId),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(size * 0.17f),
            )
        } else {
            Canvas(Modifier.fillMaxSize().padding(size * 0.17f)) {
                drawDefaultGlyph(accent)
            }
        }
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawDefaultGlyph(color: Color) {
    val unit = size.minDimension / 64f
    val originX = (size.width - size.minDimension) / 2f
    val originY = (size.height - size.minDimension) / 2f
    fun point(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(
        originX + x * unit,
        originY + y * unit,
    )
    val strokeWidth = 4.2f * unit
    val nodes = listOf(15f to 21f, 32f to 12f, 49f to 22f, 19f to 44f, 42f to 48f, 32f to 32f)
    listOf(0 to 1, 1 to 2, 0 to 5, 2 to 5, 3 to 5, 4 to 5, 3 to 4).forEach { (a, b) ->
        drawLine(
            color.copy(alpha = 0.82f),
            point(nodes[a].first, nodes[a].second),
            point(nodes[b].first, nodes[b].second),
            strokeWidth * 0.65f,
            cap = StrokeCap.Round,
        )
    }
    nodes.forEachIndexed { index, (x, y) ->
        drawCircle(color, (if (index == 5) 5f else 3.5f) * unit, point(x, y))
    }
}

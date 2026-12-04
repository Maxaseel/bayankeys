package com.example.ui.components

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

internal enum class ModelBrand(val label: String, val accentArgb: Long) {
    DEEPSEEK("DeepSeek", 0xFF4388D6),
    QWEN("Qwen", 0xFF7259D8),
    MISTRAL("Mistral", 0xFFEA7047),
    GEMMA("Gemma", 0xFF398A68),
    LLAMA("Llama / Meta", 0xFF3478C4),
    KOBOLDCPP("KoboldCPP", 0xFFC47A43),
    OPENAI("OpenAI / GPT", 0xFF16866C),
    ANTHROPIC("Anthropic / Claude", 0xFFBD7547),
    GOOGLE("Google / Gemini", 0xFF4285F4),
    DEFAULT("AI model", 0xFF6750A4)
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

/** A compact, text-free vector emblem for model families and providers. */
@Composable
fun ModelProviderAvatar(
    modelId: String,
    modelName: String,
    providerName: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val brand = resolveModelBrand(modelId, modelName, providerName)
    val accent = if (brand == ModelBrand.DEFAULT) MaterialTheme.colorScheme.tertiary else Color(brand.accentArgb)
    val shape = RoundedCornerShape(size * 0.30f)
    val darkSurface = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val backplate = MaterialTheme.colorScheme.surfaceContainerHigh.copy(
        red = MaterialTheme.colorScheme.surfaceContainerHigh.red * 0.72f + accent.red * 0.28f,
        green = MaterialTheme.colorScheme.surfaceContainerHigh.green * 0.72f + accent.green * 0.28f,
        blue = MaterialTheme.colorScheme.surfaceContainerHigh.blue * 0.72f + accent.blue * 0.28f
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(backplate)
            .border(1.dp, accent.copy(alpha = if (darkSurface) 0.42f else 0.30f), shape)
            .semantics { contentDescription = brand.label },
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.fillMaxSize().padding(size * 0.17f)) {
            drawBrandGlyph(brand, accent)
        }
    }
}

private fun DrawScope.drawBrandGlyph(brand: ModelBrand, color: Color) {
    val unit = size.minDimension / 64f
    val originX = (size.width - size.minDimension) / 2f
    val originY = (size.height - size.minDimension) / 2f
    val strokeWidth = 4.2f * unit
    fun p(x: Float, y: Float) = androidx.compose.ui.geometry.Offset(originX + x * unit, originY + y * unit)
    fun line(points: List<Pair<Float, Float>>, closed: Boolean = false, width: Float = strokeWidth) {
        val path = Path().apply {
            moveTo(p(points.first().first, points.first().second).x, p(points.first().first, points.first().second).y)
            points.drop(1).forEach { (x, y) -> p(x, y).also { lineTo(it.x, it.y) } }
            if (closed) this.close()
        }
        drawPath(path, color, style = Stroke(width = width, cap = StrokeCap.Round))
    }
    val center = p(32f, 32f)

    when (brand) {
        ModelBrand.DEEPSEEK -> {
            for (degrees in 0 until 360 step 60) {
                val radians = Math.toRadians(degrees.toDouble())
                val dx = cos(radians).toFloat()
                val dy = sin(radians).toFloat()
                val start = p(32f + dx * 9f, 32f + dy * 9f)
                val end = p(32f + dx * 22f, 32f + dy * 22f)
                drawLine(color, start, end, strokeWidth * 0.78f, cap = StrokeCap.Round)
                drawCircle(color, 2.8f * unit, end)
            }
            drawCircle(color, 5.5f * unit, center)
        }
        ModelBrand.QWEN -> {
            val bubble = Path().apply {
                moveTo(p(15f, 19f).x, p(15f, 19f).y)
                cubicTo(p(15f, 15f).x, p(15f, 15f).y, p(20f, 13f).x, p(20f, 13f).y, p(24f, 13f).x, p(24f, 13f).y)
                lineTo(p(44f, 13f).x, p(44f, 13f).y)
                cubicTo(p(49f, 13f).x, p(49f, 13f).y, p(51f, 17f).x, p(51f, 17f).y, p(51f, 21f).x, p(51f, 21f).y)
                lineTo(p(51f, 34f).x, p(51f, 34f).y)
                cubicTo(p(51f, 39f).x, p(51f, 39f).y, p(47f, 42f).x, p(47f, 42f).y, p(43f, 42f).x, p(43f, 42f).y)
                lineTo(p(29f, 42f).x, p(29f, 42f).y)
                lineTo(p(18f, 51f).x, p(18f, 51f).y)
                lineTo(p(20f, 41f).x, p(20f, 41f).y)
                cubicTo(p(16f, 39f).x, p(16f, 39f).y, p(14f, 36f).x, p(14f, 36f).y, p(14f, 32f).x, p(14f, 32f).y)
                close()
            }
            drawPath(bubble, color, style = Stroke(strokeWidth, cap = StrokeCap.Round))
            listOf(25f, 33f, 41f).forEach { x -> drawCircle(color, 2.2f * unit, p(x, 28f)) }
            val sparkle = Path().apply {
                moveTo(p(45f, 43f).x, p(45f, 43f).y)
                lineTo(p(48f, 49f).x, p(48f, 49f).y)
                lineTo(p(54f, 52f).x, p(54f, 52f).y)
                lineTo(p(48f, 54f).x, p(48f, 54f).y)
                lineTo(p(45f, 60f).x, p(45f, 60f).y)
                lineTo(p(43f, 54f).x, p(43f, 54f).y)
                lineTo(p(37f, 52f).x, p(37f, 52f).y)
                lineTo(p(43f, 49f).x, p(43f, 49f).y)
                close()
            }
            drawPath(sparkle, color)
        }
        ModelBrand.MISTRAL -> {
            listOf(20f, 30f, 40f).forEachIndexed { index, y ->
                line(listOf(17f to y, 29f to y, 39f to (y + 7f), 49f to (y + 7f)), width = (4.8f - index * 0.4f) * unit)
            }
            drawCircle(color, 2.2f * unit, p(14f, 20f))
        }
        ModelBrand.GEMMA -> {
            val diamond = Path().apply {
                moveTo(p(32f, 9f).x, p(32f, 9f).y)
                lineTo(p(53f, 32f).x, p(53f, 32f).y)
                lineTo(p(32f, 55f).x, p(32f, 55f).y)
                lineTo(p(11f, 32f).x, p(11f, 32f).y)
                close()
            }
            drawPath(diamond, color.copy(alpha = 0.28f))
            drawPath(diamond, color, style = Stroke(strokeWidth, cap = StrokeCap.Round))
            line(listOf(22f to 32f, 32f to 21f, 42f to 32f, 32f to 43f), closed = true, width = strokeWidth * 0.72f)
            drawCircle(color, 2.3f * unit, p(32f, 32f))
        }
        ModelBrand.LLAMA -> {
            val infinity = Path().apply {
                moveTo(p(11f, 32f).x, p(11f, 32f).y)
                cubicTo(p(19f, 17f).x, p(19f, 17f).y, p(25f, 17f).x, p(25f, 17f).y, p(32f, 32f).x, p(32f, 32f).y)
                cubicTo(p(39f, 47f).x, p(39f, 47f).y, p(45f, 47f).x, p(45f, 47f).y, p(53f, 32f).x, p(53f, 32f).y)
                cubicTo(p(45f, 17f).x, p(45f, 17f).y, p(39f, 17f).x, p(39f, 17f).y, p(32f, 32f).x, p(32f, 32f).y)
                cubicTo(p(25f, 47f).x, p(25f, 47f).y, p(19f, 47f).x, p(19f, 47f).y, p(11f, 32f).x, p(11f, 32f).y)
            }
            drawPath(infinity, color, style = Stroke(strokeWidth * 1.18f, cap = StrokeCap.Round))
        }
        ModelBrand.KOBOLDCPP -> {
            val head = Path().apply {
                moveTo(p(23f, 19f).x, p(23f, 19f).y)
                lineTo(p(14f, 10f).x, p(14f, 10f).y)
                lineTo(p(17f, 25f).x, p(17f, 25f).y)
                cubicTo(p(10f, 35f).x, p(10f, 35f).y, p(17f, 49f).x, p(17f, 49f).y, p(32f, 54f).x, p(32f, 54f).y)
                cubicTo(p(47f, 49f).x, p(47f, 49f).y, p(54f, 35f).x, p(54f, 35f).y, p(47f, 25f).x, p(47f, 25f).y)
                lineTo(p(50f, 10f).x, p(50f, 10f).y)
                lineTo(p(41f, 19f).x, p(41f, 19f).y)
                close()
            }
            drawPath(head, color, style = Stroke(strokeWidth, cap = StrokeCap.Round))
            drawCircle(color, 3.2f * unit, p(24f, 34f))
            drawCircle(color, 3.2f * unit, p(40f, 34f))
            line(listOf(28f to 44f, 32f to 47f, 36f to 44f), width = strokeWidth * 0.72f)
        }
        ModelBrand.OPENAI -> {
            for (degrees in 0 until 360 step 60) {
                val radians = Math.toRadians(degrees.toDouble())
                val petalCenter = p(32f + cos(radians).toFloat() * 8f, 32f + sin(radians).toFloat() * 8f)
                drawCircle(color, 9.2f * unit, petalCenter, style = Stroke(strokeWidth * 0.72f))
            }
            drawCircle(color, 3f * unit, center)
        }
        ModelBrand.ANTHROPIC -> {
            for (degrees in 0 until 360 step 30) {
                val radians = Math.toRadians(degrees.toDouble())
                val inner = if (degrees % 60 == 0) 8f else 11f
                val outer = if (degrees % 60 == 0) 25f else 20f
                val start = p(32f + cos(radians).toFloat() * inner, 32f + sin(radians).toFloat() * inner)
                val end = p(32f + cos(radians).toFloat() * outer, 32f + sin(radians).toFloat() * outer)
                drawLine(color, start, end, strokeWidth * 0.78f, cap = StrokeCap.Round)
            }
            drawCircle(color, 4f * unit, center)
        }
        ModelBrand.GOOGLE -> {
            val sparkle = Path().apply {
                moveTo(p(32f, 6f).x, p(32f, 6f).y)
                cubicTo(p(36f, 21f).x, p(36f, 21f).y, p(42f, 27f).x, p(42f, 27f).y, p(58f, 32f).x, p(58f, 32f).y)
                cubicTo(p(42f, 37f).x, p(42f, 37f).y, p(36f, 43f).x, p(36f, 43f).y, p(32f, 58f).x, p(32f, 58f).y)
                cubicTo(p(28f, 43f).x, p(28f, 43f).y, p(22f, 37f).x, p(22f, 37f).y, p(6f, 32f).x, p(6f, 32f).y)
                cubicTo(p(22f, 27f).x, p(22f, 27f).y, p(28f, 21f).x, p(28f, 21f).y, p(32f, 6f).x, p(32f, 6f).y)
                close()
            }
            drawPath(sparkle, Brush.linearGradient(listOf(Color(0xFF4285F4), Color(0xFF34A853), Color(0xFFFBBC05), Color(0xFFEA4335))))
            drawCircle(Color.White.copy(alpha = 0.92f), 2f * unit, p(32f, 32f))
        }
        ModelBrand.DEFAULT -> {
            val nodes = listOf(15f to 21f, 32f to 12f, 49f to 22f, 19f to 44f, 42f to 48f, 32f to 32f)
            listOf(0 to 1, 1 to 2, 0 to 5, 2 to 5, 3 to 5, 4 to 5, 3 to 4).forEach { (a, b) ->
                drawLine(color.copy(alpha = 0.82f), p(nodes[a].first, nodes[a].second), p(nodes[b].first, nodes[b].second), strokeWidth * 0.65f, cap = StrokeCap.Round)
            }
            nodes.forEachIndexed { index, (x, y) -> drawCircle(color, (if (index == 5) 5f else 3.5f) * unit, p(x, y)) }
        }
    }
}

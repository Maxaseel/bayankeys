package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.data.model.KeyboardImageFit
import com.example.data.model.KeyboardImageOptions
import com.example.ime.KeyboardBackgroundImage
import com.example.ime.keyboardImageScale
import com.example.ui.AppStrings.pick
import kotlin.math.roundToInt
import kotlin.math.abs

@Composable
internal fun KeyboardImageEditor(
    isAr: Boolean,
    uri: String,
    options: KeyboardImageOptions,
    background: Color,
    onApply: (KeyboardImageOptions) -> Unit
) {
    var draft by remember(uri, options) { mutableStateOf(options.normalized()) }
    var imageSize by remember(uri) { mutableStateOf(IntSize.Zero) }
    val shape = RoundedCornerShape(14.dp)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(pick(isAr, "ضبط الصورة", "Adjust image"), style = MaterialTheme.typography.titleSmall)
        Text(pick(isAr, "اسحب الصورة داخل الإطار لتغيير موضعها.", "Drag the image inside the frame to position it."),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(pick(isAr, "تختلف حدود الصورة حسب حجم اللوحة؛ شاهدها في معاينة اللوحة بعد التطبيق.",
            "The frame depends on keyboard size; check the keyboard preview after applying."),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box(Modifier.fillMaxWidth().height(150.dp).clip(shape).background(background)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .testTag("keyboard_image_preview")
            .pointerInput(uri, imageSize) {
                detectDragGestures { change, drag ->
                    change.consume()
                    if (imageSize.width > 0 && imageSize.height > 0) {
                        val source = Size(imageSize.width.toFloat(), imageSize.height.toFloat())
                        val frame = Size(size.width.toFloat(), size.height.toFloat())
                        val scale = keyboardImageScale(draft).computeScaleFactor(source, frame)
                        draft = draft.copy(
                            offsetX = draggedImageOffset(draft.offsetX, drag.x, frame.width - source.width * scale.scaleX),
                            offsetY = draggedImageOffset(draft.offsetY, drag.y, frame.height - source.height * scale.scaleY)
                        )
                    }
                }
            }) {
            KeyboardBackgroundImage(uri, draft, Modifier.matchParentSize()) { width, height ->
                imageSize = IntSize(width, height)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(selected = draft.fit == KeyboardImageFit.CROP,
                onClick = { draft = draft.copy(fit = KeyboardImageFit.CROP) },
                label = { Text(pick(isAr, "ملء الإطار", "Fill frame")) },
                modifier = Modifier.testTag("keyboard_image_crop"))
            FilterChip(selected = draft.fit == KeyboardImageFit.FIT,
                onClick = { draft = draft.copy(fit = KeyboardImageFit.FIT) },
                label = { Text(pick(isAr, "الصورة كاملة", "Fit image")) },
                modifier = Modifier.testTag("keyboard_image_fit"))
        }
        ImageSlider(pick(isAr, "التكبير", "Zoom"), "${(draft.zoom * 100).roundToInt()}%", draft.zoom, 1f..3f, "keyboard_image_zoom") {
            draft = draft.copy(zoom = it)
        }
        ImageSlider(pick(isAr, "الموضع الأفقي", "Horizontal position"), "${(draft.offsetX * 100).roundToInt()}%", draft.offsetX, -1f..1f, "keyboard_image_x") {
            draft = draft.copy(offsetX = it)
        }
        ImageSlider(pick(isAr, "الموضع العمودي", "Vertical position"), "${(draft.offsetY * 100).roundToInt()}%", draft.offsetY, -1f..1f, "keyboard_image_y") {
            draft = draft.copy(offsetY = it)
        }
        ImageSlider(pick(isAr, "وضوح الصورة", "Image opacity"), "${(draft.opacity * 100).roundToInt()}%", draft.opacity, 0.2f..1f, "keyboard_image_opacity") {
            draft = draft.copy(opacity = it)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { onApply(draft.normalized()) }, enabled = draft != options.normalized(),
                modifier = Modifier.testTag("keyboard_image_apply")) { Text(pick(isAr, "تطبيق", "Apply")) }
            TextButton(onClick = { draft = KeyboardImageOptions() },
                modifier = Modifier.testTag("keyboard_image_reset")) { Text(pick(isAr, "إعادة الضبط", "Reset")) }
        }
    }
}

@Composable
private fun ImageSlider(label: String, valueLabel: String, value: Float, range: ClosedFloatingPointRange<Float>, tag: String, onChange: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall)
        Text(valueLabel, style = MaterialTheme.typography.bodySmall)
    }
    Slider(value = value, onValueChange = onChange, valueRange = range, modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp).testTag(tag).semantics { contentDescription = label })
}

/** Alignment maps -1..1 across the space left (or cropped) on each axis. */
internal fun draggedImageOffset(current: Float, delta: Float, freeSpace: Float): Float =
    if (abs(freeSpace) < 1f) current else (current + 2f * delta / freeSpace).coerceIn(-1f, 1f)

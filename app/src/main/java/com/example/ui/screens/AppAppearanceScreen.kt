package com.example.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppBackgroundStyle
import com.example.data.model.DEFAULT_APP_FONT_SCALE
import com.example.data.model.MIN_APP_FONT_SCALE
import com.example.data.model.MAX_APP_FONT_SCALE
import com.example.data.model.normalizeAppFontScale
import com.example.data.model.ThemeMode
import com.example.ui.AppStrings.pick
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

private val accentPresets = listOf(0xFFE37C5FL, 0xFF4F8BFFL, 0xFF3EBE87L, 0xFF9879F8L, 0xFFE65C86L, 0xFFE9A72DL)

@Composable
fun AppAppearanceScreen(
    isAr: Boolean,
    themeMode: ThemeMode,
    accentColor: Long?,
    backgroundStyle: AppBackgroundStyle,
    isDark: Boolean,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetAccentColor: (Long?) -> Unit,
    onSetBackgroundStyle: (AppBackgroundStyle) -> Unit,
    fontScale: Float = DEFAULT_APP_FONT_SCALE,
    onSetFontScale: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showColorDialog by rememberSaveable { mutableStateOf(false) }
    var colorText by rememberSaveable { mutableStateOf("") }
    var imageError by rememberSaveable { mutableStateOf(false) }
    var pendingFontScale by remember(fontScale) { mutableStateOf(normalizeAppFontScale(fontScale)) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val extracted = runCatching { withContext(Dispatchers.IO) { readAccentFromImage(context, uri) } }.getOrNull()
            if (extracted == null) imageError = true else onSetAccentColor(extracted)
        }
    }
    val displayedAccent = accentColor ?: (MaterialTheme.colorScheme.primary.toArgb().toLong() and 0xFFFFFFFFL)
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(pick(isAr, "مظهر التطبيق", "App appearance"), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) {
            Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Text(pick(isAr, "الوضع", "Mode"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                SegmentedOptions(
                    options = listOf(ThemeMode.SYSTEM, ThemeMode.LIGHT, ThemeMode.DARK),
                    label = { if (isAr) it.labelAr else it.labelEn },
                    selected = themeMode,
                    enabled = { true },
                    onSelect = onSetThemeMode
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(pick(isAr, "لون التمييز", "Accent color"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(String.format(Locale.ROOT, "#%06X", displayedAccent and 0xFFFFFF), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    accentPresets.forEach { color ->
                        Surface(
                            onClick = { onSetAccentColor(color) },
                            modifier = Modifier.size(48.dp).testTag("accent_${color.toString(16)}")
                                .semantics { selected = displayedAccent == color; contentDescription = String.format(Locale.ROOT, "#%06X", color and 0xFFFFFF) },
                            shape = CircleShape, color = Color(color),
                            border = if (displayedAccent == color) BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface) else null
                        ) {}
                    }
                    Surface(onClick = { imagePicker.launch(arrayOf("image/*")) }, shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(48.dp).testTag("accent_from_image")) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Image, pick(isAr, "اختيار لون من صورة", "Choose color from image")) }
                    }
                    Surface(onClick = { colorText = String.format(Locale.ROOT, "%06X", displayedAccent and 0xFFFFFF); showColorDialog = true },
                        shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(48.dp).testTag("accent_custom")) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, pick(isAr, "لون مخصص", "Custom color")) }
                    }
                }
                TextButton(onClick = { onSetAccentColor(null) }) { Text(pick(isAr, "اللون الافتراضي", "Default color")) }
                Text(pick(isAr, "الخلفية", "Background"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                SegmentedOptions(
                    options = AppBackgroundStyle.entries,
                    label = { if (isAr) it.labelAr else it.labelEn },
                    selected = backgroundStyle,
                    enabled = { it != AppBackgroundStyle.BLACK || isDark },
                    onSelect = onSetBackgroundStyle
                )
                Text(pick(isAr, "تُطبّق الخلفية السوداء في الوضع الداكن فقط.", "Black background applies in dark mode only."), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Text(pick(isAr, "حجم خط التطبيق", "App font size"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(pick(isAr, "الحجم: ${(pendingFontScale * 100).roundToInt()}٪", "Size: ${(pendingFontScale * 100).roundToInt()}%"),
                    style = MaterialTheme.typography.bodyMedium)
                Slider(
                    value = pendingFontScale,
                    onValueChange = { pendingFontScale = it },
                    onValueChangeFinished = { onSetFontScale(pendingFontScale) },
                    valueRange = MIN_APP_FONT_SCALE..MAX_APP_FONT_SCALE,
                    steps = 8,
                    modifier = Modifier.fillMaxWidth().testTag("app_font_scale")
                )
                TextButton(onClick = {
                    pendingFontScale = DEFAULT_APP_FONT_SCALE
                    onSetFontScale(DEFAULT_APP_FONT_SCALE)
                }, modifier = Modifier.testTag("reset_app_font_scale")) {
                    Text(pick(isAr, "حجم الخط الافتراضي", "Reset font size"))
                }
            }
        }
    }
    if (showColorDialog) {
        val normalized = colorText.trim().removePrefix("#")
        val valid = normalized.matches(Regex("[0-9a-fA-F]{6}"))
        AlertDialog(onDismissRequest = { showColorDialog = false }, title = { Text(pick(isAr, "لون مخصص", "Custom color")) },
            text = { OutlinedTextField(value = colorText, onValueChange = { colorText = it }, label = { Text("#RRGGBB") }, singleLine = true, isError = !valid, modifier = Modifier.testTag("accent_hex")) },
            confirmButton = { TextButton(enabled = valid, onClick = { onSetAccentColor(normalized.toLong(16) or 0xFF000000L); showColorDialog = false }) { Text(pick(isAr, "حفظ", "Save")) } },
            dismissButton = { TextButton(onClick = { showColorDialog = false }) { Text(pick(isAr, "إلغاء", "Cancel")) } })
    }
    if (imageError) AlertDialog(onDismissRequest = { imageError = false }, title = { Text(pick(isAr, "تعذر قراءة الصورة", "Could not read image")) }, confirmButton = { TextButton(onClick = { imageError = false }) { Text(pick(isAr, "حسناً", "OK")) } })
}

@Composable
private fun <T> SegmentedOptions(options: List<T>, label: (T) -> String, selected: T, enabled: (T) -> Boolean, onSelect: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background, RoundedCornerShape(16.dp)).padding(4.dp)) {
        options.forEach { item ->
            val active = selected == item
            Surface(onClick = { onSelect(item) }, enabled = enabled(item), modifier = Modifier.weight(1f).semantics { this.selected = active },
                shape = RoundedCornerShape(12.dp), color = if (active) MaterialTheme.colorScheme.surfaceVariant else Color.Transparent) {
                Box(Modifier.padding(vertical = 12.dp, horizontal = 2.dp), contentAlignment = Alignment.Center) {
                    Text(label(item), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        color = if (active) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (enabled(item)) 1f else 0.45f))
                }
            }
        }
    }
}

internal fun readAccentFromImage(context: Context, uri: Uri): Long? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / sample > 128 || bounds.outHeight / sample > 128) sample *= 2
    val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) } ?: return null
    return try {
        val pixels = IntArray(bitmap.width * bitmap.height)
        bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
        dominantAccentFromPixels(pixels)
    } finally { bitmap.recycle() }
}

internal fun dominantAccentFromPixels(pixels: IntArray): Long? {
    data class Bucket(var count: Int = 0, var red: Long = 0, var green: Long = 0, var blue: Long = 0)
    val buckets = linkedMapOf<Int, Bucket>()
    for (pixel in pixels) {
        if ((pixel ushr 24) < 128) continue
        val r = pixel ushr 16 and 255; val g = pixel ushr 8 and 255; val b = pixel and 255
        val key = (r shr 4 shl 8) or (g shr 4 shl 4) or (b shr 4)
        buckets.getOrPut(key) { Bucket() }.apply { count++; red += r; green += g; blue += b }
    }
    val colorful = buckets.values.filter { bucket ->
        val values = listOf(bucket.red / bucket.count, bucket.green / bucket.count, bucket.blue / bucket.count)
        values.max() - values.min() >= 32 && values.max() >= 48
    }
    val best = (colorful.ifEmpty { buckets.values }).maxByOrNull { it.count } ?: return null
    return 0xFF000000L or ((best.red / best.count) shl 16) or ((best.green / best.count) shl 8) or (best.blue / best.count)
}

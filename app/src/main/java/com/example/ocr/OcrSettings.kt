package com.example.ocr

import android.os.Build
import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BayanApplication

@Composable
internal fun LensOcrSettings(isAr: Boolean) {
    var open by remember { mutableStateOf(false) }
    TextButton(onClick = { open = true }) {
        Text(if (isAr) "الماسح الضوئي ولغات OCR" else "Scanner and OCR languages")
    }
    if (open) OcrSettingsDialog(isAr) { open = false }
}

@Composable
private fun OcrSettingsDialog(isAr: Boolean, onClose: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember(context) { OcrPreferences(context) }
    var enabled by remember { mutableStateOf(prefs.enabled) }
    var selected by remember { mutableStateOf(prefs.preferredModel()) }
    val supported = Build.VERSION.SDK_INT >= 34
    val models = (context.applicationContext as BayanApplication).ocrModels
    val downloads by models.downloads.collectAsStateWithLifecycle()
    fun label(ar: String, en: String) = if (isAr) ar else en

    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(label("الماسح الضوئي (OCR)", "Scanner (OCR)")) },
        text = {
            LazyColumn(
                Modifier.heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(if (supported) label(
                        "عند إفلات العدسة دون نص متاح، يقرأ الماسح المنطقة من صورة النافذة على الجهاز. لا تُحفظ الصورة ولا تُرسل إلى الإنترنت.",
                        "On release, if no accessible text is found, the scanner reads the area of the window image on your device. The image is not saved or sent online."
                    ) else label("يتطلب مسح الصور Android 14 أو أحدث.", "Image scanning requires Android 14 or later."))
                }
                if (supported) {
                    item {
                        Text(if (context.hasTrustedOcrEngine())
                            label("محرك OCR مثبت ومتوافق.", "OCR engine installed and trusted.")
                        else label("نزّل ملحق OCR وثبّته. يجب توقيعه بمفتاح التطبيق نفسه.",
                            "Download and install the OCR add-on. It must be signed with the same key as the app."))
                        TextButton(onClick = {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ENGINE_DOWNLOAD_URL)))
                        }) { Text(label("تنزيل ملحق OCR", "Download OCR add-on")) }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(label("المسح عند غياب النص", "Scan when text is unavailable"), Modifier.weight(1f))
                            Switch(checked = enabled, onCheckedChange = { enabled = it; prefs.enabled = it })
                        }
                        Text(label("اللغة الافتراضية", "Default scanner language") + ": " +
                            selected.language.label(isAr) + " · " + selected.quality.label(isAr))
                        Text(label("نزّل حجمًا واحدًا أو كلا الحجمين لكل لغة، ثم اختر الملف الافتراضي.",
                            "Download one or both sizes per language, then choose the default model."),
                            style = MaterialTheme.typography.bodySmall)
                    }
                    items(OcrLanguage.entries, key = { it.name }) { language ->
                        HorizontalDivider()
                        Text(language.label(isAr), style = MaterialTheme.typography.titleSmall)
                        for (quality in OcrQuality.entries) {
                            val model = OcrCatalog.model(language, quality)
                            val state = downloads.getValue(model)
                            OcrModelRow(model, state, model == selected, isAr,
                                onSelect = { prefs.select(model); selected = model },
                                onDownload = { models.download(model) },
                                onPause = { models.pause(model) },
                                onDiscard = { models.discard(model) })
                        }
                    }
                    item { Text(label("النماذج: Tesseract، ترخيص Apache 2.0.", "Models: Tesseract, Apache 2.0."),
                        style = MaterialTheme.typography.bodySmall) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text(label("تم", "Done")) } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OcrModelRow(
    model: OcrModel, download: OcrDownload, selected: Boolean, isAr: Boolean,
    onSelect: () -> Unit, onDownload: () -> Unit, onPause: () -> Unit, onDiscard: () -> Unit
) {
    val context = LocalContext.current
    fun label(ar: String, en: String) = if (isAr) ar else en
    Column {
        Text(model.quality.label(isAr) + " · " + Formatter.formatFileSize(context, model.size) +
            if (selected) " · " + label("افتراضي", "Default") else "",
            style = MaterialTheme.typography.bodyMedium)
        when (download.phase) {
            OcrDownloadPhase.DOWNLOADING, OcrDownloadPhase.PAUSED, OcrDownloadPhase.FAILED -> {
                Text(Formatter.formatFileSize(context, download.bytes) + " / " +
                    Formatter.formatFileSize(context, model.size))
                LinearProgressIndicator(
                    progress = { (download.bytes.toFloat() / model.size).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth()
                )
                if (download.phase == OcrDownloadPhase.FAILED) Text(label("تعذّر إكمال التنزيل.", "Download did not finish."))
            }
            OcrDownloadPhase.STOPPING -> Text(label("جارٍ الإيقاف…", "Stopping…"))
            else -> Unit
        }
        FlowRow {
            when (download.phase) {
                OcrDownloadPhase.AVAILABLE -> TextButton(onClick = onDownload) { Text(label("تنزيل", "Download")) }
                OcrDownloadPhase.DOWNLOADING -> {
                    TextButton(onClick = onPause) { Text(label("إيقاف مؤقت", "Pause")) }
                    TextButton(onClick = onDiscard) { Text(label("إلغاء", "Cancel")) }
                }
                OcrDownloadPhase.PAUSED, OcrDownloadPhase.FAILED -> {
                    TextButton(onClick = onDownload) { Text(label("استئناف", "Resume")) }
                    TextButton(onClick = onDiscard) { Text(label("إلغاء", "Cancel")) }
                }
                OcrDownloadPhase.READY -> {
                    if (!selected) TextButton(onClick = onSelect) { Text(label("جعله افتراضيًا", "Set as default")) }
                    TextButton(onClick = onDiscard) { Text(label("حذف", "Delete")) }
                }
                OcrDownloadPhase.STOPPING -> Unit
            }
        }
    }
}

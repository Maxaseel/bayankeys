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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
    var secondary by remember { mutableStateOf(prefs.secondaryModel()) }
    val supported = Build.VERSION.SDK_INT >= 24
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
                    Text(if (Build.VERSION.SDK_INT >= 34) label(
                        "عند إفلات العدسة فوق صورة أو منطقة بلا نص متاح، يقرأ الماسح المنطقة على الجهاز. لا تُحفظ الصورة ولا تُرسل إلى الإنترنت.",
                        "When you release the lens over an image or an area without accessible text, the scanner reads that area on your device. The image is not saved or sent online."
                    ) else label(
                        "عند إفلات العدسة، يطلب النظام إذن التقاط لقطة واحدة للشاشة. تُقرأ المنطقة المحددة محليًا ولا تُحفظ الصورة أو تُرسل إلى الإنترنت.",
                        "On release, Android asks for permission to capture one screen image. The selected area is read on-device; the image is not saved or sent online."
                    ))
                }
                if (supported) {
                    item {
                        OutlinedCard(Modifier.fillMaxWidth(), border = ocrCardBorder()) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(label("إعدادات المسح", "Scanner settings"),
                                    Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                                Row(verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(label("مسح الصور واستكمال النص", "Scan images and complete text"), Modifier.weight(1f))
                                    Switch(checked = enabled, onCheckedChange = { enabled = it; prefs.enabled = it })
                                }
                                Text(if (context.hasTrustedOcrEngine())
                                    label("محرك OCR مثبت ومتوافق.", "OCR engine installed and trusted.")
                                else label("نزّل ملحق OCR وثبّته. يجب توقيعه بمفتاح التطبيق نفسه.",
                                    "Download and install the OCR add-on. It must be signed with the same key as the app."),
                                    style = MaterialTheme.typography.bodySmall)
                                TextButton(onClick = {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ENGINE_DOWNLOAD_URL)))
                                }) { Text(label("فتح منشور الملحق في تيليجرام", "Open add-on post in Telegram")) }
                                Text(label("النموذج الافتراضي: ", "Default model: ") +
                                    selected.language.label(isAr) + " · " + selected.quality.label(isAr))
                                secondary?.let {
                                    Text(label("اللغة الثانية: ", "Second language: ") + it.language.label(isAr) +
                                        " · " + it.quality.label(isAr))
                                    TextButton(onClick = { prefs.selectSecondary(null); secondary = null }) {
                                        Text(label("إزالة اللغة الثانية", "Remove second language"))
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Text(label("اللغات ونماذج الدقة", "Languages and accuracy options"),
                            Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                        Text(label("نزّل النموذج السريع أو الأدق لكل لغة، ثم اختر النموذج الافتراضي.",
                            "Download a fast or more accurate model for each language, then choose your default."),
                            style = MaterialTheme.typography.bodySmall)
                    }
                    items(OcrLanguage.entries, key = { it.name }) { language ->
                        OutlinedCard(Modifier.fillMaxWidth(), border = ocrCardBorder()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Text(language.label(isAr), Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    .semantics { heading() }, style = MaterialTheme.typography.titleMedium)
                            }
                            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (quality in OcrQuality.entries) {
                                    val model = OcrCatalog.model(language, quality)
                                    OcrModelRow(
                                        model, downloads.getValue(model), model == selected, model == secondary, isAr,
                                        onSelect = {
                                            prefs.select(model)
                                            selected = model
                                            if (secondary?.language == model.language) {
                                                prefs.selectSecondary(null)
                                                secondary = null
                                            }
                                        },
                                        onSecondary = if (model.language != selected.language && model != secondary)
                                            ({ prefs.selectSecondary(model); secondary = model }) else null,
                                        onDownload = { models.download(model) },
                                        onPause = { models.pause(model) },
                                        onDiscard = { models.discard(model) }
                                    )
                                }
                            }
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
    model: OcrModel, download: OcrDownload, selected: Boolean, secondary: Boolean, isAr: Boolean,
    onSelect: () -> Unit, onSecondary: (() -> Unit)?, onDownload: () -> Unit, onPause: () -> Unit, onDiscard: () -> Unit
) {
    val context = LocalContext.current
    fun label(ar: String, en: String) = if (isAr) ar else en
    val scheme = MaterialTheme.colorScheme
    val qualityTitle = when (model.quality) {
        OcrQuality.FAST -> label("النموذج السريع", "Fast model")
        OcrQuality.ACCURATE -> label("النموذج الأدق", "More accurate model")
    }
    val status = when (download.phase) {
        OcrDownloadPhase.AVAILABLE -> label("غير منزّل", "Not downloaded")
        OcrDownloadPhase.DOWNLOADING -> label("جارٍ التنزيل…", "Downloading…")
        OcrDownloadPhase.STOPPING -> label("جارٍ الإيقاف…", "Stopping…")
        OcrDownloadPhase.PAUSED -> label("متوقف مؤقتًا", "Paused")
        OcrDownloadPhase.FAILED -> label("تعذّر التنزيل", "Download failed")
        OcrDownloadPhase.READY -> when {
            selected -> label("جاهز · افتراضي", "Ready · Default")
            secondary -> label("جاهز · اللغة الثانية", "Ready · Second language")
            else -> label("جاهز", "Ready")
        }
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = scheme.surfaceVariant,
        contentColor = scheme.onSurfaceVariant,
        border = ocrCardBorder(selected || secondary)
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(qualityTitle, style = MaterialTheme.typography.titleSmall)
            Text(
                model.quality.label(isAr) + " · " + Formatter.formatFileSize(context, model.size),
                style = MaterialTheme.typography.bodySmall
            )
            Text(status, style = MaterialTheme.typography.labelMedium,
                color = if (download.phase == OcrDownloadPhase.FAILED) scheme.error else scheme.onSurfaceVariant)
            when (download.phase) {
                OcrDownloadPhase.DOWNLOADING, OcrDownloadPhase.PAUSED, OcrDownloadPhase.FAILED -> {
                    Text(Formatter.formatFileSize(context, download.bytes) + " / " +
                        Formatter.formatFileSize(context, model.size))
                    LinearProgressIndicator(
                        progress = { (download.bytes.toFloat() / model.size).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                else -> Unit
            }
            FlowRow {
                when (download.phase) {
                    OcrDownloadPhase.AVAILABLE -> OutlinedButton(onClick = onDownload) { Text(label("تنزيل", "Download")) }
                    OcrDownloadPhase.DOWNLOADING -> {
                        TextButton(onClick = onPause) { Text(label("إيقاف مؤقت", "Pause")) }
                        TextButton(onClick = onDiscard) { Text(label("إلغاء", "Cancel")) }
                    }
                    OcrDownloadPhase.PAUSED, OcrDownloadPhase.FAILED -> {
                        TextButton(onClick = onDownload) { Text(label("استئناف", "Resume")) }
                        TextButton(onClick = onDiscard) { Text(label("إلغاء", "Cancel")) }
                    }
                    OcrDownloadPhase.READY -> {
                        if (!selected) Button(onClick = onSelect) { Text(label("جعله افتراضيًا", "Set as default")) }
                        if (onSecondary != null) TextButton(onClick = onSecondary) {
                            Text(label("استخدام كلغة ثانية", "Use as second language"))
                        }
                        TextButton(onClick = onDiscard) { Text(label("حذف", "Delete"), color = scheme.error) }
                    }
                    OcrDownloadPhase.STOPPING -> Unit
                }
            }
        }
    }
}

@Composable
private fun ocrCardBorder(selected: Boolean = false): BorderStroke = BorderStroke(
    if (selected) 2.dp else 1.dp,
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
)

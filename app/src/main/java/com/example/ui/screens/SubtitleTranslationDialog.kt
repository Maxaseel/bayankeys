package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.BayanApplication
import com.example.data.model.TargetTranslateLanguage
import com.example.data.remote.AiTranslationService
import com.example.data.remote.SrtDocument
import com.example.data.remote.SrtTranslationResult
import com.example.data.remote.SubtitleEncoding
import com.example.data.remote.SubtitleLanguage
import com.example.data.remote.translateSrt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

private const val MAX_SRT_BYTES = 2 * 1024 * 1024

private data class SubtitleInput(val name: String, val document: SrtDocument, val encoding: SubtitleEncoding)

@Composable
internal fun SubtitleTranslationDialog(
    isAr: Boolean, generatedSrt: String?, generatedName: String, onClose: () -> Unit
) {
    fun l(ar: String, en: String) = if (isAr) ar else en
    val context = LocalContext.current
    val app = context.applicationContext as BayanApplication
    val customLanguages by app.settingsRepository.customTranslationLanguagesFlow.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    var input by remember(generatedSrt) {
        mutableStateOf(generatedSrt?.let { runCatching { SubtitleInput(generatedName, SrtDocument.parse(it), SubtitleEncoding.Utf8) }.getOrNull() })
    }
    var target by remember { mutableStateOf(TargetTranslateLanguage.ENGLISH) }
    var customLanguage by remember { mutableStateOf(false) }
    var customCode by remember { mutableStateOf("") }
    var customName by remember { mutableStateOf("") }
    var customNameAr by remember { mutableStateOf("") }
    var customCountry by remember { mutableStateOf("") }
    var search by remember { mutableStateOf("") }
    var choosingLanguage by remember { mutableStateOf(false) }
    var allowFallback by remember { mutableStateOf(true) }
    var stage by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var result by remember { mutableStateOf<SrtTranslationResult?>(null) }
    var outputCode by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var task by remember { mutableStateOf<Job?>(null) }
    var session by remember { mutableStateOf<AiTranslationService.SubtitleTranslationSession?>(null) }
    fun cancel() {
        task?.cancel()
        session?.cancel()
        task = null
        session = null
        stage = null
    }
    DisposableEffect(Unit) { onDispose { cancel() } }

    val pickInput = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            loading = true
            message = null
            try {
                val selected = withContext(Dispatchers.IO) {
                    val resolver = context.contentResolver
                    val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                        if (it.moveToFirst()) it.getString(0) else null
                    } ?: "subtitles.srt"
                    val bytes = resolver.openInputStream(uri)?.use { stream ->
                        val output = ByteArrayOutputStream()
                        val buffer = ByteArray(8192)
                        while (true) {
                            val count = stream.read(buffer)
                            if (count < 0) break
                            check(output.size() + count <= MAX_SRT_BYTES)
                            output.write(buffer, 0, count)
                        }
                        output.toByteArray()
                    } ?: error("Could not open file")
                    val (text, encoding) = SubtitleEncoding.decode(bytes)
                    SubtitleInput(name, SrtDocument.parse(text), encoding)
                }
                input = selected
                result = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                message = l("تعذر فتح الملف. اختر SRT بصيغة UTF وحجم لا يتجاوز 2 ميغابايت.",
                    "Could not open the file. Choose a UTF-encoded SRT up to 2 MB.")
            } finally { loading = false }
        }
    }

    val saveOutput = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/x-subrip")) { uri ->
        val document = input
        val translated = result
        if (uri != null && document != null && translated != null) scope.launch {
            val success = withContext(Dispatchers.IO) {
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { it.write(document.encoding.encode(translated.content)) }
                        ?: error("Could not save file")
                }.isSuccess
            }
            message = if (success) l("تم حفظ ملف SRT المترجم.", "Translated SRT saved.")
                else l("تعذر حفظ الملف.", "Could not save the file.")
        }
    }

    fun start() {
        val document = input ?: return
        val language = if (customLanguage) {
            val code = customCode.trim()
            if (!code.matches(Regex("[A-Za-z]{2,8}(-[A-Za-z0-9]{2,8}){0,3}"))) {
                message = l("أدخل رمز لغة صالحاً، مثل ca أو pt-BR.", "Enter a language tag such as ca or pt-BR.")
                return
            }
            val name = customName.trim().ifBlank { code }
            val nameAr = customNameAr.trim().ifBlank { name }
            if (customCountry.isNotBlank() && TargetTranslateLanguage.countryFlag(customCountry) == null) {
                message = l("أدخل رمز دولة صحيحاً، مثل FR.", "Enter a valid country code, such as FR.")
                return
            }
            if (TargetTranslateLanguage.entries.none { it.code.equals(code, ignoreCase = true) } &&
                TargetTranslateLanguage.custom(name, code, nameAr, customCountry) == null) {
                message = l("أدخل اسم لغة صالحاً.", "Enter a valid language name.")
                return
            }
            SubtitleLanguage(name, code, code.uppercase(java.util.Locale.ROOT))
        } else SubtitleLanguage(target.labelEn, target.code, target.deepLCode)
        val routesAllowed = allowFallback
        stage = 0 to document.document.fragments.size
        message = null
        result = null
        val request = app.aiTranslationService.newSubtitleTranslationSession()
        session = request
        task = scope.launch {
            try {
                if (customLanguage) TargetTranslateLanguage.custom(language.label, language.code,
                    customNameAr.trim().ifBlank { language.label }, customCountry)?.let {
                    app.settingsRepository.saveCustomTranslationLanguage(it)
                }
                val config = app.settingsRepository.subtitleTranslationConfigs()
                val translated = translateSrt(
                    document.document, if (routesAllowed) config else config.take(1),
                    { text, provider -> request.translate(text, language, provider) },
                    { complete, total -> stage = complete to total }
                )
                result = translated
                outputCode = language.code
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                message = l("تعذرت الترجمة. تحقق من إعدادات المزوّد ودعمه للغة المختارة.",
                    "Translation failed. Check provider settings and support for the selected language.")
            } finally {
                if (session === request) {
                    stage = null
                    task = null
                    session = null
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = { cancel(); onClose() },
        title = { Text(l("ترجمة ملف SRT", "Translate an SRT file")) },
        text = {
            if (choosingLanguage) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(search, { search = it }, singleLine = true, label = { Text(l("ابحث عن لغة", "Search languages")) })
                    LazyColumn(Modifier.heightIn(max = 260.dp)) {
                        items((TargetTranslateLanguage.entries + customLanguages).filter {
                            it.labelAr.contains(search, true) || it.labelEn.contains(search, true) || it.code.contains(search, true)
                        }) { entry ->
                            TextButton(onClick = {
                                target = entry
                                customLanguage = false
                                choosingLanguage = false
                            }) { Text(if (isAr) entry.labelAr else entry.labelEn) }
                        }
                        item {
                            TextButton(onClick = { customLanguage = true; choosingLanguage = false }) {
                                Text(l("إدخال رمز لغة أخرى", "Enter another language tag"))
                            }
                        }
                    }
                }
            } else Column(Modifier.fillMaxWidth().heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)) {
                input?.let { Text(it.name, style = MaterialTheme.typography.titleSmall) }
                OutlinedButton(enabled = stage == null && !loading, onClick = { pickInput.launch(arrayOf("*/*")) }) {
                    Text(l("اختيار ملف SRT", "Choose an SRT file"))
                }
                OutlinedButton(enabled = stage == null && !loading, onClick = { search = ""; choosingLanguage = true }) {
                    Text(l("اللغة: ", "Language: ") + if (customLanguage) l("أخرى", "Other") else if (isAr) target.labelAr else target.labelEn)
                }
                if (customLanguage) {
                    OutlinedTextField(customName, { customName = it.take(60) }, singleLine = true, enabled = stage == null,
                        label = { Text(l("الاسم الإنجليزي (اختياري)", "English name (optional)")) })
                    OutlinedTextField(customNameAr, { customNameAr = it.take(60) }, singleLine = true, enabled = stage == null,
                        label = { Text(l("الاسم العربي (اختياري)", "Arabic name (optional)")) })
                    OutlinedTextField(customCode, { customCode = it.take(35) }, singleLine = true, enabled = stage == null,
                        label = { Text(l("رمز اللغة", "Language tag")) }, placeholder = { Text("pt-BR") })
                    OutlinedTextField(customCountry, { customCountry = it.take(2) }, singleLine = true, enabled = stage == null,
                        label = { Text(l("رمز دولة العَلَم (اختياري)", "Flag country code (optional)")) }, placeholder = { Text("FR") })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = allowFallback, onCheckedChange = { allowFallback = it }, enabled = stage == null)
                    Text(l("استخدم مزوداً آخر من إعداداتك إذا فشل الأول.", "Try another provider from your settings if the first fails."))
                }
                val running = stage
                if (running != null) {
                    LinearProgressIndicator(progress = { running.first.toFloat() / running.second }, modifier = Modifier.fillMaxWidth())
                    Text(l("${running.first} من ${running.second} مقطع نصي", "${running.first} of ${running.second} text fragments"))
                }
                result?.let {
                    if (it.usedFallback) Text(l("اكتملت الترجمة باستخدام مزود بديل.", "Translation completed with a fallback provider."))
                    SelectionContainer {
                        Text(it.content.take(2500), Modifier.fillMaxWidth().heightIn(max = 165.dp).verticalScroll(rememberScrollState()),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
                message?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            if (!choosingLanguage && stage == null) {
                if (result != null && !loading) TextButton(onClick = {
                    val basename = input?.name.orEmpty().substringBeforeLast('.').ifBlank { "subtitles" }
                    saveOutput.launch("$basename-$outputCode.srt")
                }) { Text(l("حفظ SRT", "Save SRT")) }
                else TextButton(enabled = input != null && !loading, onClick = ::start) { Text(l("ترجمة", "Translate")) }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                if (choosingLanguage) choosingLanguage = false
                else if (stage != null) cancel()
                else onClose()
            }) { Text(if (stage != null) l("إلغاء الترجمة", "Cancel translation") else l("إغلاق", "Close")) }
        }
    )
}

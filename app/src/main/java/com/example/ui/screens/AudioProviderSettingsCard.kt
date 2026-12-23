package com.example.ui.screens

import com.example.ui.components.common.BayanCard
import com.example.ui.components.common.BayanIconTile
import com.example.ui.components.common.BayanPrimaryButton
import com.example.ui.components.common.BayanTextButton
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.password
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.ui.TranscriptionUiState
import com.example.ui.AppStrings.pick

private data class AudioLanguageOption(val code: String?, val ar: String, val en: String)

@Composable
fun AudioProviderSettingsCard(
    isAr: Boolean,
    state: TranscriptionUiState,
    onSaveApiKey: (String) -> Unit,
    onTestApiKey: (String) -> Unit,
    onDeleteApiKey: () -> Unit,
    onSetLanguage: (String?) -> Unit,
    onSetSmartFormat: (Boolean) -> Unit,
    onSetPunctuate: (Boolean) -> Unit,
    onSetParagraphs: (Boolean) -> Unit,
    onOpenTranscription: () -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    var apiKey by rememberSaveable { mutableStateOf("") }
    var revealKey by rememberSaveable { mutableStateOf(false) }
    val latestMessage = state.apiKeyTestMessage
    val keyVerified = latestMessage?.equals("Deepgram API key is valid.", ignoreCase = true) == true
    val messageSucceeded = keyVerified || latestMessage?.contains("saved securely", ignoreCase = true) == true || latestMessage?.contains("deleted", ignoreCase = true) == true
    val statusFailed = latestMessage != null && !messageSucceeded
    val keyStatus = when {
        statusFailed -> pick(isAr, "تعذّر التحقق من المفتاح", "Key check failed")
        keyVerified -> pick(isAr, "المفتاح متصل", "Key connected")
        state.hasSavedApiKey -> pick(isAr, "المفتاح محفوظ", "Key saved")
        else -> pick(isAr, "أضف مفتاح Deepgram", "Add a Deepgram key")
    }
    val statusBackground = when {
        statusFailed -> MaterialTheme.colorScheme.errorContainer
        keyVerified -> MaterialTheme.colorScheme.primaryContainer
        state.hasSavedApiKey -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.surface
    }
    val statusForeground = when {
        statusFailed -> MaterialTheme.colorScheme.onErrorContainer
        keyVerified -> MaterialTheme.colorScheme.onPrimaryContainer
        state.hasSavedApiKey -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    BayanCard(modifier = modifier.fillMaxWidth().animateContentSize()) {
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }.padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                BayanIconTile(
                    icon = Icons.Rounded.Mic,
                    contentDescription = null,
                    size = 44.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(pick(isAr, "المزود الصوتي", "Audio provider"), fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleMedium)
                    Text("Deepgram · nova-3", color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
                Surface(shape = RoundedCornerShape(50), color = statusBackground) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        if (keyVerified) Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = statusForeground, modifier = Modifier.size(16.dp))
                        else Icon(Icons.Rounded.Lock, contentDescription = null, tint = statusForeground, modifier = Modifier.size(16.dp))
                        Text(keyStatus, color = statusForeground, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
                    }
                }
                Icon(if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown, contentDescription = null)
            }

            if (expanded) {
                Text(
                    pick(isAr, "يُشفّر المفتاح محلياً ولا يظهر بعد حفظه.", "The key is encrypted locally and is not shown after saving."),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    modifier = Modifier.fillMaxWidth().semantics { password() }.testTag("audio_api_key_input"),
                    singleLine = true,
                    label = { Text(pick(isAr, "مفتاح Deepgram API", "Deepgram API key")) },
                    placeholder = { Text(if (state.hasSavedApiKey) pick(isAr, "أدخل مفتاحاً جديداً لتغييره", "Enter a new key to replace it") else "dg_…") },
                    visualTransformation = if (revealKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { revealKey = !revealKey }) {
                            Icon(
                                if (revealKey) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = pick(isAr, "إظهار أو إخفاء المفتاح", "Show or hide key")
                            )
                        }
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BayanPrimaryButton(
                        text = pick(isAr, if (state.isSavingApiKey) "جارٍ الحفظ…" else "حفظ", if (state.isSavingApiKey) "Saving…" else "Save"),
                        onClick = { onSaveApiKey(apiKey.trim()); apiKey = "" },
                        enabled = apiKey.isNotBlank() && !state.isSavingApiKey,
                        modifier = Modifier.weight(1f)
                    )
                    BayanTextButton(
                        text = pick(isAr, if (state.isTestingApiKey) "جارٍ الاختبار…" else "اختبار المفتاح", if (state.isTestingApiKey) "Testing…" else "Test key"),
                        onClick = { onTestApiKey(apiKey.trim()) },
                        enabled = !state.isTestingApiKey && (apiKey.isNotBlank() || state.hasSavedApiKey),
                        modifier = Modifier.weight(1f)
                    )
                    if (state.hasSavedApiKey) {
                        IconButton(onClick = onDeleteApiKey) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = pick(isAr, "حذف المفتاح المحفوظ", "Delete saved key"), tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
                state.apiKeyTestMessage?.let { message ->
                    val succeeded = message.equals("Deepgram API key is valid.", ignoreCase = true) ||
                        message.contains("saved securely", ignoreCase = true) || message.contains("deleted", ignoreCase = true)
                    Text(
                        localizedTranscriptionMessage(message, isAr),
                        color = if (succeeded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                AudioLanguageFormattingOptions(isAr, state, onSetLanguage, onSetSmartFormat, onSetPunctuate, onSetParagraphs)
                Button(onClick = onOpenTranscription, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.Mic, contentDescription = null)
                    androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
                    Text(pick(isAr, "فتح شاشة التفريغ الصوتي", "Open transcription"))
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Text(
                        pick(isAr, "يُرفع الملف إلى Deepgram فقط عند بدء التفريغ.", "Media is uploaded to Deepgram only when transcription starts."),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
    }
}

@Composable
internal fun AudioLanguageFormattingOptions(
    isAr: Boolean, state: TranscriptionUiState, onSetLanguage: (String?) -> Unit,
    onSetSmartFormat: (Boolean) -> Unit, onSetPunctuate: (Boolean) -> Unit, onSetParagraphs: (Boolean) -> Unit
) {
    var languageMenu by remember { mutableStateOf(false) }
    val languages = remember { listOf(
        AudioLanguageOption(null, "تلقائي", "Automatic"), AudioLanguageOption("ar", "العربية", "Arabic"),
        AudioLanguageOption("en", "الإنجليزية", "English"), AudioLanguageOption("fr", "الفرنسية", "French"),
        AudioLanguageOption("es", "الإسبانية", "Spanish"), AudioLanguageOption("de", "الألمانية", "German"),
        AudioLanguageOption("it", "الإيطالية", "Italian"), AudioLanguageOption("pt", "البرتغالية", "Portuguese"),
        AudioLanguageOption("tr", "التركية", "Turkish"), AudioLanguageOption("hi", "الهندية", "Hindi"),
        AudioLanguageOption("ja", "اليابانية", "Japanese"), AudioLanguageOption("zh", "الصينية", "Chinese")
    ) }
    val selected = languages.firstOrNull { it.code == state.selectedLanguageCode } ?: languages.first()
    Column {
        Text(pick(isAr, "اللغة والتنسيق", "Language & formatting"), fontWeight = FontWeight.SemiBold,
            style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(pick(isAr, "لغة التفريغ", "Transcription language"), modifier = Modifier.weight(1f))
            androidx.compose.foundation.layout.Box {
                TextButton(onClick = { languageMenu = true }, modifier = Modifier.testTag("transcription_language")) {
                    Text(pick(isAr, selected.ar, selected.en))
                    Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null)
                }
                DropdownMenu(expanded = languageMenu, onDismissRequest = { languageMenu = false }) {
                    languages.forEach { option ->
                        DropdownMenuItem(text = { Text(pick(isAr, option.ar, option.en)) },
                            onClick = { onSetLanguage(option.code); languageMenu = false })
                    }
                }
            }
        }
        Text(pick(isAr, "اختر اللغة أو دع المزوّد يتعرف عليها تلقائيًا.", "Choose a language or let the provider detect it automatically."),
            color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        FormatOption(isAr, "تنسيق ذكي", "Smart formatting", state.smartFormatEnabled, "transcription_smart_format", onSetSmartFormat)
        FormatOption(isAr, "علامات الترقيم", "Punctuation", state.punctuateEnabled, "transcription_punctuation", onSetPunctuate)
        FormatOption(isAr, "تقسيم الفقرات", "Paragraphs", state.paragraphsEnabled, "transcription_paragraphs", onSetParagraphs)
    }
}

@Composable
private fun FormatOption(isAr: Boolean, ar: String, en: String, checked: Boolean, tag: String, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onChecked(!checked) },
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(checked = checked, onCheckedChange = onChecked, modifier = Modifier.testTag(tag))
        Text(pick(isAr, ar, en), style = MaterialTheme.typography.bodyMedium)
    }
}

internal fun localizedTranscriptionMessage(message: String, isAr: Boolean): String {
    if (!isAr) return message
    return when {
        message.contains("saved securely", ignoreCase = true) -> "تم حفظ مفتاح Deepgram مشفّراً على الجهاز."
        message.contains("is valid", ignoreCase = true) -> "مفتاح Deepgram صالح ويمكن استخدامه."
        message.contains("deleted", ignoreCase = true) -> "تم حذف المفتاح المحفوظ."
        message.contains("rejected this API key", ignoreCase = true) -> "رفض Deepgram المفتاح؛ تحقق من صلاحيته والأذونات."
        message.contains("key test failed", ignoreCase = true) -> "تعذّر اختبار المفتاح. تحقق من الاتصال ثم أعد المحاولة."
        message.contains("Unable to test API key", ignoreCase = true) -> "تعذّر اختبار المفتاح."
        message.contains("Enter a Deepgram API key", ignoreCase = true) || message.contains("Save a Deepgram API key first", ignoreCase = true) -> "أدخل مفتاح Deepgram واحفظه أولاً من إعدادات المزود."
        message.contains("Select an audio or video file", ignoreCase = true) -> "اختر ملفاً صوتياً أو مرئياً أولاً."
        message.contains("Secure API key storage is unavailable", ignoreCase = true) || message.contains("Unable to unlock the saved API key", ignoreCase = true) -> "تعذّر الوصول إلى التخزين المشفّر للمفتاح على هذا الجهاز. أعد إدخال المفتاح وحفظه."
        message.contains("Deepgram transcription failed", ignoreCase = true) -> "فشل التفريغ عبر Deepgram. تحقق من نوع الملف والاتصال والمفتاح."
        message.contains("Deepgram returned no transcript", ignoreCase = true) -> "لم يُرجع الملف نصاً قابلاً للتفريغ."
        message.contains("Deepgram returned an unreadable response", ignoreCase = true) -> "تعذّرت قراءة استجابة Deepgram. أعد المحاولة."
        message.contains("Unable to open the selected media file", ignoreCase = true) -> "تعذّر فتح الملف المحدد. اختر الملف مجدداً."
        else -> "تعذّر إتمام العملية: $message"
    }
}

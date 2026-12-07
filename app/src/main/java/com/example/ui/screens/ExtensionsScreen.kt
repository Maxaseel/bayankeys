package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppStrings.pick
import com.example.ui.TranscriptionUiState

private data class ExtensionCard(
    val icon: ImageVector,
    val ar: String,
    val en: String,
    val onClick: () -> Unit,
    val opensAudioSettings: Boolean = false
)

@Composable
fun ExtensionsScreen(
    isAr: Boolean,
    onOpenAiSettings: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenClipboard: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenPasswords: () -> Unit,
    onOpenBots: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenTranscription: () -> Unit,
    transcriptionState: TranscriptionUiState,
    onSaveAudioApiKey: (String) -> Unit,
    onTestAudioApiKey: (String) -> Unit,
    onDeleteAudioApiKey: () -> Unit,
    onSetAudioLanguage: (String?) -> Unit,
    onSetAudioSmartFormat: (Boolean) -> Unit,
    onSetAudioPunctuate: (Boolean) -> Unit,
    onSetAudioParagraphs: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAudioSettings by rememberSaveable { mutableStateOf(false) }
    val cards = listOf(
        ExtensionCard(Icons.Rounded.Settings, "الإعدادات والذكاء", "Settings & AI", onOpenAiSettings),
        ExtensionCard(Icons.Rounded.Palette, "المظهر واللوحة", "Appearance & Keyboard", onOpenTheme),
        ExtensionCard(Icons.Rounded.ContentPaste, "الحافظة والقاموس", "Clipboard & Dictionary", onOpenClipboard),
        ExtensionCard(Icons.Rounded.CloudUpload, "النسخ الاحتياطي", "Backup & Restore", onOpenBackup),
        ExtensionCard(Icons.Rounded.Lock, "مدير كلمات المرور", "Password Manager", onOpenPasswords),
        ExtensionCard(Icons.Rounded.SmartToy, "المساعد والروبوتات", "Bots & Assistant", onOpenBots),
        ExtensionCard(Icons.Rounded.Mic, "التفريغ الصوتي", "Audio Transcription", { showAudioSettings = !showAudioSettings }, opensAudioSettings = true),
        ExtensionCard(Icons.Rounded.Info, "حول بيان", "About Bayan", onOpenAbout)
    )
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                pick(isAr, "الإعدادات والملحقات", "Settings & Extensions"),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                pick(isAr, "كل أدوات التطبيق في مكان واحد", "All app tools in one place"),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp
            )
        }
        cards.chunked(2).forEach { rowCards ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowCards.forEach { card ->
                    Surface(
                        onClick = card.onClick,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        tonalElevation = 2.dp,
                        modifier = Modifier.weight(1f).heightIn(min = 94.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(card.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                pick(isAr, card.ar, card.en),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                maxLines = 2
                            )
                            if (card.opensAudioSettings) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(pick(isAr, "إعدادات المزود", "Provider settings"), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                                    Icon(
                                        if (showAudioSettings) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                if (rowCards.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
            if (showAudioSettings && rowCards.any { it.opensAudioSettings }) {
                AudioProviderSettingsCard(
                    isAr = isAr,
                    state = transcriptionState,
                    onSaveApiKey = onSaveAudioApiKey,
                    onTestApiKey = onTestAudioApiKey,
                    onDeleteApiKey = onDeleteAudioApiKey,
                    onSetLanguage = onSetAudioLanguage,
                    onSetSmartFormat = onSetAudioSmartFormat,
                    onSetPunctuate = onSetAudioPunctuate,
                    onSetParagraphs = onSetAudioParagraphs,
                    onOpenTranscription = onOpenTranscription
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
    }
}

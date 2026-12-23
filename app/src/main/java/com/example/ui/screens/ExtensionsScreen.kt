package com.example.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.UserKeyboardTheme
import com.example.ui.AppStrings.pick
import com.example.ui.TranscriptionUiState
import com.example.ui.components.common.BayanIconTile
import com.example.ui.components.common.BayanSectionHeader
import com.example.ui.theme.BayanDimens
import com.example.ui.theme.BayanShapes

private data class ExtensionCard(
    val icon: ImageVector,
    val ar: String,
    val en: String,
    val onClick: () -> Unit,
    val descriptionAr: String,
    val descriptionEn: String,
    val opensAudioSettings: Boolean = false
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExtensionsScreen(
    isAr: Boolean,
    onOpenAiSettings: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenThemeSection: (String) -> Unit = {},
    onOpenSetting: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    userThemes: List<UserKeyboardTheme> = emptyList(),
    keyboardProfiles: List<String> = emptyList(),
    onOpenAppAppearance: () -> Unit,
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
    onOpenNotes: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showAudioSettings by rememberSaveable { mutableStateOf(false) }
    val audioAnchor = remember { BringIntoViewRequester() }
    val listState = rememberLazyListState()
    var search by rememberSaveable { mutableStateOf("") }
    val cards = listOf(
        ExtensionCard(Icons.Outlined.Settings, "الإعدادات والذكاء", "Settings & AI", onOpenAiSettings, "إدارة مزوّدي الذكاء", "Manage AI providers"),
        ExtensionCard(Icons.Outlined.Palette, "المظهر واللوحة", "Appearance & Keyboard", onOpenTheme, "خصّص لوحة المفاتيح", "Customize the keyboard"),
        ExtensionCard(Icons.Outlined.Palette, "مظهر التطبيق", "App appearance", onOpenAppAppearance, "اختر ألوان التطبيق وخطه", "Choose app colors and font"),
        ExtensionCard(Icons.Outlined.ContentPaste, "الحافظة والقاموس", "Clipboard & Dictionary", onOpenClipboard, "إدارة النصوص والكلمات المحفوظة", "Manage saved text and words"),
        ExtensionCard(Icons.Outlined.CloudUpload, "النسخ الاحتياطي", "Backup & Restore", onOpenBackup, "احفظ إعداداتك واستعدها", "Save and restore settings"),
        ExtensionCard(Icons.Outlined.Lock, "مدير كلمات المرور", "Password Manager", onOpenPasswords, "احفظ حساباتك", "Save your accounts"),
        ExtensionCard(Icons.Outlined.SmartToy, "المساعد والروبوتات", "Bots & Assistant", onOpenBots, "أنشئ أدواتك المخصصة", "Create your own assistants"),
        ExtensionCard(Icons.Outlined.Mic, "التفريغ الصوتي", "Audio Transcription", { showAudioSettings = !showAudioSettings }, "إعداد تحويل الصوت إلى نص", "Set up audio transcription", opensAudioSettings = true),
        ExtensionCard(Icons.Outlined.Info, "حول بيان", "About Bayan", onOpenAbout, "معلومات التطبيق", "App information"),
        ExtensionCard(Icons.Outlined.NoteAlt, "ملاحظاتي", "Notes", onOpenNotes, "احفظ ملاحظاتك ونظّمها", "Save and organize your notes")
    )
    val groups = listOf(
        Triple("الذكاء والصوت", "AI & audio", listOf(cards[0], cards[6], cards[7])),
        Triple("المظهر", "Appearance", listOf(cards[1], cards[2])),
        Triple("البيانات والخصوصية", "Data & privacy", listOf(cards[3], cards[9], cards[5], cards[4])),
        Triple("عن التطبيق", "About", listOf(cards[8]))
    )
    val results = remember(search, userThemes, keyboardProfiles) {
        searchSettings(search, userThemes, keyboardProfiles)
    }
    LaunchedEffect(showAudioSettings, search) {
        if (showAudioSettings && search.isBlank()) {
            var index = 2
            var audioIndex = -1
            for ((_, _, groupCards) in groups) {
                index++ // section heading
                for (row in groupCards.chunked(2)) {
                    index++
                    if (row.any { it.opensAudioSettings }) { audioIndex = index; break }
                }
                if (audioIndex >= 0) break
            }
            if (audioIndex >= 0) {
                listState.scrollToItem(audioIndex)
                withFrameNanos { }
                audioAnchor.bringIntoView()
            }
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().testTag("settings_search_list"),
        state = listState,
        contentPadding = PaddingValues(horizontal = BayanDimens.spacingMd, vertical = BayanDimens.spacingMd),
        verticalArrangement = Arrangement.spacedBy(BayanDimens.spacingMd)
    ) {
        item {
            BayanSectionHeader(
                title = pick(isAr, "الإعدادات والملحقات", "Settings & Extensions"),
                subtitle = pick(isAr, "كل أدوات التطبيق في مكان واحد", "All app tools in one place")
            )
        }
        stickyHeader {
            Surface(color = MaterialTheme.colorScheme.background) {
                OutlinedTextField(search, { search = it }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text(pick(isAr, "ابحث في الإعدادات", "Search settings")) })
            }
        }
        if (search.isNotBlank()) {
            if (results.isEmpty()) item { Text(pick(isAr, "لم يُعثر على إعداد مطابق", "No matching settings")) }
            items(results, key = { it.id }) { entry ->
                val scheme = MaterialTheme.colorScheme
                val highlightColor = settingsMatchColor(
                    scheme.primary, scheme.onSurface, scheme.surfaceContainerLow.compositeOver(scheme.background)
                )
                Surface(
                    onClick = {
                        if (entry.destination == SettingsDestination.AUDIO) {
                            showAudioSettings = true
                            search = ""
                        } else {
                            onOpenSetting(entry.destination.name, entry.section, entry.group, entry.target)
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("settings_result_${entry.id}"),
                    shape = BayanShapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = androidx.compose.foundation.BorderStroke(BayanDimens.borderThin, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(Modifier.padding(BayanDimens.cardPadding)) {
                        Text(
                            highlightSettingsMatches(if (isAr) entry.titleAr else entry.titleEn, search, highlightColor),
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            highlightSettingsMatches(entry.destination.label(isAr, entry.section), search, highlightColor),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        } else {
        groups.forEach { (titleAr, titleEn, groupCards) ->
        item {
            Text(pick(isAr, titleAr, titleEn), style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        }
        groupCards.chunked(2).forEach { rowCards ->
            item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(BayanDimens.spacingMd)) {
                rowCards.forEach { card ->
                    Surface(
                        onClick = card.onClick,
                        shape = BayanShapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = androidx.compose.foundation.BorderStroke(BayanDimens.borderThin, MaterialTheme.colorScheme.outlineVariant),
                        tonalElevation = BayanDimens.cardElevation,
                        modifier = Modifier.weight(1f).heightIn(min = BayanDimens.touchTarget * 2 + BayanDimens.spacingSm)
                            .testTag("extension_card_${card.en}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(BayanDimens.cardPaddingCompact),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(BayanDimens.spacingSm)
                        ) {
                            BayanIconTile(
                                icon = card.icon,
                                contentDescription = null,
                                size = BayanDimens.iconTileSmall,
                                modifier = Modifier.testTag("extension_icon_${card.en}")
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(BayanDimens.spacingXs)) {
                                Text(
                                    pick(isAr, card.ar, card.en),
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(pick(isAr, card.descriptionAr, card.descriptionEn),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodySmall)
                                if (card.opensAudioSettings) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(pick(isAr, "إعدادات المزود", "Provider settings"), color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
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
                }
                if (rowCards.size == 1) Spacer(modifier = Modifier.weight(1f))
            }
            }
            if (showAudioSettings && rowCards.any { it.opensAudioSettings }) {
                item {
                AudioProviderSettingsCard(
                    modifier = Modifier.bringIntoViewRequester(audioAnchor),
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
        }
        }
        }
        item { Spacer(modifier = Modifier.height(BayanDimens.spacingMd)) }
    }
}

private fun SettingsDestination.label(isAr: Boolean, section: String): String = when (this) {
    SettingsDestination.THEME -> when (section) {
        "APPEARANCE" -> pick(isAr, "المظهر واللوحة ← المظهر", "Appearance & Keyboard → Appearance")
        "KEYBOARD" -> pick(isAr, "المظهر واللوحة ← اللوحة", "Appearance & Keyboard → Keyboard")
        "TOOLBAR" -> pick(isAr, "المظهر واللوحة ← الشريط", "Appearance & Keyboard → Toolbar")
        else -> pick(isAr, "المظهر واللوحة ← موضوعاتي", "Appearance & Keyboard → My themes")
    }
    SettingsDestination.AI -> pick(isAr, "الإعدادات والذكاء", "Settings & AI")
    SettingsDestination.APP_APPEARANCE -> pick(isAr, "مظهر التطبيق", "App appearance")
    SettingsDestination.AUDIO -> pick(isAr, "إعدادات التفريغ الصوتي", "Audio transcription settings")
    SettingsDestination.CHAT -> pick(isAr, "إعدادات الدردشة", "Chat settings")
    SettingsDestination.CLIPBOARD -> pick(isAr, "الحافظة والقاموس", "Clipboard & Dictionary")
    SettingsDestination.BACKUP -> pick(isAr, "النسخ الاحتياطي", "Backup")
    SettingsDestination.PASSWORDS -> pick(isAr, "مدير كلمات المرور", "Password manager")
    SettingsDestination.NOTES -> pick(isAr, "ملاحظاتي", "Notes")
    SettingsDestination.BOTS -> pick(isAr, "المساعد والروبوتات", "Bots & Assistant")
    SettingsDestination.ABOUT -> pick(isAr, "حول بيان", "About Bayan")
}

// Keep the accent readable on the result surface, including custom themes.
internal fun settingsMatchColor(accent: Color, onSurface: Color, surface: Color): Color {
    val background = surface.luminance()
    fun contrast(color: Color): Float {
        val foreground = color.compositeOver(surface).luminance()
        return (maxOf(foreground, background) + 0.05f) / (minOf(foreground, background) + 0.05f)
    }
    return (0..10).asSequence().map { lerp(accent, onSurface, it / 10f) }
        .firstOrNull { contrast(it) >= 4.5f } ?: onSurface
}

package com.example.ime

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.NoteEntity
import com.example.data.local.NoteFolderEntity
import com.example.data.model.*
import com.example.ui.AppStrings.pick
import com.example.ui.theme.readableColor

enum class KeyboardDestination { SETTINGS, THEMES, HEIGHT, LANGUAGE, DICTIONARY, NOTES, NEW_NOTE }

@Composable
private fun KeyboardPanelHeader(title: String, isAr: Boolean, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        Text(title, Modifier.padding(horizontal = 96.dp), style = MaterialTheme.typography.titleSmall,
            maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, pick(isAr, "رجوع", "Back"))
        }
        Row(Modifier.align(Alignment.CenterEnd), content = actions)
    }
}

private data class SettingsShortcut(val label: String, val icon: ImageVector, val checked: Boolean? = null, val action: () -> Unit)

@Composable
internal fun KeyboardSettingsGrid(
    isAr: Boolean, height: Dp, size: KeyboardSizeConfig, theme: KeyboardThemeConfig,
    onClose: () -> Unit, onPanel: (KeyboardPanel) -> Unit, onOpen: (KeyboardDestination) -> Unit,
    onCustomize: () -> Unit, onUpdateSize: ((KeyboardSizeConfig) -> KeyboardSizeConfig) -> Unit,
    onToggleBorders: () -> Unit, onSearchClipboard: () -> Unit, onVoice: () -> Unit, onApp: () -> Unit
) {
    val shortcuts = listOf(
        SettingsShortcut(pick(isAr, "تكبير الحروف تلقائيًا", "Auto capitalization"), Icons.Rounded.TextFields, size.autoCapitalize) { onUpdateSize { it.copy(autoCapitalize = !it.autoCapitalize) } },
        SettingsShortcut(pick(isAr, "اهتزاز", "Vibration"), Icons.Rounded.Vibration, size.hapticFeedback) { onUpdateSize { it.copy(hapticFeedback = !it.hapticFeedback) } },
        SettingsShortcut(pick(isAr, "كلمات المرور", "Passwords"), Icons.Rounded.Lock) { onPanel(KeyboardPanel.PASSWORDS) },
        SettingsShortcut(pick(isAr, "الصف الرقمي", "Number row"), Icons.Rounded.Pin, size.showNumberRow) { onUpdateSize { it.copy(showNumberRow = !it.showNumberRow) } },
        SettingsShortcut(pick(isAr, "حدود المفاتيح", "Key borders"), Icons.Rounded.BorderAll, theme.showKeyBorders, onToggleBorders),
        SettingsShortcut(pick(isAr, "الاقتراحات", "Suggestions"), Icons.Rounded.Lightbulb, size.showSuggestions) { onUpdateSize { it.copy(showSuggestions = !it.showSuggestions) } },
        SettingsShortcut(pick(isAr, "الكتابة بالسحب", "Glide typing"), Icons.Rounded.Edit, size.glideTyping) { onUpdateSize { it.copy(glideTyping = !it.glideTyping) } },
        SettingsShortcut(pick(isAr, "البحث في الحافظة", "Search clipboard"), Icons.Rounded.Search, action = onSearchClipboard),
        SettingsShortcut(pick(isAr, "التصحيح التلقائي", "Auto correct"), Icons.Rounded.Spellcheck, size.autoCorrectEnabled) { onUpdateSize { it.copy(autoCorrectEnabled = !it.autoCorrectEnabled) } },
        SettingsShortcut(pick(isAr, "لوحة مقسمة", "Split keyboard"), Icons.Rounded.ViewColumn, size.splitKeyboard) { onUpdateSize { it.copy(splitKeyboard = !it.splitKeyboard) } },
        SettingsShortcut(pick(isAr, "ارتفاع اللوحة", "Keyboard height"), Icons.Rounded.Height) { onOpen(KeyboardDestination.HEIGHT) },
        SettingsShortcut(pick(isAr, "لغة اللوحة", "Keyboard language"), Icons.Rounded.Language) { onOpen(KeyboardDestination.LANGUAGE) },
        SettingsShortcut(pick(isAr, "الحافظة", "Clipboard"), Icons.Rounded.ContentPaste) { onPanel(KeyboardPanel.CLIPBOARD) },
        SettingsShortcut(pick(isAr, "الثيمات", "Themes"), Icons.Rounded.Palette) { onPanel(KeyboardPanel.THEMES) },
        SettingsShortcut(pick(isAr, "الملاحظات", "Notes"), Icons.Rounded.NoteAlt) { onPanel(KeyboardPanel.NOTES) },
        SettingsShortcut(pick(isAr, "القاموس", "Dictionary"), Icons.Rounded.MenuBook) { onOpen(KeyboardDestination.DICTIONARY) },
        SettingsShortcut(pick(isAr, "الرموز التعبيرية", "Emoji"), Icons.Rounded.EmojiEmotions) { onPanel(KeyboardPanel.EMOJI) },
        SettingsShortcut(pick(isAr, "زخرفة النص", "Text decoration"), Icons.Rounded.AutoAwesome) { onPanel(KeyboardPanel.TEXT_DECORATION) },
        SettingsShortcut(pick(isAr, "تحرير النص", "Text editing"), Icons.Rounded.Edit) { onPanel(KeyboardPanel.TEXT_EDIT) },
        SettingsShortcut(pick(isAr, "الصوت", "Voice"), Icons.Rounded.Mic, action = onVoice),
        SettingsShortcut(pick(isAr, "افتح التطبيق", "Open app"), Icons.Rounded.OpenInNew, action = onApp)
    )
    val colors = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().height(height).background(colors.surface).testTag("keyboard_settings_grid")) {
        KeyboardPanelHeader(pick(isAr, "إعدادات لوحة المفاتيح", "Keyboard settings"), isAr, onClose) {
            IconButton(onClick = { onOpen(KeyboardDestination.SETTINGS) }) { Icon(Icons.Rounded.Settings, pick(isAr, "الإعدادات الكاملة", "Full settings")) }
            IconButton(onClick = onCustomize) { Icon(Icons.Rounded.DashboardCustomize, pick(isAr, "تخصيص الشريط", "Customize toolbar")) }
        }
        LazyColumn(modifier = Modifier.testTag("keyboard_settings_shortcuts"), contentPadding = PaddingValues(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items(shortcuts.chunked(4)) { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { item ->
                        val color = if (item.checked == false) colors.surfaceVariant else colors.primaryContainer
                        val tint = if (item.checked == false) colors.onSurfaceVariant else readableColor(colors.primary, color, colors.surface)
                        Column(Modifier.weight(1f)
                            .then(if (item.checked == null) Modifier.clickable(role = Role.Button, onClick = item.action)
                            else Modifier.selectable(item.checked, role = Role.Checkbox, onClick = item.action))
                            .padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(shape = CircleShape, color = color) {
                                Box(Modifier.size(42.dp), contentAlignment = Alignment.Center) {
                                    Icon(item.icon, null, tint = tint, modifier = Modifier.size(23.dp))
                                }
                            }
                            Text(item.label, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun KeyboardNotesPanel(
    isAr: Boolean, height: Dp, notes: List<NoteEntity>?, folders: List<NoteFolderEntity>,
    onBack: () -> Unit, onClose: () -> Unit, onManage: () -> Unit, onAdd: () -> Unit, onInsert: (String) -> Unit
) {
    var folder by rememberSaveable { mutableStateOf<Long?>(null) }
    val selected = folder?.takeIf { id -> folders.any { it.id == id } }
    val clipboard = LocalClipboardManager.current
    val colors = MaterialTheme.colorScheme
    val visible = notes.orEmpty().filter { selected == null || it.folderId == selected }
    Column(Modifier.fillMaxWidth().height(height).background(colors.surface).testTag("keyboard_notes")) {
        KeyboardPanelHeader(pick(isAr, "الملاحظات", "Notes"), isAr, onBack) {
            IconButton(onClick = onManage) { Icon(Icons.Rounded.NoteAlt, pick(isAr, "فتح الملاحظات في بيان", "Open notes in Bayan")) }
            IconButton(onClick = onAdd) { Icon(Icons.Rounded.Add, pick(isAr, "ملاحظة جديدة", "New note")) }
        }
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { FilterChip(selected == null, { folder = null }, { Text(pick(isAr, "الكل", "All")) }) }
            items(folders, key = { it.id }) { entry ->
                FilterChip(selected == entry.id, { folder = entry.id }, { Text(entry.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.widthIn(max = 150.dp))
            }
        }
        if (notes == null) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        else if (visible.isEmpty()) Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(8.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(pick(isAr, "لا توجد ملاحظات هنا", "No notes here"))
            Button(onClick = onClose) { Text(pick(isAr, "العودة إلى لوحة المفاتيح", "Back to keyboard")) }
        }
        else LazyColumn(contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(visible, key = { it.id }) { note ->
                val text = note.content.ifBlank { note.title }
                Surface(color = colors.surfaceContainerHigh, shape = MaterialTheme.shapes.medium) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).clickable(
                            onClickLabel = pick(isAr, "إدراج الملاحظة", "Insert note"), onClick = { onInsert(text) }
                        ).padding(10.dp)) {
                            Text(note.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (note.content.isNotBlank()) Text(note.content, style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        IconButton(onClick = { clipboard.setText(AnnotatedString(text)) }) {
                            Icon(Icons.Rounded.ContentCopy, pick(isAr, "نسخ الملاحظة", "Copy note"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun KeyboardThemesPanel(
    isAr: Boolean, height: Dp, theme: KeyboardThemeConfig, saved: List<UserKeyboardTheme>, onBack: () -> Unit,
    onMore: () -> Unit, onPreset: (KeyboardThemePreset) -> Unit, onSaved: (UserKeyboardTheme) -> Unit, onSystem: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val presets = listOf("deep_black", "darkmode_classic_dark", "graphite_gray", "os_premium_white", "royal_ocean", "pearl_white")
        .mapNotNull { id -> KeyboardThemePresets.all.find { it.id == id } }
    Column(Modifier.fillMaxWidth().height(height).background(colors.surface).testTag("keyboard_theme_grid")) {
        KeyboardPanelHeader(pick(isAr, "الثيمات", "Themes"), isAr, onBack)
        LazyColumn(contentPadding = PaddingValues(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                Row(Modifier.fillMaxWidth()) {
                    ThemeSwatch(pick(isAr, "ثيم النظام", "System theme"), colors.surfaceVariant, colors.onSurfaceVariant,
                        theme.themeMode == ThemeMode.SYSTEM, Modifier.weight(1f), onSystem)
                    presets.take(3).forEach { preset ->
                        PresetSwatch(preset, isAr, theme, Modifier.weight(1f)) { onPreset(preset) }
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth()) {
                    presets.drop(3).forEach { preset ->
                        PresetSwatch(preset, isAr, theme, Modifier.weight(1f)) { onPreset(preset) }
                    }
                    ThemeSwatch(pick(isAr, "المزيد", "More"), colors.primaryContainer, colors.onPrimaryContainer,
                        false, Modifier.weight(1f), onMore)
                }
            }
            if (saved.isNotEmpty()) item {
                Text(pick(isAr, "الثيمات المحفوظة", "Saved themes"), style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(saved, key = { it.id }) { entry ->
                        OutlinedButton(onClick = { onSaved(entry) }) { Text(entry.name, maxLines = 1) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetSwatch(preset: KeyboardThemePreset, isAr: Boolean, theme: KeyboardThemeConfig, modifier: Modifier, onClick: () -> Unit) {
    ThemeSwatch(if (isAr) preset.nameAr else preset.nameEn, Color(preset.backgroundArgb), Color(preset.textArgb),
        theme.themeMode in setOf(ThemeMode.DARK, ThemeMode.LIGHT) && theme.presetId == preset.id, modifier, onClick, Color(preset.keyArgb))
}

@Composable
private fun ThemeSwatch(label: String, bg: Color, fg: Color, selected: Boolean, modifier: Modifier, onClick: () -> Unit, key: Color? = null) {
    Column(modifier.selectable(selected, role = Role.RadioButton, onClick = onClick).padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(shape = CircleShape, color = bg, border = BorderStroke(
            if (selected) 3.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        )) {
            Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                if (key == null) Icon(Icons.Rounded.Palette, null, tint = fg)
                else Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    listOf("QWE", "ASD", "ZXC").forEach { letters ->
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            letters.forEach { char ->
                                Box(Modifier.size(12.dp).background(key, RoundedCornerShape(2.dp)), contentAlignment = Alignment.Center) {
                                    Text(char.toString(), color = readableColor(fg, key, bg), style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(label, Modifier.padding(top = 3.dp), style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

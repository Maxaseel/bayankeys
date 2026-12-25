package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.Bolt
import com.example.data.local.ClipboardEntity
import com.example.data.model.GradualPasteConfig
import com.example.data.model.BuiltinBotAction
import com.example.data.model.KeyButtonShape
import com.example.data.model.KeyboardBackgroundMode
import com.example.data.model.KeyboardLanguage
import com.example.data.model.KeyboardFontStyle
import com.example.data.model.ImportedFont
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.KeyboardThemePreset
import com.example.data.model.KeyboardThemePresets
import com.example.data.model.NumberRowStyle
import com.example.data.model.PasswordEntryItem
import com.example.data.model.ThemeMode
import com.example.data.model.ToolbarAction
import com.example.data.model.ToolbarVisibilityConfig
import com.example.data.model.isQuickInputTool
import com.example.data.model.UserKeyboardTheme
import com.example.ime.BayanKeyboardView
import com.example.ime.KeyboardPanel
import com.example.ime.KeyboardUiState
import com.example.ime.CUSTOMIZE_TOOLBAR_ICON_KEY
import com.example.ime.toolbarIconChoices
import com.example.ime.toolbarIconFor
import com.example.ui.AppStrings.pick
import com.example.ui.theme.fontFamilyFor
import com.example.ui.components.GradualPasteSettingsSection
import com.example.ui.components.KeyButtonShapeGrid
import com.example.ui.components.common.BayanSwitchRow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
private fun ThemePresetCard(
    preset: KeyboardThemePreset,
    isAr: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = Color(preset.backgroundArgb),
        border = BorderStroke(
            width = if (selected) 3.dp else 1.dp,
            color = if (selected) Color(preset.accentArgb) else MaterialTheme.colorScheme.outline
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MiniKeyboardPreview(preset)
            Text(
                text = if (isAr) preset.nameAr else preset.nameEn,
                color = Color(preset.textArgb),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MiniKeyboardPreview(preset: KeyboardThemePreset) {
    val letterRows = listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(preset.backgroundArgb))
            .padding(5.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        letterRows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                row.forEach { letter ->
                    val keyColor = if (preset.keyPaletteArgb.isNotEmpty()) {
                        Color(preset.keyPaletteArgb[letter.code % preset.keyPaletteArgb.size])
                    } else {
                        Color(preset.keyArgb)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(17.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(keyColor)
                            .border(0.6.dp, Color(preset.textArgb).copy(alpha = 0.16f), RoundedCornerShape(4.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(letter.toString(), color = Color(preset.textArgb), fontSize = 7.sp, lineHeight = 8.sp)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            listOf("?123", "☺", "space", "↵").forEachIndexed { index, label ->
                val isAction = index != 2
                Box(
                    modifier = Modifier
                        .weight(if (index == 2) 2.6f else 1f)
                        .height(17.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (isAction) Color(preset.specialKeyArgb) else Color(preset.keyArgb)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (index == 3) Color(preset.accentArgb) else Color(preset.textArgb),
                        fontSize = if (index == 2) 6.sp else 7.sp,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private val customColorSwatches: List<Long> = listOf(
    0xFF0B1120, 0xFF1E293B, 0xFF09090B, 0xFF18181B, 0xFF082032, 0xFF1A374D,
    0xFFFFFFFF, 0xFFF4F6FA, 0xFFEAEFF5, 0xFFF2ECE1, 0xFFF9ECEF, 0xFFD8E1EC,
    0xFF10B981, 0xFF0D9488, 0xFF3B82F6, 0xFF6366F1, 0xFF8B5CF6, 0xFFE11D48,
    0xFFF59E0B, 0xFFD97706, 0xFF0F172A, 0xFFF8FAFC, 0xFF334155, 0xFFEC4899
)

private val LocalSettingsSearchGroup = staticCompositionLocalOf<String?> { null }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.revealSearchItem(id: String, target: String?): Modifier {
    if (target != id) return this
    val requester = remember(id) { BringIntoViewRequester() }
    val highlight = MaterialTheme.colorScheme.primary
    LaunchedEffect(id, target) {
        withFrameNanos { }
        withFrameNanos { }
        requester.bringIntoView()
    }
    return this.bringIntoViewRequester(requester)
        .border(2.dp, highlight, RoundedCornerShape(18.dp))
        .testTag("settings_search_target")
}

private enum class ThemeStudioSection { APPEARANCE, KEYBOARD, TOOLBAR, MY_THEMES }

@Composable
private fun ThemeStudioCategoryCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.semantics { this.selected = selected }
    ) {
        Column(modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(title, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ThemeStudioCollapsible(
    id: String,
    title: String,
    isAr: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val searchGroup = LocalSettingsSearchGroup.current
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(id, searchGroup) {
        if (searchGroup == id) {
            withFrameNanos { }
            requester.bringIntoView()
        }
    }
    Column(Modifier.fillMaxWidth().bringIntoViewRequester(requester), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            onClick = onToggle,
            modifier = Modifier.fillMaxWidth().testTag("theme_group_$id").semantics {
                stateDescription = if (expanded) pick(isAr, "مفتوح", "Expanded") else pick(isAr, "مطوي", "Collapsed")
            },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                Icon(
                    if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) pick(isAr, "طي", "Collapse") else pick(isAr, "توسيع", "Expand")
                )
            }
        }
        if (expanded) content()
    }
}

@Composable
private fun AppToolbarIconTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(horizontal = 2.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeStudioScreen(
    isAr: Boolean,
    themeConfig: KeyboardThemeConfig,
    userKeyboardThemes: List<UserKeyboardTheme>,
    initialSection: String = "APPEARANCE",
    initialGroup: String? = null,
    initialItem: String? = null,
    keyboardProfiles: List<String> = emptyList(),
    onSaveProfile: (String) -> Unit = {},
    onApplyProfile: (String) -> Unit = {},
    onDeleteProfile: (String) -> Unit = {},
    sizeConfig: KeyboardSizeConfig,
    toolbarConfig: ToolbarVisibilityConfig,
    builtinBotOrder: List<BuiltinBotAction>,
    builtinBotHidden: Set<BuiltinBotAction>,
    gradualPasteConfig: GradualPasteConfig,
    enabledLanguages: List<KeyboardLanguage>,
    previewState: KeyboardUiState,
    clipboardItems: List<ClipboardEntity>,
    passwordEntries: List<PasswordEntryItem>,
    onSetThemeMode: (ThemeMode) -> Unit,
    onApplyPreset: (KeyboardThemePreset) -> Unit,
    onUpdateKeyboardBackground: (KeyboardBackgroundMode?, Long?, String?) -> Unit,
    onUpdateKeyboardImageOptions: (com.example.data.model.KeyboardImageOptions) -> Unit = {},
    onSaveUserKeyboardTheme: (String, KeyboardThemeConfig) -> Unit,
    onApplyUserKeyboardTheme: (UserKeyboardTheme) -> Unit,
    onDeleteUserKeyboardTheme: (String) -> Unit,
    onUpdateCustomColors: (
        backgroundArgb: Long?,
        keyArgb: Long?,
        specialKeyArgb: Long?,
        accentArgb: Long?,
        textArgb: Long?,
        cornerRadiusDp: Float?,
        showBorders: Boolean?
    ) -> Unit,
    onUpdateSizeConfig: ((KeyboardSizeConfig) -> KeyboardSizeConfig) -> Unit,
    onUpdateToolbarConfig: ((ToolbarVisibilityConfig) -> ToolbarVisibilityConfig) -> Unit,
    onUpdateBuiltinBotOrder: ((List<BuiltinBotAction>) -> List<BuiltinBotAction>) -> Unit,
    onUpdateBuiltinBotHidden: ((Set<BuiltinBotAction>) -> Set<BuiltinBotAction>) -> Unit,
    onSetKeyShape: (KeyButtonShape) -> Unit,
    onSetFontStyle: (KeyboardFontStyle) -> Unit,
    importedFonts: List<ImportedFont> = emptyList(),
    onImportFonts: suspend (List<Uri>) -> com.example.data.model.FontImportSummary = { com.example.data.model.FontImportSummary(0, 0, it.size) },
    onSelectFont: (String) -> Unit = {},
    onDeleteFont: (String) -> Unit = {},
    onUpdateGradualPasteConfig: ((GradualPasteConfig) -> GradualPasteConfig) -> Unit,
    onToggleLanguage: (KeyboardLanguage) -> Unit,
    onPreviewSwitchLanguage: () -> Unit,
    onPreviewShift: () -> Unit,
    onPreviewSymbols: () -> Unit,
    onPreviewPanel: (KeyboardPanel) -> Unit,
    onOpenAppAppearance: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val resolved = themeConfig.resolvePalette(isSystemInDarkTheme())
    var selectedColorTarget by remember { mutableIntStateOf(0) } // 0=bg, 1=key, 2=special, 3=accent, 4=text
    var presetFilter by rememberSaveable(initialItem) { mutableStateOf("all") }
    var selectedSection by rememberSaveable(initialSection) {
        mutableStateOf(ThemeStudioSection.entries.firstOrNull { it.name == initialSection } ?: ThemeStudioSection.APPEARANCE)
    }
    var expandedGroup by rememberSaveable(initialSection, initialGroup, initialItem) { mutableStateOf(initialGroup) }
    var previewExpanded by rememberSaveable { mutableStateOf(false) }
    var choosingToolbarIcon by rememberSaveable { mutableStateOf<String?>(null) }
    var newThemeName by rememberSaveable { mutableStateOf("") }
    var profileName by rememberSaveable { mutableStateOf("") }
    val settingsListState = rememberLazyListState()
    LaunchedEffect(selectedSection) { settingsListState.scrollToItem(0) }
    val context = LocalContext.current
    val fontScope = androidx.compose.runtime.rememberCoroutineScope()
    var fontMessage by remember { mutableStateOf<String?>(null) }
    var fontToDelete by remember { mutableStateOf<ImportedFont?>(null) }
    var fontLoading by remember { mutableStateOf(false) }
    val fontPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty() && !fontLoading) {
            fontLoading = true
            fontMessage = null
            fontScope.launch {
                try {
                    val result = onImportFonts(uris)
                    fontMessage = if (isAr) "أضيف ${result.added}، وتُجاهل ${result.duplicates} مكرر، وتعذر ${result.failed}."
                        else "Added ${result.added}, skipped ${result.duplicates} duplicates, failed ${result.failed}."
                } finally { fontLoading = false }
            }
        }
    }
    fontToDelete?.let { font ->
        AlertDialog(onDismissRequest = { fontToDelete = null },
            title = { Text(pick(isAr, "إزالة الخط؟", "Remove font?")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(font.name)
                    Text(pick(isAr, "سيُستخدم خط كايرو في المظهر والثيمات والملفات التي تستخدم هذا الخط.",
                        "Themes and profiles using this font will use Cairo."), style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { onDeleteFont(font.id); fontToDelete = null }) { Text(pick(isAr, "إزالة", "Remove")) } },
            dismissButton = { TextButton(onClick = { fontToDelete = null }) { Text(pick(isAr, "إلغاء", "Cancel")) } })
    }
    val backgroundImagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            onUpdateKeyboardBackground(KeyboardBackgroundMode.IMAGE, null, uri.toString())
        }
    }

    val activeColorArgb = when (selectedColorTarget) {
        0 -> resolved.background.toArgb().toLong() and 0xFFFFFFFFL
        1 -> resolved.key.toArgb().toLong() and 0xFFFFFFFFL
        2 -> resolved.specialKey.toArgb().toLong() and 0xFFFFFFFFL
        3 -> resolved.accent.toArgb().toLong() and 0xFFFFFFFFL
        4 -> resolved.text.toArgb().toLong() and 0xFFFFFFFFL
        else -> themeConfig.gradientEndArgb
    }

    fun applySelectedColor(argb: Long) {
        if (selectedColorTarget == 5) {
            onUpdateKeyboardBackground(null, argb, null)
        } else {
            applySingleColor(selectedColorTarget, argb, onUpdateCustomColors)
        }
    }

    choosingToolbarIcon?.let { key ->
        val action = ToolbarAction.fromId(key)
        val title = if (action != null) {
            if (isAr) action.labelAr else action.labelEn
        } else pick(isAr, "تخصيص الشريط", "Toolbar customization")
        val selectedIconId = toolbarConfig.iconOverrides[key]?.takeIf { toolbarIconFor(it) != null }
        AlertDialog(
            onDismissRequest = { choosingToolbarIcon = null },
            title = { Text(if (isAr) "أيقونة $title" else "$title icon") },
            text = {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).testTag("app_toolbar_icon_picker")
                ) {
                    item(key = "default") {
                        AppToolbarIconTile(
                            icon = Icons.Rounded.Refresh,
                            label = pick(isAr, "الافتراضي", "Default"), selected = selectedIconId == null,
                            modifier = Modifier.testTag("app_toolbar_icon_default"),
                            onClick = { onUpdateToolbarConfig { it.withIcon(key, null) }; choosingToolbarIcon = null }
                        )
                    }
                    items(toolbarIconChoices, key = { it.id }) { choice ->
                        AppToolbarIconTile(
                            icon = choice.icon, label = if (isAr) choice.labelAr else choice.labelEn,
                            selected = selectedIconId == choice.id,
                            modifier = Modifier.testTag("app_toolbar_icon_choice_${choice.id}"),
                            onClick = { onUpdateToolbarConfig { it.withIcon(key, choice.id) }; choosingToolbarIcon = null }
                        )
                    }
                }
            },
            confirmButton = { TextButton(onClick = { choosingToolbarIcon = null }) { Text(pick(isAr, "إغلاق", "Close")) } }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Pinned Live Interactive Preview
        Surface(
            tonalElevation = 3.dp,
            shadowElevation = 4.dp,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 680.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { previewExpanded = !previewExpanded }.testTag("theme_preview_toggle")
                        .semantics { stateDescription = if (previewExpanded) pick(isAr, "مفتوح", "Expanded") else pick(isAr, "مطوي", "Collapsed") },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = pick(isAr, "معاينة حية للوحة المفاتيح", "Live Keyboard Preview"),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Text(
                        text = "${(sizeConfig.heightScale * 100).roundToInt()}% • ${previewState.activeLanguage.shortBadge}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Icon(if (previewExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = if (previewExpanded) pick(isAr, "طي المعاينة", "Collapse preview") else pick(isAr, "عرض المعاينة", "Expand preview"))
                }
                if (previewExpanded) Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_live_preview")
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                ) {
                    BayanKeyboardView(
                        state = previewState,
                        themeConfig = themeConfig,
                        sizeConfig = sizeConfig,
                        toolbarConfig = toolbarConfig,
                        gradualPasteConfig = gradualPasteConfig,
                        clipboardItems = clipboardItems,
                        passwordEntries = passwordEntries,
                        isPreviewMode = true,
                        onKeyText = {},
                        onBackspace = {},
                        onShiftToggle = onPreviewShift,
                        onSymbolsToggle = { _ -> onPreviewSymbols() },
                        onSwitchLanguage = { onPreviewSwitchLanguage() },
                        onEnter = {},
                        onSuggestionClick = {},
                        onProofreadClick = {},
                        onUpdateToolbarConfig = onUpdateToolbarConfig,
                        onUpdateSizeConfig = onUpdateSizeConfig,
                        onSetKeyShape = onSetKeyShape,
                        onUpdateGradualPasteConfig = onUpdateGradualPasteConfig,
                        onTranslateClick = {},
                        onSelectTranslateTarget = {},
                        onUndoAiClick = {},
                        onPanelChange = onPreviewPanel,
                        onClipboardPaste = {},
                        onClipboardPinToggle = {},
                        onClipboardDelete = {},
                        onOpenSettings = {}
                    )
                }
            }
        }

        Row(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth().align(Alignment.CenterHorizontally)
                .padding(horizontal = 12.dp, vertical = 10.dp).testTag("theme_categories"),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                Triple(ThemeStudioSection.APPEARANCE, pick(isAr, "المظهر", "Appearance"), Icons.Rounded.Palette),
                Triple(ThemeStudioSection.KEYBOARD, pick(isAr, "اللوحة", "Keyboard"), Icons.Rounded.AspectRatio),
                Triple(ThemeStudioSection.TOOLBAR, pick(isAr, "الشريط", "Toolbar"), Icons.Rounded.Tune),
                Triple(ThemeStudioSection.MY_THEMES, pick(isAr, "موضوعاتي", "My themes"), Icons.Rounded.ColorLens)
            ).forEach { (section, title, icon) ->
                ThemeStudioCategoryCard(
                    title = title, icon = icon, selected = selectedSection == section,
                    onClick = { selectedSection = section; expandedGroup = null },
                    modifier = Modifier.weight(1f).testTag("theme_section_${section.name.lowercase()}")
                )
            }
        }

        // Scrollable Customization Controls
        CompositionLocalProvider(LocalSettingsSearchGroup provides initialGroup?.takeIf { expandedGroup == it && initialItem.isNullOrBlank() }) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("theme_studio_settings_list"),
            state = settingsListState,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    if (selectedSection == ThemeStudioSection.APPEARANCE) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(pick(isAr, "مظهر لوحة المفاتيح", "Keyboard appearance"),
                                style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            TextButton(onClick = onOpenAppAppearance, modifier = Modifier.testTag("open_app_appearance")) {
                                Text(pick(isAr, "مظهر التطبيق", "App appearance"))
                            }
                        }
                        // 1. Theme Mode & Presets
                        ThemeStudioCollapsible(
                            id = "presets", title = pick(isAr, "الوضع والثيمات الجاهزة", "Theme mode and presets"), isAr = isAr,
                            expanded = expandedGroup == "presets",
                            onToggle = { expandedGroup = if (expandedGroup == "presets") null else "presets" }
                        ) {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {

                                    ThemeMode.entries.chunked(2).forEach { modePair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            modePair.forEach { mode ->
                                                val selected = themeConfig.themeMode == mode
                                                Surface(
                                                    onClick = { onSetThemeMode(mode) },
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = if (selected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Text(
                                                        text = if (isAr) mode.labelAr else mode.labelEn,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                }
                                            }
                                            if (modePair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        listOf(
                                            "all" to pick(isAr, "الكل", "All"),
                                            "dark" to pick(isAr, "داكن", "Dark"),
                                            "light" to pick(isAr, "فاتح", "Light"),
                                            "new" to pick(isAr, "جديد", "New")
                                        ).forEach { (key, label) ->
                                            FilterChip(
                                                selected = presetFilter == key,
                                                onClick = { presetFilter = key },
                                                label = { Text(label) }
                                            )
                                        }
                                    }
                                    val visiblePresets = KeyboardThemePresets.all.filter { preset ->
                                        when (presetFilter) {
                                            "dark" -> preset.isDark
                                            "light" -> !preset.isDark
                                            "new" -> preset.isNew
                                            else -> true
                                        }
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        visiblePresets.chunked(2).forEach { rowPresets ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                rowPresets.forEach { preset ->
                                                    ThemePresetCard(
                                                        preset = preset,
                                                        isAr = isAr,
                                                        selected = themeConfig.presetId == preset.id && themeConfig.themeMode != ThemeMode.CUSTOM,
                                                        onClick = { onApplyPreset(preset) },
                                                        modifier = Modifier.weight(1f).revealSearchItem("preset:${preset.id}", initialItem)
                                                    )
                                                }
                                                if (rowPresets.size == 1) Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }

                        }
                        ThemeStudioCollapsible(
                            id = "background", title = pick(isAr, "خلفية لوحة المفاتيح", "Keyboard background"), isAr = isAr,
                            expanded = expandedGroup == "background",
                            onToggle = { expandedGroup = if (expandedGroup == "background") null else "background" }
                        ) {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                            ) {
                                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        KeyboardBackgroundMode.entries.forEach { mode ->
                                            FilterChip(
                                                selected = themeConfig.backgroundMode == mode,
                                                onClick = {
                                                    if (mode == KeyboardBackgroundMode.IMAGE) {
                                                        backgroundImagePicker.launch(arrayOf("image/*"))
                                                    } else {
                                                        onUpdateKeyboardBackground(mode, null, null)
                                                        if (mode == KeyboardBackgroundMode.GRADIENT) selectedColorTarget = 5
                                                    }
                                                },
                                                label = { Text(if (isAr) mode.labelAr else mode.labelEn) }
                                            )
                                        }
                                    }
                                    if (themeConfig.backgroundMode == KeyboardBackgroundMode.IMAGE) {
                                        TextButton(onClick = { backgroundImagePicker.launch(arrayOf("image/*")) }) {
                                            Text(
                                                if (themeConfig.backgroundImageUri == null) {
                                                    pick(isAr, "اختيار صورة من الجهاز", "Choose an image")
                                                } else {
                                                    pick(isAr, "تغيير صورة الخلفية", "Change background image")
                                                }
                                            )
                                        }
                                    }
                                    if (themeConfig.backgroundMode == KeyboardBackgroundMode.IMAGE) {
                                        themeConfig.backgroundImageUri?.let { uri ->
                                            KeyboardImageEditor(
                                                isAr = isAr,
                                                uri = uri,
                                                options = themeConfig.backgroundImageOptions,
                                                background = Color(themeConfig.backgroundArgb),
                                                onApply = onUpdateKeyboardImageOptions
                                            )
                                        }
                                    }
                                    if (themeConfig.backgroundMode == KeyboardBackgroundMode.GRADIENT) {
                                        Text(
                                            pick(isAr, "اختر «لون التدرج» أدناه لتخصيص الطرف الثاني.", "Select Gradient End below to customize the second color."),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                        }
                        // 2. Full Custom Color Editor
                        ThemeStudioCollapsible(
                            id = "colors", title = pick(isAr, "الألوان وشكل المفاتيح", "Colors and key shapes"), isAr = isAr,
                            expanded = expandedGroup == "colors",
                            onToggle = { expandedGroup = if (expandedGroup == "colors") null else "colors" }
                        ) {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {

                                    val colorTargets = buildList {
                                        addAll(listOf(
                                        0 to pick(isAr, "الخلفية", "Background"),
                                        1 to pick(isAr, "المفاتيح", "Keys"),
                                        2 to pick(isAr, "الوظائف", "Special"),
                                        3 to pick(isAr, "التمييز", "Accent"),
                                        4 to pick(isAr, "لون الأحرف", "Key letters")
                                        ))
                                        if (themeConfig.backgroundMode == KeyboardBackgroundMode.GRADIENT) {
                                            add(5 to pick(isAr, "لون التدرج", "Gradient end"))
                                        }
                                    }

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        colorTargets.forEach { (idx, label) ->
                                            val targetColor = when (idx) {
                                                0 -> resolved.background
                                                1 -> resolved.key
                                                2 -> resolved.specialKey
                                                3 -> resolved.accent
                                                4 -> resolved.text
                                                else -> Color(themeConfig.gradientEndArgb)
                                            }
                                            FilterChip(
                                                selected = selectedColorTarget == idx,
                                                onClick = { selectedColorTarget = idx },
                                                leadingIcon = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(14.dp)
                                                            .clip(CircleShape)
                                                            .background(targetColor)
                                                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                                    )
                                                },
                                                label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                                            )
                                        }
                                    }

                                    // Swatch Grid
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        customColorSwatches.forEach { argb ->
                                            val isChosen = (activeColorArgb and 0xFFFFFFL) == (argb and 0xFFFFFFL)
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(argb))
                                                    .border(
                                                        width = if (isChosen) 2.5.dp else 1.dp,
                                                        color = if (isChosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                        shape = CircleShape
                                                    )
                                                    .clickable {
                                                        applySelectedColor(argb)
                                                    }
                                            )
                                        }
                                    }

                                    // Fine-grained RGB Sliders for full color freedom
                                    val r = ((activeColorArgb shr 16) and 0xFF).toFloat()
                                    val g = ((activeColorArgb shr 8) and 0xFF).toFloat()
                                    val b = (activeColorArgb and 0xFF).toFloat()

                                    ColorChannelSlider("R", r, Color(0xFFEF4444)) { newR ->
                                        val next = (0xFFL shl 24) or (newR.roundToInt().toLong() shl 16) or (g.roundToInt().toLong() shl 8) or b.roundToInt().toLong()
                                        applySelectedColor(next)
                                    }
                                    ColorChannelSlider("G", g, Color(0xFF10B981)) { newG ->
                                        val next = (0xFFL shl 24) or (r.roundToInt().toLong() shl 16) or (newG.roundToInt().toLong() shl 8) or b.roundToInt().toLong()
                                        applySelectedColor(next)
                                    }
                                    ColorChannelSlider("B", b, Color(0xFF3B82F6)) { newB ->
                                        val next = (0xFFL shl 24) or (r.roundToInt().toLong() shl 16) or (g.roundToInt().toLong() shl 8) or newB.roundToInt().toLong()
                                        applySelectedColor(next)
                                    }

                                    SettingToggleRow(
                                        label = pick(isAr, "إظهار حدود المفاتيح", "Show Key Borders"),
                                        checked = themeConfig.showKeyBorders,
                                        onCheckedChange = { onUpdateCustomColors(null, null, null, null, null, null, it) }
                                    )

                                    Text(
                                        text = "${pick(isAr, "استدارة حواف المفاتيح", "Key Corner Radius")}: ${themeConfig.keyCornerRadiusDp.roundToInt()}dp",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Slider(
                                        value = themeConfig.keyCornerRadiusDp,
                                        onValueChange = {
                                            onUpdateCustomColors(null, null, null, null, null, it, null)
                                        },
                                        valueRange = 2f..18f
                                    )

                                    KeyButtonShapeGrid(
                                        selectedShape = themeConfig.keyShape,
                                        isAr = isAr,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        surfaceColor = MaterialTheme.colorScheme.surfaceVariant,
                                        textColor = MaterialTheme.colorScheme.onSurface,
                                        compact = false,
                                        onSelectShape = onSetKeyShape
                                    )
                                }
                            }

                        }
                        ThemeStudioCollapsible(
                            id = "font", title = pick(isAr, "الخط", "Font"), isAr = isAr,
                            expanded = expandedGroup == "font",
                            onToggle = { expandedGroup = if (expandedGroup == "font") null else "font" }
                        ) {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                            ) {
                                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(pick(isAr, "اختر الخط الذي يناسب العربية والإنجليزية. المعاينة أدناه.", "Choose a font for Arabic and English. Preview below."), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        KeyboardFontStyle.entries.filter { it != KeyboardFontStyle.CUSTOM }.forEach { font ->
                                            FilterChip(
                                                selected = themeConfig.fontStyle == font,
                                                onClick = { onSetFontStyle(font) },
                                                label = { Text(if (isAr) font.labelAr else font.labelEn) }
                                            )
                                        }
                                    }
                                    if (importedFonts.isNotEmpty()) {
                                        Text(pick(isAr, "الخطوط المستوردة", "Imported fonts"), style = MaterialTheme.typography.titleSmall)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            importedFonts.forEach { font ->
                                                Row(Modifier.widthIn(max = 260.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    FilterChip(
                                                        selected = themeConfig.fontStyle == KeyboardFontStyle.CUSTOM && themeConfig.customFontId == font.id,
                                                        onClick = { onSelectFont(font.id) },
                                                        label = { Text(font.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                                        modifier = Modifier.weight(1f, fill = false)
                                                    )
                                                    IconButton(onClick = { fontToDelete = font }, modifier = Modifier.size(40.dp)) {
                                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = if (isAr) "إزالة ${font.name}" else "Remove ${font.name}")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    OutlinedButton(enabled = !fontLoading, onClick = { fontPicker.launch(arrayOf("*/*")) }) {
                                        Text(if (fontLoading) pick(isAr, "جارٍ الاستيراد…", "Importing…")
                                            else pick(isAr, "استيراد خطوط من الملفات", "Import fonts"))
                                    }
                                    Text(pick(isAr, "يدعم TTF وOTF وTTC، حتى 16 ميغابايت إجمالاً.", "TTF, OTF and TTC, up to 16 MB in total."),
                                        style = MaterialTheme.typography.bodySmall)
                                    fontMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                                    val previewFont = remember(themeConfig.fontStyle, themeConfig.customFontPath) {
                                        fontFamilyFor(themeConfig.fontStyle, themeConfig.customFontPath)
                                    }
                                    Text("العربية • Bayan Keyboard", fontFamily = previewFont, style = MaterialTheme.typography.titleLarge)
                                }
                            }
                        }
                    }

                    if (selectedSection == ThemeStudioSection.KEYBOARD) {
                        // 3. Keyboard Size & Ergonomics
                        ThemeStudioCollapsible(
                            id = "size", title = pick(isAr, "حجم اللوحة", "Keyboard size"), isAr = isAr,
                            expanded = expandedGroup == "size",
                            onToggle = { expandedGroup = if (expandedGroup == "size") null else "size" }
                        ) {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {

                                    Text(
                                        text = "${pick(isAr, "ارتفاع لوحة المفاتيح", "Keyboard Height")}: ${(sizeConfig.heightScale * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Slider(
                                        value = sizeConfig.heightScale,
                                        onValueChange = { v -> onUpdateSizeConfig { it.copy(heightScale = v) } },
                                        valueRange = 0.78f..1.35f
                                    )

                                    Text(
                                        text = "${pick(isAr, "حجم خط المفاتيح", "Key Font Size")}: ${(sizeConfig.fontScale * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Slider(
                                        value = sizeConfig.fontScale,
                                        onValueChange = { v -> onUpdateSizeConfig { it.copy(fontScale = v) } },
                                        valueRange = 0.85f..1.30f
                                    )


                                    Text(
                                        text = "${pick(isAr, "المسافة السفلية", "Bottom Padding")}: ${sizeConfig.bottomPaddingDp.roundToInt()}dp",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Slider(
                                        value = sizeConfig.bottomPaddingDp,
                                        onValueChange = { v -> onUpdateSizeConfig { it.copy(bottomPaddingDp = v) } },
                                        valueRange = 0f..28f
                                    )

                                }
                            }

                        }
                    }

                    if (selectedSection == ThemeStudioSection.TOOLBAR) {
                        // 3b. Toolbar Icons Order & Visibility
                        ThemeStudioCollapsible(
                            id = "toolbar", title = pick(isAr, "أزرار الشريط وترتيبها", "Toolbar buttons and order"), isAr = isAr,
                            expanded = expandedGroup == "toolbar",
                            onToggle = { expandedGroup = if (expandedGroup == "toolbar") null else "toolbar" }
                        ) {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {

                                    Text(
                                        text = "${pick(isAr, "حجم أيقونات شريط اللوحة", "Toolbar Icon Size")}: ${(sizeConfig.toolbarIconScale * 100).roundToInt()}%",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Slider(
                                        value = sizeConfig.toolbarIconScale,
                                        onValueChange = { v -> onUpdateSizeConfig { it.copy(toolbarIconScale = v) } },
                                        valueRange = 0.75f..1.50f
                                    )
                                    TextButton(onClick = { choosingToolbarIcon = CUSTOMIZE_TOOLBAR_ICON_KEY }, modifier = Modifier.testTag("app_choose_toolbar_icon_customize")) {
                                        Text(pick(isAr, "تغيير أيقونة تخصيص الشريط", "Change toolbar customization icon"))
                                    }

                                    Text(
                                        text = pick(
                                            isAr,
                                            "يمكنك تغيير ترتيب أزرار الشريط وإظهارها أو إخفاؤها.",
                                            "Reorder toolbar buttons and choose which ones to show."
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    SettingToggleRow(
                                        label = pick(isAr, "إظهار الأدوات المحددة في صف ثانٍ", "Show Selected Tools in a Second Row"),
                                        checked = sizeConfig.quickToolsSecondRow,
                                        onCheckedChange = { checked ->
                                            onUpdateSizeConfig { it.copy(quickToolsSecondRow = checked) }
                                        }
                                    )
                                    SettingToggleRow(
                                        label = pick(
                                            isAr,
                                            "إظهار أدوات الإدخال والتحرير المحددة",
                                            "Show Selected Input & Editing Tools"
                                        ),
                                        checked = toolbarConfig.showQuickTools,
                                        onCheckedChange = { checked ->
                                            onUpdateToolbarConfig {
                                                it.withQuickToolsVisibility(checked)
                                            }
                                        }
                                    )
                                    Text(
                                        text = pick(
                                            isAr,
                                            "يمكن طي الأدوات من لوحة المفاتيح في كلا الوضعين.",
                                            "Selected tools can be collapsed from the keyboard in either layout."
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    listOf(
                                        Triple("control:customize", "تخصيص الشريط", "Toolbar customization"),
                                        Triple("control:undo", "تراجع الذكاء الاصطناعي", "AI undo"),
                                        Triple("control:incognito", "مؤشر التصفح المتخفي", "Incognito indicator")
                                    ).forEach { (key, ar, en) ->
                                        SettingToggleRow(
                                            label = pick(isAr, ar, en),
                                            checked = toolbarConfig.isControlVisible(key),
                                            onCheckedChange = { visible ->
                                                onUpdateToolbarConfig { it.withControlVisibility(key, visible) }
                                            }
                                        )
                                    }
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        toolbarConfig.order.forEach { action ->
                                            val idx = toolbarConfig.order.indexOf(action)
                                            val visible = toolbarConfig.isVisible(action)
                                            Surface(
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (visible) {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
                                                },
                                                border = BorderStroke(
                                                    width = 1.dp,
                                                    color = if (visible) MaterialTheme.colorScheme.outlineVariant
                                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                                ),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(62.dp)
                                                        .padding(horizontal = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Text(
                                                        text = if (isAr) action.labelAr else action.labelEn,
                                                        style = MaterialTheme.typography.titleSmall,
                                                        maxLines = 1,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                if (!action.isQuickInputTool) {
                                                    IconButton(onClick = { choosingToolbarIcon = action.id }, modifier = Modifier.size(34.dp).testTag("app_choose_toolbar_icon_${action.id}")) {
                                                        Icon(Icons.Rounded.Edit,
                                                            contentDescription = if (isAr) "تغيير أيقونة ${action.labelAr}" else "Change ${action.labelEn} icon",
                                                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                                    }
                                                }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(RoundedCornerShape(9.dp))
                                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.88f))
                                                            .clickable {
                                                                onUpdateToolbarConfig { it.withVisibility(action, !visible) }
                                                            }.testTag("app_visibility_${action.id}"),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = if (visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                                            contentDescription = if (visible) "إخفاء" else "إظهار",
                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                    }
                                                    Box(
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .clip(RoundedCornerShape(9.dp))
                                                            .pointerInput(action, toolbarConfig.order) {
                                                                var distance = 0f
                                                                detectDragGesturesAfterLongPress(
                                                                    onDrag = { change, dragAmount ->
                                                                        change.consume()
                                                                        distance += dragAmount.y
                                                                        if (kotlin.math.abs(distance) >= 28f) {
                                                                            val delta = if (distance > 0f) 1 else -1
                                                                            onUpdateToolbarConfig { it.moveAction(action, delta) }
                                                                            distance = 0f
                                                                        }
                                                                    },
                                                                    onDragEnd = { distance = 0f },
                                                                    onDragCancel = { distance = 0f }
                                                                )
                                                            },
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.DragHandle,
                                                            contentDescription = "سحب ${if (isAr) action.labelAr else action.labelEn}",
                                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            modifier = Modifier.size(23.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                        }
                        // 3c. Independent AI bot ordering, matching the reference list.
                        ThemeStudioCollapsible(
                            id = "bots", title = pick(isAr, "بوتات لوحة المفاتيح", "Keyboard bots"), isAr = isAr,
                            expanded = expandedGroup == "bots",
                            onToggle = { expandedGroup = if (expandedGroup == "bots") null else "bots" }
                        ) {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {

                                    Text(pick(isAr, "استخدم الأسهم للترتيب والعين للإظهار أو الإخفاء", "Use arrows to reorder and the eye to show or hide"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    builtinBotOrder.chunked(2).forEach { pair ->
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            pair.forEach { action ->
                                                val index = builtinBotOrder.indexOf(action)
                                                val visible = action !in builtinBotHidden
                                                Surface(
                                                    shape = RoundedCornerShape(14.dp),
                                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                                            Icon(builtinBotActionIcon(action), null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(21.dp))
                                                            Text(if (isAr) action.labelAr else action.labelEn, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f), maxLines = 1)
                                                            IconButton(onClick = { onUpdateBuiltinBotHidden { current -> if (action in current) current - action else current + action } }, modifier = Modifier.size(30.dp)) {
                                                                Icon(if (visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, "إظهار أو إخفاء", tint = MaterialTheme.colorScheme.onSurface)
                                                            }
                                                        }
                                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                            IconButton(onClick = { onUpdateBuiltinBotOrder { current -> current.toMutableList().also { list -> list.add(index - 1, list.removeAt(index)) } } }, enabled = index > 0, modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(7.dp))) { Icon(Icons.Rounded.KeyboardArrowUp, "للأعلى", tint = MaterialTheme.colorScheme.onPrimary) }
                                                            IconButton(onClick = { onUpdateBuiltinBotOrder { current -> current.toMutableList().also { list -> list.add(index + 1, list.removeAt(index)) } } }, enabled = index < builtinBotOrder.lastIndex, modifier = Modifier.size(32.dp).background(MaterialTheme.colorScheme.primary, RoundedCornerShape(7.dp))) { Icon(Icons.Rounded.KeyboardArrowDown, "للأسفل", tint = MaterialTheme.colorScheme.onPrimary) }
                                                        }
                                                    }
                                                }
                                            }
                                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }

                        }
                    }

                    if (selectedSection == ThemeStudioSection.KEYBOARD) {
                        ThemeStudioCollapsible(
                            id = "input", title = pick(isAr, "الإدخال وصف الأرقام", "Typing and number row"), isAr = isAr,
                            expanded = expandedGroup == "input",
                            onToggle = { expandedGroup = if (expandedGroup == "input") null else "input" }
                        ) {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                            ) {
                                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    SettingToggleRow(
                                        label = pick(isAr, "إظهار صف الأرقام بالأعلى", "Show Top Number Row"),
                                        checked = sizeConfig.showNumberRow,
                                        onCheckedChange = { c -> onUpdateSizeConfig { it.copy(showNumberRow = c) } }
                                    )
                                    SettingToggleRow(
                                        label = pick(isAr, "إظهار شريط الاقتراحات", "Show Suggestion Strip"),
                                        checked = sizeConfig.showSuggestions,
                                        onCheckedChange = { c -> onUpdateSizeConfig { it.copy(showSuggestions = c) } }
                                    )
                                    SettingToggleRow(
                                        label = pick(isAr, "الكتابة بالسحب", "Glide typing"),
                                        checked = sizeConfig.glideTyping,
                                        onCheckedChange = { c -> onUpdateSizeConfig { it.copy(glideTyping = c) } }
                                    )
                                    if (sizeConfig.showNumberRow) {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = pick(isAr, "نوع أرقام صف الأرقام", "Number Row Numerals"),
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                NumberRowStyle.entries.forEach { style ->
                                                    FilterChip(
                                                        selected = sizeConfig.numberRowStyle == style,
                                                        onClick = {
                                                            onUpdateSizeConfig { it.copy(numberRowStyle = style) }
                                                        },
                                                        label = {
                                                            Text(if (isAr) style.labelAr else style.labelEn)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    SettingToggleRow(
                                        label = pick(isAr, "اهتزاز اللمس عند الضغط", "Haptic Feedback"),
                                        checked = sizeConfig.hapticFeedback,
                                        onCheckedChange = { c -> onUpdateSizeConfig { it.copy(hapticFeedback = c) } }
                                    )
                                    SettingToggleRow(
                                        label = pick(isAr, "الكتابة بحروف كبيرة تلقائياً", "Auto-Capitalize"),
                                        checked = sizeConfig.autoCapitalize,
                                        onCheckedChange = { c -> onUpdateSizeConfig { it.copy(autoCapitalize = c) } }
                                    )
                                }
                            }
                        }

                        // 3c. Gradual Paste & Typing Settings
                        ThemeStudioCollapsible(
                            id = "paste", title = pick(isAr, "اللصق والإدخال التدريجي", "Gradual paste and typing"), isAr = isAr,
                            expanded = expandedGroup == "paste",
                            onToggle = { expandedGroup = if (expandedGroup == "paste") null else "paste" }
                        ) {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    GradualPasteSettingsSection(
                                        config = gradualPasteConfig,
                                        isAr = isAr,
                                        accentColor = MaterialTheme.colorScheme.primary,
                                        cardColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        pillColor = MaterialTheme.colorScheme.surfaceVariant,
                                        textColor = MaterialTheme.colorScheme.onSurface,
                                        compact = false,
                                        onUpdateConfig = onUpdateGradualPasteConfig
                                    )
                                }
                            }

                        }
                        // 4. Multilingual Support & Smart Learning
                        ThemeStudioCollapsible(
                            id = "languages", title = pick(isAr, "اللغات والتعلم", "Languages and learning"), isAr = isAr,
                            expanded = expandedGroup == "languages",
                            onToggle = { expandedGroup = if (expandedGroup == "languages") null else "languages" }
                        ) {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {

                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        KeyboardLanguage.entries.forEach { lang ->
                                            val enabled = enabledLanguages.contains(lang)
                                            FilterChip(
                                                selected = enabled,
                                                onClick = { onToggleLanguage(lang) },
                                                label = {
                                                    Text(if (isAr) "${lang.labelAr} (${lang.shortBadge})" else "${lang.labelEn} (${lang.shortBadge})")
                                                }
                                            )
                                        }
                                    }

                                    SettingToggleRow(
                                        label = pick(
                                            isAr,
                                            "التبديل التلقائي للغة أثناء الكتابة",
                                            "Auto-Switch Language While Typing"
                                        ),
                                        checked = sizeConfig.autoSwitchLanguage,
                                        onCheckedChange = { c -> onUpdateSizeConfig { it.copy(autoSwitchLanguage = c) } }
                                    )
                                    SettingToggleRow(
                                        label = pick(
                                            isAr,
                                            "التعلم المستمر من كتاباتك للاقتراحات",
                                            "Continuous Learning for Suggestions"
                                        ),
                                        checked = sizeConfig.learningEnabled,
                                        onCheckedChange = { c -> onUpdateSizeConfig { it.copy(learningEnabled = c) } }
                                    )
                                }
                            }
                        }
                    }

                    if (selectedSection == ThemeStudioSection.MY_THEMES) {
                        ThemeStudioCollapsible(
                            id = "save_theme", title = pick(isAr, "حفظ مظهر", "Save a theme"), isAr = isAr,
                            expanded = expandedGroup == "save_theme",
                            onToggle = { expandedGroup = if (expandedGroup == "save_theme") null else "save_theme" }
                        ) {
                            Card(
                                shape = RoundedCornerShape(24.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth().border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                            ) {
                                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Text(
                                        pick(
                                            isAr,
                                            "عدّل الألوان والخلفية وشكل المفاتيح والخط، ثم احفظ المظهر باسمك.",
                                            "Customize colors, background, key shape and font, then save your design by name."
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    OutlinedTextField(
                                        value = newThemeName,
                                        onValueChange = { newThemeName = it.take(40) },
                                        label = { Text(pick(isAr, "اسم المظهر", "Theme name")) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Button(
                                        onClick = {
                                            onSaveUserKeyboardTheme(newThemeName.trim(), themeConfig)
                                            newThemeName = ""
                                        },
                                        enabled = newThemeName.isNotBlank(),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Icon(Icons.Rounded.Save, contentDescription = null)
                                        Spacer(Modifier.width(8.dp))
                                        Text(pick(isAr, "حفظ المظهر", "Save theme"))
                                    }
                                }
                            }

                        }
                        ThemeStudioCollapsible(
                            id = "saved_themes", title = pick(isAr, "المظاهر المحفوظة", "Saved themes"), isAr = isAr,
                            expanded = expandedGroup == "saved_themes",
                            onToggle = { expandedGroup = if (expandedGroup == "saved_themes") null else "saved_themes" }
                        ) {
                            if (userKeyboardThemes.isEmpty()) {
                                Text(
                                    pick(isAr, "لم تحفظ أي مظاهر بعد. أنشئ مظهرك الأول من هنا.", "No saved themes yet. Create your first theme here."),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
                                )
                            } else {
                                userKeyboardThemes.forEach { userTheme ->
                                    val config = userTheme.config
                                    val previewPreset = KeyboardThemePreset(
                                        id = userTheme.id,
                                        nameEn = userTheme.name,
                                        nameAr = userTheme.name,
                                        isDark = config.resolvePalette(isSystemInDarkTheme()).isDark,
                                        backgroundArgb = config.backgroundArgb,
                                        keyArgb = config.keyArgb,
                                        specialKeyArgb = config.specialKeyArgb,
                                        accentArgb = config.accentArgb,
                                        textArgb = config.textArgb
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth().revealSearchItem("user_theme:${userTheme.id}", initialItem)
                                    ) {
                                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                            MiniKeyboardPreview(previewPreset)
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    userTheme.name,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Button(onClick = { onApplyUserKeyboardTheme(userTheme) }) {
                                                    Text(pick(isAr, "تطبيق", "Apply"))
                                                }
                                                IconButton(onClick = { onDeleteUserKeyboardTheme(userTheme.id) }) {
                                                    Icon(
                                                        Icons.Rounded.DeleteOutline,
                                                        contentDescription = pick(isAr, "حذف المظهر", "Delete theme"),
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        ThemeStudioCollapsible(
                            id = "keyboard_profiles", title = pick(isAr, "ملفات تخصيص اللوحة", "Keyboard profiles"), isAr = isAr,
                            expanded = expandedGroup == "keyboard_profiles",
                            onToggle = { expandedGroup = if (expandedGroup == "keyboard_profiles") null else "keyboard_profiles" }
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(pick(isAr, "احفظ إعدادات اللوحة الحالية باسم مثل العمل أو الشخصي.", "Save the current keyboard settings as Work, Personal, or another profile."))
                                OutlinedTextField(profileName, { profileName = it.take(50) }, singleLine = true,
                                    label = { Text(pick(isAr, "اسم الملف", "Profile name")) })
                                TextButton(enabled = profileName.isNotBlank(), onClick = {
                                    onSaveProfile(profileName)
                                    profileName = ""
                                }) { Text(pick(isAr, "حفظ الإعدادات الحالية", "Save current settings")) }
                                keyboardProfiles.forEach { profile ->
                                    Row(modifier = Modifier.revealSearchItem("profile:$profile", initialItem),
                                        verticalAlignment = Alignment.CenterVertically) {
                                        Text(profile, Modifier.weight(1f))
                                        TextButton(onClick = { onApplyProfile(profile) }) { Text(pick(isAr, "تطبيق", "Apply")) }
                                        TextButton(onClick = { onDeleteProfile(profile) }) { Text(pick(isAr, "حذف", "Delete")) }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

private fun applySingleColor(
    targetIdx: Int,
    argb: Long,
    onUpdateCustomColors: (Long?, Long?, Long?, Long?, Long?, Float?, Boolean?) -> Unit
) {
    when (targetIdx) {
        0 -> onUpdateCustomColors(argb, null, null, null, null, null, null)
        1 -> onUpdateCustomColors(null, argb, null, null, null, null, null)
        2 -> onUpdateCustomColors(null, null, argb, null, null, null, null)
        3 -> onUpdateCustomColors(null, null, null, argb, null, null, null)
        else -> onUpdateCustomColors(null, null, null, null, argb, null, null)
    }
}

@Composable
private fun ColorChannelSlider(
    channel: String,
    value: Float,
    tint: Color,
    onValueChange: (Float) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = channel,
            color = tint,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(18.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${value.roundToInt()}",
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.width(28.dp)
        )
    }
}

@Composable
private fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    BayanSwitchRow(title = label, checked = checked, onCheckedChange = onCheckedChange)
}

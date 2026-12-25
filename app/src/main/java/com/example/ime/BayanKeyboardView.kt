package com.example.ime


import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items as staggeredItems
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import com.example.ui.theme.keyboardColorScheme
import com.example.ui.theme.readableColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import kotlin.math.roundToInt
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.LastPage
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.rounded.BackHand
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Dialpad
import androidx.compose.material.icons.rounded.FirstPage
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowDown
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowLeft
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowRight
import androidx.compose.material.icons.rounded.KeyboardDoubleArrowUp
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.local.ClipboardEntity
import com.example.data.model.BuiltinBotAction
import com.example.data.model.CustomBotItem
import com.example.data.model.GradualPasteConfig
import com.example.data.model.KeyButtonShape
import com.example.data.model.KeyboardLanguage
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardToolbarButtonStyle
import com.example.data.model.ToolbarStyleFamily
import com.example.data.model.ToolbarStyleCategory
import com.example.data.model.KeyboardThemeConfig
import com.example.data.model.NumberRowStyle
import com.example.data.model.OneHandedMode
import com.example.data.model.PasswordEntryItem
import com.example.data.model.ProofreadDiffReview
import com.example.data.model.QuickInputTool
import com.example.data.model.QuickToolCategory
import com.example.data.model.ResolvedKeyboardPalette
import com.example.data.model.TargetTranslateLanguage
import com.example.data.model.ToolbarAction
import com.example.data.model.ToolbarVisibilityConfig
import com.example.data.model.isQuickInputTool
import com.example.data.model.quickInputTool
import com.example.data.repository.SuggestionCandidate
import com.example.ui.components.GradualPasteSettingsSection
import com.example.ui.components.KeyButtonShapeGrid
import com.example.ui.components.ServiceBrandIcon
import com.example.ui.screens.botIconVector
import com.example.ui.screens.builtinBotActionIcon
import com.example.ui.theme.LocalBayanFontFamily
import com.example.util.WordDiffUtil
import com.example.util.DiffKind
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val DoubleChamferKeyShape = GenericShape { size, _ ->
    val width = size.width
    val height = size.height
    val cut = minOf(width, height) * 0.12f
    moveTo(cut, 0f)
    lineTo(width - cut, 0f)
    lineTo(width - cut * 0.35f, height * 0.12f)
    lineTo(width, height * 0.22f)
    lineTo(width, height * 0.78f)
    lineTo(width - cut * 0.35f, height * 0.88f)
    lineTo(width - cut, height)
    lineTo(cut, height)
    lineTo(cut * 0.35f, height * 0.88f)
    lineTo(0f, height * 0.78f)
    lineTo(0f, height * 0.22f)
    lineTo(cut * 0.35f, height * 0.12f)
    close()
}

private val SlantedKeyShape = GenericShape { size, _ ->
    val slant = minOf(size.width, size.height) * 0.28f
    moveTo(slant, 0f)
    lineTo(size.width, 0f)
    lineTo(size.width - slant, size.height)
    lineTo(0f, size.height)
    close()
}

enum class KeyboardPanel {
    KEYS,
    BOTS,
    REPLY,
    CLIPBOARD,
    QUICK_TOOLS,
    PASSWORDS,
    EMOJI,
    TRANSLATE_TARGET,
    TEXT_DECORATION,
    TEXT_EDIT,
    TOOLBAR_CUSTOMIZE,
    PROOFREAD_DIFF,
    SETTINGS, NOTES, THEMES
}

private val KeyboardToolbarButtonColor = Color(0xFF659BF5)
private val KeyboardToolbarButtonSize = 34.dp

data class KeyboardUiState(
    val activeLanguage: KeyboardLanguage = KeyboardLanguage.ARABIC,
    val layer: KeyboardLayer = KeyboardLayer.LETTERS,
    val isShifted: Boolean = false,
    val isCapsLocked: Boolean = false,
    val panel: KeyboardPanel = KeyboardPanel.KEYS,
    val decorationStyleIndex: Int = 0,
    val decorationOrder: List<Int> = emptyList(),
    val decorationEnabled: Boolean = true,
    val customizeTabIndex: Int = 0,
    val suggestions: List<SuggestionCandidate> = emptyList(),
    val recentClipSuggestion: String? = null,
    val isAiBusy: Boolean = false,
    val isVoiceListening: Boolean = false,
    val isGradualPasting: Boolean = false,
    val isSearchField: Boolean = false,
    val isClipboardSearchVisible: Boolean = false,
    val clipboardSearchQuery: String = "",
    val gradualPasteDisabledPrompt: Boolean = false,
    val statusMessage: String? = null,
    val isErrorStatus: Boolean = false,
    val canUndoAi: Boolean = false,
    val targetTranslateLang: TargetTranslateLanguage = TargetTranslateLanguage.ENGLISH,
    val customTranslationLanguages: List<TargetTranslateLanguage> = emptyList(),
    val proofreadReview: ProofreadDiffReview? = null,
    val replyDraft: String = "",
    val replyQuickStyle: String = "none",
    val replyTextType: String = "text",
    val replyLength: String = "medium",
    val replyTone: String = "friendly"
)

@SuppressLint("MissingPermission")
@Suppress("DEPRECATION")
private fun vibrateForKey(vibrator: Vibrator?) {
    if (vibrator?.hasVibrator() != true) return
    val durationMs = 18L
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        vibrator.vibrate(
            VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE)
        )
    } else {
        vibrator.vibrate(durationMs)
    }
}

@Composable
fun BayanKeyboardView(
    state: KeyboardUiState,
    themeConfig: KeyboardThemeConfig,
    sizeConfig: KeyboardSizeConfig,
    toolbarConfig: ToolbarVisibilityConfig = ToolbarVisibilityConfig(),
    botToolbarOrder: List<String> = emptyList(),
    builtinBotOrder: List<BuiltinBotAction> = BuiltinBotAction.entries,
    builtinBotHidden: Set<BuiltinBotAction> = emptySet(),
    gradualPasteConfig: GradualPasteConfig = GradualPasteConfig(),
    clipboardItems: List<ClipboardEntity>,
    passwordEntries: List<PasswordEntryItem> = emptyList(),
    customBots: List<CustomBotItem> = emptyList(),
    botGroups: List<com.example.data.model.BotGroupItem> = emptyList(),
    isPreviewMode: Boolean = false,
    onKeyText: (String) -> Unit,
    onGlideWord: (String) -> Unit = {},
    glideAllowed: Boolean = true,
    onBackspace: () -> Unit,
    onShiftToggle: () -> Unit,
    onSymbolsToggle: (String) -> Unit,
    onNumberPadToggle: () -> Unit = {},
    onSwitchLanguage: (Int) -> Unit,
    onEnter: () -> Unit,
    onSuggestionClick: (SuggestionCandidate) -> Unit,
    onDeleteLearnedSuggestion: (SuggestionCandidate) -> Unit = {},
    onProofreadClick: () -> Unit,
    onRunCustomBot: (CustomBotItem) -> Unit = {},
    onMoveToolbarEntry: (String, List<String>, Int, Boolean) -> Unit = { _, _, _, _ -> },
    onRunBuiltinBotAction: (BuiltinBotAction) -> Unit = {},
    onReplyDraftChange: (String) -> Unit = {},
    onReplyQuickStyleChange: (String) -> Unit = {},
    onReplyTextTypeChange: (String) -> Unit = {},
    onReplyLengthChange: (String) -> Unit = {},
    onReplyToneChange: (String) -> Unit = {},
    onGenerateReply: () -> Unit = {},
    onStopAiGeneration: () -> Unit = {},
    onUpdateBuiltinBotOrder: ((List<BuiltinBotAction>) -> List<BuiltinBotAction>) -> Unit = {},
    onUpdateBuiltinBotHidden: ((Set<BuiltinBotAction>) -> Set<BuiltinBotAction>) -> Unit = {},
    onOpenCreateBot: () -> Unit = {},
    onOpenBotsManager: () -> Unit = {},
    onVoiceClick: () -> Unit = {},
    onApplyProofreadDiff: () -> Unit = {},
    onApplyProofreadDiffGradually: () -> Unit = {},
    onCopyProofreadDiff: () -> Unit = {},
    onUndoAppliedReview: () -> Unit = {},
    onRedoAppliedReview: () -> Unit = {},
    onRegenerateReview: () -> Unit = {},
    onDismissProofreadDiff: () -> Unit = {},
    onUpdateToolbarConfig: ((ToolbarVisibilityConfig) -> ToolbarVisibilityConfig) -> Unit = {},
    onUpdateSizeConfig: ((KeyboardSizeConfig) -> KeyboardSizeConfig) -> Unit = {},
    onSetKeyShape: (KeyButtonShape) -> Unit = {},
    onUpdateGradualPasteConfig: ((GradualPasteConfig) -> GradualPasteConfig) -> Unit = {},
    onGradualPaste: (String) -> Unit = {},
    onStopGradualPaste: () -> Unit = {},
    onOpenGradualPasteSettings: () -> Unit = {},
    onQuickToolClick: (QuickInputTool) -> Unit = {},
    onTextEditTool: (QuickInputTool, Boolean) -> Unit = { tool, _ -> onQuickToolClick(tool) },
    onInsertPasswordCredential: (String) -> Boolean = { false },
    onOpenPasswordVault: () -> Unit = {},
    onTranslateClick: () -> Unit,
    onSelectTranslateTarget: (TargetTranslateLanguage) -> Unit,
    onAddCustomTranslationLanguage: (TargetTranslateLanguage, Boolean) -> Unit = { _, _ -> },
    onUndoAiClick: () -> Unit,
    onPanelChange: (KeyboardPanel) -> Unit,
    onClipboardPaste: (String) -> Unit,
    onClipboardPinToggle: (ClipboardEntity) -> Unit,
    onClipboardDelete: (Long) -> Unit,
    onMovePinned: (ClipboardEntity, Int) -> Unit = { _, _ -> },
    onClipboardSearchVisibleChange: (Boolean) -> Unit = {},
    onClipboardSearchQueryChange: (String) -> Unit = {},
    onOpenSettings: () -> Unit,
    notes: List<com.example.data.local.NoteEntity>? = null,
    noteFolders: List<com.example.data.local.NoteFolderEntity> = emptyList(),
    savedThemes: List<com.example.data.model.UserKeyboardTheme> = emptyList(),
    onOpenKeyboardDestination: (KeyboardDestination) -> Unit = {},
    onApplyKeyboardPreset: (com.example.data.model.KeyboardThemePreset) -> Unit = {},
    onApplySavedTheme: (com.example.data.model.UserKeyboardTheme) -> Unit = {},
    onUseSystemKeyboardTheme: () -> Unit = {},
    onToggleKeyBorders: () -> Unit = {},
    onDecorationStyleSelected: (Int) -> Unit = {},
    onMoveDecorationStyle: (Int, Int) -> Unit = { _, _ -> },
    onToggleDecorationEnabled: (Boolean) -> Unit = {},
    onCommitEmoji: (String) -> Unit = onKeyText,
    vaultLock: Boolean? = false,
    vaultAuthenticating: Boolean = false,
    vaultAuthFailed: Boolean = false,
    vaultPanelOverride: (@Composable () -> Unit)? = null,
    onPasswordInserted: () -> Unit = {},
    vaultLockEnabled: Boolean? = null,
    vaultUnlockSeconds: Int = 60,
    onToggleVaultLock: () -> Unit = {},
    onSetVaultUnlockSeconds: (Int) -> Unit = {}
) {
    val palette = themeConfig.resolvePalette(isSystemInDarkTheme())
    val appLanguage = LocalConfiguration.current.locales[0]?.language.orEmpty()
    val isArabicUi = appLanguage.equals("ar", ignoreCase = true)
    val context = LocalContext.current
    val decorationStyles = remember(context) {
        val labels = context.resources.getStringArray(com.example.R.array.arabic_decoration_list).toList()
        val maps = context.assets.open("arabic_decorations.json").bufferedReader(Charsets.UTF_8).use {
            ArabicTextDecorator.loadStyleMaps(it.readText())
        }
        labels.mapIndexed { index, label ->
            if (index == 0) label else "$index- " + ArabicTextDecorator.transform("زخرفة الكتابة", index, labels, styleMaps = maps)
        }
    }
    KeyboardLayouts.initializeFromAssets(context)
    val haptic = LocalHapticFeedback.current
    @Suppress("DEPRECATION")
    val vibrator = remember(context) {
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }
    val performHaptic = {
        if (sizeConfig.hapticFeedback) {
            vibrateForKey(vibrator)
        }
    }
    // Keep the clipboard position when the panel is closed and opened again.
    val clipboardListState = rememberLazyStaggeredGridState()
    val recentClipboardListState = rememberLazyListState()
    val filteredClipboardListState = rememberLazyListState()
    var commaQuickActionsOpen by remember { mutableStateOf(false) }
    var selectedBotGroupId by remember { mutableStateOf<Long?>(null) }
    LaunchedEffect(botGroups, selectedBotGroupId) {
        if (selectedBotGroupId != null && botGroups.none { it.id == selectedBotGroupId }) selectedBotGroupId = null
    }
    LaunchedEffect(state.panel) {
        if (state.panel != KeyboardPanel.KEYS) commaQuickActionsOpen = false
    }

    val keyboardColors = remember(palette) { keyboardColorScheme(palette) }
    MaterialTheme(colorScheme = keyboardColors) {
    CompositionLocalProvider(LocalContentColor provides keyboardColors.onBackground) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                palette.backgroundGradientEnd?.let { endColor ->
                    Brush.verticalGradient(listOf(palette.background, endColor))
                } ?: SolidColor(palette.background)
            )
            .then(
                if (!isPreviewMode) {
                    Modifier.windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                } else Modifier
            )
    ) {
        palette.backgroundImageUri?.let { imageUri ->
            KeyboardBackgroundImage(
                uri = imageUri,
                options = palette.backgroundImageOptions,
                modifier = Modifier.matchParentSize()
            )
        }
        val baseKeyHeight = (if (isPreviewMode) 36.dp else 44.dp) * sizeConfig.heightScale
        // Respect the height slider in the live IME. The former screen-height budget
        // capped keyHeight independently of heightScale, so changing the slider often
        // had no visible effect. Keep a bounded range for comfortable key sizing.
        val keyHeight = baseKeyHeight.coerceIn(30.dp, 54.dp)
        val keyboardRowCount = if (sizeConfig.showNumberRow && state.layer == KeyboardLayer.LETTERS) 5 else 4
        val rowSpacing = if (isPreviewMode) 4.dp else 6.dp
        val suggestionStripHeight = if (isPreviewMode) 26.dp else 34.dp
        // Tool panels replace both the suggestion strip and key rows; match that full area
        // rather than forcing every panel into a fixed four-row frame.
        val panelHeight = (if (sizeConfig.showSuggestions) suggestionStripHeight else 0.dp) +
            (keyHeight * keyboardRowCount) +
            (rowSpacing * (keyboardRowCount - 1))
        val keyFontSp = (if (isPreviewMode) 14f else 18f) * sizeConfig.fontScale

        // Keep physical key layout LTR so Arabic & English rows never mirror unexpectedly
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        top = 4.dp,
                        bottom = if (isPreviewMode) 6.dp else sizeConfig.bottomPaddingDp.dp.coerceAtLeast(4.dp)
                    )
            ) {
                // 1. Smart AI + Tools Toolbar
                if (state.panel !in setOf(KeyboardPanel.TEXT_EDIT, KeyboardPanel.SETTINGS, KeyboardPanel.NOTES, KeyboardPanel.THEMES)) KeyboardToolbar(
                    state = state,
                    toolbarConfig = toolbarConfig,
                    sizeConfig = sizeConfig,
                    customBots = customBots,
                    botGroups = botGroups,
                    botToolbarOrder = botToolbarOrder,
                    selectedBotGroupId = selectedBotGroupId,
                    palette = palette,
                    isArabicUi = isArabicUi,
                    isPreviewMode = isPreviewMode,
                    onQuickToolClick = { tool ->
                        performHaptic()
                        onQuickToolClick(tool)
                    },
                    onQuickToolsExpandedChange = { expanded ->
                        onUpdateSizeConfig { it.copy(quickToolsExpanded = expanded) }
                    },
                    onProofreadClick = {
                        performHaptic()
                        onProofreadClick()
                    },
                    onRunCustomBot = { bot ->
                        performHaptic()
                        onRunCustomBot(bot)
                    },
                    onVoiceClick = {
                        performHaptic()
                        onVoiceClick()
                    },
                    onToggleTranslateTarget = {
                        performHaptic()
                        onPanelChange(
                            if (state.panel == KeyboardPanel.TRANSLATE_TARGET) KeyboardPanel.KEYS
                            else KeyboardPanel.TRANSLATE_TARGET
                        )
                    },
                    onUndoAiClick = {
                        performHaptic()
                        onUndoAiClick()
                    },
                    onPanelChange = { panel ->
                        performHaptic()
                        if (panel == KeyboardPanel.BOTS) selectedBotGroupId = null
                        onPanelChange(panel)
                    },
                    onOpenBotGroup = { groupId ->
                        performHaptic()
                        selectedBotGroupId = groupId
                        onPanelChange(KeyboardPanel.BOTS)
                    },
                    onMoveToolbarEntry = onMoveToolbarEntry
                )

            // 2. Suggestion Strip (RTL for Arabic, plus Auto-Dismissing Recent Copied Text chip)
            if (state.panel == KeyboardPanel.KEYS && sizeConfig.showSuggestions) {
                SuggestionStrip(
                    activeLanguage = state.activeLanguage,
                    suggestions = state.suggestions,
                    recentClipText = state.recentClipSuggestion,
                    isIncognito = sizeConfig.incognitoMode,
                    palette = palette,
                    isPreviewMode = isPreviewMode,
                    onSuggestionClick = {
                        performHaptic()
                        onSuggestionClick(it)
                    },
                    onDeleteLearnedSuggestion = onDeleteLearnedSuggestion,
                    onLatestClipTap = { text ->
                        performHaptic()
                        onClipboardPaste(text)
                    },
                    onLatestClipLongPress = { text ->
                        performHaptic()
                        onGradualPaste(text)
                    }
                )
            }

            // 3. Main Keyboard Body OR Clipboard / Quick Tools / Passwords / Emoji / Translate Target Panel
            when (state.panel) {
                KeyboardPanel.SETTINGS, KeyboardPanel.NOTES, KeyboardPanel.THEMES -> {
                    CompositionLocalProvider(LocalLayoutDirection provides if (isArabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                        when (state.panel) {
                            KeyboardPanel.SETTINGS -> KeyboardSettingsGrid(
                                isArabicUi, panelHeight + 34.dp, sizeConfig, themeConfig,
                                onClose = { onPanelChange(KeyboardPanel.KEYS) },
                                onPanel = onPanelChange,
                                onOpen = onOpenKeyboardDestination,
                                onCustomize = { onPanelChange(KeyboardPanel.TOOLBAR_CUSTOMIZE) },
                                onUpdateSize = onUpdateSizeConfig,
                                onToggleBorders = onToggleKeyBorders,
                                onSearchClipboard = {
                                    onPanelChange(KeyboardPanel.CLIPBOARD)
                                    onClipboardSearchVisibleChange(true)
                                },
                                onVoice = { onPanelChange(KeyboardPanel.KEYS); onVoiceClick() },
                                onApp = onOpenSettings
                            )
                            KeyboardPanel.NOTES -> KeyboardNotesPanel(
                                isArabicUi, panelHeight + 34.dp, notes, noteFolders,
                                onBack = { onPanelChange(KeyboardPanel.SETTINGS) },
                                onClose = { onPanelChange(KeyboardPanel.KEYS) },
                                onManage = { onOpenKeyboardDestination(KeyboardDestination.NOTES) },
                                onAdd = { onOpenKeyboardDestination(KeyboardDestination.NEW_NOTE) },
                                onInsert = onClipboardPaste
                            )
                            KeyboardPanel.THEMES -> KeyboardThemesPanel(
                                isArabicUi, panelHeight + 34.dp, themeConfig, savedThemes,
                                onBack = { onPanelChange(KeyboardPanel.SETTINGS) },
                                onMore = { onOpenKeyboardDestination(KeyboardDestination.THEMES) },
                                onPreset = onApplyKeyboardPreset,
                                onSaved = onApplySavedTheme,
                                onSystem = onUseSystemKeyboardTheme
                            )
                            else -> Unit
                        }
                    }
                }

                KeyboardPanel.KEYS -> {
                    val rows = remember(
                        state.activeLanguage,
                        state.layer,
                        state.isSearchField,
                        sizeConfig.showNumberRow,
                        sizeConfig.numberRowStyle
                    ) {
                        KeyboardLayouts.getRowsFor(
                            language = state.activeLanguage,
                            layer = state.layer,
                            isSearchField = state.isSearchField,
                            showNumberRow = sizeConfig.showNumberRow,
                            numberRowStyle = sizeConfig.numberRowStyle
                        )
                    }
                    val oneHanded = sizeConfig.oneHandedMode != OneHandedMode.OFF &&
                        state.layer != KeyboardLayer.NUMPAD &&
                        !isPreviewMode
                    val glideBounds = remember(rows) { mutableMapOf<Int, Pair<Rect, String>>() }
                    var glideOrigin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (oneHanded && sizeConfig.oneHandedMode == OneHandedMode.RIGHT) {
                            OneHandedSideStrip(
                                currentMode = sizeConfig.oneHandedMode,
                                palette = palette,
                                height = (keyHeight * rows.size) + (6.dp * (rows.size - 1)),
                                onExpand = {
                                    performHaptic()
                                    onUpdateSizeConfig { it.copy(oneHandedMode = OneHandedMode.OFF) }
                                },
                                onFlip = {
                                    performHaptic()
                                    onUpdateSizeConfig { it.copy(oneHandedMode = OneHandedMode.LEFT) }
                                }
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f)
                                .onGloballyPositioned { glideOrigin = it.positionInWindow() }
                                .pointerInput(rows, sizeConfig.glideTyping, glideAllowed, isPreviewMode, state.layer) {
                                    if (sizeConfig.glideTyping && glideAllowed && !isPreviewMode && state.layer == KeyboardLayer.LETTERS) {
                                        awaitEachGesture {
                                            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                            fun keyAt(position: androidx.compose.ui.geometry.Offset): String? =
                                                glideBounds.values.firstOrNull { it.first.contains(position + glideOrigin) }?.second
                                            val first = keyAt(down.position)
                                            if (first != null) {
                                                val keys = StringBuilder(first)
                                                var active = false
                                                var invalid = false
                                                while (true) {
                                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                                    val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                    if (event.changes.any { it.id != down.id && it.pressed }) { invalid = true; break }
                                                    val key = keyAt(change.position)
                                                    if (!active && change.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis) invalid = true
                                                    if (!invalid && key != null && key != keys.last().toString()) {
                                                        if (keys.length < 64) keys.append(key)
                                                        active = true
                                                    }
                                                    if (active) change.consume()
                                                    if (!change.pressed) {
                                                        if (active && !invalid && keys.length >= 2) onGlideWord(keys.toString())
                                                        break
                                                    }
                                                }
                                            }
                                        }
                                    }
                                },
                            verticalArrangement = Arrangement.spacedBy(if (isPreviewMode) 4.dp else 6.dp)
                        ) {
                            val splitActive = sizeConfig.splitKeyboard &&
                                state.layer != KeyboardLayer.NUMPAD &&
                                !oneHanded
                            rows.forEachIndexed { rowIndex, row ->
                                val isBottomRow = rowIndex == rows.lastIndex
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(if (isPreviewMode) 3.dp else 4.dp)
                                ) {
                                    val splitIndex = if (splitActive && !isBottomRow && row.size >= 6) row.size / 2 else -1
                                    row.forEachIndexed { keyIdx, spec ->
                                        if (splitIndex > 0 && keyIdx == splitIndex) {
                                            Spacer(modifier = Modifier.weight(0.95f))
                                        }
                                        KeyboardKeyButton(
                                            spec = spec,
                                            isQuickActionsTrigger = spec.isCommaQuickActionsTrigger(),
                                            quickActionsOpen = commaQuickActionsOpen && spec.isCommaQuickActionsTrigger(),
                                            onOpenQuickActions = { commaQuickActionsOpen = true },
                                            onDismissQuickActions = { commaQuickActionsOpen = false },
                                            onQuickActionSwitchLanguage = {
                                                commaQuickActionsOpen = false
                                                performHaptic()
                                                onSwitchLanguage(1)
                                            },
                                            onQuickActionClipboard = {
                                                commaQuickActionsOpen = false
                                                performHaptic()
                                                onPanelChange(KeyboardPanel.CLIPBOARD)
                                            },
                                            onQuickActionEmoji = {
                                                commaQuickActionsOpen = false
                                                performHaptic()
                                                onPanelChange(KeyboardPanel.EMOJI)
                                            },
                                            onQuickActionOneHanded = {
                                                commaQuickActionsOpen = false
                                                performHaptic()
                                                onQuickToolClick(QuickInputTool.ONE_HANDED)
                                            },
                                            onQuickActionSettings = {
                                                commaQuickActionsOpen = false
                                                performHaptic()
                                                onOpenSettings()
                                            },
                                            isShifted = state.isShifted || state.isCapsLocked,
                                            isCapsLocked = state.isCapsLocked,
                                            palette = palette,
                                            keyHeight = keyHeight,
                                            fontSp = when {
                                                state.layer == KeyboardLayer.NUMPAD && spec.kind == KeyKind.CHARACTER && spec.label.all(Char::isDigit) -> keyFontSp * 1.45f
                                                oneHanded -> keyFontSp * 0.9f
                                                else -> keyFontSp
                                            },
                                            isPreviewMode = isPreviewMode,
                                            modifier = Modifier.weight(spec.weight).onGloballyPositioned {
                                                val key = rowIndex * 100 + keyIdx
                                                if (spec.kind == KeyKind.CHARACTER && spec.output.length == 1 && spec.output[0].isLetter()) {
                                                    glideBounds[key] = it.boundsInWindow() to spec.output
                                                } else glideBounds.remove(key)
                                            },
                                            onTap = {
                                                commaQuickActionsOpen = false
                                                performHaptic()
                                                when (spec.kind) {
                                                    KeyKind.CHARACTER, KeyKind.OPERATOR -> {
                                                        val out = if (state.isShifted || state.isCapsLocked) spec.shiftOutput else spec.output
                                                        onKeyText(out)
                                                    }
                                                    KeyKind.SPACE -> onKeyText(" ")
                                                    KeyKind.ENTER -> onEnter()
                                                    KeyKind.BACKSPACE -> onBackspace()
                                                    KeyKind.SHIFT -> onShiftToggle()
                                                    KeyKind.SYMBOLS_TOGGLE -> onSymbolsToggle(spec.label)
                                                    KeyKind.NUMBER_PAD_TOGGLE -> onNumberPadToggle()
                                                    KeyKind.LANGUAGE_SWITCH -> onSwitchLanguage(1)
                                                    KeyKind.EMOJI -> onPanelChange(KeyboardPanel.EMOJI)
                                                    KeyKind.EMOJI_COMMA -> onKeyText(spec.output)
                                                }
                                            },
                                            onLongPressChar = { ch ->
                                                commaQuickActionsOpen = false
                                                performHaptic()
                                                onKeyText(ch)
                                            },
                                            onBackspaceRepeat = {
                                                commaQuickActionsOpen = false
                                                onBackspace()
                                            },
                                            onSpaceSwipe = { dir ->
                                                commaQuickActionsOpen = false
                                                performHaptic()
                                                onSwitchLanguage(dir)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (oneHanded && sizeConfig.oneHandedMode == OneHandedMode.LEFT) {
                            OneHandedSideStrip(
                                currentMode = sizeConfig.oneHandedMode,
                                palette = palette,
                                height = (keyHeight * rows.size) + (6.dp * (rows.size - 1)),
                                onExpand = {
                                    performHaptic()
                                    onUpdateSizeConfig { it.copy(oneHandedMode = OneHandedMode.OFF) }
                                },
                                onFlip = {
                                    performHaptic()
                                    onUpdateSizeConfig { it.copy(oneHandedMode = OneHandedMode.RIGHT) }
                                }
                            )
                        }
                    }
                }

                KeyboardPanel.BOTS -> {
                    KeyboardBotsPanel(
                        customBots = customBots,
                        botGroups = botGroups,
                        selectedGroupId = selectedBotGroupId,
                        onSelectGroup = { selectedBotGroupId = it },
                        isAiBusy = state.isAiBusy,
                        palette = palette,
                        height = panelHeight + 14.dp,
                        onRunCustomBot = { bot ->
                            performHaptic()
                            onRunCustomBot(bot)
                        },
                        onRunBuiltinAction = { action ->
                            performHaptic()
                            onRunBuiltinBotAction(action)
                        },
                        onCreateBot = {
                            performHaptic()
                            onOpenCreateBot()
                        },
                        onManageBots = {
                            performHaptic()
                            onOpenBotsManager()
                        },
                        onClose = { onPanelChange(KeyboardPanel.KEYS) }
                    )
                }

                KeyboardPanel.REPLY -> {
                    KeyboardReplyPanel(
                        state = state,
                        palette = palette,
                        height = panelHeight + 14.dp,
                        onDraftChange = onReplyDraftChange,
                        onQuickStyleChange = onReplyQuickStyleChange,
                        onTextTypeChange = onReplyTextTypeChange,
                        onLengthChange = onReplyLengthChange,
                        onToneChange = onReplyToneChange,
                        onGenerate = onGenerateReply,
                        onStop = onStopAiGeneration,
                        onCopy = onCopyProofreadDiff,
                        onClose = { onPanelChange(KeyboardPanel.KEYS) }
                    )
                }

                KeyboardPanel.CLIPBOARD -> {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isArabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                    KeyboardClipboardPanel(
                        items = clipboardItems,
                        searchVisible = state.isClipboardSearchVisible,
                        searchQuery = state.clipboardSearchQuery,
                        listState = clipboardListState,
                        recentListState = if (state.clipboardSearchQuery.isBlank()) {
                            recentClipboardListState
                        } else {
                            filteredClipboardListState
                        },
                        gradualEnabled = gradualPasteConfig.enabled,
                        palette = palette,
                        height = panelHeight,
                        onPaste = {
                            performHaptic()
                            onClipboardPaste(it)
                        },
                        onGradualPaste = {
                            performHaptic()
                            onGradualPaste(it)
                        },
                        onPinToggle = {
                            performHaptic()
                            onClipboardPinToggle(it)
                        },
                        onDelete = {
                            performHaptic()
                            onClipboardDelete(it)
                        },
                        onMovePinned = { clip, direction ->
                            performHaptic()
                            onMovePinned(clip, direction)
                        },
                        onSearchVisibleChange = onClipboardSearchVisibleChange,
                        onSearchQueryChange = onClipboardSearchQueryChange,
                        onClose = { onPanelChange(KeyboardPanel.KEYS) }
                    )
                    }
                }

                KeyboardPanel.QUICK_TOOLS -> {
                    KeyboardQuickToolsPanel(
                        state = state,
                        sizeConfig = sizeConfig,
                        palette = palette,
                        height = panelHeight + 14.dp,
                        onToolClick = { tool ->
                            performHaptic()
                            onQuickToolClick(tool)
                        },
                        onClose = { onPanelChange(KeyboardPanel.KEYS) }
                    )
                }

                KeyboardPanel.PASSWORDS -> {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isArabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        if (vaultPanelOverride != null) {
                            val vaultHeight = maxOf(panelHeight, (LocalConfiguration.current.screenHeightDp * .55f).dp.coerceAtMost(390.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth().heightIn(max = vaultHeight),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                vaultPanelOverride()
                            }
                        } else if (vaultLock == false) {
                            KeyboardPasswordsPanel(
                                entries = passwordEntries,
                                isArabicUi = isArabicUi,
                                palette = palette,
                                height = panelHeight,
                                onInsertCredential = { value ->
                                    performHaptic()
                                    onInsertPasswordCredential(value)
                                },
                                onPasswordInserted = onPasswordInserted,
                                lockEnabled = vaultLockEnabled,
                                unlockSeconds = vaultUnlockSeconds,
                                authenticating = vaultAuthenticating,
                                authFailed = vaultAuthFailed,
                                onToggleVaultLock = onToggleVaultLock,
                                onSetUnlockSeconds = onSetVaultUnlockSeconds,
                                onOpenVaultManager = {
                                    performHaptic()
                                    onOpenPasswordVault()
                                },
                                onClose = { onPanelChange(KeyboardPanel.KEYS) }
                            )
                        }
                    }
                }

                KeyboardPanel.EMOJI -> {
                    KeyboardEmojiPanel(
                        palette = palette,
                        height = panelHeight,
                        isArabicUi = isArabicUi,
                        onEmojiClick = { emoji ->
                            performHaptic()
                            onCommitEmoji(emoji)
                        },
                        onBackspace = {
                            performHaptic()
                            onBackspace()
                        },
                        onClose = { onPanelChange(KeyboardPanel.KEYS) }
                    )
                }

                KeyboardPanel.TRANSLATE_TARGET -> {
                    KeyboardTranslateTargetPanel(
                        selected = state.targetTranslateLang,
                        customLanguages = state.customTranslationLanguages,
                        onAddCustom = onAddCustomTranslationLanguage,
                        palette = palette,
                        height = panelHeight,
                        isArabicUi = isArabicUi,
                        onSelect = {
                            performHaptic()
                            onSelectTranslateTarget(it)
                        },
                        onClose = { onPanelChange(KeyboardPanel.KEYS) }
                    )
                }

                KeyboardPanel.TEXT_DECORATION -> {
                    ArabicDecorationPanel(
                        styles = decorationStyles,
                        selectedIndex = state.decorationStyleIndex,
                        order = state.decorationOrder,
                        onMove = onMoveDecorationStyle,
                        decorationEnabled = state.decorationEnabled,
                        onToggleDecorationEnabled = onToggleDecorationEnabled,
                        palette = palette,
                        height = panelHeight,
                        isArabicUi = isArabicUi,
                        onSelect = { styleIndex ->
                            performHaptic()
                            onDecorationStyleSelected(styleIndex)
                        },
                        onClose = { onPanelChange(KeyboardPanel.KEYS) }
                    )
                }
                KeyboardPanel.TEXT_EDIT -> KeyboardTextEditPanel(
                    palette = palette,
                    height = panelHeight,
                    isArabicUi = isArabicUi,
                    onTool = { tool, selecting ->
                        performHaptic()
                        onTextEditTool(tool, selecting)
                    },
                    onEnter = onEnter,
                    onBackspace = {
                        performHaptic()
                        onBackspace()
                    },
                    onClose = { onPanelChange(KeyboardPanel.KEYS) }
                )

                KeyboardPanel.TOOLBAR_CUSTOMIZE -> {
                    KeyboardToolbarCustomizePanel(
                        initialTab = state.customizeTabIndex,
                        config = toolbarConfig,
                        isArabicUi = isArabicUi,
                        builtinBotOrder = builtinBotOrder,
                        builtinBotHidden = builtinBotHidden,
                        sizeConfig = sizeConfig,
                        themeConfig = themeConfig,
                        gradualPasteConfig = gradualPasteConfig,
                        palette = palette,
                        height = panelHeight + 12.dp,
                        onUpdateToolbar = onUpdateToolbarConfig,
                        onUpdateBuiltinBotOrder = onUpdateBuiltinBotOrder,
                        onUpdateBuiltinBotHidden = onUpdateBuiltinBotHidden,
                        onUpdateSizeConfig = onUpdateSizeConfig,
                        onSetKeyShape = onSetKeyShape,
                        onUpdateGradualPasteConfig = onUpdateGradualPasteConfig,
                        onClose = { onPanelChange(KeyboardPanel.KEYS) }
                    )
                }

                KeyboardPanel.PROOFREAD_DIFF -> {
                    val review = state.proofreadReview
                    if (review != null) {
                        CompositionLocalProvider(
                            LocalLayoutDirection provides if (isArabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr
                        ) {
                        KeyboardProofreadDiffPanel(
                            review = review,
                            palette = palette,
                            height = panelHeight,
                            customBots = customBots,
                            builtinBotOrder = builtinBotOrder.filterNot { it in builtinBotHidden },
                            onRunCustomBot = { bot ->
                                performHaptic()
                                onRunCustomBot(bot)
                            },
                            onRunBuiltinAction = { action ->
                                performHaptic()
                                onRunBuiltinBotAction(action)
                            },
                            onApply = {
                                performHaptic()
                                onApplyProofreadDiff()
                            },
                            onApplyGradually = {
                                if (sizeConfig.hapticFeedback) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                }
                                onApplyProofreadDiffGradually()
                            },
                            onCopy = {
                                performHaptic()
                                onCopyProofreadDiff()
                            },
                            onUndoApplied = {
                                performHaptic()
                                onUndoAppliedReview()
                            },
                            onRedoApplied = {
                                performHaptic()
                                onRedoAppliedReview()
                            },
                            onRegenerate = {
                                performHaptic()
                                onRegenerateReview()
                            },
                            onChangeTargetLanguage = {
                                performHaptic()
                                onPanelChange(KeyboardPanel.TRANSLATE_TARGET)
                            },
                            isBusy = state.isAiBusy,
                            onClose = {
                                performHaptic()
                                onDismissProofreadDiff()
                            }
                        )
                        }
                    } else {
                        onPanelChange(KeyboardPanel.KEYS)
                    }
                }
            }
        }
    }
        AnimatedVisibility(
            visible = state.statusMessage != null && !state.isAiBusy,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 44.dp)
        ) {
            val msg = state.statusMessage.orEmpty()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 2.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (state.isErrorStatus) Color(0xFFEF4444).copy(alpha = 0.94f)
                        else palette.accent.copy(alpha = 0.94f)
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = msg,
                    color = readableColor(if (state.isErrorStatus) Color.White else palette.text,
                        if (state.isErrorStatus) Color(0xFFEF4444).copy(alpha = 0.94f) else palette.accent.copy(alpha = 0.94f), palette.background),
                    fontSize = 11.sp,
                    fontFamily = LocalBayanFontFamily.current,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (state.isGradualPasting) {
                    Surface(
                        onClick = onStopGradualPaste,
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF7F1D1D)
                    ) {
                        Text(
                            text = "إيقاف",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = LocalBayanFontFamily.current,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else if (state.gradualPasteDisabledPrompt) {
                    Surface(
                        onClick = onOpenGradualPasteSettings,
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF1D4ED8)
                    ) {
                        Text(
                            text = "تفعيل ⚡",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = LocalBayanFontFamily.current,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }
        AnimatedVisibility(
            visible = state.isAiBusy && !isPreviewMode,
            modifier = Modifier.align(Alignment.Center),
            enter = fadeIn(tween(160)) + scaleIn(tween(160), initialScale = 0.94f),
            exit = fadeOut(tween(120)) + scaleOut(tween(120), targetScale = 0.96f)
        ) {
            val progressImageLoader = remember(context) {
                ImageLoader.Builder(context)
                    .components { add(GifDecoder.Factory()) }
                    .build()
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.key.copy(alpha = 0.98f),
                contentColor = palette.text,
                border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.65f)),
                shadowElevation = 8.dp,
                modifier = Modifier.padding(horizontal = 20.dp).widthIn(max = 330.dp)
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 9.dp, top = 9.dp, bottom = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    AsyncImage(
                        model = com.example.R.drawable.ic_ai_loading,
                        imageLoader = progressImageLoader,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = state.statusMessage.orEmpty().ifBlank {
                                if (isArabicUi) "جارٍ التنفيذ…" else "Working…"
                            },
                            color = palette.text,
                            fontSize = 11.sp,
                            lineHeight = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = LocalBayanFontFamily.current,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isArabicUi) "يمكنك إيقاف العملية الآن" else "You can stop this anytime",
                            color = palette.text.copy(alpha = 0.68f),
                            fontSize = 9.sp,
                            lineHeight = 11.sp,
                            fontFamily = LocalBayanFontFamily.current,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        onClick = onStopAiGeneration,
                        shape = CircleShape,
                        color = Color(0xFFB3261E),
                        contentColor = Color.White,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Stop,
                                contentDescription = if (isArabicUi) "إيقاف التوليد" else "Stop generation",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    }
    }
}

@Composable
private fun KeyboardToolbar(
    state: KeyboardUiState,
    toolbarConfig: ToolbarVisibilityConfig,
    sizeConfig: KeyboardSizeConfig,
    customBots: List<CustomBotItem>,
    botGroups: List<com.example.data.model.BotGroupItem>,
    botToolbarOrder: List<String>,
    selectedBotGroupId: Long?,
    palette: ResolvedKeyboardPalette,
    isArabicUi: Boolean,
    isPreviewMode: Boolean,
    onQuickToolClick: (QuickInputTool) -> Unit,
    onQuickToolsExpandedChange: (Boolean) -> Unit,
    onProofreadClick: () -> Unit,
    onRunCustomBot: (CustomBotItem) -> Unit,
    onVoiceClick: () -> Unit,
    onToggleTranslateTarget: () -> Unit,
    onUndoAiClick: () -> Unit,
    onPanelChange: (KeyboardPanel) -> Unit,
    onOpenBotGroup: (Long) -> Unit,
    onMoveToolbarEntry: (String, List<String>, Int, Boolean) -> Unit,
) {
    val visibleActions = remember(toolbarConfig) {
        toolbarConfig.visibleToolbarActions()
    }
    val originalToolbarActions = visibleActions.filterNot { it.isQuickInputTool }
    val selectedQuickTools = visibleActions.filter { it.isQuickInputTool }
    val primaryActions = (if (!sizeConfig.quickToolsSecondRow && sizeConfig.quickToolsExpanded) {
        visibleActions
    } else {
        originalToolbarActions
    })
        .let { if (isArabicUi) it.asReversed() else it }
    val secondaryActions = (if (sizeConfig.quickToolsSecondRow) selectedQuickTools else emptyList())
        .let { if (isArabicUi) it.asReversed() else it }
    val pinnedBots = remember(customBots) {
        customBots.filter { it.isPinnedToToolbar && it.isVisible }
    }
    val entries = remember(primaryActions, pinnedBots, botGroups, botToolbarOrder, state.canUndoAi, sizeConfig.incognitoMode, toolbarConfig.hiddenControls) {
        orderedBotToolbarEntries(primaryActions, pinnedBots, botGroups, botToolbarOrder,
            showUndo = state.canUndoAi && toolbarConfig.isControlVisible("control:undo"),
            showIncognito = sizeConfig.incognitoMode && toolbarConfig.isControlVisible("control:incognito"),
            includeCustomize = toolbarConfig.isControlVisible("control:customize"))
    }
    val entryKeys = entries.map { it.key }
    val entryBounds = remember { mutableMapOf<String, Rect>() }
    var toolbarBounds by remember { mutableStateOf<Rect?>(null) }
    val toolbarScroll = rememberScrollState()
    val toolbarScope = rememberCoroutineScope()
    val quickToolbarScroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.toolbarBackground)
            .padding(vertical = 3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
        // User-reorderable toolbar actions (horizontal scroll if needed)
        Row(
            modifier = Modifier
                .weight(1f)
                .onGloballyPositioned { toolbarBounds = it.boundsInWindow() }
                .horizontalScroll(toolbarScroll)
                .testTag("keyboard_primary_toolbar"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            entries.forEachIndexed { entryIndex, entry ->
                val entryKey = entry.key
                var dragOffset by remember(entryKey) { mutableFloatStateOf(0f) }
                var dragDistance by remember(entryKey) { mutableFloatStateOf(0f) }
                var startCenter by remember(entryKey) { mutableFloatStateOf(0f) }
                var startScroll by remember(entryKey) { mutableIntStateOf(0) }
                val moveModifier = Modifier.pointerInput(entryKey, entryKeys, isArabicUi) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                dragDistance = 0f
                                dragOffset = 0f
                                startScroll = toolbarScroll.value
                                startCenter = entryBounds[entryKey]?.center?.x ?: 0f
                            },
                            onDrag = { change, amount ->
                                change.consume()
                                dragDistance += amount.x
                                dragOffset = dragDistance + (toolbarScroll.value - startScroll)
                                val fingerX = startCenter + dragDistance
                                toolbarBounds?.let { bounds ->
                                    val delta = when {
                                        fingerX < bounds.left + 28.dp.toPx() -> -18.dp.toPx()
                                        fingerX > bounds.right - 28.dp.toPx() -> 18.dp.toPx()
                                        else -> 0f
                                    }
                                    if (delta != 0f) toolbarScope.launch { toolbarScroll.scrollBy(delta) }
                                }
                            },
                            onDragEnd = {
                                if (kotlin.math.abs(dragDistance) > 4.dp.toPx()) {
                                    val dropX = startCenter + dragDistance
                                    val target = entryKeys.filter { it != entryKey }.count { key ->
                                        entryBounds[key]?.center?.x?.let { it < dropX } == true
                                    }
                                    onMoveToolbarEntry(entryKey, entryKeys, target, isArabicUi)
                                }
                                dragOffset = 0f
                                dragDistance = 0f
                            },
                            onDragCancel = { dragOffset = 0f; dragDistance = 0f }
                        )
                    }.semantics {
                        customActions = listOfNotNull(
                            if (entryIndex > 0) CustomAccessibilityAction(if (isArabicUi) "نقل لليسار" else "Move left") {
                                onMoveToolbarEntry(entryKey, entryKeys, entryIndex - 1, isArabicUi); true
                            } else null,
                            if (entryIndex < entryKeys.lastIndex) CustomAccessibilityAction(if (isArabicUi) "نقل لليمين" else "Move right") {
                                onMoveToolbarEntry(entryKey, entryKeys, entryIndex + 1, isArabicUi); true
                            } else null
                        )
                    }
                Box(
                    modifier = Modifier.onGloballyPositioned {
                        val origin = it.positionInWindow()
                        entryBounds[entryKey] = Rect(origin.x, origin.y, origin.x + it.size.width, origin.y + it.size.height)
                    }.testTag("keyboard_toolbar_entry_$entryKey")
                        .then(moveModifier).zIndex(if (dragOffset != 0f) 1f else 0f)
                        .graphicsLayer { translationX = dragOffset }
                ) {
                when (entry) {
                BotToolbarEntry.Customize -> {
                    ToolbarIconButton(
                        icon = toolbarIconFor(toolbarConfig.iconOverrides[CUSTOMIZE_TOOLBAR_ICON_KEY]) ?: Icons.Rounded.Tune,
                        contentDescription = "Customize Toolbar Icons & Number Row",
                        active = state.panel == KeyboardPanel.TOOLBAR_CUSTOMIZE,
                        palette = palette, isPreviewMode = isPreviewMode,
                        iconScale = sizeConfig.toolbarIconScale, style = sizeConfig.toolbarButtonStyle,
                        onClick = {
                            onPanelChange(if (state.panel == KeyboardPanel.TOOLBAR_CUSTOMIZE) KeyboardPanel.KEYS else KeyboardPanel.TOOLBAR_CUSTOMIZE)
                        }
                    )
                }
                BotToolbarEntry.Incognito -> {
                    Surface(shape = RoundedCornerShape(8.dp), color = Color(0xFF8B5CF6).copy(alpha = 0.25f),
                        modifier = Modifier.height(if (isPreviewMode) 26.dp else 30.dp)) {
                        Box(Modifier.padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Shield, contentDescription = "Incognito Mode Active",
                                tint = Color(0xFFC4B5FD), modifier = Modifier.size(14.dp * sizeConfig.toolbarIconScale))
                        }
                    }
                }
                BotToolbarEntry.Undo -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(if (isPreviewMode) 28.dp else KeyboardToolbarButtonSize)
                            .clip(toolbarStyleShape(sizeConfig.toolbarButtonStyle))
                            .background(toolbarStyleColor(sizeConfig.toolbarButtonStyle, palette))
                            .clickable(onClick = onUndoAiClick)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = if (state.activeLanguage == KeyboardLanguage.ARABIC) "تراجع" else "Undo",
                            tint = toolbarStyleContentColor(sizeConfig.toolbarButtonStyle, palette),
                            modifier = Modifier.size(18.dp * sizeConfig.toolbarIconScale))
                    }
                }
                is BotToolbarEntry.Group -> {
                val group = entry.group
                val groupActive = state.panel == KeyboardPanel.BOTS && selectedBotGroupId == group.id
                val groupContentColor = toolbarStyleContentColor(sizeConfig.toolbarButtonStyle, palette, active = groupActive)
                Surface(
                    onClick = { onOpenBotGroup(group.id) },
                    shape = toolbarStyleShape(sizeConfig.toolbarButtonStyle),
                    color = toolbarStyleColor(sizeConfig.toolbarButtonStyle, palette, active = groupActive),
                    contentColor = groupContentColor,
                    border = if (groupActive) BorderStroke(1.5.dp, groupContentColor.copy(alpha = 0.8f)) else toolbarStyleBorder(sizeConfig.toolbarButtonStyle, palette),
                    shadowElevation = toolbarStyleElevation(sizeConfig.toolbarButtonStyle),
                    modifier = Modifier.height(if (isPreviewMode) 28.dp else KeyboardToolbarButtonSize).widthIn(max = 96.dp).testTag("keyboard_bot_group_${group.id}")
                ) {
                    CompositionLocalProvider(LocalLayoutDirection provides if (isArabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(painterResource(com.example.R.drawable.ic_bot_group), contentDescription = null, tint = groupContentColor, modifier = Modifier.size(16.dp * sizeConfig.toolbarIconScale))
                            Text(group.name, color = groupContentColor, fontSize = if (isPreviewMode) 8.sp else 10.sp, fontFamily = LocalBayanFontFamily.current, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                }
                is BotToolbarEntry.Bot -> {
                    val bot = entry.bot
                    ToolbarBotIconButton(
                        icon = botIconVector(bot.iconOption), contentDescription = bot.name,
                        iconColor = Color(bot.accentArgb), active = false, enabled = !state.isAiBusy,
                        size = if (isPreviewMode) 28.dp else KeyboardToolbarButtonSize,
                        iconSize = (if (isPreviewMode) 15f else 18f).dp * sizeConfig.toolbarIconScale,
                        style = sizeConfig.toolbarButtonStyle, palette = palette, onClick = { onRunCustomBot(bot) }
                    )
                }
                is BotToolbarEntry.Action -> {
                val action = entry.action
                val customIcon = toolbarIconFor(toolbarConfig.iconOverrides[action.id])
                when (action) {
                    ToolbarAction.PROOFREAD -> {
                        val buttonSize = if (isPreviewMode) 28.dp else KeyboardToolbarButtonSize
                        val neonColor = Color(0xFFFF6BD6)
                        val contentColor = toolbarStyleContentColor(sizeConfig.toolbarButtonStyle, palette, neonColor)
                        val buttonShape = toolbarStyleShape(sizeConfig.toolbarButtonStyle)
                        Surface(
                            onClick = onProofreadClick,
                            enabled = !state.isAiBusy,
                            shape = buttonShape,
                            color = toolbarStyleColor(sizeConfig.toolbarButtonStyle, palette),
                            contentColor = contentColor,
                            border = toolbarStyleBorder(sizeConfig.toolbarButtonStyle, palette, neonColor),
                            shadowElevation = toolbarStyleElevation(sizeConfig.toolbarButtonStyle),
                            modifier = Modifier.height(buttonSize)
                                .graphicsLayer { alpha = if (state.isAiBusy) 0.72f else 1f }
                        ) {
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (
                                    isArabicUi && sizeConfig.toolbarButtonStyle == KeyboardToolbarButtonStyle.GOLD_CAPSULE
                                ) LayoutDirection.Rtl else LayoutDirection.Ltr
                            ) {
                                Row(
                                    modifier = Modifier.padding(
                                        horizontal = if (sizeConfig.toolbarButtonStyle == KeyboardToolbarButtonStyle.GOLD_CAPSULE) 8.dp
                                        else if (isPreviewMode) 7.dp else 8.dp
                                    ),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(
                                        if (sizeConfig.toolbarButtonStyle == KeyboardToolbarButtonStyle.GOLD_CAPSULE) 4.dp
                                        else if (isPreviewMode) 3.dp else 6.dp
                                    )
                                ) {
                                    if (state.isAiBusy) {
                                        CircularProgressIndicator(
                                            color = contentColor,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size((if (isPreviewMode) 11.dp else 16.dp) * sizeConfig.toolbarIconScale)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = customIcon ?: Icons.Rounded.AutoFixHigh,
                                            contentDescription = if (isArabicUi) "تصحيح" else "AI Proofread",
                                            tint = contentColor,
                                            modifier = Modifier.size(14.dp * sizeConfig.toolbarIconScale)
                                        )
                                    }
                                    Text(
                                        text = if (isArabicUi) "تصحيح" else "Proofread",
                                        color = contentColor,
                                        fontSize = when {
                                            isPreviewMode -> 8.sp
                                            sizeConfig.toolbarButtonStyle == KeyboardToolbarButtonStyle.GOLD_CAPSULE -> 13.sp
                                            else -> 11.sp
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    ToolbarAction.BOTS -> {
                        val active = state.panel == KeyboardPanel.BOTS
                        ToolbarIconButton(
                            icon = customIcon ?: Icons.Rounded.SmartToy,
                            contentDescription = "AI Bots Assistant",
                            active = active,
                            palette = palette,
                            isPreviewMode = isPreviewMode,
                            iconScale = sizeConfig.toolbarIconScale,
                            style = sizeConfig.toolbarButtonStyle,
                            showActiveIndicator = true,
                            onClick = {
                                onPanelChange(
                                    if (active) KeyboardPanel.KEYS else KeyboardPanel.BOTS
                                )
                            }
                        )
                    }

                    ToolbarAction.CLIPBOARD -> {
                        ToolbarIconButton(
                            icon = customIcon,
                            iconRes = if (customIcon == null) com.example.R.drawable.ic_ks_clipboard else null,
                            contentDescription = "Clipboard",
                            active = state.panel == KeyboardPanel.CLIPBOARD,
                            palette = palette,
                            isPreviewMode = isPreviewMode,
                            iconScale = sizeConfig.toolbarIconScale,
                            style = sizeConfig.toolbarButtonStyle,
                            fixedBlueCircle = true,
                            onClick = {
                                onPanelChange(
                                    if (state.panel == KeyboardPanel.CLIPBOARD) KeyboardPanel.KEYS
                                    else KeyboardPanel.CLIPBOARD
                                )
                            }
                        )
                    }

                    ToolbarAction.TEXT_EDIT -> {
                        ToolbarIconButton(
                            icon = customIcon,
                            iconRes = if (customIcon == null) com.example.R.drawable.ic_toolbar_text_edit else null,
                            contentDescription = if (isArabicUi) "تعديل النص" else "Text Edit",
                            active = state.panel == KeyboardPanel.TEXT_EDIT,
                            palette = palette,
                            isPreviewMode = isPreviewMode,
                            iconScale = sizeConfig.toolbarIconScale,
                            style = sizeConfig.toolbarButtonStyle,
                            fixedBlueCircle = true,
                            onClick = {
                                onPanelChange(
                                    if (state.panel == KeyboardPanel.TEXT_EDIT) KeyboardPanel.KEYS
                                    else KeyboardPanel.TEXT_EDIT
                                )
                            }
                        )
                    }

                    ToolbarAction.QUICK_TOOLS -> {
                        ToolbarIconButton(
                            icon = customIcon,
                            iconRes = if (customIcon == null) com.example.R.drawable.ic_toolbar_edit_text_mode else null,
                            contentDescription = if (isArabicUi) "أدوات الإدخال السريعة" else "Quick input tools",
                            active = state.panel == KeyboardPanel.QUICK_TOOLS,
                            palette = palette,
                            isPreviewMode = isPreviewMode,
                            iconScale = sizeConfig.toolbarIconScale,
                            style = sizeConfig.toolbarButtonStyle,
                            fixedBlueCircle = true,
                            onClick = {
                                onPanelChange(
                                    if (state.panel == KeyboardPanel.QUICK_TOOLS) KeyboardPanel.KEYS
                                    else KeyboardPanel.QUICK_TOOLS
                                )
                            }
                        )
                    }

                    ToolbarAction.VOICE -> {
                        val micActive = state.isVoiceListening
                        val btnSize = if (isPreviewMode) 28.dp else KeyboardToolbarButtonSize
                        Box(
                            modifier = Modifier
                                .size(btnSize)
                                .clip(toolbarStyleShape(sizeConfig.toolbarButtonStyle))
                                .background(toolbarStyleColor(sizeConfig.toolbarButtonStyle, palette))
                                .toolbarStyleBorder(sizeConfig.toolbarButtonStyle, palette)
                                .clickable(onClick = onVoiceClick),
                            contentAlignment = Alignment.Center
                        ) {
                            if (customIcon == null) {
                                Icon(painterResource(com.example.R.drawable.ic_ks_voice), "Voice Typing",
                                    tint = toolbarStyleContentColor(sizeConfig.toolbarButtonStyle, palette),
                                    modifier = Modifier.size((if (isPreviewMode) 15f else 18f).dp * sizeConfig.toolbarIconScale))
                            } else {
                                Icon(customIcon, "Voice Typing",
                                    tint = toolbarStyleContentColor(sizeConfig.toolbarButtonStyle, palette),
                                    modifier = Modifier.size((if (isPreviewMode) 15f else 18f).dp * sizeConfig.toolbarIconScale))
                            }
                            if (micActive) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(2.dp)
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFEF4444))
                                )
                            }
                        }
                    }

                    ToolbarAction.PASSWORDS -> {
                        ToolbarIconButton(
                            icon = customIcon,
                            iconRes = if (customIcon == null) com.example.R.drawable.ic_ks_password else null,
                            contentDescription = "Password Manager",
                            active = state.panel == KeyboardPanel.PASSWORDS,
                            palette = palette,
                            isPreviewMode = isPreviewMode,
                            iconScale = sizeConfig.toolbarIconScale,
                            style = sizeConfig.toolbarButtonStyle,
                            fixedBlueCircle = true,
                            onClick = {
                                onPanelChange(
                                    if (state.panel == KeyboardPanel.PASSWORDS) KeyboardPanel.KEYS
                                    else KeyboardPanel.PASSWORDS
                                )
                            }
                        )
                    }

                    ToolbarAction.TRANSLATE -> {
                        val neonColor = Color(0xFF54E8FF)
                        val isActive = state.panel == KeyboardPanel.TRANSLATE_TARGET
                        Box(
                            modifier = Modifier
                                .height(if (isPreviewMode) 28.dp else 34.dp)
                                .toolbarStyleBackground(sizeConfig.toolbarButtonStyle, palette, isActive)
                                .toolbarStyleBorder(sizeConfig.toolbarButtonStyle, palette, neonColor)
                                .clickable(enabled = !state.isAiBusy, onClick = onToggleTranslateTarget),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = customIcon ?: Icons.Rounded.Translate,
                                    contentDescription = "Translate ${state.targetTranslateLang.labelAr}",
                                    tint = toolbarStyleContentColor(
                                        sizeConfig.toolbarButtonStyle,
                                        palette,
                                        neonColor,
                                        active = isActive
                                    ),
                                    modifier = Modifier.size(14.dp * sizeConfig.toolbarIconScale)
                                )
                                Text(
                                    text = state.targetTranslateLang.flagEmoji,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }

                    ToolbarAction.EMOJI -> {
                        ToolbarIconButton(
                            icon = customIcon ?: Icons.Rounded.EmojiEmotions,
                            contentDescription = "Emoji",
                            active = state.panel == KeyboardPanel.EMOJI,
                            palette = palette,
                            isPreviewMode = isPreviewMode,
                            iconScale = sizeConfig.toolbarIconScale,
                            style = sizeConfig.toolbarButtonStyle,
                            fixedBlueCircle = true,
                            onClick = {
                                onPanelChange(
                                    if (state.panel == KeyboardPanel.EMOJI) KeyboardPanel.KEYS
                                    else KeyboardPanel.EMOJI
                                )
                            }
                        )
                    }

                    ToolbarAction.TEXT_DECORATION -> {
                        ToolbarIconButton(
                            icon = customIcon,
                            iconRes = if (customIcon == null) com.example.R.drawable.ic_toolbar_decoration else null,
                            contentDescription = if (isArabicUi) "زخرفة الكتابة" else "Text decoration",
                            active = state.panel == KeyboardPanel.TEXT_DECORATION || (state.decorationEnabled && state.decorationStyleIndex > 0),
                            palette = palette,
                            isPreviewMode = isPreviewMode,
                            iconScale = sizeConfig.toolbarIconScale,
                            style = sizeConfig.toolbarButtonStyle,
                            fixedBlueCircle = true,
                            onClick = {
                                onPanelChange(
                                    if (state.panel == KeyboardPanel.TEXT_DECORATION) KeyboardPanel.KEYS
                                    else KeyboardPanel.TEXT_DECORATION
                                )
                            }
                        )
                    }

                    ToolbarAction.SETTINGS -> {
                        ToolbarIconButton(
                            icon = customIcon,
                            iconRes = if (customIcon == null) com.example.R.drawable.ic_ks_setting else null,
                            contentDescription = "Keyboard Settings",
                            active = false,
                            palette = palette,
                            isPreviewMode = isPreviewMode,
                            iconScale = sizeConfig.toolbarIconScale,
                            style = sizeConfig.toolbarButtonStyle,
                            fixedBlueCircle = true,
                            onClick = { onPanelChange(KeyboardPanel.SETTINGS) }
                        )
                    }
                    else -> {
                        action.quickInputTool()?.let { tool ->
                            ToolbarQuickToolButton(
                                tool = tool,
                                isPreviewMode = isPreviewMode,
                                iconScale = sizeConfig.toolbarIconScale,
                                style = sizeConfig.toolbarButtonStyle, palette = palette,
                                onClick = { onQuickToolClick(tool) }
                            )
                        }
                    }
                }
                }
                }
                }
            }
        }
        if (!sizeConfig.quickToolsSecondRow && selectedQuickTools.isNotEmpty()) {
            QuickToolsExpandButton(sizeConfig.quickToolsExpanded, isArabicUi, palette) {
                onQuickToolsExpandedChange(!sizeConfig.quickToolsExpanded)
            }
        }
        }
        if (secondaryActions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f).height(1.dp).background(palette.text.copy(alpha = 0.25f)).testTag("quick_tools_separator"))
                QuickToolsExpandButton(sizeConfig.quickToolsExpanded, isArabicUi, palette) {
                    onQuickToolsExpandedChange(!sizeConfig.quickToolsExpanded)
                }
            }
            if (sizeConfig.quickToolsExpanded) {
            KeyboardQuickToolbarRow(
                actions = secondaryActions,
                isPreviewMode = isPreviewMode,
                iconScale = sizeConfig.toolbarIconScale,
                style = sizeConfig.toolbarButtonStyle,
                palette = palette,
                onQuickToolClick = onQuickToolClick,
                onMoveToolbarEntry = onMoveToolbarEntry,
                isArabicUi = isArabicUi,
                scrollState = quickToolbarScroll
            )
            }
        }
    }
}

@Composable
private fun QuickToolsExpandButton(
    expanded: Boolean,
    isArabicUi: Boolean,
    palette: ResolvedKeyboardPalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(28.dp).clip(CircleShape)
            .clickable(onClick = onClick).testTag("quick_tools_expand_toggle"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = if (expanded) {
                if (isArabicUi) "طي أدوات الإدخال السريعة" else "Collapse quick input tools"
            } else {
                if (isArabicUi) "إظهار أدوات الإدخال السريعة" else "Expand quick input tools"
            },
            tint = palette.text, modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun KeyboardQuickToolbarRow(
    actions: List<ToolbarAction>,
    isPreviewMode: Boolean,
    iconScale: Float,
    style: KeyboardToolbarButtonStyle,
    palette: ResolvedKeyboardPalette,
    onQuickToolClick: (QuickInputTool) -> Unit,
    onMoveToolbarEntry: (String, List<String>, Int, Boolean) -> Unit,
    isArabicUi: Boolean,
    scrollState: androidx.compose.foundation.ScrollState
) {
    val keys = actions.map { "action:${it.id}" }
    val bounds = remember { mutableMapOf<String, Rect>() }
    var rowBounds by remember { mutableStateOf<Rect?>(null) }
    val scope = rememberCoroutineScope()
    Row(
        modifier = Modifier.fillMaxWidth().onGloballyPositioned { rowBounds = it.boundsInWindow() }
            .horizontalScroll(scrollState).padding(horizontal = 6.dp, vertical = 2.dp).testTag("keyboard_quick_tools_row"),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        actions.forEachIndexed { index, action ->
            action.quickInputTool()?.let { tool ->
                val key = "action:${action.id}"
                var offset by remember(key) { mutableFloatStateOf(0f) }
                var distance by remember(key) { mutableFloatStateOf(0f) }
                var startCenter by remember(key) { mutableFloatStateOf(0f) }
                var startScroll by remember(key) { mutableIntStateOf(0) }
                Box(
                    modifier = Modifier.onGloballyPositioned { bounds[key] = it.boundsInWindow() }
                        .testTag("keyboard_quick_tool_${action.id}")
                        .pointerInput(key, keys, isArabicUi) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    distance = 0f
                                    offset = 0f
                                    startScroll = scrollState.value
                                    startCenter = bounds[key]?.center?.x ?: 0f
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    distance += amount.x
                                    offset = distance + scrollState.value - startScroll
                                    val fingerX = startCenter + distance
                                    rowBounds?.let { viewport ->
                                        val delta = when {
                                            fingerX < viewport.left + 28.dp.toPx() -> -18.dp.toPx()
                                            fingerX > viewport.right - 28.dp.toPx() -> 18.dp.toPx()
                                            else -> 0f
                                        }
                                        if (delta != 0f) scope.launch { scrollState.scrollBy(delta) }
                                    }
                                },
                                onDragEnd = {
                                    if (kotlin.math.abs(distance) > 4.dp.toPx()) {
                                        val target = keys.filter { it != key }.count {
                                            bounds[it]?.center?.x?.let { x -> x < startCenter + distance } == true
                                        }
                                        onMoveToolbarEntry(key, keys, target, isArabicUi)
                                    }
                                    offset = 0f
                                    distance = 0f
                                },
                                onDragCancel = { offset = 0f; distance = 0f }
                            )
                        }.semantics {
                            customActions = listOfNotNull(
                                if (index > 0) CustomAccessibilityAction(if (isArabicUi) "نقل لليسار" else "Move left") {
                                    onMoveToolbarEntry(key, keys, index - 1, isArabicUi); true
                                } else null,
                                if (index < keys.lastIndex) CustomAccessibilityAction(if (isArabicUi) "نقل لليمين" else "Move right") {
                                    onMoveToolbarEntry(key, keys, index + 1, isArabicUi); true
                                } else null
                            )
                        }.zIndex(if (offset != 0f) 1f else 0f).graphicsLayer { translationX = offset }
                ) {
                ToolbarQuickToolButton(tool, isPreviewMode, iconScale, style, palette) { onQuickToolClick(tool) }
                }
            }
        }
    }
}

private fun extraToolbarShape(style: KeyboardToolbarButtonStyle): androidx.compose.ui.graphics.Shape =
    when (style.appearance?.family) {
        ToolbarStyleFamily.CIRCLE, ToolbarStyleFamily.OUTLINE_CIRCLE -> CircleShape
        ToolbarStyleFamily.SQUARE, ToolbarStyleFamily.VINTAGE -> RoundedCornerShape(3.dp)
        ToolbarStyleFamily.CAPSULE -> RoundedCornerShape(percent = 50)
        ToolbarStyleFamily.OUTLINE_ROUNDED -> RoundedCornerShape(11.dp)
        ToolbarStyleFamily.SOFT -> RoundedCornerShape(16.dp)
        ToolbarStyleFamily.DARK -> RoundedCornerShape(7.dp)
        ToolbarStyleFamily.LIGHT -> RoundedCornerShape(topStart = 16.dp, topEnd = 6.dp, bottomEnd = 16.dp, bottomStart = 6.dp)
        ToolbarStyleFamily.CHAMFER -> DoubleChamferKeyShape
        null -> RoundedCornerShape(9.dp)
    }

internal fun extraToolbarFill(style: KeyboardToolbarButtonStyle, palette: ResolvedKeyboardPalette?, active: Boolean = false): Color {
    val spec = requireNotNull(style.appearance)
    val tone = Color(spec.colorArgb)
    val key = palette?.key ?: Color(0xFF252A34)
    val base = when (spec.family) {
        ToolbarStyleFamily.CIRCLE, ToolbarStyleFamily.SQUARE, ToolbarStyleFamily.CAPSULE, ToolbarStyleFamily.CHAMFER -> tone
        ToolbarStyleFamily.OUTLINE_CIRCLE, ToolbarStyleFamily.OUTLINE_ROUNDED -> key
        ToolbarStyleFamily.SOFT -> lerp(key, tone, .30f)
        ToolbarStyleFamily.DARK -> lerp(Color(0xFF111923), tone, .32f)
        ToolbarStyleFamily.LIGHT -> lerp(Color(0xFFFFFAF2), tone, .20f)
        ToolbarStyleFamily.VINTAGE -> lerp(key, tone, .35f)
    }
    return if (active) lerp(base, if (base.luminance() > .45f) Color.Black else Color.White, .14f) else base
}

private fun extraToolbarBorder(style: KeyboardToolbarButtonStyle, palette: ResolvedKeyboardPalette?): BorderStroke? {
    val spec = style.appearance ?: return null
    val base = extraToolbarFill(style, palette)
    val tone = readableColor(Color(spec.colorArgb), base, palette?.background ?: Color(0xFF151922))
    return when (spec.family) {
        ToolbarStyleFamily.OUTLINE_CIRCLE, ToolbarStyleFamily.OUTLINE_ROUNDED -> BorderStroke(1.5.dp, tone)
        ToolbarStyleFamily.VINTAGE, ToolbarStyleFamily.LIGHT, ToolbarStyleFamily.CHAMFER -> BorderStroke(1.dp, tone.copy(alpha = .8f))
        else -> null
    }
}

private fun toolbarStyleShape(style: KeyboardToolbarButtonStyle): androidx.compose.ui.graphics.Shape = when (style) {
    KeyboardToolbarButtonStyle.BLUE_CIRCLES, KeyboardToolbarButtonStyle.THEME_CIRCLES -> CircleShape
    KeyboardToolbarButtonStyle.CLASSIC -> RoundedCornerShape(9.dp)
    KeyboardToolbarButtonStyle.SOFT_KEYS -> RoundedCornerShape(13.dp)
    KeyboardToolbarButtonStyle.GLASS -> RoundedCornerShape(18.dp)
    KeyboardToolbarButtonStyle.OUTLINE -> RoundedCornerShape(12.dp)
    KeyboardToolbarButtonStyle.NEON -> RoundedCornerShape(14.dp)
    KeyboardToolbarButtonStyle.GOLD_CHAMPAGNE -> RoundedCornerShape(14.dp)
    KeyboardToolbarButtonStyle.GOLD_OUTLINE -> RoundedCornerShape(12.dp)
    KeyboardToolbarButtonStyle.GOLD_CAPSULE -> RoundedCornerShape(percent = 50)
    KeyboardToolbarButtonStyle.GOLD_BRONZE -> RoundedCornerShape(13.dp)
    KeyboardToolbarButtonStyle.GOLD_MINIMAL -> RoundedCornerShape(10.dp)
    KeyboardToolbarButtonStyle.CYBER_GLASS -> RoundedCornerShape(16.dp)
    KeyboardToolbarButtonStyle.TITANIUM_DECK -> RoundedCornerShape(7.dp)
    KeyboardToolbarButtonStyle.SWISS_MINIMAL -> RoundedCornerShape(5.dp)
    KeyboardToolbarButtonStyle.HOLOGRAPHIC -> RoundedCornerShape(18.dp)
    KeyboardToolbarButtonStyle.SOFT_MORPH -> RoundedCornerShape(15.dp)
    KeyboardToolbarButtonStyle.INDUSTRIAL_CONTROL -> DoubleChamferKeyShape
    KeyboardToolbarButtonStyle.AURORA_FLOW -> RoundedCornerShape(16.dp)
    KeyboardToolbarButtonStyle.NEO_TERMINAL -> RoundedCornerShape(4.dp)
    else -> extraToolbarShape(style)
}

private fun toolbarStyleColor(
    style: KeyboardToolbarButtonStyle,
    palette: ResolvedKeyboardPalette?,
    active: Boolean = false
): Color = when (style) {
    KeyboardToolbarButtonStyle.BLUE_CIRCLES -> KeyboardToolbarButtonColor
    KeyboardToolbarButtonStyle.THEME_CIRCLES -> palette?.accent ?: KeyboardToolbarButtonColor
    KeyboardToolbarButtonStyle.CLASSIC, KeyboardToolbarButtonStyle.SOFT_KEYS ->
        if (active && palette != null) palette.accent.copy(alpha = .25f) else palette?.specialKey ?: KeyboardToolbarButtonColor
    KeyboardToolbarButtonStyle.GLASS -> palette?.key?.copy(alpha = .78f) ?: KeyboardToolbarButtonColor
    KeyboardToolbarButtonStyle.OUTLINE -> if (active && palette != null) palette.accent.copy(alpha = .16f) else Color.Transparent
    KeyboardToolbarButtonStyle.NEON -> Color(0xFF101A24)
    KeyboardToolbarButtonStyle.GOLD_CHAMPAGNE -> if (palette?.isDark == true) Color(0xFF3A3326) else Color(0xFFF2EBDD)
    KeyboardToolbarButtonStyle.GOLD_OUTLINE -> if (active) toolbarGoldColor(style, palette).copy(alpha = .14f) else Color.Transparent
    KeyboardToolbarButtonStyle.GOLD_CAPSULE -> if (palette?.isDark == true) Color(0xFF5A4928) else Color(0xFFE9D9B6)
    KeyboardToolbarButtonStyle.GOLD_BRONZE -> if (palette?.isDark == true) Color(0xFF433224) else Color(0xFFF2E1CE)
    KeyboardToolbarButtonStyle.GOLD_MINIMAL -> if (active) toolbarGoldColor(style, palette).copy(alpha = .12f) else Color.Transparent
    KeyboardToolbarButtonStyle.CYBER_GLASS -> if (active) Color(0xFF0CCFD4).copy(alpha = .34f)
        else (palette?.key ?: Color(0xFF102337)).copy(alpha = .72f)
    KeyboardToolbarButtonStyle.TITANIUM_DECK -> if (active) Color(0xFF64748B) else
        if (palette?.isDark == true) Color(0xFF29313A) else Color(0xFFD6DADE)
    KeyboardToolbarButtonStyle.SWISS_MINIMAL -> if (active) palette?.accent?.copy(alpha = .16f) ?: Color(0xFF2563EB).copy(alpha = .16f)
        else Color.Transparent
    KeyboardToolbarButtonStyle.HOLOGRAPHIC -> if (active) Color(0xFF7C3AED).copy(alpha = .40f)
        else (palette?.key ?: Color(0xFF17243A)).copy(alpha = .58f)
    KeyboardToolbarButtonStyle.SOFT_MORPH -> if (active) palette?.accent?.copy(alpha = .34f) ?: Color(0xFF8B5CF6).copy(alpha = .34f)
        else (palette?.specialKey ?: Color(0xFFE7EAF0))
    KeyboardToolbarButtonStyle.INDUSTRIAL_CONTROL -> if (active) Color(0xFF4ADE80).copy(alpha = .28f)
        else if (palette?.isDark == true) Color(0xFF20272A) else Color(0xFFDDE1DE)
    KeyboardToolbarButtonStyle.AURORA_FLOW -> if (active) Color(0xFF22D3EE).copy(alpha = .34f)
        else if (palette?.isDark == true) Color(0xFF24364A) else Color(0xFFE3EDF5)
    KeyboardToolbarButtonStyle.NEO_TERMINAL -> if (active) Color(0xFF00FF88).copy(alpha = .18f)
        else if (palette?.isDark == true) Color(0xFF07120E) else Color(0xFFE8F4EC)
    else -> extraToolbarFill(style, palette, active)
}

private fun toolbarGoldColor(style: KeyboardToolbarButtonStyle, palette: ResolvedKeyboardPalette?): Color {
    val isDark = palette?.isDark ?: true
    return when (style) {
        KeyboardToolbarButtonStyle.GOLD_CHAMPAGNE -> if (isDark) Color(0xFFE0CD9B) else Color(0xFF8A6B34)
        KeyboardToolbarButtonStyle.GOLD_OUTLINE -> if (isDark) Color(0xFFD8BC79) else Color(0xFF96712F)
        KeyboardToolbarButtonStyle.GOLD_CAPSULE -> if (isDark) Color(0xFFFFE8AE) else Color(0xFF72531D)
        KeyboardToolbarButtonStyle.GOLD_BRONZE -> if (isDark) Color(0xFFE1AE7D) else Color(0xFF80502C)
        KeyboardToolbarButtonStyle.GOLD_MINIMAL -> if (isDark) Color(0xFFD8BF7E) else Color(0xFF927331)
        else -> Color(0xFFD8BC79)
    }
}

internal fun toolbarStyleContentColor(
    style: KeyboardToolbarButtonStyle,
    palette: ResolvedKeyboardPalette,
    neonColor: Color = Color(0xFF39DCCB),
    active: Boolean = false
): Color {
    val preferred = when (style) {
        KeyboardToolbarButtonStyle.CLASSIC,
        KeyboardToolbarButtonStyle.SOFT_KEYS,
        KeyboardToolbarButtonStyle.GLASS,
        KeyboardToolbarButtonStyle.OUTLINE -> palette.text
        KeyboardToolbarButtonStyle.BLUE_CIRCLES -> readableColor(Color.White, KeyboardToolbarButtonColor, palette.background)
        KeyboardToolbarButtonStyle.THEME_CIRCLES -> readableColor(Color.White, palette.accent, palette.background)
        KeyboardToolbarButtonStyle.NEON -> neonColor
        KeyboardToolbarButtonStyle.GOLD_CHAMPAGNE,
        KeyboardToolbarButtonStyle.GOLD_OUTLINE,
        KeyboardToolbarButtonStyle.GOLD_CAPSULE,
        KeyboardToolbarButtonStyle.GOLD_BRONZE,
        KeyboardToolbarButtonStyle.GOLD_MINIMAL -> toolbarGoldColor(style, palette)
        KeyboardToolbarButtonStyle.CYBER_GLASS -> if (active) Color(0xFF67E8F9) else palette.text
        KeyboardToolbarButtonStyle.TITANIUM_DECK -> if (active) Color.White else palette.text
        KeyboardToolbarButtonStyle.SWISS_MINIMAL -> if (active) palette.accent else palette.text
        KeyboardToolbarButtonStyle.HOLOGRAPHIC -> if (active) Color(0xFFF0ECFF) else palette.text
        KeyboardToolbarButtonStyle.SOFT_MORPH -> if (active) palette.accent else palette.text
        KeyboardToolbarButtonStyle.INDUSTRIAL_CONTROL -> if (active) Color(0xFF86EFAC) else palette.text
        KeyboardToolbarButtonStyle.AURORA_FLOW -> if (active) Color(0xFFECFEFF) else palette.text
        KeyboardToolbarButtonStyle.NEO_TERMINAL -> if (active) Color(0xFF00FF88) else palette.text
        else -> when (style.appearance?.family) {
            ToolbarStyleFamily.OUTLINE_CIRCLE, ToolbarStyleFamily.OUTLINE_ROUNDED,
            ToolbarStyleFamily.SOFT, ToolbarStyleFamily.VINTAGE -> Color(requireNotNull(style.appearance).colorArgb)
            else -> Color.White
        }
    }
    // Gradient styles have their own backgrounds; retain their existing color choices.
    return when (style) {
        KeyboardToolbarButtonStyle.CYBER_GLASS, KeyboardToolbarButtonStyle.TITANIUM_DECK,
        KeyboardToolbarButtonStyle.HOLOGRAPHIC, KeyboardToolbarButtonStyle.SOFT_MORPH,
        KeyboardToolbarButtonStyle.AURORA_FLOW -> preferred
        else -> readableColor(preferred, toolbarStyleColor(style, palette, active), palette.background)
    }
}

private fun toolbarStyleBorder(
    style: KeyboardToolbarButtonStyle,
    palette: ResolvedKeyboardPalette,
    neonColor: Color = Color(0xFF39DCCB)
): BorderStroke? = when (style) {
    KeyboardToolbarButtonStyle.GLASS -> BorderStroke(1.dp, palette.accent.copy(alpha = .4f))
    KeyboardToolbarButtonStyle.OUTLINE -> BorderStroke(1.5.dp, palette.accent.copy(alpha = .8f))
    KeyboardToolbarButtonStyle.NEON -> BorderStroke(1.dp, neonColor)
    KeyboardToolbarButtonStyle.GOLD_CHAMPAGNE -> BorderStroke(1.dp, toolbarGoldColor(style, palette).copy(alpha = .35f))
    KeyboardToolbarButtonStyle.GOLD_OUTLINE -> BorderStroke(1.dp, toolbarGoldColor(style, palette).copy(alpha = .88f))
    KeyboardToolbarButtonStyle.GOLD_CAPSULE -> BorderStroke(1.dp, toolbarGoldColor(style, palette).copy(alpha = .45f))
    KeyboardToolbarButtonStyle.GOLD_BRONZE -> BorderStroke(1.dp, toolbarGoldColor(style, palette).copy(alpha = .55f))
    KeyboardToolbarButtonStyle.GOLD_MINIMAL -> null
    KeyboardToolbarButtonStyle.CYBER_GLASS -> BorderStroke(1.dp, if (palette.isDark) Color(0xFF22D3EE).copy(alpha = .82f) else Color(0xFF0891B2).copy(alpha = .72f))
    KeyboardToolbarButtonStyle.TITANIUM_DECK -> BorderStroke(1.25.dp, if (palette.isDark) Color(0xFF94A3B8).copy(alpha = .62f) else Color(0xFF64748B).copy(alpha = .66f))
    KeyboardToolbarButtonStyle.SWISS_MINIMAL -> BorderStroke(1.dp, palette.accent.copy(alpha = .48f))
    KeyboardToolbarButtonStyle.HOLOGRAPHIC -> BorderStroke(1.dp, if (palette.isDark) Color(0xFFE879F9).copy(alpha = .72f) else Color(0xFF8B5CF6).copy(alpha = .62f))
    KeyboardToolbarButtonStyle.SOFT_MORPH -> null
    KeyboardToolbarButtonStyle.INDUSTRIAL_CONTROL -> BorderStroke(1.5.dp, if (palette.isDark) Color(0xFF64748B) else Color(0xFF475569))
    KeyboardToolbarButtonStyle.AURORA_FLOW -> BorderStroke(1.dp, if (palette.isDark) Color(0xFF67E8F9).copy(alpha = .52f) else Color(0xFF7C3AED).copy(alpha = .40f))
    KeyboardToolbarButtonStyle.NEO_TERMINAL -> BorderStroke(1.dp, if (palette.isDark) Color(0xFF00FF88).copy(alpha = .82f) else Color(0xFF087F5B).copy(alpha = .80f))
    else -> extraToolbarBorder(style, palette)
}

private fun Modifier.toolbarStyleBorder(
    style: KeyboardToolbarButtonStyle,
    palette: ResolvedKeyboardPalette?,
    neonColor: Color = Color(0xFF39DCCB)
): Modifier = when (style) {
    KeyboardToolbarButtonStyle.GLASS -> border(1.dp, palette?.accent?.copy(alpha = .4f) ?: Color.White.copy(alpha = .4f), toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.OUTLINE -> border(1.5.dp, palette?.accent?.copy(alpha = .8f) ?: Color.White.copy(alpha = .8f), toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.NEON -> border(1.dp, neonColor, toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.GOLD_CHAMPAGNE -> border(1.dp, toolbarGoldColor(style, palette).copy(alpha = .35f), toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.GOLD_OUTLINE -> border(1.dp, toolbarGoldColor(style, palette).copy(alpha = .88f), toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.GOLD_CAPSULE -> border(1.dp, toolbarGoldColor(style, palette).copy(alpha = .45f), toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.GOLD_BRONZE -> border(1.dp, toolbarGoldColor(style, palette).copy(alpha = .55f), toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.GOLD_MINIMAL -> this
    KeyboardToolbarButtonStyle.CYBER_GLASS -> border(1.dp, (palette?.accent ?: Color.Cyan).copy(alpha = .72f), toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.TITANIUM_DECK -> border(1.25.dp, if (palette?.isDark == true) Color(0xFF94A3B8).copy(alpha = .62f) else Color(0xFF64748B).copy(alpha = .66f), toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.SWISS_MINIMAL -> border(1.dp, palette?.accent?.copy(alpha = .48f) ?: Color(0xFF2563EB).copy(alpha = .48f), toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.HOLOGRAPHIC -> border(1.dp, if (palette?.isDark == true) Color(0xFFE879F9).copy(alpha = .72f) else Color(0xFF8B5CF6).copy(alpha = .62f), toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.SOFT_MORPH -> border(1.dp, (palette?.text ?: Color.Black).copy(alpha = .08f), toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.INDUSTRIAL_CONTROL -> border(1.5.dp, if (palette?.isDark == true) Color(0xFF64748B) else Color(0xFF475569), toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.AURORA_FLOW -> border(1.dp, if (palette?.isDark == true) Color(0xFF67E8F9).copy(alpha = .52f) else Color(0xFF7C3AED).copy(alpha = .40f), toolbarStyleShape(style))
    KeyboardToolbarButtonStyle.NEO_TERMINAL -> border(1.dp, if (palette?.isDark == true) Color(0xFF00FF88).copy(alpha = .82f) else Color(0xFF087F5B).copy(alpha = .80f), toolbarStyleShape(style))
    else -> extraToolbarBorder(style, palette)?.let { border(it, toolbarStyleShape(style)) } ?: this
}

private fun toolbarStyleElevation(style: KeyboardToolbarButtonStyle): Dp = when (style) {
    KeyboardToolbarButtonStyle.CYBER_GLASS -> 3.dp
    KeyboardToolbarButtonStyle.SOFT_MORPH -> 5.dp
    KeyboardToolbarButtonStyle.HOLOGRAPHIC -> 2.dp
    KeyboardToolbarButtonStyle.AURORA_FLOW -> 2.dp
    else -> 0.dp
}

@Composable
private fun ToolbarBotIconButton(
    icon: ImageVector,
    contentDescription: String,
    iconColor: Color,
    active: Boolean,
    enabled: Boolean,
    size: Dp,
    iconSize: Dp,
    style: KeyboardToolbarButtonStyle,
    palette: ResolvedKeyboardPalette,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "bot-toolbar-press"
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.52f
            }
            .toolbarStyleBackground(style, palette, active)
            .toolbarStyleBorder(style, palette)
            .toolbarBotAccentBorder(style, iconColor)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = readableColor(iconColor, toolbarStyleColor(style, palette, active), palette.background),
            modifier = Modifier.size(iconSize)
        )
        if (
            active &&
            style != KeyboardToolbarButtonStyle.INDUSTRIAL_CONTROL &&
            style != KeyboardToolbarButtonStyle.NEO_TERMINAL
        ) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(toolbarStyleContentColor(style, palette, active = true))
            )
        } else if (style == KeyboardToolbarButtonStyle.INDUSTRIAL_CONTROL) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(3.dp)
                    .size(4.dp)
                    .clip(CircleShape)
                    .background(if (active) Color(0xFF4ADE80) else iconColor)
            )
        }
        if (style == KeyboardToolbarButtonStyle.NEO_TERMINAL && active) {
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
                    .fillMaxWidth(0.42f)
                    .height(1.dp)
                    .background(Color(0xFF00FF88))
            )
        }
    }
}

private fun Modifier.toolbarBotAccentBorder(
    style: KeyboardToolbarButtonStyle,
    iconColor: Color
): Modifier {
    val shape = toolbarStyleShape(style)
    return when (style) {
        KeyboardToolbarButtonStyle.CYBER_GLASS -> border(1.5.dp, iconColor.copy(alpha = .82f), shape)
        KeyboardToolbarButtonStyle.TITANIUM_DECK -> border(1.dp, iconColor.copy(alpha = .56f), shape)
        KeyboardToolbarButtonStyle.SWISS_MINIMAL -> border(1.dp, iconColor.copy(alpha = .68f), shape)
        KeyboardToolbarButtonStyle.HOLOGRAPHIC -> border(
            1.5.dp,
            Brush.linearGradient(listOf(Color(0xFF22D3EE), iconColor, Color(0xFFE879F9))),
            shape
        )
        KeyboardToolbarButtonStyle.SOFT_MORPH -> border(1.dp, iconColor.copy(alpha = .18f), shape)
        KeyboardToolbarButtonStyle.INDUSTRIAL_CONTROL -> border(1.5.dp, iconColor.copy(alpha = .82f), shape)
        KeyboardToolbarButtonStyle.AURORA_FLOW -> border(
            1.dp,
            Brush.linearGradient(listOf(Color(0xFF22D3EE), iconColor, Color(0xFF8B5CF6))),
            shape
        )
        KeyboardToolbarButtonStyle.NEO_TERMINAL -> border(1.dp, iconColor.copy(alpha = .9f), shape)
        else -> border(1.dp, iconColor.copy(alpha = .7f), shape)
    }
}

private fun Modifier.toolbarStyleBackground(
    style: KeyboardToolbarButtonStyle,
    palette: ResolvedKeyboardPalette?,
    active: Boolean = false
): Modifier {
    val isDark = palette?.isDark ?: true
    val brush = when (style) {
        KeyboardToolbarButtonStyle.CYBER_GLASS -> Brush.linearGradient(
            listOf(Color(0xFF102A3A).copy(alpha = .92f), Color(0xFF164E63).copy(alpha = .78f), Color(0xFF0E7490).copy(alpha = .86f))
        )
        KeyboardToolbarButtonStyle.TITANIUM_DECK -> Brush.verticalGradient(
            listOf(if (isDark) Color(0xFF6B7280) else Color(0xFFE5E7EB),
                if (isDark) Color(0xFF30343A) else Color(0xFFC9CDD3),
                if (isDark) Color(0xFF555B63) else Color(0xFFE2E5E9))
        )
        KeyboardToolbarButtonStyle.HOLOGRAPHIC -> Brush.linearGradient(
            listOf(Color(0xFF22D3EE).copy(alpha = .24f), Color(0xFFC084FC).copy(alpha = .28f), Color(0xFFF472B6).copy(alpha = .22f))
        )
        KeyboardToolbarButtonStyle.SOFT_MORPH -> Brush.verticalGradient(
            listOf((palette?.specialKey ?: Color(0xFFE7EAF0)).copy(alpha = 1f),
                (palette?.key ?: palette?.specialKey ?: Color(0xFFD4D8DE)).copy(alpha = .96f))
        )
        KeyboardToolbarButtonStyle.AURORA_FLOW -> Brush.linearGradient(
            listOf(Color(0xFF22D3EE).copy(alpha = .34f), Color(0xFF8B5CF6).copy(alpha = .28f), Color(0xFFEC4899).copy(alpha = .26f))
        )
        else -> null
    }
    return if (brush != null) background(brush, toolbarStyleShape(style))
    else background(toolbarStyleColor(style, palette, active), toolbarStyleShape(style))
}

@Composable
private fun ToolbarQuickToolButton(
    tool: QuickInputTool,
    isPreviewMode: Boolean,
    iconScale: Float,
    style: KeyboardToolbarButtonStyle = KeyboardToolbarButtonStyle.BLUE_CIRCLES,
    palette: ResolvedKeyboardPalette? = null,
    onClick: () -> Unit
) {
    val buttonSize = if (isPreviewMode) 28.dp else KeyboardToolbarButtonSize
    val shape = toolbarStyleShape(style)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "quick-toolbar-press"
    )
    Box(
        modifier = Modifier.size(buttonSize)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .toolbarStyleBackground(style, palette)
            .toolbarStyleBorder(style, palette)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        QuickInputToolIcon(
            tool = tool,
            contentDescription = tool.labelEn,
            tint = if (palette != null) toolbarStyleContentColor(style, palette) else Color.White,
            modifier = Modifier.size((if (isPreviewMode) 15f else 18f).dp * iconScale)
        )
    }
}

@Composable
private fun ToolbarIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    iconRes: Int? = null,
    contentDescription: String,
    active: Boolean,
    palette: ResolvedKeyboardPalette,
    isPreviewMode: Boolean,
    iconScale: Float,
    fixedBlueCircle: Boolean = false,
    style: KeyboardToolbarButtonStyle = KeyboardToolbarButtonStyle.BLUE_CIRCLES,
    showActiveIndicator: Boolean = false,
    onClick: () -> Unit
) {
    val size = if (isPreviewMode) 28.dp else KeyboardToolbarButtonSize
    val buttonStyle = if (fixedBlueCircle && style == KeyboardToolbarButtonStyle.CLASSIC) KeyboardToolbarButtonStyle.BLUE_CIRCLES else style
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(durationMillis = 90),
        label = "toolbar-button-press"
    )
    Box(
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .toolbarStyleBackground(buttonStyle, palette, active)
            .toolbarStyleBorder(buttonStyle, palette)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        if (iconRes != null) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                tint = when (buttonStyle) {
                    KeyboardToolbarButtonStyle.CLASSIC,
                    KeyboardToolbarButtonStyle.SOFT_KEYS,
                    KeyboardToolbarButtonStyle.GLASS,
                    KeyboardToolbarButtonStyle.OUTLINE -> Color.Unspecified
                    else -> toolbarStyleContentColor(buttonStyle, palette, active = active)
                },
                modifier = Modifier.size((if (isPreviewMode) 15f else 18f).dp * iconScale)
            )
        } else {
            Icon(
                imageVector = requireNotNull(icon),
                contentDescription = contentDescription,
                tint = when (buttonStyle) {
                    KeyboardToolbarButtonStyle.CLASSIC,
                    KeyboardToolbarButtonStyle.SOFT_KEYS,
                    KeyboardToolbarButtonStyle.GLASS,
                    KeyboardToolbarButtonStyle.OUTLINE -> readableColor(
                        if (active) palette.accent else palette.text.copy(alpha = 0.85f),
                        toolbarStyleColor(buttonStyle, palette, active), palette.background
                    )
                    else -> toolbarStyleContentColor(buttonStyle, palette, active = active)
                },
                modifier = Modifier.size((if (isPreviewMode) 15f else 18f).dp * iconScale)
            )
        }
        if (active && showActiveIndicator) {
            Box(Modifier.align(Alignment.TopEnd).padding(3.dp).size(4.dp).clip(CircleShape)
                .background(toolbarStyleContentColor(buttonStyle, palette, active = true))
                .testTag("bot_assistant_active_indicator"))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SuggestionStrip(
    activeLanguage: KeyboardLanguage,
    suggestions: List<SuggestionCandidate>,
    recentClipText: String?,
    isIncognito: Boolean,
    palette: ResolvedKeyboardPalette,
    isPreviewMode: Boolean,
    onSuggestionClick: (SuggestionCandidate) -> Unit,
    onDeleteLearnedSuggestion: (SuggestionCandidate) -> Unit,
    onLatestClipTap: (String) -> Unit,
    onLatestClipLongPress: (String) -> Unit
) {
    val height = if (isPreviewMode) 26.dp else 34.dp
    var deleteCandidate by remember { mutableStateOf<String?>(null) }
    if (suggestions.isEmpty() && recentClipText.isNullOrBlank()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (isIncognito) "وضع التصفح المتخفي • Incognito" else "Bayan AI • بيان",
                color = if (isIncognito) Color(0xFFA78BFA).copy(alpha = 0.7f) else palette.text.copy(alpha = 0.35f),
                fontSize = 11.sp,
                fontFamily = LocalBayanFontFamily.current
            )
        }
        return
    }
    val stripDirection = if (activeLanguage.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides stripDirection) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (!recentClipText.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(height)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.key)
                        .border(
                            width = 0.8.dp,
                            color = palette.accent.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .combinedClickable(
                            onClick = { onLatestClipTap(recentClipText) },
                            onLongClick = { onLatestClipLongPress(recentClipText) }
                        )
                        .padding(horizontal = 5.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = "Last Copied Text",
                        tint = palette.accent,
                        modifier = Modifier.size(if (isPreviewMode) 11.dp else 13.dp)
                    )
                    Text(
                        text = recentClipText.replace('\n', ' '),
                        color = palette.text,
                        fontSize = if (isPreviewMode) 10.5.sp else 12.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = LocalBayanFontFamily.current,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 4.dp)
                    )
                }
            }

            suggestions.forEach { item ->
                Box(
                    modifier = Modifier.weight(1f).height(height)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (item.isSpellCorrection || item.targetLanguageSwitch != null)
                                    palette.accent.copy(alpha = 0.16f)
                                else palette.specialKey.copy(alpha = 0.75f)
                            )
                            .combinedClickable(
                                onClick = {
                                    if (deleteCandidate == item.text) deleteCandidate = null
                                    else onSuggestionClick(item)
                                },
                                onLongClick = { if (item.isLearned) deleteCandidate = item.text }
                            )
                            .padding(horizontal = 4.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (item.targetLanguageSwitch != null) {
                            Text(
                                text = item.targetLanguageSwitch.shortBadge,
                                color = palette.accent,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = item.text,
                            color = palette.text,
                            fontSize = if (isPreviewMode) 11.sp else 13.sp,
                            fontWeight = if (item.isSpellCorrection) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = LocalBayanFontFamily.current,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (deleteCandidate == item.text && item.isLearned && !isPreviewMode) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE5484D))
                                .clickable {
                                    deleteCandidate = null
                                    onDeleteLearnedSuggestion(item)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "حذف الكلمة المتعلمة", tint = Color.White, modifier = Modifier.size(11.dp))
                        }
                    }
                }
            }
        }
    }
}

private fun keyboardPopupColor(palette: ResolvedKeyboardPalette): Color =
    if (palette.isDark) Color(0xFF182235) else Color(0xFFF8FAFC)

private fun keyboardPopupSelectionColor(palette: ResolvedKeyboardPalette, selected: Boolean): Color =
    if (selected) palette.accent.copy(alpha = 0.22f) else Color.Transparent

@Composable
private fun QuickActionsPopupBar(
    palette: ResolvedKeyboardPalette,
    selectedIndex: Int,
    onSwitchLanguage: () -> Unit,
    onClipboard: () -> Unit,
    onEmoji: () -> Unit,
    onOneHanded: () -> Unit,
    onSettings: () -> Unit
) {
    val popupColor = keyboardPopupColor(palette)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Surface(
            modifier = Modifier
                .width(190.dp)
                .height(44.dp)
                .clickable(interactionSource = null, indication = null) { },
            shape = RoundedCornerShape(10.dp),
            color = popupColor,
            contentColor = readableColor(palette.text, popupColor),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Children are deliberately declared in RTL reading order: rightmost to leftmost.
                QuickActionIconButton(com.example.R.drawable.ic_archive_language, "تبديل اللغة", selectedIndex == 0, palette, popupColor, Modifier.weight(1f), onSwitchLanguage)
                QuickActionIconButton(com.example.R.drawable.ic_archive_clipboard, "الحافظة", selectedIndex == 1, palette, popupColor, Modifier.weight(1f), onClipboard)
                QuickActionIconButton(com.example.R.drawable.ic_archive_emoji, "الإيموجي", selectedIndex == 2, palette, popupColor, Modifier.weight(1f), onEmoji)
                QuickActionIconButton(com.example.R.drawable.ic_archive_one_handed, "وضع اليد الواحدة", selectedIndex == 3, palette, popupColor, Modifier.weight(1f), onOneHanded)
                QuickActionIconButton(com.example.R.drawable.ic_archive_settings, "الإعدادات", selectedIndex == 4, palette, popupColor, Modifier.weight(1f), onSettings)
            }
        }
    }
}

@Composable
private fun QuickActionIconButton(
    iconRes: Int,
    description: String,
    isSelected: Boolean,
    palette: ResolvedKeyboardPalette,
    popupColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val highlight by animateColorAsState(
        targetValue = keyboardPopupSelectionColor(palette, isSelected),
        animationSpec = tween(80), label = "comma-action-highlight"
    )
    Box(
        modifier = modifier
            .height(36.dp)
            .testTag("comma_action_$description")
            .clip(RoundedCornerShape(7.dp))
            .background(highlight)
            .clickable(onClick = onClick)
            .semantics { selected = isSelected },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = description,
            tint = readableColor(palette.text, highlight, popupColor),
            modifier = Modifier.size(21.dp)
        )
    }
}

private fun clampedQuickActionsLeft(
    anchorLeft: Int,
    anchorWidth: Int,
    windowWidth: Int,
    popupWidth: Int,
    edgePadding: Int,
    enterReserve: Int
): Int {
    val minX = edgePadding.coerceAtMost(windowWidth)
    val maxX = (windowWidth - popupWidth - enterReserve - edgePadding).coerceAtLeast(minX)
    return (anchorLeft + (anchorWidth - popupWidth) / 2).coerceIn(minX, maxX)
}

private class CommaQuickActionsPositionProvider(
    private val edgePaddingPx: Int,
    private val enterReservePx: Int,
    private val verticalGapPx: Int
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val x = clampedQuickActionsLeft(
            anchorBounds.left,
            anchorBounds.width,
            windowSize.width,
            popupContentSize.width,
            edgePaddingPx,
            enterReservePx
        )
        val y = (anchorBounds.top - popupContentSize.height - verticalGapPx).coerceAtLeast(edgePaddingPx)
        return IntOffset(x, y)
    }
}

internal data class KeyboardKeyColors(val background: Color, val foreground: Color)

/** Match the glyph to the key itself, including translucent pressed and shift states. */
internal fun resolveKeyboardKeyColors(
    spec: KeySpec, palette: ResolvedKeyboardPalette,
    isShifted: Boolean, isCapsLocked: Boolean, isPressed: Boolean
): KeyboardKeyColors {
    val noBg = palette.keyShape == KeyButtonShape.NO_BACKGROUND
    val base = when (spec.kind) {
        KeyKind.ENTER -> palette.accent
        KeyKind.SHIFT -> when {
            isShifted || isCapsLocked -> palette.accent.copy(alpha = 0.35f)
            noBg -> Color.Transparent
            else -> palette.specialKey
        }
        KeyKind.BACKSPACE, KeyKind.SYMBOLS_TOGGLE, KeyKind.NUMBER_PAD_TOGGLE,
        KeyKind.LANGUAGE_SWITCH, KeyKind.EMOJI, KeyKind.EMOJI_COMMA, KeyKind.OPERATOR ->
            if (noBg) Color.Transparent else palette.accent
        KeyKind.CHARACTER -> if (noBg) Color.Transparent else palette.keyColorFor(spec.label)
        KeyKind.SPACE -> if (noBg) Color.Transparent else palette.key
    }
    val background = if (isPressed) palette.accent.copy(alpha = 0.35f) else base
    val desired = when {
        spec.kind == KeyKind.SHIFT && isCapsLocked && spec.label == "⇧" -> palette.accent
        spec.kind == KeyKind.ENTER -> Color.White
        else -> palette.text
    }
    return KeyboardKeyColors(background, readableColor(desired, background, palette.background))
}

@Composable
private fun KeyboardKeyButton(
    spec: KeySpec,
    isQuickActionsTrigger: Boolean,
    quickActionsOpen: Boolean,
    onOpenQuickActions: () -> Unit,
    onDismissQuickActions: () -> Unit,
    onQuickActionSwitchLanguage: () -> Unit,
    onQuickActionClipboard: () -> Unit,
    onQuickActionEmoji: () -> Unit,
    onQuickActionOneHanded: () -> Unit,
    onQuickActionSettings: () -> Unit,
    isShifted: Boolean,
    isCapsLocked: Boolean,
    palette: ResolvedKeyboardPalette,
    keyHeight: Dp,
    fontSp: Float,
    isPreviewMode: Boolean,
    modifier: Modifier = Modifier,
    onTap: () -> Unit,
    onLongPressChar: (String) -> Unit,
    onBackspaceRepeat: () -> Unit,
    onSpaceSwipe: (Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val keyHeightPx = with(density) { keyHeight.roundToPx() }
    val quickActionsGapPx = with(density) { 4.dp.roundToPx() }
    val popupEdgePaddingPx = with(density) { 4.dp.roundToPx() }
    val enterReservePx = with(density) { 68.dp.roundToPx() }
    val isPeriodKey = spec.kind == KeyKind.CHARACTER && spec.output == "."
    val optionColumns = if (spec.longPressChars.size > 8) 5 else spec.longPressChars.size.coerceAtLeast(1)
    val optionRows = (spec.longPressChars.size + optionColumns - 1) / optionColumns
    val windowWidthDp = LocalConfiguration.current.screenWidthDp.coerceAtLeast(48)
    val popupWidth = if (isPeriodKey) (optionColumns * 38).dp
        else minOf(spec.longPressChars.size * 38 + 8, windowWidthDp - 8).coerceAtLeast(38).dp
    val popupHeight = if (isPeriodKey) (optionRows * 36 + 8).dp else 44.dp
    val popupWidthPx = with(density) { popupWidth.toPx() }
    val optionCellWidthPx = with(density) { 38.dp.toPx() }
    val optionCellHeightPx = with(density) { 36.dp.toPx() }
    val popupHeightPx = with(density) { popupHeight.toPx() }
    val alternativeStepPx = with(density) { 36.dp.toPx() }
    val verticalVariantOverhangPx = with(density) { 24.dp.toPx() }
    val layoutDirection = LocalLayoutDirection.current
    val rootView = LocalView.current.rootView
    val alternativesListState = rememberLazyListState()
    var keyWindowLeftPx by remember { mutableFloatStateOf(0f) }
    var showLongPressOptions by remember { mutableStateOf(false) }
    var selectedLongPressIndex by remember { mutableIntStateOf(-1) }
    var isPressed by remember { mutableStateOf(false) }
    var selectedQuickActionIndex by remember { mutableIntStateOf(-1) }
    val quickActionStepPx = with(density) { 36.dp.toPx() }
    val quickActionsHeightPx = with(density) { 48.dp.toPx() }
    LaunchedEffect(showLongPressOptions, selectedLongPressIndex) {
        if (!isPeriodKey && showLongPressOptions && selectedLongPressIndex >= 0 &&
            alternativesListState.layoutInfo.visibleItemsInfo.none { it.index == selectedLongPressIndex }) {
            alternativesListState.scrollToItem(selectedLongPressIndex)
        } else if (!isPeriodKey && showLongPressOptions && selectedLongPressIndex < 0) {
            alternativesListState.scrollToItem(0)
        }
    }
    val quickActionsPositionProvider = remember(popupEdgePaddingPx, enterReservePx, quickActionsGapPx) {
        CommaQuickActionsPositionProvider(popupEdgePaddingPx, enterReservePx, quickActionsGapPx)
    }

    val selectQuickAction: (Int) -> Unit = { index ->
        selectedQuickActionIndex = -1
        onDismissQuickActions()
        when (index) {
            0 -> onQuickActionSwitchLanguage()
            1 -> onQuickActionClipboard()
            2 -> onQuickActionEmoji()
            3 -> onQuickActionOneHanded()
            4 -> onQuickActionSettings()
        }
    }

    val noBg = palette.keyShape == KeyButtonShape.NO_BACKGROUND
    val keyColors = remember(spec, palette, isShifted, isCapsLocked, isPressed) {
        resolveKeyboardKeyColors(spec, palette, isShifted, isCapsLocked, isPressed)
    }
    val bgColor = keyColors.background
    val fgColor = keyColors.foreground
    val shape = when (palette.keyShape) {
        KeyButtonShape.SHARP_SQUARE -> RoundedCornerShape(3.dp)
        KeyButtonShape.ROUNDED -> RoundedCornerShape(palette.cornerRadiusDp.dp)
        KeyButtonShape.NO_BACKGROUND -> RoundedCornerShape(8.dp)
        KeyButtonShape.SOFT_CIRCLE -> RoundedCornerShape(50)
        KeyButtonShape.PILL -> RoundedCornerShape(50)
        KeyButtonShape.DOUBLE_CHAMFER -> DoubleChamferKeyShape
        KeyButtonShape.DIAMOND_SLANTED -> SlantedKeyShape
    }

    val displayLabel = when {
        spec.kind == KeyKind.CHARACTER && isShifted -> spec.shiftLabel
        else -> spec.label
    }

    Box(
        modifier = modifier
            .height(keyHeight)
            .clip(shape)
            .background(bgColor)
            .then(
                if (palette.showBorders && (!noBg || spec.kind == KeyKind.SPACE)) {
                    Modifier.border(
                        width = 0.7.dp,
                        color = palette.text.copy(alpha = if (palette.isDark) 0.08f else 0.12f),
                        shape = shape
                    )
                } else Modifier
            )
            .onGloballyPositioned { keyWindowLeftPx = it.positionInWindow().x }
            .pointerInput(spec, isShifted, isCapsLocked) {
                if (spec.kind == KeyKind.SPACE) {
                    var totalDrag = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onHorizontalDrag = { _, dragAmount -> totalDrag += dragAmount },
                        onDragEnd = {
                            if (totalDrag > 45f) onSpaceSwipe(1)
                            else if (totalDrag < -45f) onSpaceSwipe(-1)
                        }
                    )
                }
            }
            .then(if (isQuickActionsTrigger) Modifier.testTag("keyboard_comma_quick_actions")
                else if (spec.longPressChars.isNotEmpty()) Modifier.testTag("keyboard_variant_key_${spec.label}") else Modifier)
            .pointerInput(spec, isShifted, isCapsLocked, layoutDirection) {
                if ((spec.longPressChars.isNotEmpty() || isQuickActionsTrigger) && !isPreviewMode) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        isPressed = true
                        val longPressChange = awaitLongPressOrCancellation(down.id)

                        if (longPressChange != null) {
                            if (isQuickActionsTrigger) {
                                onOpenQuickActions()
                                val origin = longPressChange.position
                                var dragged = false
                                var action = -1
                                try {
                                    while (true) {
                                        val pointer = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                            ?: break
                                        if (pointer.isConsumed) break
                                        val dx = pointer.position.x - origin.x
                                        if (kotlin.math.abs(dx) >= viewConfiguration.touchSlop) dragged = true
                                        val withinVerticalRange =
                                            pointer.position.y in -quickActionsHeightPx..(size.height + viewConfiguration.touchSlop)
                                        // Start in the center and move through the RTL strip from the hold position.
                                        selectedQuickActionIndex = if (dragged && withinVerticalRange) {
                                            (2 - (dx / quickActionStepPx).roundToInt()).coerceIn(0, 4)
                                        } else -1
                                        pointer.consume()
                                        if (!pointer.pressed) {
                                            action = selectedQuickActionIndex
                                            break
                                        }
                                    }
                                } finally {
                                    isPressed = false
                                    selectedQuickActionIndex = -1
                                    if (action < 0) onDismissQuickActions()
                                }
                                if (action >= 0) selectQuickAction(action)
                            } else if (isPeriodKey) {
                            showLongPressOptions = true
                            selectedLongPressIndex = -1
                            val popupStartX = (size.width - popupWidthPx) / 2f
                            var released = false
                            while (!released) {
                                val event = awaitPointerEvent()
                                val pointer = event.changes.firstOrNull { it.id == down.id }
                                if (pointer == null || !pointer.pressed) {
                                    released = true
                                    continue
                                }
                                val position = pointer.position
                                val withinPopup = position.y <= 0f && position.y >= -popupHeightPx
                                val optionX = position.x - popupStartX
                                val index = if (withinPopup && optionX >= 0f && optionX < popupWidthPx) {
                                    val column = (optionX / optionCellWidthPx).toInt().coerceIn(0, optionColumns - 1)
                                    val row = ((position.y + popupHeightPx - with(density) { 4.dp.toPx() }) / optionCellHeightPx)
                                        .toInt().coerceIn(0, optionRows - 1)
                                    (row * optionColumns + column).takeIf { it in spec.longPressChars.indices } ?: -1
                                } else -1
                                selectedLongPressIndex = index
                                pointer.consume()
                            }
                            val selected = selectedLongPressIndex
                            showLongPressOptions = false
                            selectedLongPressIndex = -1
                            isPressed = false
                            if (selected in spec.longPressChars.indices) {
                                onLongPressChar(spec.longPressChars[selected])
                            }
                            } else {
                                showLongPressOptions = true
                                selectedLongPressIndex = -1
                                val origin = longPressChange.position
                                val count = spec.longPressChars.size
                                val windowWidth = rootView.width.takeIf { it > 0 }?.toFloat()
                                    ?: with(density) { windowWidthDp.dp.toPx() }
                                val startX = (keyWindowLeftPx + origin.x).coerceIn(0f, windowWidth)
                                val startingSlot = (startX / windowWidth) * (count - 1)
                                val step = if (count > 1) minOf(alternativeStepPx, windowWidth / (count - 1))
                                    .coerceAtLeast(1f) else alternativeStepPx
                                var dragged = false
                                var selected = -1
                                try {
                                    while (true) {
                                        val pointer = awaitPointerEvent().changes.firstOrNull { it.id == down.id }
                                            ?: break
                                        if (pointer.isConsumed || !showLongPressOptions) break
                                        val dx = pointer.position.x - origin.x
                                        val dy = pointer.position.y - origin.y
                                        if (kotlin.math.abs(dx) >= viewConfiguration.touchSlop) dragged = true
                                        val withinVerticalRange = pointer.position.y in
                                            -popupHeightPx..(size.height + viewConfiguration.touchSlop)
                                        // The hint on the key always shows the first variant. A vertical
                                        // slide picks it without requiring travel across the options row.
                                        val vertical = kotlin.math.abs(dy) >= viewConfiguration.touchSlop &&
                                            kotlin.math.abs(dy) > kotlin.math.abs(dx)
                                        selectedLongPressIndex = when {
                                            vertical && pointer.position.y in
                                                -popupHeightPx..(size.height + verticalVariantOverhangPx) -> 0
                                            dragged && withinVerticalRange -> {
                                                val slot = (startingSlot + dx / step).roundToInt().coerceIn(0, count - 1)
                                                if (layoutDirection == LayoutDirection.Rtl) count - 1 - slot else slot
                                            }
                                            else -> -1
                                        }
                                        pointer.consume()
                                        if (!pointer.pressed) {
                                            selected = selectedLongPressIndex
                                            break
                                        }
                                    }
                                } finally {
                                    showLongPressOptions = false
                                    selectedLongPressIndex = -1
                                    isPressed = false
                                }
                                if (selected in spec.longPressChars.indices) onLongPressChar(spec.longPressChars[selected])
                            }
                        } else {
                            isPressed = false
                            val pointerReleased = currentEvent.changes.any { it.id == down.id && !it.pressed }
                            if (pointerReleased) onTap()
                        }
                    }
                } else {
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            var repeatJob: kotlinx.coroutines.Job? = null
                            if (spec.kind == KeyKind.BACKSPACE) {
                                repeatJob = scope.launch {
                                    delay(380)
                                    while (true) {
                                        onBackspaceRepeat()
                                        delay(65)
                                    }
                                }
                            }
                            val released = tryAwaitRelease()
                            repeatJob?.cancel()
                            isPressed = false
                            if (released) onTap()
                        }
                    )
                }
            },
        contentAlignment = Alignment.Center
    ) {
        when (spec.kind) {
            KeyKind.BACKSPACE -> Icon(
                imageVector = Icons.AutoMirrored.Rounded.Backspace,
                contentDescription = "Backspace",
                tint = fgColor,
                modifier = Modifier.size(if (isPreviewMode) 15.dp else 19.dp)
            )
            KeyKind.ENTER -> Icon(
                imageVector = if (spec.label == "⌕") Icons.Rounded.Search else Icons.AutoMirrored.Rounded.KeyboardReturn,
                contentDescription = if (spec.label == "⌕") "بحث" else "Enter",
                tint = fgColor,
                modifier = Modifier.size(if (isPreviewMode) 16.dp else 20.dp)
            )
            KeyKind.LANGUAGE_SWITCH -> {
                if (spec.label == "🌐") {
                    Icon(
                        imageVector = Icons.Rounded.Language,
                        contentDescription = "Switch Language",
                        tint = fgColor,
                        modifier = Modifier.size(if (isPreviewMode) 15.dp else 19.dp)
                    )
                } else {
                    Text(
                        text = spec.label,
                        color = fgColor,
                        fontSize = (fontSp * 0.66f).sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = LocalBayanFontFamily.current,
                        maxLines = 1
                    )
                }
            }
            KeyKind.SHIFT -> {
                if (spec.label == "⇧") {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = "Shift",
                        tint = fgColor,
                        modifier = Modifier.size(if (isPreviewMode) 18.dp else 22.dp)
                    )
                } else {
                    Text(
                        text = displayLabel,
                        color = fgColor,
                        fontSize = (fontSp * 0.6f).sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = LocalBayanFontFamily.current,
                        maxLines = 1
                    )
                }
            }
            KeyKind.SPACE -> {
                Text(
                    text = spec.label,
                    color = readableColor(fgColor.copy(alpha = 0.65f), bgColor, palette.background),
                    fontSize = (fontSp * 0.68f).sp,
                    fontFamily = LocalBayanFontFamily.current,
                    maxLines = 1
                )
            }
            KeyKind.EMOJI_COMMA -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEmotions,
                        contentDescription = "Emoji",
                        tint = fgColor,
                        modifier = Modifier.size(if (isPreviewMode) 12.dp else 15.dp)
                    )
                    Text(
                        text = spec.output,
                        color = fgColor,
                        fontSize = (fontSp * 0.64f).sp,
                        fontFamily = LocalBayanFontFamily.current,
                        maxLines = 1
                    )
                }
            }
            else -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = displayLabel,
                        color = fgColor,
                        fontSize = if (spec.kind == KeyKind.SYMBOLS_TOGGLE || spec.kind == KeyKind.NUMBER_PAD_TOGGLE) (fontSp * 0.66f).sp else fontSp.sp,
                        lineHeight = if (spec.kind == KeyKind.NUMBER_PAD_TOGGLE && spec.label.contains('\n')) 12.sp else TextStyle.Default.lineHeight,
                        fontWeight = FontWeight.Normal,
                        fontFamily = LocalBayanFontFamily.current,
                        textAlign = TextAlign.Center,
                        maxLines = if (spec.kind == KeyKind.NUMBER_PAD_TOGGLE && spec.label.contains('\n')) 2 else 1
                    )
                    if (spec.longPressChars.isNotEmpty() && !isPreviewMode && !isQuickActionsTrigger) {
                        Text(
                            text = displayLongPressVariant(spec.longPressChars.first()),
                            color = readableColor(palette.text.copy(alpha = 0.78f), bgColor, palette.background),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = LocalBayanFontFamily.current,
                            maxLines = 1,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(end = 3.dp, top = 1.dp)
                        )
                    }
                }
            }
        }

        // Keep variants in one row; follow the highlighted item when the row exceeds the screen.
        if (showLongPressOptions && spec.longPressChars.isNotEmpty()) {
            val popupColor = keyboardPopupColor(palette)
            Popup(
                alignment = Alignment.TopCenter,
                offset = IntOffset(0, -popupHeightPx.toInt()),
                onDismissRequest = { showLongPressOptions = false }
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = popupColor,
                    contentColor = readableColor(palette.text, popupColor),
                    shadowElevation = 6.dp
                ) {
                    if (isPeriodKey) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(optionColumns),
                        modifier = Modifier.width(popupWidth).height(popupHeight).testTag("keyboard_period_popup"),
                        contentPadding = PaddingValues(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        userScrollEnabled = false
                    ) {
                        spec.longPressChars.forEachIndexed { index, variant ->
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(34.dp)
                                        .testTag("keyboard_period_option_$index")
                                        .semantics { selected = index == selectedLongPressIndex }
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(keyboardPopupSelectionColor(palette, index == selectedLongPressIndex))
                                        .clickable {
                                            selectedLongPressIndex = index
                                            showLongPressOptions = false
                                            onLongPressChar(variant)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = displayLongPressVariant(variant),
                                        color = readableColor(palette.text,
                                            keyboardPopupSelectionColor(palette, index == selectedLongPressIndex), popupColor),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                    } else LazyRow(
                        state = alternativesListState,
                        modifier = Modifier.width(popupWidth).height(popupHeight).testTag("keyboard_variant_popup"),
                        contentPadding = PaddingValues(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        userScrollEnabled = false
                    ) {
                        spec.longPressChars.forEachIndexed { index, variant ->
                            item {
                                Box(
                                    modifier = Modifier
                                        .width(36.dp)
                                        .height(34.dp)
                                        .testTag("keyboard_variant_option_$index")
                                        .semantics { selected = index == selectedLongPressIndex }
                                        .clip(RoundedCornerShape(7.dp))
                                        .background(keyboardPopupSelectionColor(palette, index == selectedLongPressIndex))
                                        .clickable {
                                            selectedLongPressIndex = index
                                            showLongPressOptions = false
                                            onLongPressChar(variant)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = displayLongPressVariant(variant),
                                        color = readableColor(palette.text,
                                            keyboardPopupSelectionColor(palette, index == selectedLongPressIndex), popupColor),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (quickActionsOpen && isQuickActionsTrigger) {
            Popup(
                popupPositionProvider = quickActionsPositionProvider,
                onDismissRequest = onDismissQuickActions,
                properties = PopupProperties(
                    focusable = false,
                    dismissOnBackPress = false,
                    dismissOnClickOutside = true
                )
            ) {
                QuickActionsPopupBar(
                    palette = palette,
                    selectedIndex = selectedQuickActionIndex,
                    onSwitchLanguage = { selectQuickAction(0) },
                    onClipboard = { selectQuickAction(1) },
                    onEmoji = { selectQuickAction(2) },
                    onOneHanded = { selectQuickAction(3) },
                    onSettings = { selectQuickAction(4) }
                )
            }
        }
    }
}

private fun KeySpec.isCommaQuickActionsTrigger(): Boolean =
    kind == KeyKind.EMOJI_COMMA ||
        (kind == KeyKind.CHARACTER && (label == "،" || label == "," || output == "،" || output == ","))

private fun displayLongPressVariant(variant: String): String {
    val consistsOnlyOfCombiningMarks = variant.isNotEmpty() && variant.all { char ->
        val type = Character.getType(char)
        type == Character.NON_SPACING_MARK.toInt() ||
            type == Character.COMBINING_SPACING_MARK.toInt() ||
            type == Character.ENCLOSING_MARK.toInt()
    }
    return if (consistsOnlyOfCombiningMarks) "\u25CC$variant" else variant
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeyboardClipboardPanel(
    items: List<ClipboardEntity>,
    searchVisible: Boolean,
    searchQuery: String,
    listState: LazyStaggeredGridState,
    recentListState: LazyListState,
    gradualEnabled: Boolean,
    palette: ResolvedKeyboardPalette,
    height: Dp,
    onPaste: (String) -> Unit,
    onGradualPaste: (String) -> Unit,
    onPinToggle: (ClipboardEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onMovePinned: (ClipboardEntity, Int) -> Unit,
    onSearchVisibleChange: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClose: () -> Unit
) {
    val filteredItems = remember(items, searchQuery) {
        val query = searchQuery.trim()
        if (query.isBlank()) items else items.filter { it.text.contains(query, ignoreCase = true) }
    }
    val unpinned = filteredItems.filter { !it.isPinned }
    val pinned = filteredItems.filter { it.isPinned }
    val contentDirection = LocalLayoutDirection.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides contentDirection) {
                    if (searchVisible) {
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(color = palette.text, fontSize = 13.sp, fontFamily = LocalBayanFontFamily.current),
                            decorationBox = { innerTextField ->
                                Box(modifier = Modifier.fillMaxWidth()) {
                                    if (searchQuery.isEmpty()) {
                                        Text("ابحث في الحافظة...", color = palette.text.copy(alpha = 0.5f), fontSize = 13.sp, fontFamily = LocalBayanFontFamily.current)
                                    }
                                    innerTextField()
                                }
                            },
                            modifier = Modifier.weight(1f).background(palette.specialKey, RoundedCornerShape(9.dp)).padding(horizontal = 10.dp, vertical = 7.dp).testTag("clipboard_search_input")
                        )
                    } else {
                        Text(
                            text = "الحافظة والمثبتة • Clipboard",
                            color = palette.text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = LocalBayanFontFamily.current,
                            modifier = Modifier.weight(1f).testTag("clipboard_header_title")
                        )
                    }
                    Text(
                        text = if (gradualEnabled) "⚡ اضغط الزر للصق تدريجيًا • المطوّل اختصار" else "⚡ فعّل اللصق التدريجي من الإعدادات",
                        color = if (gradualEnabled) palette.accent else palette.text.copy(alpha = 0.55f),
                        fontSize = 9.5.sp,
                        fontFamily = LocalBayanFontFamily.current,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.specialKey)
                        .clickable {
                            if (searchVisible) {
                                onSearchVisibleChange(false)
                                onSearchQueryChange("")
                            } else {
                                onSearchVisibleChange(true)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (searchVisible) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = if (searchVisible) "إغلاق البحث" else "البحث في الحافظة",
                        tint = palette.text,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.specialKey)
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, "Close Clipboard", tint = palette.text, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (searchVisible) {
            InlineSearchKeyboard(
                query = searchQuery,
                isArabicInitial = true,
                palette = palette,
                onQueryChange = onSearchQueryChange,
                onDone = { onSearchVisibleChange(false) }
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        if (filteredItems.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = if (items.isEmpty()) "لا توجد نصوص منسوخة بعد" else "لا توجد نتائج مطابقة",
                    color = palette.text.copy(alpha = 0.55f),
                    fontFamily = LocalBayanFontFamily.current,
                    fontSize = 13.sp
                )
            }
        } else {
            LazyVerticalStaggeredGrid(
                columns = StaggeredGridCells.Fixed(2),
                state = listState,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalItemSpacing = 8.dp,
                contentPadding = PaddingValues(bottom = 4.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                // 1. Horizontal Strip for Unpinned items ABOVE the 2-column Pinned Grid
                if (unpinned.isNotEmpty()) {
                    item(key = "unpinned_strip", span = StaggeredGridItemSpan.FullLine) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "حديثة (غير مثبتة) • Recent",
                                color = palette.text.copy(alpha = 0.65f),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                fontFamily = LocalBayanFontFamily.current
                            )
                            LazyRow(
                                state = recentListState,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth().testTag("clipboard_recent_strip")
                            ) {
                                items(unpinned, key = { "u_${it.id}" }) { clip ->
                                    Row(
                                        modifier = Modifier
                                            .width(220.dp)
                                            .height(88.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(palette.key)
                                            .border(
                                                width = 0.8.dp,
                                                color = palette.accent.copy(alpha = 0.34f),
                                                shape = RoundedCornerShape(10.dp)
                                            )
                                            .combinedClickable(
                                                onClick = { onPaste(clip.text) },
                                                onLongClick = { onGradualPaste(clip.text) }
                                            )
                                            .padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = clip.text,
                                            color = palette.text,
                                            fontSize = 13.5.sp,
                                            lineHeight = 16.sp,
                                            fontFamily = LocalBayanFontFamily.current,
                                            textAlign = TextAlign.Start,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(1.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(palette.accent.copy(alpha = 0.22f))
                                                        .clickable { onGradualPaste(clip.text) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Bolt,
                                                    contentDescription = "لصق تدريجي",
                                                    tint = palette.accent,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .clickable { onPinToggle(clip) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.PushPin,
                                                    contentDescription = "Pin",
                                                    tint = palette.text.copy(alpha = 0.5f),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .clickable { onDelete(clip.id) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete Clip",
                                                    tint = palette.text.copy(alpha = 0.5f),
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Pinned section: balanced two-column masonry layout.
                if (pinned.isNotEmpty()) {
                    item(key = "pinned_header", span = StaggeredGridItemSpan.FullLine) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "النصوص المثبتة • Pinned (${pinned.size})",
                                color = palette.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = LocalBayanFontFamily.current
                            )
                            if (unpinned.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.accent.copy(alpha = 0.12f))
                                        .clickable { unpinned.forEach(onPinToggle) }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.PushPin, contentDescription = null, tint = palette.accent, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("تثبيت الكل", color = palette.accent, fontSize = 10.sp, fontFamily = LocalBayanFontFamily.current)
                                }
                            }
                        }
                    }
                    staggeredItems(pinned, key = { "pinned_${it.id}" }) { clip ->
                        val index = pinned.indexOfFirst { it.id == clip.id }
                        KeyboardPinnedClipboardCard(
                            clip = clip,
                            palette = palette,
                            maxLines = ((clip.text.length + 49) / 50).coerceIn(2, 5),
                            canMoveUp = index > 0,
                            canMoveDown = index in 0 until pinned.lastIndex,
                            onPaste = { onPaste(clip.text) },
                            onGradualPaste = { onGradualPaste(clip.text) },
                            onUnpin = { onPinToggle(clip) },
                            onDelete = { onDelete(clip.id) },
                            onMoveUp = { onMovePinned(clip, -1) },
                            onMoveDown = { onMovePinned(clip, 1) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeyboardPinnedClipboardCard(
    clip: ClipboardEntity,
    palette: ResolvedKeyboardPalette,
    maxLines: Int,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onPaste: () -> Unit,
    onGradualPaste: () -> Unit,
    onUnpin: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(palette.key)
            .border(1.dp, palette.accent.copy(alpha = 0.62f), RoundedCornerShape(15.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = clip.text,
            color = palette.text,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            fontFamily = LocalBayanFontFamily.current,
            textAlign = TextAlign.Start,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(onClick = onPaste, onLongClick = onGradualPaste)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(palette.accent.copy(alpha = 0.16f))
                    .clickable(onClick = onGradualPaste),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Bolt, "لصق تدريجي", tint = palette.accent, modifier = Modifier.size(15.dp))
            }
            Box(
                modifier = Modifier.size(26.dp).clip(CircleShape).clickable(onClick = onUnpin),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.PushPin, "إلغاء التثبيت", tint = palette.accent, modifier = Modifier.size(14.dp))
            }
            Box(
                modifier = Modifier.size(26.dp).clip(CircleShape).clickable(onClick = onDelete),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DeleteOutline, "حذف", tint = palette.text.copy(alpha = 0.65f), modifier = Modifier.size(14.dp))
            }
            Box(
                modifier = Modifier.size(26.dp).clip(CircleShape).clickable(enabled = canMoveUp, onClick = onMoveUp),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.KeyboardArrowUp, "تحريك للأعلى", tint = palette.text.copy(alpha = if (canMoveUp) 0.72f else 0.28f), modifier = Modifier.size(17.dp))
            }
            Box(
                modifier = Modifier.size(26.dp).clip(CircleShape).clickable(enabled = canMoveDown, onClick = onMoveDown),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.KeyboardArrowDown, "تحريك للأسفل", tint = palette.text.copy(alpha = if (canMoveDown) 0.72f else 0.28f), modifier = Modifier.size(17.dp))
            }
        }
    }
}

@Composable
private fun KeyboardPasswordsPanel(
    entries: List<PasswordEntryItem>,
    isArabicUi: Boolean,
    palette: ResolvedKeyboardPalette,
    height: Dp,
    onInsertCredential: (String) -> Boolean,
    onPasswordInserted: () -> Unit,
    lockEnabled: Boolean?,
    unlockSeconds: Int,
    authenticating: Boolean,
    authFailed: Boolean,
    onToggleVaultLock: () -> Unit,
    onSetUnlockSeconds: (Int) -> Unit,
    onOpenVaultManager: () -> Unit,
    onClose: () -> Unit
) {
    var lockOptionsOpen by remember { mutableStateOf(false) }
    var selectedEntryId by remember { mutableStateOf<Long?>(null) }
    var revealPassword by remember { mutableStateOf(false) }
    var usernameInsertedBanner by remember { mutableStateOf(false) }
    var insertionFailed by remember { mutableStateOf(false) }
    val context = LocalContext.current
    fun copyCredential(label: String, value: String) {
        val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
        val clip = android.content.ClipData.newPlainText(label, value)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            clip.description.extras = android.os.PersistableBundle().apply { putBoolean(SENSITIVE_CLIP_KEY, true) }
        }
        clipboard?.setPrimaryClip(clip)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Keep the add and close controls on the right in both interface languages.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF3B82F6))
                            .clickable(onClick = onOpenVaultManager),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = com.example.R.drawable.ic_ks_password_filter),
                            contentDescription = "Manage Passwords",
                            tint = Color.Unspecified,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = "مدير كلمات المرور",
                        color = palette.text,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LocalBayanFontFamily.current,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(palette.specialKey)
                            .clickable(onClick = onOpenVaultManager),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add Password",
                            tint = palette.text,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(palette.specialKey)
                            .clickable(onClick = onClose),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Passwords",
                            tint = palette.text,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            if (lockEnabled != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(enabled = !authenticating, onClick = onToggleVaultLock) {
                        Text(if (lockEnabled) {
                            if (isArabicUi) "إلغاء القفل" else "Disable lock"
                        } else {
                            if (isArabicUi) "تفعيل القفل" else "Enable lock"
                        })
                    }
                    TextButton(onClick = { lockOptionsOpen = !lockOptionsOpen }) {
                        Text(if (isArabicUi) "مدة فتح الخزنة" else "Unlock duration")
                    }
                }
                if (authFailed) Text(if (isArabicUi) "تعذّر التحقق من قفل الجهاز" else "Could not verify the device lock", color = palette.text)
                if (lockOptionsOpen) {
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        com.example.data.model.VAULT_UNLOCK_DURATIONS.forEach { seconds ->
                            FilterChip(selected = unlockSeconds == seconds, onClick = {
                                onSetUnlockSeconds(seconds)
                                lockOptionsOpen = false
                            }, label = {
                                Text(com.example.data.model.vaultDurationLabel(seconds, isArabicUi))
                            })
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (entries.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.key)
                        .clickable(onClick = onOpenVaultManager)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        painter = painterResource(id = com.example.R.drawable.ic_ks_password),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(28.dp)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "لا توجد كلمات مرور محفوظة بعد",
                        color = palette.text,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LocalBayanFontFamily.current
                    )
                    Text(
                        text = "اضغط هنا لإضافة حساباتك بأمان",
                        color = palette.text.copy(alpha = 0.65f),
                        fontSize = 11.sp,
                        fontFamily = LocalBayanFontFamily.current
                    )
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(entries, key = { it.id }) { entry ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.key)
                                .border(
                                    width = 0.7.dp,
                                    color = palette.text.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .clickable {
                                    revealPassword = false
                                    usernameInsertedBanner = false
                                    insertionFailed = false
                                    selectedEntryId = entry.id
                                }
                                .padding(horizontal = 8.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = Color(0xFF3B82F6),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = entry.siteName.ifBlank { entry.username },
                                color = palette.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                fontFamily = LocalBayanFontFamily.current,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                            ServiceBrandIcon(
                                brand = entry.brand,
                                localIconPath = entry.localIconPath,
                                size = 30.dp
                            )
                        }
                    }
                }
            }
        }

        // Floating Credential Popup Overlay (Username + Masked Password rows) matching screenshot
        val activeEntry = selectedEntryId?.let { id -> entries.firstOrNull { it.id == id } }
        if (activeEntry != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable { selectedEntryId = null },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (palette.isDark) Color(0xFF1F222A) else palette.key,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .border(1.dp, palette.text.copy(alpha = 0.14f), RoundedCornerShape(18.dp))
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Header row with brand + site name + close
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ServiceBrandIcon(
                                brand = activeEntry.brand,
                                localIconPath = activeEntry.localIconPath,
                                size = 26.dp
                            )
                            Text(
                                text = activeEntry.siteName,
                                color = palette.text,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = LocalBayanFontFamily.current,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .clickable { selectedEntryId = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close popup",
                                    tint = palette.text.copy(alpha = 0.7f),
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }

                        if (insertionFailed) {
                            Text(
                                text = if (isArabicUi) "تعذّر الإدخال. حدّد الحقل المطلوب، أو انسخ القيمة والصقها إذا كان الحقل يسمح بذلك."
                                else "Couldn't insert. Focus the field, or copy and paste if the field allows it.",
                                color = palette.text,
                                fontSize = 10.5.sp,
                                fontFamily = LocalBayanFontFamily.current
                            )
                        } else if (usernameInsertedBanner) {
                            Text(
                                text = "✓ تم لصق البريد/اسم المستخدم — يمكنك الآن لصق كلمة المرور أو الانتقال لحقلها",
                                color = Color(0xFF10B981),
                                fontSize = 10.5.sp,
                                fontFamily = LocalBayanFontFamily.current
                            )
                        }

                        // Username / Email row (Tap to insert AND keep Password Manager + popup open for password step!)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.specialKey.copy(alpha = 0.6f))
                                .clickable {
                                    usernameInsertedBanner = onInsertCredential(activeEntry.username)
                                    insertionFailed = !usernameInsertedBanner
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(onClick = { copyCredential("Username", activeEntry.username) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy username", tint = palette.text.copy(alpha = 0.72f), modifier = Modifier.size(15.dp))
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Person,
                                        contentDescription = "Insert Username",
                                        tint = Color(0xFF3B82F6),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = activeEntry.username,
                                        color = palette.text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier.weight(1f).testTag("vault_popup_username")
                                    )
                                }
                            }
                        }

                        // Password row (Tap to insert and stay in Password Manager panel, eye icon to reveal/hide)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.specialKey.copy(alpha = 0.6f))
                                .clickable {
                                    insertionFailed = !onInsertCredential(activeEntry.password)
                                    if (!insertionFailed) {
                                        selectedEntryId = null
                                        onPasswordInserted()
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(onClick = { copyCredential("Password", activeEntry.password) }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy password", tint = palette.text.copy(alpha = 0.72f), modifier = Modifier.size(15.dp))
                            }
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    @Composable fun VisibilityButton() {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .clickable { revealPassword = !revealPassword },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (revealPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = "Toggle password visibility",
                                                tint = palette.text.copy(alpha = 0.65f),
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                    if (isArabicUi) VisibilityButton()
                                    Icon(
                                        imageVector = Icons.Outlined.Lock,
                                        contentDescription = "Insert Password",
                                        tint = Color(0xFF3B82F6),
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (revealPassword) activeEntry.password else "•".repeat(activeEntry.password.length.coerceIn(8, 14)),
                                        color = palette.text,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Start,
                                        modifier = Modifier.weight(1f).testTag("vault_popup_password")
                                    )
                                    if (!isArabicUi) VisibilityButton()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmojiCategoryTab(
    label: String,
    selected: Boolean,
    palette: ResolvedKeyboardPalette,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(width = 44.dp, height = 38.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.accent.copy(alpha = 0.18f) else Color.Transparent)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) palette.accent else palette.text,
            fontSize = if (label == "ABC") 12.sp else 20.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun InlineSearchKeyboard(
    query: String,
    isArabicInitial: Boolean,
    palette: ResolvedKeyboardPalette,
    onQueryChange: (String) -> Unit,
    onDone: () -> Unit,
    codeEntry: Boolean = false,
    customEntry: Boolean = false
) {
    var isArabicLayout by remember(isArabicInitial, codeEntry) { mutableStateOf(isArabicInitial && !codeEntry) }
    val rows = if (isArabicLayout) {
        listOf(
            listOf("ض", "ص", "ث", "ق", "ف", "غ", "ع", "ه", "خ", "ح", "ج") + if (customEntry) listOf("ذ") else emptyList(),
            listOf("ش", "س", "ي", "ب", "ل", "ا", "ت", "ن", "م", "ك", "ط") + if (customEntry) listOf("أ", "إ", "آ") else emptyList(),
            listOf("ئ", "ء", "ؤ", "ر", "لا", "ى", "ة", "و", "ز", "ظ", "د")
        )
    } else {
        listOf(
            listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
            listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
            listOf("z", "x", "c", "v", "b", "n", "m")
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        if (codeEntry) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                "1234567890-".forEach { char ->
                    val key = char.toString()
                    Box(Modifier.weight(1f).height(25.dp).clip(RoundedCornerShape(6.dp)).background(palette.key)
                        .clickable { onQueryChange(query + key) }.testTag("custom_language_key_$key"),
                        contentAlignment = Alignment.Center) {
                        Text(key, color = palette.text, fontSize = 12.sp)
                    }
                }
            }
        }
        rows.forEach { rowKeys ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                rowKeys.forEach { key ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.key)
                            .clickable { onQueryChange(query + key) }
                            .then(if (customEntry) Modifier.testTag("custom_language_key_$key") else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = key, color = palette.text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            SearchKeyboardActionKey("⌫", palette, Modifier.weight(1f)) {
                if (query.isNotEmpty()) onQueryChange(query.dropLast(1))
            }
            SearchKeyboardActionKey(if (isArabicLayout) "مسافة" else "Space", palette, Modifier.weight(2.5f)) {
                onQueryChange(if (query.endsWith(' ')) query else "$query ")
            }
            if (!codeEntry) SearchKeyboardActionKey(if (isArabicLayout) "EN" else "ع", palette, Modifier.weight(1f)) {
                isArabicLayout = !isArabicLayout
            }
            SearchKeyboardActionKey(if (isArabicLayout) "تم" else "Done", palette, Modifier.weight(1.4f), onClick = onDone)
        }
    }
}

@Composable
private fun SearchKeyboardActionKey(
    label: String,
    palette: ResolvedKeyboardPalette,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(palette.specialKey)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = palette.text,
            fontSize = if (label.length > 2) 9.sp else 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

@Composable
private fun KeyboardEmojiPanel(
    palette: ResolvedKeyboardPalette,
    height: Dp,
    isArabicUi: Boolean,
    onEmojiClick: (String) -> Unit,
    onBackspace: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val categories = remember(context) { EmojiCatalog.load(context) }
    val preferences = remember(context) {
        context.applicationContext.getSharedPreferences("bayan_emoji_history", Context.MODE_PRIVATE)
    }
    val recentEmojis = remember(preferences) {
        mutableStateListOf<String>().apply {
            addAll(
                preferences.getString("recent_emojis", "").orEmpty()
                    .split("\u001F")
                    .filter { it.isNotBlank() }
                    .take(30)
            )
        }
    }
    var selectedCategoryId by remember { mutableStateOf("recent") }
    var searchActive by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var searchKeyboardVisible by remember { mutableStateOf(false) }
    val allEmojis = remember(categories) { categories.flatMap { it.emojis } }
    val emojiByValue = remember(allEmojis) { allEmojis.associateBy { it.value } }
    val recentSnapshot = recentEmojis.toList()
    val quickEmojis = recentSnapshot.take(9).ifEmpty {
        listOf("😂", "😭", "🤣", "❤️", "😍", "😎", "💯", "🎉", "👍")
    }
    val query = searchQuery.trim()
    val visibleEmojis = remember(categories, allEmojis, emojiByValue, selectedCategoryId, query, recentSnapshot) {
        when {
            query.isNotEmpty() -> allEmojis.filter {
                it.value.contains(query) ||
                    it.name.contains(query, ignoreCase = true) ||
                    it.nameAr.contains(query, ignoreCase = true) ||
                    it.searchTermsAr.contains(query, ignoreCase = true)
            }
            selectedCategoryId == "recent" -> recentSnapshot.mapNotNull { emojiByValue[it] }
                .ifEmpty { categories.firstOrNull()?.emojis?.take(42).orEmpty() }
            else -> categories.firstOrNull { it.id == selectedCategoryId }?.emojis.orEmpty()
        }
    }

    val chooseEmoji: (String) -> Unit = { emoji ->
        recentEmojis.remove(emoji)
        recentEmojis.add(0, emoji)
        while (recentEmojis.size > 30) recentEmojis.removeAt(recentEmojis.lastIndex)
        preferences.edit()
            .putString("recent_emojis", recentEmojis.joinToString("\u001F"))
            .apply()
        onEmojiClick(emoji)
    }
    val selectCategory: (String) -> Unit = { categoryId ->
        selectedCategoryId = categoryId
        searchQuery = ""
        searchActive = false
        searchKeyboardVisible = false
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (searchActive) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(palette.key)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = if (isArabicUi) "ابحث عن إيموجي" else "Search emoji",
                            color = palette.text.copy(alpha = 0.55f),
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = {},
                        singleLine = true,
                        readOnly = true,
                        textStyle = TextStyle(color = palette.text, fontSize = 14.sp),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            } else {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(quickEmojis, key = { it }) { emoji ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .clickable { chooseEmoji(emoji) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 25.sp)
                        }
                    }
                }
            }
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.specialKey)
                    .clickable {
                        searchActive = !searchActive
                        if (searchActive) {
                            searchKeyboardVisible = true
                        } else {
                            searchQuery = ""
                            searchKeyboardVisible = false
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = if (isArabicUi) "بحث عن إيموجي" else "Search emoji",
                    tint = palette.text,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (searchActive) {
                Spacer(modifier = Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(palette.specialKey)
                        .clickable { searchKeyboardVisible = !searchKeyboardVisible },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (searchKeyboardVisible) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                        contentDescription = if (searchKeyboardVisible) "Hide search keys" else "Show search keys",
                        tint = palette.text,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.specialKey)
                    .clickable {
                        if (searchActive) {
                            searchQuery = searchQuery.dropLast(1)
                        } else {
                            onBackspace()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                    contentDescription = if (searchActive) {
                        if (isArabicUi) "حذف من البحث" else "Delete from search"
                    } else {
                        if (isArabicUi) "حذف" else "Delete"
                    },
                    tint = palette.text,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(palette.specialKey)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = if (isArabicUi) "إغلاق الإيموجي" else "Close emoji",
                    tint = palette.text,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        if (searchActive && searchKeyboardVisible) {
            InlineSearchKeyboard(
                query = searchQuery,
                isArabicInitial = isArabicUi,
                palette = palette,
                onQueryChange = { searchQuery = it },
                onDone = { searchKeyboardVisible = false }
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        if (visibleEmojis.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isArabicUi) "لا توجد نتائج" else "No results",
                    color = palette.text.copy(alpha = 0.65f),
                    fontSize = 14.sp
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(40.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                items(visibleEmojis, key = { it.value }) { entry ->
                    Box(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { chooseEmoji(entry.value) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = entry.value, fontSize = 24.sp)
                    }
                }
            }
        }

        if (!searchActive) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                EmojiCategoryTab("ABC", selected = false, palette = palette, onClick = onClose)
                EmojiCategoryTab(
                    label = "🕘",
                    selected = selectedCategoryId == "recent" && query.isEmpty(),
                    palette = palette,
                    onClick = { selectCategory("recent") }
                )
                categories.forEach { category ->
                    EmojiCategoryTab(
                        label = category.icon,
                        selected = selectedCategoryId == category.id && query.isEmpty(),
                        palette = palette,
                        onClick = { selectCategory(category.id) }
                    )
                }
                EmojiCategoryTab("⌫", selected = false, palette = palette, onClick = onBackspace)
            }
        }
    }
}

@Composable
private fun KeyboardCustomLanguageEditor(
    palette: ResolvedKeyboardPalette,
    height: Dp,
    isArabicUi: Boolean,
    customLanguages: List<TargetTranslateLanguage>,
    editing: TargetTranslateLanguage?,
    onSave: (TargetTranslateLanguage, Boolean) -> Unit,
    onCancel: () -> Unit
) {
    var nameAr by remember(editing) { mutableStateOf(editing?.labelAr.orEmpty()) }
    var nameEn by remember(editing) { mutableStateOf(editing?.labelEn.orEmpty()) }
    var code by remember(editing) { mutableStateOf(editing?.code.orEmpty()) }
    var country by remember(editing) { mutableStateOf(editing?.countryCode.orEmpty()) }
    var field by remember { mutableIntStateOf(if (isArabicUi) 0 else 1) }
    var choosingCountry by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf(false) }
    val candidate = remember(nameEn, nameAr, code, country) { TargetTranslateLanguage.custom(nameEn, code, nameAr, country) }
    val duplicate = customLanguages.any { it.code.equals(code.trim(), ignoreCase = true) && it.code != editing?.code }
    val countries = remember(isArabicUi) {
        val locale = if (isArabicUi) java.util.Locale.forLanguageTag("ar") else java.util.Locale.ENGLISH
        java.util.Locale.getISOCountries().sortedBy { java.util.Locale.Builder().setRegion(it).build().getDisplayCountry(locale) }
    }
    Column(Modifier.fillMaxWidth().height(height).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (choosingCountry) (if (isArabicUi) "اختر الدولة" else "Choose country") else (if (isArabicUi) "بيانات اللغة" else "Language details"),
                color = palette.text, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.weight(1f))
            if (!choosingCountry) TextButton(onClick = {
                if (candidate == null || duplicate || country.isEmpty()) error = true
                else onSave(candidate, editing != null)
            }, modifier = Modifier.testTag("custom_language_save"), contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)) {
                Text(if (isArabicUi) "حفظ" else "Save", color = readableColor(palette.accent, palette.background))
            }
            IconButton(onClick = { if (choosingCountry) choosingCountry = false else onCancel() }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Rounded.Close, if (isArabicUi) "إلغاء" else "Cancel", tint = palette.text)
            }
        }
        if (choosingCountry) {
            LazyVerticalGrid(columns = GridCells.Fixed(2), modifier = Modifier.fillMaxSize().testTag("custom_country_grid"),
                verticalArrangement = Arrangement.spacedBy(3.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                items(countries, key = { it }) { region ->
                    val locale = if (isArabicUi) java.util.Locale.forLanguageTag("ar") else java.util.Locale.ENGLISH
                    val label = java.util.Locale.Builder().setRegion(region).build().getDisplayCountry(locale)
                    Text("${TargetTranslateLanguage.countryFlag(region)} $label", color = palette.text, fontSize = 12.sp,
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(6.dp)).background(palette.key)
                            .clickable { country = region; choosingCountry = false; error = false }
                            .testTag("custom_country_$region").padding(7.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        } else {
            Column(Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(0, 1, 2).forEach { index ->
                        val value = when (index) { 0 -> nameAr; 1 -> nameEn; else -> code }
                        val label = when (index) { 0 -> if (isArabicUi) "الاسم العربي" else "Arabic name"; 1 -> if (isArabicUi) "الاسم الإنجليزي" else "English name"; else -> if (isArabicUi) "الرمز" else "Code" }
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(8.dp)).background(palette.key)
                            .border(1.dp, if (field == index) palette.accent else palette.text.copy(alpha = .2f), RoundedCornerShape(8.dp))
                            .clickable(enabled = index != 2 || editing == null) { field = index; error = false }
                            .testTag(when (index) { 0 -> "custom_language_name_ar"; 1 -> "custom_language_name"; else -> "custom_language_code" })
                            .padding(horizontal = 5.dp, vertical = 4.dp)) {
                            Text(label, color = palette.text.copy(alpha = .75f), fontSize = 9.sp, maxLines = 1)
                            Text(value.ifBlank { if (index == 2) "pt-BR" else "…" }, color = palette.text, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                TextButton(onClick = { choosingCountry = true }, modifier = Modifier.testTag("custom_language_country"), contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                    Text(if (country.isEmpty()) (if (isArabicUi) "اختر عَلَم الدولة" else "Choose a country flag") else
                        "${TargetTranslateLanguage.countryFlag(country)} ${java.util.Locale.Builder().setRegion(country).build().getDisplayCountry(if (isArabicUi) java.util.Locale.forLanguageTag("ar") else java.util.Locale.ENGLISH)}",
                        color = palette.text, fontSize = 11.sp)
                }
                if (error) Text(if (isArabicUi) "أدخل الاسمين والرمز واختر الدولة." else "Enter both names and an unused code, and choose a country.",
                    color = readableColor(Color(0xFFEB5757), palette.background), fontSize = 10.sp)
                val value = when (field) { 0 -> nameAr; 1 -> nameEn; else -> code }
                InlineSearchKeyboard(query = value, isArabicInitial = field == 0, palette = palette,
                    codeEntry = field == 2, customEntry = true,
                    onQueryChange = { text ->
                        when (field) { 0 -> nameAr = text.take(60); 1 -> nameEn = text.take(60); else -> code = text.take(35) }
                        error = false
                    }, onDone = { field = if (field == 0) 1 else if (editing == null) 2 else 1 })
            }
        }
    }
}

@Composable
private fun KeyboardTranslateTargetPanel(
    selected: TargetTranslateLanguage,
    customLanguages: List<TargetTranslateLanguage>,
    onAddCustom: (TargetTranslateLanguage, Boolean) -> Unit,
    palette: ResolvedKeyboardPalette,
    height: Dp,
    isArabicUi: Boolean,
    onSelect: (TargetTranslateLanguage) -> Unit,
    onClose: () -> Unit
) {
    var showAllLanguages by remember(selected) { mutableStateOf(false) }
    var searchQuery by remember(selected) { mutableStateOf("") }
    var searchKeyboardVisible by remember(selected) { mutableStateOf(false) }
    var addingCustom by remember { mutableStateOf(false) }
    var editingCustom by remember { mutableStateOf<TargetTranslateLanguage?>(null) }
    if (addingCustom) {
        KeyboardCustomLanguageEditor(palette, height, isArabicUi, customLanguages, editingCustom,
            onSave = { language, replacing -> onAddCustom(language, replacing); addingCustom = false },
            onCancel = { addingCustom = false })
        return
    }
    val normalizedQuery = searchQuery.trim()
    val visibleLanguages = remember(selected, showAllLanguages, normalizedQuery, customLanguages) {
        val candidates = (if (showAllLanguages || normalizedQuery.isNotEmpty()) TargetTranslateLanguage.entries
        else TargetTranslateLanguage.quickChoices) + customLanguages
        if (normalizedQuery.isEmpty()) {
            listOf(selected) + candidates.filterNot { it.code.equals(selected.code, ignoreCase = true) }
        } else {
            candidates.filter { language ->
                language.labelAr.contains(normalizedQuery, ignoreCase = true) ||
                    language.labelEn.contains(normalizedQuery, ignoreCase = true) ||
                    language.code.contains(normalizedQuery, ignoreCase = true)
            }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "اختر لغة الترجمة الهدف • Target Language",
                color = palette.text,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = LocalBayanFontFamily.current,
                modifier = Modifier.weight(1f)
            )
            Surface(
                onClick = { editingCustom = null; addingCustom = true },
                modifier = Modifier.testTag("translation_add_custom"),
                shape = RoundedCornerShape(8.dp), color = palette.specialKey
            ) {
                Text(if (isArabicUi) "لغة مخصصة" else "Custom", color = palette.text, fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 6.dp))
            }
            Spacer(Modifier.width(4.dp))
            Surface(
                onClick = { showAllLanguages = !showAllLanguages },
                shape = RoundedCornerShape(8.dp),
                color = palette.specialKey
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "إضافة لغة",
                        tint = palette.text,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (showAllLanguages) "إخفاء" else "إضافة",
                        color = palette.text,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LocalBayanFontFamily.current
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(palette.specialKey)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = palette.text,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        CompositionLocalProvider(LocalLayoutDirection provides if (isArabicUi) LayoutDirection.Rtl else LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!searchKeyboardVisible) {
                    Row(
                        modifier = Modifier.weight(0.85f, fill = false).testTag("translation_recent_row"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isArabicUi) "الأخيرة:" else "Recent:",
                            color = palette.text.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            fontFamily = LocalBayanFontFamily.current,
                            maxLines = 1
                        )
                        Row(
                            modifier = Modifier.weight(1f, fill = false)
                                .height(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.specialKey)
                                .border(1.dp, palette.accent, RoundedCornerShape(8.dp))
                                .clickable { onSelect(selected) }
                                .testTag("translation_recent_target")
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(selected.flagEmoji, fontSize = 14.sp)
                            Text(
                                text = selected.labelEn,
                                color = palette.text,
                                fontSize = 11.sp,
                                fontFamily = LocalBayanFontFamily.current,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Box(
                    modifier = Modifier.weight(1f)
                        .height(36.dp)
                        .testTag("translation_language_search")
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.key)
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Show language search keys",
                            tint = palette.text.copy(alpha = 0.65f),
                            modifier = Modifier.size(17.dp).clickable { searchKeyboardVisible = true }
                        )
                        Box(modifier = Modifier.weight(1f)) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = if (isArabicUi) "ابحث عن لغة" else "Search language",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = palette.text.copy(alpha = 0.55f),
                                    fontSize = 12.sp,
                                    fontFamily = LocalBayanFontFamily.current
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = {},
                                singleLine = true,
                                readOnly = true,
                                textStyle = TextStyle(color = palette.text, fontSize = 12.sp),
                                cursorBrush = SolidColor(palette.accent),
                                modifier = Modifier.fillMaxWidth().clickable { searchKeyboardVisible = true }
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = palette.text.copy(alpha = 0.7f),
                                modifier = Modifier.size(17.dp).clickable { searchQuery = "" }
                            )
                        }
                        Icon(
                            imageVector = if (searchKeyboardVisible) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                            contentDescription = if (searchKeyboardVisible) "Hide search keys" else "Show search keys",
                            tint = palette.text.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp).clickable { searchKeyboardVisible = !searchKeyboardVisible }
                        )
                    }
                }
            }
        }
        if (searchKeyboardVisible) {
            Spacer(modifier = Modifier.height(5.dp))
            InlineSearchKeyboard(
                query = searchQuery,
                isArabicInitial = isArabicUi,
                palette = palette,
                onQueryChange = { searchQuery = it },
                onDone = { searchKeyboardVisible = false }
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        if (visibleLanguages.isEmpty()) {
            Box(modifier = Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Text(
                    text = "لا توجد لغة مطابقة • No matching languages",
                    color = palette.text.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    fontFamily = LocalBayanFontFamily.current,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val cardDirection = LocalLayoutDirection.current
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize().testTag("translation_targets_grid")
                ) {
                    items(visibleLanguages, key = { it.code.lowercase(java.util.Locale.ROOT) }) { lang ->
                        val isSelected = lang.code.equals(selected.code, ignoreCase = true)
                        CompositionLocalProvider(LocalLayoutDirection provides cardDirection) {
                            Row(
                                modifier = Modifier
                                    .testTag("translation_target_${lang.code}")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) palette.accent else palette.key)
                                    .border(
                                        width = 0.7.dp,
                                        color = if (isSelected) palette.accent else palette.text.copy(alpha = 0.12f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { onSelect(lang) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(text = lang.flagEmoji, fontSize = 18.sp)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = lang.labelAr,
                                        color = readableColor(if (isSelected) Color.White else palette.text, if (isSelected) palette.accent else palette.key, palette.background),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = LocalBayanFontFamily.current,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = lang.labelEn,
                                        color = readableColor(if (isSelected) Color.White else palette.text, if (isSelected) palette.accent else palette.key, palette.background),
                                        fontSize = 10.sp,
                                        fontFamily = LocalBayanFontFamily.current,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (lang.isCustom) IconButton(onClick = { editingCustom = lang; addingCustom = true },
                                    modifier = Modifier.size(28.dp).testTag("edit_translation_target_${lang.code}")) {
                                    Icon(Icons.Rounded.Edit, if (isArabicUi) "تعديل اللغة" else "Edit language", tint = if (isSelected) readableColor(Color.White, palette.accent, palette.background) else palette.text, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun KeyboardToolbarIconPicker(
    title: String,
    selectedId: String?,
    isArabicUi: Boolean,
    palette: ResolvedKeyboardPalette,
    height: Dp,
    onSelect: (String?) -> Unit,
    onBack: () -> Unit
) {
    Column(Modifier.fillMaxWidth().height(height).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = if (isArabicUi) "أيقونة $title" else "$title icon",
                color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                fontFamily = LocalBayanFontFamily.current, modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onBack, modifier = Modifier.testTag("toolbar_icon_picker_back")) {
                Text(if (isArabicUi) "رجوع" else "Back", color = palette.accent)
            }
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize().testTag("toolbar_icon_picker")
        ) {
            item(key = "default") {
                ToolbarIconChoiceTile(
                    icon = Icons.Rounded.Refresh,
                    label = if (isArabicUi) "الافتراضي" else "Default",
                    selected = selectedId == null,
                    palette = palette,
                    modifier = Modifier.testTag("toolbar_icon_default"),
                    onClick = { onSelect(null) }
                )
            }
            items(toolbarIconChoices, key = { it.id }) { choice ->
                ToolbarIconChoiceTile(
                    icon = choice.icon,
                    label = if (isArabicUi) choice.labelAr else choice.labelEn,
                    selected = selectedId == choice.id,
                    palette = palette,
                    modifier = Modifier.testTag("toolbar_icon_option_${choice.id}"),
                    onClick = { onSelect(choice.id) }
                )
            }
        }
    }
}

@Composable
private fun ToolbarIconChoiceTile(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    palette: ResolvedKeyboardPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.semantics { this.selected = selected },
        shape = RoundedCornerShape(10.dp),
        color = if (selected) palette.accent.copy(alpha = 0.3f) else palette.key,
        border = BorderStroke(1.dp, if (selected) palette.accent else palette.text.copy(alpha = 0.12f))
    ) {
        Column(Modifier.padding(horizontal = 2.dp, vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(icon, contentDescription = label, tint = palette.text, modifier = Modifier.size(20.dp))
            Text(label, color = palette.text, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun KeyboardToolbarCustomizePanel(
    initialTab: Int,
    config: ToolbarVisibilityConfig,
    isArabicUi: Boolean,
    builtinBotOrder: List<BuiltinBotAction>,
    builtinBotHidden: Set<BuiltinBotAction>,
    sizeConfig: KeyboardSizeConfig,
    themeConfig: KeyboardThemeConfig,
    gradualPasteConfig: GradualPasteConfig,
    palette: ResolvedKeyboardPalette,
    height: Dp,
    onUpdateToolbar: ((ToolbarVisibilityConfig) -> ToolbarVisibilityConfig) -> Unit,
    onUpdateBuiltinBotOrder: ((List<BuiltinBotAction>) -> List<BuiltinBotAction>) -> Unit,
    onUpdateBuiltinBotHidden: ((Set<BuiltinBotAction>) -> Set<BuiltinBotAction>) -> Unit,
    onUpdateSizeConfig: ((KeyboardSizeConfig) -> KeyboardSizeConfig) -> Unit,
    onSetKeyShape: (KeyButtonShape) -> Unit,
    onUpdateGradualPasteConfig: ((GradualPasteConfig) -> GradualPasteConfig) -> Unit,
    onClose: () -> Unit
) {
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var choosingIconKey by remember { mutableStateOf<String?>(null) }
    var botOrderExpanded by remember { mutableStateOf(false) }
    var toolbarStyleCategory by remember { mutableStateOf<ToolbarStyleCategory?>(null) }
    val toolbarRows = remember(config.order) { config.order.chunked(2) }

    val iconKey = choosingIconKey
    if (iconKey != null) {
        val action = ToolbarAction.fromId(iconKey)
        KeyboardToolbarIconPicker(
            title = if (action != null) {
                if (isArabicUi) action.labelAr else action.labelEn
            } else if (isArabicUi) "تخصيص الشريط" else "Customize toolbar",
            selectedId = config.iconOverrides[iconKey]?.takeIf { toolbarIconFor(it) != null },
            isArabicUi = isArabicUi,
            palette = palette,
            height = height,
            onSelect = { id ->
                onUpdateToolbar { it.withIcon(iconKey, id) }
                choosingIconKey = null
            },
            onBack = { choosingIconKey = null }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 2 Quick Tabs: Toolbar Grid & Number Row | Key Shape & Gradual Paste ⚡
            listOf(
                0 to "الشريط والأرقام",
                1 to "الشكل واللصق ⚡"
            ).forEach { (tabIdx, title) ->
                val selected = activeTab == tabIdx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (selected) palette.accent else palette.specialKey)
                        .clickable { activeTab = tabIdx }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        color = readableColor(if (selected) Color.White else palette.text, if (selected) palette.accent else palette.specialKey, palette.background),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LocalBayanFontFamily.current,
                        maxLines = 1
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(palette.specialKey)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = palette.text,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 6.dp),
            modifier = Modifier.fillMaxSize().testTag("toolbar_customize_list")
        ) {
            if (activeTab == 0) {
                // Number Row Show/Hide + Arabic/English Numeral Selector
                item(key = "number_row_config") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.key)
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "صف الأرقام بالأعلى • Number Row",
                                color = palette.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = LocalBayanFontFamily.current,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = sizeConfig.showNumberRow,
                                onCheckedChange = { checked ->
                                    onUpdateSizeConfig { it.copy(showNumberRow = checked) }
                                }
                            )
                        }
                        if (sizeConfig.showNumberRow) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                NumberRowStyle.entries.forEach { style ->
                                    val selected = sizeConfig.numberRowStyle == style
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) palette.accent else palette.specialKey)
                                            .clickable {
                                                onUpdateSizeConfig { it.copy(numberRowStyle = style) }
                                            }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = style.labelAr,
                                            color = readableColor(if (selected) Color.White else palette.text, if (selected) palette.accent else palette.specialKey, palette.background),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = LocalBayanFontFamily.current
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                item(key = "toolbar_button_style_config") {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .background(palette.key).padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text("مظهر شريط الأدوات", color = palette.text, fontSize = 12.sp,
                            fontWeight = FontWeight.Bold, fontFamily = LocalBayanFontFamily.current)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            val categories = listOf(
                                null to (if (isArabicUi) "الكل" else "All"),
                                ToolbarStyleCategory.CLASSIC to (if (isArabicUi) "كلاسيكي" else "Classic"),
                                ToolbarStyleCategory.SOFT to (if (isArabicUi) "هادئ" else "Soft"),
                                ToolbarStyleCategory.MODERN to (if (isArabicUi) "عصري" else "Modern")
                            )
                            items(categories, key = { it.first?.name ?: "all" }) { (category, title) ->
                                val categorySelected = toolbarStyleCategory == category
                                val background = if (categorySelected) palette.accent else palette.specialKey
                                Box(
                                    Modifier.clip(RoundedCornerShape(8.dp)).background(background)
                                        .clickable { toolbarStyleCategory = category }
                                        .testTag("toolbar_style_category_${category?.name ?: "all"}")
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(title, color = readableColor(if (categorySelected) Color.White else palette.text,
                                        background, palette.key), fontSize = 10.sp, maxLines = 1)
                                }
                            }
                        }
                        val availableStyles = KeyboardToolbarButtonStyle.entries.filter { style ->
                            val category = style.appearance?.category ?: when (style) {
                                KeyboardToolbarButtonStyle.CLASSIC, KeyboardToolbarButtonStyle.GOLD_CHAMPAGNE,
                                KeyboardToolbarButtonStyle.GOLD_OUTLINE, KeyboardToolbarButtonStyle.GOLD_CAPSULE,
                                KeyboardToolbarButtonStyle.GOLD_BRONZE, KeyboardToolbarButtonStyle.GOLD_MINIMAL -> ToolbarStyleCategory.CLASSIC
                                KeyboardToolbarButtonStyle.SOFT_KEYS, KeyboardToolbarButtonStyle.GLASS,
                                KeyboardToolbarButtonStyle.SOFT_MORPH -> ToolbarStyleCategory.SOFT
                                else -> ToolbarStyleCategory.MODERN
                            }
                            toolbarStyleCategory == null || toolbarStyleCategory == category
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.testTag("toolbar_styles_list")) {
                            items(availableStyles, key = { it.id }) { style ->
                                val selected = sizeConfig.toolbarButtonStyle == style
                                Column(
                                    modifier = Modifier.width(112.dp).clip(RoundedCornerShape(9.dp))
                                        .background(if (selected) palette.accent.copy(alpha = .22f) else palette.specialKey)
                                        .clickable { onUpdateSizeConfig { it.copy(toolbarButtonStyle = style) } }
                                        .testTag("toolbar_style_${style.id}")
                                        .padding(horizontal = 5.dp, vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val shape = toolbarStyleShape(style)
                                    Row(
                                        modifier = Modifier.height(28.dp),
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        listOf(
                                            Icons.Rounded.AutoFixHigh,
                                            Icons.Rounded.SmartToy,
                                            Icons.Rounded.Translate
                                        ).forEach { icon ->
                                            Box(
                                                Modifier.size(24.dp).clip(shape)
                                                    .background(toolbarStyleColor(style, palette, active = icon == Icons.Rounded.SmartToy))
                                                    .toolbarStyleBorder(style, palette),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    icon,
                                                    null,
                                                    tint = toolbarStyleContentColor(style, palette, active = icon == Icons.Rounded.SmartToy),
                                                    modifier = Modifier.size(11.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(style.labelAr, color = readableColor(
                                        if (selected) palette.accent else palette.text,
                                        if (selected) palette.accent.copy(alpha = .22f) else palette.specialKey,
                                        palette.key.compositeOver(palette.background)
                                    ),
                                        fontSize = 9.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
                                        overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }

                item(key = "builtin_bot_order_config") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.key)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable { botOrderExpanded = !botOrderExpanded }
                                .testTag("builtin_bot_order_toggle"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "ترتيب بوتات التصحيح والترجمة",
                                color = palette.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = LocalBayanFontFamily.current,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                if (botOrderExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (botOrderExpanded) "طي ترتيب البوتات" else "عرض ترتيب البوتات",
                                tint = palette.text
                            )
                        }
                        if (botOrderExpanded) {
                        Text(
                            text = "غيّر الترتيب من هنا، وسيظهر الشريط في شاشة النتيجة وفق اختيارك",
                            color = palette.text.copy(alpha = 0.65f),
                            fontSize = 10.sp,
                            fontFamily = LocalBayanFontFamily.current
                        )
                        builtinBotOrder.forEach { action ->
                            val index = builtinBotOrder.indexOf(action)
                            val visible = action !in builtinBotHidden
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.specialKey)
                                    .testTag("builtin_bot_row_${action.id}")
                                    .padding(horizontal = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    builtinBotActionIcon(action),
                                    contentDescription = null,
                                    tint = palette.accent,
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = action.labelAr,
                                    color = palette.text,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = LocalBayanFontFamily.current,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (index > 0) palette.accent.copy(alpha = 0.86f) else palette.text.copy(alpha = 0.08f))
                                        .clickable(enabled = index > 0) {
                                            onUpdateBuiltinBotOrder { current ->
                                                current.toMutableList().also { list ->
                                                    val from = list.indexOf(action)
                                                    if (from > 0) list.add(from - 1, list.removeAt(from))
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowUp, "للأعلى", tint = if (index > 0) readableColor(Color.White, palette.accent.copy(alpha = 0.86f), palette.specialKey) else palette.text.copy(alpha = 0.32f), modifier = Modifier.size(18.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (index < builtinBotOrder.lastIndex) palette.accent.copy(alpha = 0.86f) else palette.text.copy(alpha = 0.08f))
                                        .clickable(enabled = index < builtinBotOrder.lastIndex) {
                                            onUpdateBuiltinBotOrder { current ->
                                                current.toMutableList().also { list ->
                                                    val from = list.indexOf(action)
                                                    if (from in 0 until list.lastIndex) list.add(from + 1, list.removeAt(from))
                                                }
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.KeyboardArrowDown, "للأسفل", tint = if (index < builtinBotOrder.lastIndex) readableColor(Color.White, palette.accent.copy(alpha = 0.86f), palette.specialKey) else palette.text.copy(alpha = 0.32f), modifier = Modifier.size(18.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (visible) palette.accent.copy(alpha = 0.16f) else palette.text.copy(alpha = 0.08f))
                                        .clickable {
                                            onUpdateBuiltinBotHidden { current ->
                                                if (action in current) current - action else current + action
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        if (visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        if (visible) "إخفاء البوت" else "إظهار البوت",
                                        tint = if (visible) palette.accent else palette.text.copy(alpha = 0.72f),
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                        }
                    }
                }

                item(key = "quick_tools_grid_visibility_config") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.key)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "إظهار أدوات الإدخال والتحرير المحددة",
                                    color = palette.text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = LocalBayanFontFamily.current
                                )
                                Text(
                                    text = "يتحكم في الأدوات المحددة فقط",
                                    color = palette.text.copy(alpha = 0.65f),
                                    fontSize = 10.sp,
                                    fontFamily = LocalBayanFontFamily.current
                                )
                            }
                            Switch(
                                checked = config.showQuickTools,
                                onCheckedChange = { checked ->
                                    onUpdateToolbar {
                                        it.withQuickToolsVisibility(checked)
                                    }
                                }
                            )
                        }
                    }
                }

                item(key = "quick_tools_second_row_config") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.key)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "شريط ثانٍ لأدوات الإدخال والتحرير",
                                    color = palette.text,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = LocalBayanFontFamily.current
                                )
                                Text(
                                    text = "يمكن طي الأدوات من الشريط في كلا الوضعين؛ عند التفعيل تظهر في صف مستقل",
                                    color = palette.text.copy(alpha = 0.65f),
                                    fontSize = 10.sp,
                                    fontFamily = LocalBayanFontFamily.current
                                )
                            }
                            Switch(
                                checked = sizeConfig.quickToolsSecondRow,
                                onCheckedChange = { checked ->
                                    onUpdateSizeConfig { it.copy(quickToolsSecondRow = checked) }
                                }
                            )
                        }
                    }
                }

                item(key = "toolbar_icon_scale_config") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.key)
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "حجم أيقونات الشريط الرئيسي",
                                color = palette.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = LocalBayanFontFamily.current,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${(sizeConfig.toolbarIconScale * 100).roundToInt()}%",
                                color = palette.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = LocalBayanFontFamily.current
                            )
                        }
                        Slider(
                            value = sizeConfig.toolbarIconScale,
                            onValueChange = { value ->
                                onUpdateSizeConfig { it.copy(toolbarIconScale = value) }
                            },
                            valueRange = 0.7f..1.6f,
                            steps = 8
                        )
                        Text(
                            text = "كبّر أو صغّر الأيقونات بما يناسبك",
                            color = palette.text.copy(alpha = 0.65f),
                            fontSize = 10.sp,
                            fontFamily = LocalBayanFontFamily.current
                        )
                    }
                }

                item(key = "customize_button_icon") {
                    Column {
                        TextButton(
                            onClick = { choosingIconKey = CUSTOMIZE_TOOLBAR_ICON_KEY },
                            modifier = Modifier.testTag("choose_toolbar_icon_customize")
                        ) {
                            Text(if (isArabicUi) "تغيير أيقونة تخصيص الشريط" else "Change toolbar customization icon", color = palette.accent)
                        }
                        listOf("control:customize" to "تخصيص الشريط", "control:undo" to "تراجع الذكاء الاصطناعي", "control:incognito" to "مؤشر التصفح المتخفي").forEach { (key, label) ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text(label, modifier = Modifier.weight(1f), color = palette.text, fontSize = 11.sp)
                                Switch(checked = config.isControlVisible(key), onCheckedChange = { visible ->
                                    onUpdateToolbar { it.withControlVisibility(key, visible) }
                                }, modifier = Modifier.testTag("keyboard_visibility_$key"))
                            }
                        }
                    }
                }

                // Grid (2 columns) for Toolbar Actions. Reordering is done with the arrows only.
                items(toolbarRows.size, key = { "tb_grid_row_$it" }) { rowIdx ->
                    val pair = toolbarRows[rowIdx]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pair.forEach { action ->
                            val idx = config.order.indexOf(action)
                            val visible = config.isVisible(action)
                            val canMoveLeft = idx > 0
                            val canMoveRight = idx < config.order.lastIndex

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (visible) palette.key else palette.specialKey.copy(alpha = 0.55f)
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (visible) palette.accent.copy(alpha = 0.65f)
                                        else palette.text.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable {
                                        onUpdateToolbar { it.withVisibility(action, !visible) }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = action.labelAr,
                                        color = palette.text,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = LocalBayanFontFamily.current,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(if (visible) palette.accent else palette.text.copy(alpha = 0.18f))
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (visible) "مفعّل" else "مخفي",
                                            color = if (visible) readableColor(Color.White, palette.accent, palette.key) else palette.text.copy(alpha = 0.7f),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = LocalBayanFontFamily.current
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (!action.isQuickInputTool) {
                                        Box(
                                            modifier = Modifier.size(26.dp)
                                                .clip(RoundedCornerShape(7.dp))
                                                .background(palette.accent.copy(alpha = 0.9f))
                                                .clickable { choosingIconKey = action.id }
                                                .testTag("choose_toolbar_icon_${action.id}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Edit,
                                                contentDescription = if (isArabicUi) "تغيير أيقونة ${action.labelAr}" else "Change ${action.labelEn} icon",
                                                tint = readableColor(Color.White, palette.accent.copy(alpha = 0.9f), if (visible) palette.key else palette.specialKey.copy(alpha = 0.55f).compositeOver(palette.background)), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(palette.accent.copy(alpha = 0.9f))
                                            .clickable {
                                                onUpdateToolbar { it.withVisibility(action, !visible) }
                                            }.testTag("keyboard_visibility_${action.id}"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = if (visible) "إخفاء ${action.labelAr}" else "إظهار ${action.labelAr}",
                                            tint = readableColor(Color.White, palette.accent.copy(alpha = 0.9f), if (visible) palette.key else palette.specialKey.copy(alpha = 0.55f).compositeOver(palette.background)),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(
                                                if (canMoveLeft) palette.accent.copy(alpha = 0.9f)
                                                else palette.accent.copy(alpha = 0.28f)
                                            )
                                            .clickable(enabled = canMoveLeft) {
                                                onUpdateToolbar { it.moveAction(action, -1) }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronLeft,
                                            contentDescription = "Move Left",
                                            tint = readableColor(Color.White.copy(alpha = if (canMoveLeft) 1f else 0.6f),
                                                palette.accent.copy(alpha = if (canMoveLeft) 0.9f else 0.28f),
                                                if (visible) palette.key else palette.specialKey.copy(alpha = 0.55f).compositeOver(palette.background)),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }

                                    Text(
                                        text = "#${idx + 1}",
                                        color = palette.text.copy(alpha = 0.55f),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(
                                                if (canMoveRight) palette.accent.copy(alpha = 0.9f)
                                                else palette.accent.copy(alpha = 0.28f)
                                            )
                                            .clickable(enabled = canMoveRight) {
                                                onUpdateToolbar { it.moveAction(action, +1) }
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ChevronRight,
                                            contentDescription = "Move Right",
                                            tint = readableColor(Color.White.copy(alpha = if (canMoveRight) 1f else 0.6f),
                                                palette.accent.copy(alpha = if (canMoveRight) 0.9f else 0.28f),
                                                if (visible) palette.key else palette.specialKey.copy(alpha = 0.55f).compositeOver(palette.background)),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            } else {
                // Tab 1: Key Button Shape Grid + Gradual Paste 1..50 Settings
                item(key = "key_shape_grid") {
                    KeyButtonShapeGrid(
                        selectedShape = themeConfig.keyShape,
                        isAr = true,
                        accentColor = Color(0xFF38BDF8),
                        surfaceColor = palette.key,
                        textColor = palette.text,
                        compact = true,
                        onSelectShape = onSetKeyShape
                    )
                }
                item(key = "gradual_paste_settings") {
                    GradualPasteSettingsSection(
                        config = gradualPasteConfig,
                        isAr = true,
                        accentColor = Color(0xFF38BDF8),
                        cardColor = palette.key,
                        pillColor = palette.specialKey,
                        textColor = palette.text,
                        compact = true,
                        onUpdateConfig = onUpdateGradualPasteConfig
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
internal fun translationTargetIsRtl(language: TargetTranslateLanguage?, text: String): Boolean =
    language == TargetTranslateLanguage.ARABIC || language == TargetTranslateLanguage.URDU ||
        (language?.isCustom == true && !java.text.Bidi(text, java.text.Bidi.DIRECTION_DEFAULT_LEFT_TO_RIGHT).baseIsLeftToRight())

@Composable
private fun KeyboardProofreadDiffPanel(
    review: ProofreadDiffReview,
    palette: ResolvedKeyboardPalette,
    height: Dp,
    customBots: List<CustomBotItem>,
    builtinBotOrder: List<BuiltinBotAction>,
    onRunCustomBot: (CustomBotItem) -> Unit,
    onRunBuiltinAction: (BuiltinBotAction) -> Unit,
    onApply: () -> Unit,
    onApplyGradually: () -> Unit,
    onCopy: () -> Unit,
    onUndoApplied: () -> Unit,
    onRedoApplied: () -> Unit,
    onRegenerate: () -> Unit,
    onChangeTargetLanguage: () -> Unit,
    isBusy: Boolean,
    onClose: () -> Unit
) {
    // Keep AI results readable in every keyboard theme, including light themes.
    val resultBackground = Color(0xFF1E1E1E)
    val resultTextColor = Color(0xFFF5F5F5)
    val correctedLine = remember(review.originalText, review.correctedText, resultTextColor) {
        buildAnnotatedString {
            WordDiffUtil.computeWordDiff(review.originalText, review.correctedText)
                .filter { it.kind != DiffKind.WRONG_REMOVED }
                .forEach { segment ->
                    val color = if (segment.kind == DiffKind.CORRECTED_ADDED) Color(0xFF20B99B) else resultTextColor
                    pushStyle(SpanStyle(color = color))
                    append(segment.text)
                    pop()
                }
        }
    }
    val originalLine = remember(review.originalText, review.correctedText, resultTextColor) {
        buildAnnotatedString {
            pushStyle(SpanStyle(color = resultTextColor))
            append("الأصلي: ")
            pop()
            WordDiffUtil.computeWordDiff(review.originalText, review.correctedText)
                .filter { it.kind != DiffKind.CORRECTED_ADDED }
                .forEach { segment ->
                    val color = if (segment.kind == DiffKind.WRONG_REMOVED) Color(0xFFEF5350) else resultTextColor
                    pushStyle(SpanStyle(color = color))
                    append(segment.text)
                    pop()
                }
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(resultBackground)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        val isTranslation = review.targetLanguage != null
        val targetIsRtl = translationTargetIsRtl(review.targetLanguage, review.correctedText)
        // Keep the close action outside the scrolling viewport so it remains visible.
        // RTL keeps the initial viewport anchored at the right edge like the reference UI.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF659BF5))
                        .clickable(onClick = onClose),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(com.example.R.drawable.ic_clear_edittext),
                        contentDescription = "إغلاق النتيجة",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    builtinBotOrder.forEach { action ->
                        Surface(
                            onClick = { onRunBuiltinAction(action) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(19.dp),
                            color = palette.specialKey,
                            contentColor = palette.text,
                            modifier = Modifier.height(38.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = builtinBotActionIcon(action),
                                    contentDescription = action.labelAr,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = action.labelAr,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = LocalBayanFontFamily.current,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    customBots.forEach { bot ->
                        val botColor = Color(bot.accentArgb)
                        Surface(
                            onClick = { onRunCustomBot(bot) },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(19.dp),
                            color = botColor.copy(alpha = 0.78f),
                            contentColor = Color.White,
                            modifier = Modifier.height(38.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = botIconVector(bot.iconOption),
                                    contentDescription = bot.name,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = bot.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    fontFamily = LocalBayanFontFamily.current,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(if (isTranslation) 26.dp else 24.dp)
        ) {
            if (isTranslation) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "النتيجة:",
                        color = resultTextColor.copy(alpha = 0.68f),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = LocalBayanFontFamily.current
                    )
                    Surface(
                        onClick = onChangeTargetLanguage,
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.5.dp, palette.accent),
                        modifier = Modifier.height(42.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = review.targetLanguage!!.labelEn,
                                color = resultTextColor,
                                fontSize = 16.sp,
                                fontFamily = LocalBayanFontFamily.current
                            )
                            Text(text = review.targetLanguage!!.flagEmoji, fontSize = 21.sp)
                        }
                    }
                }
                Text(
                    text = review.correctedText,
                    modifier = Modifier.fillMaxWidth(),
                    color = resultTextColor,
                    fontSize = 19.sp,
                    lineHeight = 29.sp,
                    fontFamily = LocalBayanFontFamily.current,
                    textAlign = if (targetIsRtl) TextAlign.Right else TextAlign.Start,
                    style = TextStyle(
                        textDirection = if (targetIsRtl) TextDirection.Rtl else TextDirection.Ltr
                    )
                )
            } else {
                Text(
                    text = correctedLine,
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 19.sp,
                    lineHeight = 29.sp,
                    fontFamily = LocalBayanFontFamily.current,
                    textAlign = TextAlign.Right,
                    style = TextStyle(textDirection = TextDirection.Rtl)
                )
                Text(
                    text = originalLine,
                    modifier = Modifier.fillMaxWidth(),
                    fontSize = 19.sp,
                    lineHeight = 29.sp,
                    fontFamily = LocalBayanFontFamily.current,
                    textAlign = TextAlign.Right,
                    style = TextStyle(textDirection = TextDirection.Rtl)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFF659BF5),
                    contentColor = Color.White,
                    modifier = Modifier.width(96.dp).height(44.dp).clip(RoundedCornerShape(24.dp))
                        .clickable(enabled = !review.isApplied && !review.canRedo, onClick = onApply)
                        .testTag("proofread_apply_button")
                ) {
                    Row(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center) {
                        Text(if (review.isApplied) "تم التطبيق" else if (review.canRedo) "اضغط إعادة" else "تطبيق",
                            fontSize = 15.sp, fontWeight = FontWeight.Bold, fontFamily = LocalBayanFontFamily.current)
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Rounded.Check, contentDescription = "تطبيق", modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.weight(1f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    ResultIconButton(
                        Icons.Rounded.Bolt,
                        "لصق تدريجي",
                        palette,
                        containerColor = Color(0xFFF59E0B),
                        contentColor = Color(0xFF3B2500),
                        enabled = !review.isApplied && !review.canRedo,
                        onClick = onApplyGradually
                    )
                    ResultIconButton(Icons.AutoMirrored.Rounded.Redo, "إعادة", palette, enabled = review.canRedo, onClick = onRedoApplied)
                    ResultIconButton(Icons.AutoMirrored.Rounded.Undo, "تراجع", palette, enabled = review.isApplied, onClick = onUndoApplied)
                    ResultIconButton(iconRes = com.example.R.drawable.ic_output_copy, description = "نسخ", onClick = onCopy)
                    ResultIconButton(iconRes = com.example.R.drawable.ic_output_refresh, description = "تحديث", enabled = !isBusy, onClick = onRegenerate)
                }
            }
        }
    }
}
@Composable
private fun ResultIconButton(
    iconRes: Int,
    description: String,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(onClick = onClick, enabled = enabled, shape = CircleShape,
        color = Color(0xFF659BF5).copy(alpha = if (enabled) 1f else 0.45f),
        contentColor = Color.White, modifier = Modifier.requiredSize(36.dp).testTag("result_${description}")) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(iconRes), contentDescription = description, tint = Color.White, modifier = Modifier.size(20.dp))
        }
    }
}
@Composable
private fun ResultIconButton(
    icon: ImageVector,
    description: String,
    palette: ResolvedKeyboardPalette,
    containerColor: Color = Color(0xFF659BF5),
    contentColor: Color = Color.White,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(onClick = onClick, enabled = enabled, shape = CircleShape,
        color = containerColor.copy(alpha = if (enabled) 1f else 0.45f),
        contentColor = readableColor(contentColor, containerColor, palette.background), modifier = Modifier.requiredSize(36.dp).testTag("result_${description}")) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = description, tint = readableColor(contentColor, containerColor, palette.background), modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun OneHandedSideStrip(
    currentMode: OneHandedMode,
    palette: ResolvedKeyboardPalette,
    height: Dp,
    onExpand: () -> Unit,
    onFlip: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(40.dp)
            .height(height)
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.SpaceEvenly,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(palette.specialKey)
                .clickable(onClick = onExpand),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.OpenInFull,
                contentDescription = "Full Keyboard Width",
                tint = palette.accent,
                modifier = Modifier.size(18.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(palette.specialKey)
                .clickable(onClick = onFlip),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.SwapHoriz,
                contentDescription = if (currentMode == OneHandedMode.LEFT) "Move Right" else "Move Left",
                tint = palette.text,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun KeyboardQuickToolsPanel(
    state: KeyboardUiState,
    sizeConfig: KeyboardSizeConfig,
    palette: ResolvedKeyboardPalette,
    height: Dp,
    onToolClick: (QuickInputTool) -> Unit,
    onClose: () -> Unit
) {
    val isAr = state.activeLanguage.isRtl || state.activeLanguage == KeyboardLanguage.ARABIC
    val categories = remember { QuickToolCategory.entries }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.accent.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.GridView,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = if (isAr) ToolbarAction.QUICK_TOOLS.labelAr else ToolbarAction.QUICK_TOOLS.labelEn,
                color = palette.text,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = LocalBayanFontFamily.current,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (sizeConfig.incognitoMode) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF8B5CF6).copy(alpha = 0.24f)
                ) {
                    Text(
                        text = if (isAr) "متخفي" else "Incognito",
                        color = Color(0xFFC4B5FD),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LocalBayanFontFamily.current,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.specialKey)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Quick Tools",
                    tint = palette.text,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 6.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            categories.forEach { cat ->
                val catTools = QuickInputTool.entries.filter { it.category == cat }
                item(
                    key = "cat_${cat.name}",
                    span = { GridItemSpan(4) }
                ) {
                    Text(
                        text = if (isAr) cat.labelAr else cat.labelEn,
                        color = palette.accent,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LocalBayanFontFamily.current,
                        textAlign = if (isAr) TextAlign.End else TextAlign.Start,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 2.dp, bottom = 1.dp, start = 2.dp, end = 2.dp)
                    )
                }

                items(catTools, key = { it.id }) { tool ->
                    val isActiveToggle = when (tool) {
                        QuickInputTool.NUMPAD -> state.layer == KeyboardLayer.NUMPAD
                        QuickInputTool.ONE_HANDED -> sizeConfig.oneHandedMode != OneHandedMode.OFF
                        QuickInputTool.SPLIT_KEYBOARD -> sizeConfig.splitKeyboard
                        QuickInputTool.INCOGNITO -> sizeConfig.incognitoMode
                        QuickInputTool.AUTO_CORRECT -> sizeConfig.autoCorrectEnabled
                        QuickInputTool.VOICE_INPUT -> state.isVoiceListening
                        else -> false
                    }
                    val tileTint = when {
                        tool == QuickInputTool.INCOGNITO && isActiveToggle -> Color(0xFF8B5CF6)
                        tool == QuickInputTool.CLEAR_CLIPBOARD -> Color(0xFFEF4444)
                        isActiveToggle -> palette.accent
                        else -> palette.accent
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isActiveToggle) tileTint.copy(alpha = 0.22f)
                                else palette.key
                            )
                            .border(
                                width = if (isActiveToggle) 1.2.dp else 0.7.dp,
                                color = if (isActiveToggle) tileTint else palette.text.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onToolClick(tool) }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isActiveToggle) tileTint.copy(alpha = 0.26f)
                                    else palette.specialKey
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            QuickInputToolIcon(
                                tool = tool,
                                contentDescription = if (isAr) tool.labelAr else tool.labelEn,
                                tint = if (isActiveToggle || tool == QuickInputTool.CLEAR_CLIPBOARD) tileTint else palette.text,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (isAr) tool.labelAr else tool.labelEn,
                            color = palette.text,
                            fontSize = 9.5.sp,
                            fontWeight = if (isActiveToggle) FontWeight.Bold else FontWeight.Medium,
                            fontFamily = LocalBayanFontFamily.current,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun quickToolDrawable(tool: QuickInputTool): Int? = when (tool) {
    QuickInputTool.COPY -> com.example.R.drawable.ic_archive_copy
    QuickInputTool.PASTE -> com.example.R.drawable.ic_archive_clipboard
    QuickInputTool.UNDO -> com.example.R.drawable.ic_archive_undo
    QuickInputTool.REDO -> com.example.R.drawable.ic_archive_redo
    QuickInputTool.CLEAR_CLIPBOARD -> com.example.R.drawable.ic_archive_clear_clipboard
    QuickInputTool.NUMPAD -> com.example.R.drawable.ic_archive_numpad
    QuickInputTool.ONE_HANDED -> com.example.R.drawable.ic_archive_one_handed
    QuickInputTool.INCOGNITO -> com.example.R.drawable.ic_archive_incognito
    QuickInputTool.AUTO_CORRECT -> com.example.R.drawable.ic_archive_grammar
    QuickInputTool.VOICE_INPUT -> com.example.R.drawable.ic_archive_voice
    else -> null
}

@Composable
private fun QuickInputToolIcon(
    tool: QuickInputTool,
    contentDescription: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val drawable = quickToolDrawable(tool)
    if (drawable != null) {
        Icon(
            painter = painterResource(id = drawable),
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier
        )
    } else {
        Icon(
            imageVector = quickToolIcon(tool),
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier
        )
    }
}

private fun quickToolIcon(tool: QuickInputTool): ImageVector = when (tool) {
    QuickInputTool.SELECT_ALL -> Icons.Rounded.SelectAll
    QuickInputTool.DESELECT_ALL -> Icons.Rounded.CheckBoxOutlineBlank
    QuickInputTool.SELECT_WORD -> Icons.Rounded.TextFields
    QuickInputTool.COPY -> Icons.Rounded.ContentCopy
    QuickInputTool.CUT -> Icons.Rounded.ContentCut
    QuickInputTool.PASTE -> Icons.Rounded.ContentPaste
    QuickInputTool.UNDO -> Icons.AutoMirrored.Rounded.Undo
    QuickInputTool.REDO -> Icons.AutoMirrored.Rounded.Redo
    QuickInputTool.CLEAR_CLIPBOARD -> Icons.Rounded.DeleteSweep
    QuickInputTool.CURSOR_LEFT -> Icons.Rounded.ChevronLeft
    QuickInputTool.CURSOR_RIGHT -> Icons.Rounded.ChevronRight
    QuickInputTool.CURSOR_UP -> Icons.Rounded.KeyboardArrowUp
    QuickInputTool.CURSOR_DOWN -> Icons.Rounded.KeyboardArrowDown
    QuickInputTool.WORD_LEFT -> Icons.Rounded.KeyboardDoubleArrowLeft
    QuickInputTool.WORD_RIGHT -> Icons.Rounded.KeyboardDoubleArrowRight
    QuickInputTool.LINE_START -> Icons.Rounded.FirstPage
    QuickInputTool.LINE_END -> Icons.AutoMirrored.Rounded.LastPage
    QuickInputTool.PAGE_UP -> Icons.Rounded.KeyboardDoubleArrowUp
    QuickInputTool.PAGE_DOWN -> Icons.Rounded.KeyboardDoubleArrowDown
    QuickInputTool.DOC_START -> Icons.Rounded.VerticalAlignTop
    QuickInputTool.DOC_END -> Icons.Rounded.VerticalAlignBottom
    QuickInputTool.NUMPAD -> Icons.Rounded.Dialpad
    QuickInputTool.ONE_HANDED -> Icons.Rounded.BackHand
    QuickInputTool.SPLIT_KEYBOARD -> Icons.Rounded.ViewWeek
    QuickInputTool.INCOGNITO -> Icons.Rounded.Shield
    QuickInputTool.AUTO_CORRECT -> Icons.Rounded.Spellcheck
    QuickInputTool.VOICE_INPUT -> Icons.Rounded.Mic
}

@Composable
private fun KeyboardReplyPanel(
    state: KeyboardUiState,
    palette: ResolvedKeyboardPalette,
    height: Dp,
    onDraftChange: (String) -> Unit,
    onQuickStyleChange: (String) -> Unit,
    onTextTypeChange: (String) -> Unit,
    onLengthChange: (String) -> Unit,
    onToneChange: (String) -> Unit,
    onGenerate: () -> Unit,
    onStop: () -> Unit,
    onCopy: () -> Unit,
    onClose: () -> Unit
) {
    val isAr = state.activeLanguage.isRtl || state.activeLanguage == KeyboardLanguage.ARABIC
    val quickStyles = listOf("none" to "لا شيء", "interested" to "مهتم", "considering" to "أفكر", "decline" to "اعتذار")
    val tones = listOf("professional" to "مهني", "friendly" to "ودّي", "casual" to "عفوي", "concise" to "مختصر")
    val lengths = listOf("short" to "قصير", "medium" to "متوسط", "long" to "طويل")
    val replyScrollState = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .verticalScroll(replyScrollState)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier.size(30.dp).clip(CircleShape).background(palette.accent),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("الرد الذكي", color = palette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold, fontFamily = LocalBayanFontFamily.current)
                Text("اكتب ردًا مناسبًا للرسالة المستلمة", color = palette.text.copy(alpha = .62f), fontSize = 9.5.sp, fontFamily = LocalBayanFontFamily.current)
            }
            Box(
                modifier = Modifier.size(30.dp).clip(CircleShape).background(palette.specialKey).clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Close, "إغلاق الرد الذكي", tint = palette.text, modifier = Modifier.size(16.dp))
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(palette.key)
                .border(1.dp, palette.text.copy(alpha = .12f), RoundedCornerShape(14.dp)).padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Text("الرسالة المستلمة", color = palette.text.copy(alpha = .72f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, fontFamily = LocalBayanFontFamily.current)
            BasicTextField(
                value = state.replyDraft,
                onValueChange = onDraftChange,
                textStyle = TextStyle(color = palette.text, fontSize = 13.sp, fontFamily = LocalBayanFontFamily.current),
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth(),
                decorationBox = { inner ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (state.replyDraft.isBlank()) Text("الصق الرسالة أو اكتبها هنا…", color = palette.text.copy(alpha = .45f), fontSize = 13.sp, fontFamily = LocalBayanFontFamily.current)
                        inner()
                    }
                }
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            quickStyles.forEach { (id, label) ->
                Surface(
                    onClick = { onQuickStyleChange(id) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (state.replyQuickStyle == id) palette.accent else palette.specialKey,
                    contentColor = readableColor(if (state.replyQuickStyle == id) Color.White else palette.text, if (state.replyQuickStyle == id) palette.accent else palette.specialKey, palette.background),
                    modifier = Modifier.weight(1f).height(30.dp)
                ) { Box(contentAlignment = Alignment.Center) { Text(label, fontSize = 9.5.sp, fontFamily = LocalBayanFontFamily.current, maxLines = 1) } }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("text" to "رسالة نصية", "email" to "بريد إلكتروني").forEach { (id, label) ->
                Surface(
                    onClick = { onTextTypeChange(id) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (state.replyTextType == id) palette.accent.copy(alpha = .22f) else palette.specialKey,
                    border = BorderStroke(1.dp, if (state.replyTextType == id) palette.accent else Color.Transparent),
                    modifier = Modifier.weight(1f)
                ) { Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) { Text(label, color = if (state.replyTextType == id) palette.accent else palette.text, fontSize = 10.sp, fontFamily = LocalBayanFontFamily.current) } }
            }
        }

        Text("طول الرد", color = palette.text.copy(alpha = .72f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, fontFamily = LocalBayanFontFamily.current)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            lengths.forEach { (id, label) ->
                Surface(
                    onClick = { onLengthChange(id) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (state.replyLength == id) palette.accent else palette.specialKey,
                    contentColor = readableColor(if (state.replyLength == id) Color.White else palette.text, if (state.replyLength == id) palette.accent else palette.specialKey, palette.background),
                    modifier = Modifier.weight(1f)
                ) { Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 6.dp)) { Text(label, fontSize = 10.sp, fontFamily = LocalBayanFontFamily.current) } }
            }
        }

        Text("نبرة الكتابة", color = palette.text.copy(alpha = .72f), fontSize = 10.sp, fontWeight = FontWeight.SemiBold, fontFamily = LocalBayanFontFamily.current)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            items(tones, key = { it.first }) { (id, label) ->
                Surface(
                    onClick = { onToneChange(id) },
                    shape = RoundedCornerShape(11.dp),
                    color = if (state.replyTone == id) palette.accent else palette.specialKey,
                    contentColor = readableColor(if (state.replyTone == id) Color.White else palette.text, if (state.replyTone == id) palette.accent else palette.specialKey, palette.background)
                ) { Text(label, fontSize = 10.sp, fontFamily = LocalBayanFontFamily.current, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(
                onClick = if (state.isAiBusy) onStop else onGenerate,
                shape = RoundedCornerShape(22.dp),
                color = if (state.isAiBusy) palette.specialKey else palette.accent,
                contentColor = readableColor(if (state.isAiBusy) palette.text else Color.White, if (state.isAiBusy) palette.specialKey else palette.accent, palette.background),
                modifier = Modifier.weight(1f).height(42.dp)
            ) {
                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxSize()) {
                    if (state.isAiBusy) CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(17.dp))
                    else Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (state.isAiBusy) "إيقاف" else "إنشاء الرد", fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = LocalBayanFontFamily.current)
                }
            }
            if (state.proofreadReview?.correctedText?.isNotBlank() == true) {
                Box(modifier = Modifier.size(42.dp).clip(CircleShape).background(palette.specialKey).clickable(onClick = onCopy), contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ContentCopy, "نسخ الرد", tint = palette.text, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun KeyboardBotsPanel(
    customBots: List<CustomBotItem>,
    botGroups: List<com.example.data.model.BotGroupItem>,
    selectedGroupId: Long?,
    onSelectGroup: (Long?) -> Unit,
    isAiBusy: Boolean,
    palette: ResolvedKeyboardPalette,
    height: Dp,
    onRunCustomBot: (CustomBotItem) -> Unit,
    onRunBuiltinAction: (BuiltinBotAction) -> Unit,
    onCreateBot: () -> Unit,
    onManageBots: () -> Unit,
    onClose: () -> Unit
) {
    val visibleBots = if (selectedGroupId == null) customBots.filter { it.groupId == null } else customBots.filter { it.groupId == selectedGroupId }.sortedWith(compareBy({ it.sortOrder }, { -it.updatedAt }))
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Header: مساعد روبوت + إنشاء بوت + إدارة + إغلاق
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF4F8FF7)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.SmartToy,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = botGroups.firstOrNull { it.id == selectedGroupId }?.name ?: "مساعد روبوت",
                color = palette.text,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = LocalBayanFontFamily.current,
                modifier = Modifier.weight(1f)
            )
            if (selectedGroupId != null) {
                TextButton(onClick = { onSelectGroup(null) }) { Text("رجوع", color = palette.text, fontSize = 10.sp) }
            }
            Surface(
                onClick = onCreateBot,
                shape = RoundedCornerShape(8.dp),
                color = Color(0xFF4F8FF7),
                contentColor = Color.White
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(13.dp))
                    Text(
                        text = "إنشاء بوت",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LocalBayanFontFamily.current
                    )
                }
            }
            Surface(
                onClick = onManageBots,
                shape = RoundedCornerShape(8.dp),
                color = palette.specialKey,
                contentColor = palette.text,
                modifier = Modifier.testTag("keyboard_manage_bots")
            ) {
                Text(
                    text = "إدارة",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LocalBayanFontFamily.current,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(palette.specialKey)
                    .clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close Bots Panel",
                    tint = palette.text,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = PaddingValues(bottom = 4.dp)
        ) {
            if (customBots.isEmpty() && botGroups.isEmpty()) {
                item(span = { GridItemSpan(2) }, key = "bot_promo_banner") {
                    Surface(
                        onClick = onCreateBot,
                        shape = RoundedCornerShape(14.dp),
                        color = palette.key,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.text.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF4F8FF7)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SmartToy,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "مساعد روبوت",
                                    color = palette.text,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = LocalBayanFontFamily.current
                                )
                                Text(
                                    text = "أنشئ مساعدك الخاص للتعامل مع جميع متطلباتك الشخصية",
                                    color = palette.text.copy(alpha = 0.72f),
                                    fontSize = 11.sp,
                                    fontFamily = LocalBayanFontFamily.current,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            } else {
                item(span = { GridItemSpan(2) }, key = "my_bots_header") {
                    Text(
                        text = "البوتات الخاصة بي (${customBots.size})",
                        color = palette.accent,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = LocalBayanFontFamily.current,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
                if (selectedGroupId == null) {
                    items(botGroups, key = { "bot_group_${it.id}" }) { group ->
                        Surface(onClick = { onSelectGroup(group.id) }, shape = RoundedCornerShape(12.dp), color = palette.key, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                            Row(modifier = Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(painterResource(com.example.R.drawable.ic_bot_group), contentDescription = null, tint = palette.text, modifier = Modifier.size(20.dp))
                                Text(group.name, color = palette.text, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
                items(visibleBots, key = { "custom_bot_${it.id}" }) { bot ->
                    val botColor = Color(bot.accentArgb)
                    Surface(
                        onClick = { onRunCustomBot(bot) },
                        enabled = !isAiBusy,
                        shape = RoundedCornerShape(12.dp),
                        color = palette.key,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("keyboard_custom_bot_${bot.id}")
                            .border(1.dp, botColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(botColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = botIconVector(bot.iconOption),
                                    contentDescription = bot.name,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = bot.name,
                                    color = palette.text,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = LocalBayanFontFamily.current,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (bot.knowledgeSources.isNotEmpty()) {
                                    Text(
                                        text = "${bot.knowledgeSources.size} مصدر معرفة",
                                        color = palette.text.copy(alpha = 0.6f),
                                        fontSize = 9.sp,
                                        fontFamily = LocalBayanFontFamily.current,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedGroupId == null) {
            item(span = { GridItemSpan(2) }, key = "builtin_ai_header") {
                Text(
                    text = "أدوات الذكاء السريعة",
                    color = palette.text.copy(alpha = 0.65f),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = LocalBayanFontFamily.current,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                )
            }

            items(BuiltinBotAction.entries, key = { "builtin_${it.id}" }) { action ->
                Surface(
                    onClick = { onRunBuiltinAction(action) },
                    enabled = !isAiBusy,
                    shape = RoundedCornerShape(12.dp),
                    color = palette.key,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .border(0.8.dp, palette.text.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = builtinBotActionIcon(action),
                            contentDescription = action.labelAr,
                            tint = palette.text.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = action.labelAr,
                            color = palette.text,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = LocalBayanFontFamily.current,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            }
        }
    }
}

private fun ResolvedKeyboardPalette.keyColorFor(label: String): Color {
    if (keyPalette.isEmpty()) return key
    val characterCode = label.firstOrNull()?.uppercaseChar()?.code ?: 0
    return keyPalette[characterCode % keyPalette.size]
}

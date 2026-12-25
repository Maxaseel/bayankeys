package com.example.ime

import android.Manifest
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedText
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputConnection
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.BayanApplication
import com.example.MainActivity
import com.example.data.local.ClipboardEntity
import com.example.data.model.AiProviderConfig
import com.example.data.model.BuiltinBotAction
import com.example.data.model.CustomBotItem
import com.example.data.model.GradualPasteConfig
import com.example.data.model.KeyButtonShape
import com.example.data.model.KeyboardLanguage
import com.example.data.model.KeyboardSizeConfig
import com.example.data.model.KeyboardThemeConfig
import com.example.ui.theme.LocalBayanFontFamily
import com.example.ui.theme.fontFamilyFor
import com.example.data.model.OneHandedMode
import com.example.data.model.ProofreadDiffReview
import com.example.data.model.QuickInputTool
import com.example.data.model.TargetTranslateLanguage
import com.example.data.model.ToolbarVisibilityConfig
import com.example.data.repository.SuggestionCandidate
import com.example.util.AiTextTarget
import com.example.util.AiTextTargetResolver
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class BayanInputMethodService :
    InputMethodService(),
    LifecycleOwner,
    ViewModelStoreOwner,
    SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry

    private val store = ViewModelStore()
    override val viewModelStore: ViewModelStore get() = store

    private val savedStateRegistryController = SavedStateRegistryController.create(this)
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val app: BayanApplication by lazy { application as BayanApplication }
    private val settings by lazy { app.settingsRepository }
    private val repository by lazy { app.bayanRepository }
    private val aiService by lazy { app.aiTranslationService }

    private val keyboardState = MutableStateFlow(KeyboardUiState())
    private var enabledLanguages: List<KeyboardLanguage> = listOf(KeyboardLanguage.ARABIC, KeyboardLanguage.ENGLISH)
    private var sizeConfig = KeyboardSizeConfig()
    private var aiConfig = AiProviderConfig()
    private var gradualPasteConfig = GradualPasteConfig()
    private var clipboardPrivacy = com.example.data.local.ClipboardPrivacy()
    private var clipboardPrivacyLoaded = false
    private var sizeConfigLoaded = false
    private var recentClipExpiry: Job? = null
    private val vaultConfig = MutableStateFlow<com.example.util.VaultLock?>(null)
    private val vaultSetup = MutableStateFlow(false)
    private val vaultRequired get() = vaultConfig.value?.enabled
    private val vaultAuthenticating = MutableStateFlow(false)
    private val vaultAuthFailed = MutableStateFlow(false)
    private val vaultSession by lazy { com.example.util.VaultSession(serviceScope) }
    private val vaultUnlocked get() = vaultSession.unlocked
    private val vaultUnlockSeconds = MutableStateFlow(60)

    private fun relockVault() = vaultSession.lock()

    private fun scheduleVaultRelock() {
        if (editorVisible && keyboardState.value.panel == KeyboardPanel.PASSWORDS) vaultSession.enter()
        else vaultSession.leave()
    }

    private val vaultScreenReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_SCREEN_OFF -> { cancelVaultRequest(); vaultSetup.value = false; vaultSession.screenOff() }
                Intent.ACTION_SCREEN_ON -> vaultSession.screenOn()
            }
        }
    }

    private var vaultRequest: VaultRequest? = null
    private var editorVisible = false

    private data class VaultTarget(val uid: Int, val packageName: String, val fieldId: Int,
        val fieldName: String?, val inputType: Int)
    private class VaultRequest(val target: VaultTarget, val lockChange: Boolean?) {
        var successful = false
        var approved = false
        var approvedUntil = 0L
        var timeout: Job? = null
        var returnJob: Job? = null
    }

    private fun vaultTarget(info: EditorInfo? = currentInputEditorInfo): VaultTarget? {
        val uid = currentInputBinding?.uid ?: return null
        return info?.let { VaultTarget(uid, it.packageName ?: return null, it.fieldId, it.fieldName, it.inputType) }
    }

    private fun cancelVaultRequest() {
        val request = vaultRequest
        vaultRequest = null
        request?.timeout?.cancel()
        request?.returnJob?.cancel()
        if (request != null) com.example.util.VaultPromptHandoff.cancel()
        vaultAuthenticating.value = false
    }

    private fun returnToVaultIfApproved(allowShowRequest: Boolean = false) {
        val request = vaultRequest ?: return
        when (vaultReturnAction(
            approved = request.approved,
            expired = SystemClock.elapsedRealtime() > request.approvedUntil,
            originalEditor = vaultTarget() == request.target && currentInputConnection != null,
            keyboardVisible = editorVisible && isInputViewShown
        )) {
            VaultReturnAction.WAIT -> Unit
            VaultReturnAction.EXPIRE -> cancelVaultRequest()
            VaultReturnAction.SHOW_KEYBOARD -> {
                if (allowShowRequest && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) requestShowSelf(0)
            }
            VaultReturnAction.OPEN_VAULT -> {
                keyboardState.value = keyboardState.value.copy(panel = KeyboardPanel.PASSWORDS)
                cancelVaultRequest()
                if (!request.successful) {
                    vaultAuthFailed.value = true
                    return
                }
                when (request.lockChange) {
                    true -> vaultSetup.value = true
                    false -> serviceScope.launch { settings.setVaultLock(false, null) }
                    null -> grantVaultAccess()
                }
            }
        }
    }

    private fun grantVaultAccess() {
        if (editorVisible && keyboardState.value.panel == KeyboardPanel.PASSWORDS) {
            vaultSession.enter()
            vaultSession.approve()
        }
    }

    private fun saveVaultMethod(encoded: String) {
        serviceScope.launch {
            settings.setVaultLock(true, encoded)
            vaultSetup.value = false
        }
    }

    private fun unlockVault(lockChange: Boolean? = null) {
        val lock = vaultConfig.value ?: return
        if ((lockChange != true && !lock.enabled) || vaultRequest != null || !editorVisible ||
            keyboardState.value.panel != KeyboardPanel.PASSWORDS
        ) return
        val target = vaultTarget() ?: return
        val request = VaultRequest(target, lockChange)
        vaultRequest = request
        vaultAuthFailed.value = false
        vaultAuthenticating.value = true
        request.timeout = serviceScope.launch {
            delay(60_000)
            if (vaultRequest === request) cancelVaultRequest()
        }
        fun restoreKeyboard(success: Boolean) {
            if (vaultRequest !== request) return
            request.successful = success
            request.approved = true
            request.approvedUntil = SystemClock.elapsedRealtime() + 8_000
            request.returnJob = serviceScope.launch {
                delay(250)
                while (vaultRequest === request) {
                    returnToVaultIfApproved(allowShowRequest = true)
                    delay(350)
                }
            }
        }
        if (!com.example.util.VaultPromptHandoff.launch(this, ::restoreKeyboard)) {
            restoreKeyboard(false)
        }
    }

    private var shortcutItems: List<ClipboardEntity> = emptyList()
    private val decorationStyles: List<String> by lazy {
        resources.getStringArray(com.example.R.array.arabic_decoration_list).toList()
    }

    // The packaged asset is read per service instance; no persisted map or database is involved.
    private val decorationStyleMaps by lazy {
        assets.open("arabic_decorations.json").bufferedReader(Charsets.UTF_8).use {
            ArabicTextDecorator.loadStyleMaps(it.readText())
        }
    }

    private val composingWord = StringBuilder()
    private var finishingCompositionFromSelection = false
    private var previousWord: String? = null
    private var lastShiftTapTime = 0L

    private var undoBackupFullText: String? = null
    private var redoBackupFullText: String? = null
    private var retryCurrentAiOperation: (suspend () -> Result<String>)? = null
    private var aiSourceWasWholeField = true
    private var aiSourceSelectionStart = 0
    private var aiSourceSelectionEnd = 0
    private var editUndoSnapshot: String? = null
    private var editRedoSnapshot: String? = null
    private var lastEditorPackage: String? = null
    private var lastSeenClipSignature: String? = null
    private var statusJob: Job? = null
    private var aiGenerationJob: Job? = null
    private var suggestionJob: Job? = null
    private var glideJob: Job? = null
    private var glideGeneration = 0L

    private fun cancelGlide() {
        glideGeneration++
        glideJob?.cancel()
        glideJob = null
    }
    private var gradualPasteJob: Job? = null
    private var speechRecognizer: SpeechRecognizer? = null

    private val clipboardListener = ClipboardManager.OnPrimaryClipChangedListener {
        captureSystemClipboard()
    }

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        ContextCompat.registerReceiver(this, vaultScreenReceiver, android.content.IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
        if (getSystemService(android.os.PowerManager::class.java)?.isInteractive != true) vaultSession.screenOff()
        serviceScope.launch {
            keyboardState.collectLatest { scheduleVaultRelock() }
        }

        serviceScope.launch {
            settings.vaultLockFlow.collectLatest {
                if (vaultConfig.value != it) {
                    relockVault()
                    cancelVaultRequest()
                }
                vaultConfig.value = it
                vaultSession.bind(it)
            }
        }
        serviceScope.launch {
            settings.vaultUnlockSecondsFlow.collectLatest {
                vaultUnlockSeconds.value = it
                vaultSession.setDuration(it)
                scheduleVaultRelock()
            }
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.addPrimaryClipChangedListener(clipboardListener)
        serviceScope.launch {
            settings.clipboardPrivacyFlow.collectLatest {
                clipboardPrivacy = it
                clipboardPrivacyLoaded = true
                dismissRecentClipSuggestion()
            }
        }

        serviceScope.launch {
            settings.enabledLanguagesFlow.collectLatest { enabledLanguages = it }
        }
        serviceScope.launch {
            repository.clipboardItems.collectLatest { shortcutItems = it }
        }
        serviceScope.launch {
            settings.sizeConfigFlow.collectLatest {
                sizeConfig = it
                sizeConfigLoaded = true
                if (it.incognitoMode) dismissRecentClipSuggestion()
            }
        }
        serviceScope.launch {
            settings.customTranslationLanguagesFlow.collectLatest { languages ->
                keyboardState.value = keyboardState.value.copy(customTranslationLanguages = languages)
            }
        }
        serviceScope.launch {
            settings.aiConfigFlow.collectLatest { cfg ->
                aiConfig = cfg
                keyboardState.value = keyboardState.value.copy(targetTranslateLang = cfg.defaultTargetLanguage)
            }
        }
        serviceScope.launch {
            settings.activeLanguageFlow.collectLatest { lang ->
                keyboardState.value = keyboardState.value.copy(activeLanguage = lang)
                refreshSuggestions()
            }
        }
        serviceScope.launch {
            settings.gradualPasteConfigFlow.collectLatest { gradualPasteConfig = it }
        }
        serviceScope.launch {
            settings.decorationOrderFlow.collectLatest { order ->
                keyboardState.value = keyboardState.value.copy(decorationOrder = order)
            }
        }
        serviceScope.launch {
            settings.decorationStyleIndexFlow.collectLatest { styleIndex ->
                keyboardState.value = keyboardState.value.copy(
                    decorationStyleIndex = styleIndex,
                    suggestions = if (styleIndex == 0 || !keyboardState.value.decorationEnabled) {
                        keyboardState.value.suggestions
                    } else emptyList()
                )
            }
        }
        serviceScope.launch {
            settings.decorationEnabledFlow.collectLatest { enabled ->
                keyboardState.value = keyboardState.value.copy(decorationEnabled = enabled)
            }
        }
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onCreateInputView(): View {
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
        }

        return ComposeView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val state by keyboardState.collectAsState()
                val themeConfig by settings.themeConfigFlow.collectAsState(initial = KeyboardThemeConfig())
                val currentSize by settings.sizeConfigFlow.collectAsState(initial = KeyboardSizeConfig())
                val toolbarConfig by settings.toolbarVisibilityFlow.collectAsState(initial = ToolbarVisibilityConfig())
                val botToolbarOrder by settings.botToolbarOrderFlow.collectAsState(initial = emptyList())
                val builtinBotOrder by settings.builtinBotOrderFlow.collectAsState(initial = BuiltinBotAction.entries)
                val builtinBotHidden by settings.builtinBotHiddenFlow.collectAsState(initial = emptySet())
                val currentGradualConfig by settings.gradualPasteConfigFlow.collectAsState(initial = GradualPasteConfig())
                val clips by repository.clipboardItems.collectAsState(initial = emptyList())
                val lockConfig by vaultConfig.collectAsState()
                val vaultLock = lockConfig?.enabled
                val choosingVaultLock by vaultSetup.collectAsState()
                val unlocked by vaultUnlocked.collectAsState()
                val vaultGenerationState by vaultSession.generation.collectAsState()
                val vaultGeneration = vaultGenerationState
                val passwordEntries = if (state.panel == KeyboardPanel.PASSWORDS && (vaultLock == false || unlocked))
                    repository.passwordEntries.collectAsState(initial = emptyList()).value else emptyList()
                val authenticating by vaultAuthenticating.collectAsState()
                val authFailed by vaultAuthFailed.collectAsState()
                val unlockSeconds by vaultUnlockSeconds.collectAsState()
                val customBots by repository.customBots.collectAsState(initial = emptyList())
                val botGroups by repository.botGroups.collectAsState(initial = emptyList())

                val fontFamily = androidx.compose.runtime.remember(themeConfig.fontStyle, themeConfig.customFontPath) {
                    fontFamilyFor(themeConfig.fontStyle, themeConfig.customFontPath)
                }
                CompositionLocalProvider(LocalBayanFontFamily provides fontFamily) {
                BayanKeyboardView(
                    state = state,
                    themeConfig = themeConfig,
                    sizeConfig = currentSize,
                    toolbarConfig = toolbarConfig,
                    botToolbarOrder = botToolbarOrder,
                    onMoveToolbarEntry = { key, order, target, isArabicUi ->
                        serviceScope.launch {
                            settings.updateToolbarOrderAndActions { saved, config ->
                                val moved = moveToolbarEntry(saved, order, key, target)
                                val actions = if (key.startsWith("action:")) toolbarActionsAfterMove(config.order, moved.filter { it in order }, isArabicUi) else config.order
                                moved to actions
                            }
                        }
                    },
                    builtinBotOrder = builtinBotOrder,
                    builtinBotHidden = builtinBotHidden,
                    gradualPasteConfig = currentGradualConfig,
                    clipboardItems = clips,
                    passwordEntries = passwordEntries,
                    vaultLock = if (unlocked) false else vaultLock,
                    vaultAuthenticating = authenticating,
                    vaultAuthFailed = authFailed,
                    vaultPanelOverride = if (choosingVaultLock || (vaultLock != false && !unlocked)) {
                        {
                            val target = androidx.compose.runtime.remember { vaultTarget() }
                            val isArabic = androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language == "ar"
                            if (choosingVaultLock) {
                                com.example.ui.components.common.VaultSetup(
                                    isAr = isArabic,
                                    onClose = { vaultSetup.value = false },
                                    onSaved = { encoded ->
                                        if (target != null && target == vaultTarget() && editorVisible && vaultSession.generation.value == vaultGeneration)
                                            saveVaultMethod(encoded)
                                    }
                                )
                            } else {
                                com.example.ui.components.common.VaultChallenge(
                                    lock = lockConfig,
                                    isAr = isArabic,
                                    onClose = {
                                        cancelVaultRequest()
                                        keyboardState.value = keyboardState.value.copy(panel = KeyboardPanel.KEYS)
                                    },
                                    externalBusy = authenticating,
                                    externalFailed = authFailed,
                                    onSystemPrompt = { disable, recovery ->
                                        if (vaultSession.generation.value == vaultGeneration)
                                            unlockVault(lockChange = if (recovery) true else false.takeIf { disable })
                                    },
                                    onRecovered = {
                                        if (target != null && target == vaultTarget() && editorVisible && vaultSession.generation.value == vaultGeneration) vaultSetup.value = true
                                    },
                                    onDisable = {
                                        if (target != null && target == vaultTarget() && editorVisible && vaultSession.generation.value == vaultGeneration)
                                            serviceScope.launch { settings.setVaultLock(false, null) }
                                    },
                                    onApproved = {
                                        if (target != null && target == vaultTarget() && editorVisible && vaultSession.generation.value == vaultGeneration) grantVaultAccess()
                                    }
                                )
                            }
                        }
                    } else null,
                    vaultLockEnabled = vaultLock,
                    vaultUnlockSeconds = unlockSeconds,
                    onToggleVaultLock = {
                        vaultAuthFailed.value = false
                        if (vaultLock == false) vaultSetup.value = true
                        else relockVault()
                    },
                    onSetVaultUnlockSeconds = { seconds ->
                        if (vaultRequired == false || vaultUnlocked.value)
                            serviceScope.launch { settings.setVaultUnlockSeconds(seconds) }
                    },
                    onPasswordInserted = {
                        if (vaultRequired == true) {
                            vaultSession.leave()
                            keyboardState.value = keyboardState.value.copy(panel = KeyboardPanel.KEYS)
                        }
                    },
                    customBots = com.example.data.model.visibleKeyboardBots(customBots, botGroups),
                    botGroups = botGroups.filter { it.isVisible },
                    isPreviewMode = false,
                    onKeyText = ::handleTextInput,
                    onGlideWord = ::handleGlideWord,
                    glideAllowed = !isProtectedEditor() && !isDecorationActive() && !currentInputEditorInfo.isTermuxTerminal(),
                    onCommitEmoji = { emoji ->
                        recordEditorUndoSnapshot()
                        commitAndResetComposing(emoji)
                    },
                    onMoveDecorationStyle = { styleId, position ->
                        serviceScope.launch { settings.moveDecorationStyle(styleId, position) }
                    },
                    onAddCustomTranslationLanguage = { language, replacing ->
                        serviceScope.launch { settings.saveCustomTranslationLanguage(language, replacing) }
                    },
                    onDecorationStyleSelected = { styleIndex ->
                        val selectedStyle = styleIndex.coerceIn(0, decorationStyles.lastIndex)
                        keyboardState.value = keyboardState.value.copy(
                            decorationStyleIndex = selectedStyle,
                            decorationEnabled = true,
                            suggestions = emptyList()
                        )
                        serviceScope.launch { settings.selectDecorationStyle(selectedStyle) }
                        refreshDecorationComposition()
                    },
                    onToggleDecorationEnabled = { enabled ->
                        keyboardState.value = keyboardState.value.copy(decorationEnabled = enabled)
                        serviceScope.launch { settings.setDecorationEnabled(enabled) }
                        refreshDecorationComposition()
                    },
                    onBackspace = ::handleBackspace,
                    onShiftToggle = ::handleShiftToggle,
                    onSymbolsToggle = ::handleSymbolsToggle,
                    onNumberPadToggle = ::handleNumberPadToggle,
                    onSwitchLanguage = ::cycleLanguage,
                    onEnter = ::handleEnter,
                    onSuggestionClick = ::applySuggestion,
                    onDeleteLearnedSuggestion = ::deleteLearnedSuggestion,
                    onProofreadClick = ::handleAiProofread,
                    onRunCustomBot = ::handleRunCustomBot,
                    onRunBuiltinBotAction = ::handleRunBuiltinBotAction,
                    onReplyDraftChange = { draft -> keyboardState.value = keyboardState.value.copy(replyDraft = draft) },
                    onReplyQuickStyleChange = { style -> keyboardState.value = keyboardState.value.copy(replyQuickStyle = style) },
                    onReplyTextTypeChange = { type -> keyboardState.value = keyboardState.value.copy(replyTextType = type) },
                    onReplyLengthChange = { length -> keyboardState.value = keyboardState.value.copy(replyLength = length) },
                    onReplyToneChange = { tone -> keyboardState.value = keyboardState.value.copy(replyTone = tone) },
                    onGenerateReply = ::handleGenerateReply,
                    onStopAiGeneration = ::stopAiGeneration,
                    onUpdateBuiltinBotOrder = { transform ->
                        serviceScope.launch { settings.updateBuiltinBotOrder(transform) }
                    },
                    onUpdateBuiltinBotHidden = { transform ->
                        serviceScope.launch { settings.updateBuiltinBotHidden(transform) }
                    },
                    onOpenCreateBot = ::openCreateBotInApp,
                    onOpenBotsManager = ::openBotsManagerInApp,
                    onVoiceClick = ::handleVoiceClick,
                    onApplyProofreadDiff = ::handleApplyProofreadDiff,
                    onApplyProofreadDiffGradually = ::handleApplyProofreadDiffGradually,
                    onCopyProofreadDiff = ::handleCopyProofreadDiff,
                    onUndoAppliedReview = ::handleReviewUndo,
                    onRedoAppliedReview = ::handleReviewRedo,
                    onRegenerateReview = ::handleRegenerateReview,
                    onDismissProofreadDiff = ::handleDismissProofreadDiff,
                    onUpdateToolbarConfig = { transform ->
                        serviceScope.launch { settings.updateToolbarVisibility(transform) }
                    },
                    onUpdateSizeConfig = { transform ->
                        serviceScope.launch { settings.updateSizeConfig(transform) }
                    },
                    onSetKeyShape = { shape ->
                        serviceScope.launch { settings.setKeyShape(shape) }
                    },
                    onUpdateGradualPasteConfig = { transform ->
                        serviceScope.launch { settings.updateGradualPasteConfig(transform) }
                    },
                    onGradualPaste = ::handleGradualPaste,
                    onStopGradualPaste = ::stopGradualPaste,
                    onOpenGradualPasteSettings = ::openGradualPasteSettings,
                    onQuickToolClick = ::handleQuickTool,
                    onTextEditTool = ::handleTextEditTool,
                    onInsertPasswordCredential = ::insertPasswordCredential,
                    onOpenPasswordVault = ::openPasswordVaultInApp,
                    onTranslateClick = ::handleAiTranslate,
                    onSelectTranslateTarget = ::selectTranslateTarget,
                    onUndoAiClick = ::handleUndoAi,
                    onPanelChange = { panel ->
                        if (panel == KeyboardPanel.PASSWORDS && editorVisible) vaultSession.enter() else vaultSession.leave()
                        if (panel != KeyboardPanel.PASSWORDS) {
                            cancelVaultRequest()
                            vaultSetup.value = false
                        }
                        if (panel == KeyboardPanel.TEXT_EDIT) {
                            commitCurrentWordToDictionary()
                            composingWord.clear()
                            currentInputConnection?.finishComposingText()
                        }
                        keyboardState.value = keyboardState.value.copy(
                            panel = panel,
                            customizeTabIndex = if (panel == KeyboardPanel.TOOLBAR_CUSTOMIZE) 0 else keyboardState.value.customizeTabIndex
                        )
                    },
                    onClipboardPaste = { text ->
                        dismissRecentClipSuggestion()
                        commitAndResetComposing(text)
                        keyboardState.value = keyboardState.value.copy(panel = KeyboardPanel.KEYS)
                    },
                    onClipboardPinToggle = { clip ->
                        serviceScope.launch { repository.togglePinClipboard(clip) }
                    },
                    onClipboardDelete = { id ->
                        serviceScope.launch { repository.deleteClipboard(id) }
                    },
                    onMovePinned = { clip, direction ->
                        serviceScope.launch { repository.movePinnedClipboard(clip, direction) }
                    },
                    onClipboardSearchVisibleChange = { visible ->
                        keyboardState.value = keyboardState.value.copy(
                            isClipboardSearchVisible = visible,
                            clipboardSearchQuery = if (visible) keyboardState.value.clipboardSearchQuery else ""
                        )
                    },
                    onClipboardSearchQueryChange = { query ->
                        keyboardState.value = keyboardState.value.copy(clipboardSearchQuery = query)
                    },
                    notes = if (state.panel == KeyboardPanel.NOTES) {
                        val flow = androidx.compose.runtime.remember { app.database.bayanDao().observeNotes() }
                        flow.collectAsState<List<com.example.data.local.NoteEntity>, List<com.example.data.local.NoteEntity>?>(initial = null).value
                    } else null,
                    noteFolders = if (state.panel == KeyboardPanel.NOTES) {
                        val flow = androidx.compose.runtime.remember { app.database.bayanDao().observeNoteFolders() }
                        flow.collectAsState(initial = emptyList()).value
                    } else emptyList(),
                    savedThemes = if (state.panel == KeyboardPanel.THEMES)
                        settings.userKeyboardThemesFlow.collectAsState(initial = emptyList()).value else emptyList(),
                    onApplyKeyboardPreset = { preset -> serviceScope.launch { settings.applyThemePreset(preset) } },
                    onApplySavedTheme = { theme -> serviceScope.launch { settings.applyUserKeyboardTheme(theme) } },
                    onUseSystemKeyboardTheme = { serviceScope.launch { settings.setThemeMode(com.example.data.model.ThemeMode.SYSTEM) } },
                    onToggleKeyBorders = { serviceScope.launch { settings.updateCustomThemeColors(showBorders = !themeConfig.showKeyBorders) } },
                    onOpenKeyboardDestination = ::openKeyboardDestination,
                    onOpenSettings = ::openCompanionSettings
                )
                }
            }
        }
    }

    override fun onStartInput(info: EditorInfo?, restarting: Boolean) {
        super.onStartInput(info, restarting)
        cancelGlide()
        scheduleVaultRelock()
        val request = vaultRequest
        if (request == null && !restarting) {
            vaultSetup.value = false
            if (keyboardState.value.panel == KeyboardPanel.PASSWORDS)
                keyboardState.value = keyboardState.value.copy(panel = KeyboardPanel.KEYS)
        }
        // The system credential dialog can temporarily start its own text editor.
        val target = vaultTarget(info)
        if (request != null && target != null && target != request.target &&
            info?.packageName != "com.android.systemui"
        ) {
            // Our transparent activity normally has no editor; tolerate OEMs that bind one.
            if (info?.packageName != packageName) cancelVaultRequest()
        }
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        editorVisible = true
        scheduleVaultRelock()
        stopGradualPaste()
        val sameEditorPackage = lastEditorPackage == info?.packageName
        if (!sameEditorPackage) {
            editUndoSnapshot = null
            editRedoSnapshot = null
            lastEditorPackage = info?.packageName
        }
        composingWord.clear()
        previousWord = null
        if (clipboardPrivacy.excludedEditors.isEmpty()) captureSystemClipboard()
        else dismissRecentClipSuggestion()
        val editorAction = info?.imeOptions?.and(EditorInfo.IME_MASK_ACTION)
        val isSearchField = editorAction == EditorInfo.IME_ACTION_SEARCH
        val inputClass = info?.inputType?.and(InputType.TYPE_MASK_CLASS)
        val isNumericOnlyField = inputClass == InputType.TYPE_CLASS_NUMBER ||
            inputClass == InputType.TYPE_CLASS_PHONE
        val panelBeforeRestart = keyboardState.value.panel
        val keepPanelOnRestart = (restarting && sameEditorPackage && panelBeforeRestart == KeyboardPanel.PASSWORDS) ||
            (panelBeforeRestart == KeyboardPanel.QUICK_TOOLS && sameEditorPackage) ||
            (restarting && sameEditorPackage && panelBeforeRestart == KeyboardPanel.TEXT_EDIT)
        keyboardState.value = keyboardState.value.copy(
            panel = if (keepPanelOnRestart) panelBeforeRestart else KeyboardPanel.KEYS,
            customizeTabIndex = 0,
            layer = if (isNumericOnlyField) KeyboardLayer.NUMPAD else KeyboardLayer.LETTERS,
            isSearchField = isSearchField,
            canUndoAi = false,
            isGradualPasting = false,
            gradualPasteDisabledPrompt = false,
            suggestions = emptyList(),
            statusMessage = null
        )

        if (info != null && sizeConfig.autoSwitchLanguage) {
            val variation = info.inputType and InputType.TYPE_MASK_VARIATION
            val forceEnglish = variation == InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
                variation == InputType.TYPE_TEXT_VARIATION_URI ||
                variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                inputClass == InputType.TYPE_CLASS_NUMBER

            if (forceEnglish && enabledLanguages.contains(KeyboardLanguage.ENGLISH)) {
                setActiveLanguage(KeyboardLanguage.ENGLISH)
            } else {
                val before = currentInputConnection?.getTextBeforeCursor(80, 0)?.toString().orEmpty()
                if (before.isNotBlank()) {
                    val detected = repository.detectLanguageOfText(
                        before,
                        keyboardState.value.activeLanguage,
                        enabledLanguages
                    )
                    if (detected != keyboardState.value.activeLanguage) {
                        setActiveLanguage(detected)
                    }
                }
            }
        }
        returnToVaultIfApproved()
        updateAutoCapitalizeState(info)
        refreshSuggestions()
    }

    override fun onUpdateSelection(
        oldSelStart: Int,
        oldSelEnd: Int,
        newSelStart: Int,
        newSelEnd: Int,
        candidatesStart: Int,
        candidatesEnd: Int
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        if (!finishingCompositionFromSelection && composingWord.isNotEmpty() &&
            (candidatesStart < 0 || newSelStart != candidatesEnd || newSelEnd != candidatesEnd)
        ) {
            // finishComposingText can synchronously trigger another selection callback.
            // Clear first and guard re-entry to avoid an unbounded callback recursion.
            composingWord.clear()
            finishingCompositionFromSelection = true
            try {
                currentInputConnection?.finishComposingText()
            } finally {
                finishingCompositionFromSelection = false
            }
        }
        if (oldSelStart != newSelStart || oldSelEnd != newSelEnd) {
            cancelGlide()
            refreshSuggestions()
        }
    }
    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        cancelGlide()
        editorVisible = false
        vaultSession.leave()
        stopVoiceListening()
        stopGradualPaste()
        commitCurrentWordToDictionary()
        composingWord.clear()
    }

    override fun onDestroy() {
        unregisterReceiver(vaultScreenReceiver)
        relockVault()
        cancelVaultRequest()
        stopVoiceListening()
        stopGradualPaste()
        speechRecognizer?.destroy()
        speechRecognizer = null
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.removePrimaryClipChangedListener(clipboardListener)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun isProtectedEditor(): Boolean =
        isCredentialEditor(currentInputEditorInfo?.inputType) ||
            (vaultRequest != null && currentInputEditorInfo?.packageName == "com.android.systemui")

    private fun captureSystemClipboard() {
        val editor = currentInputEditorInfo
        if (!clipboardPrivacyLoaded || !sizeConfigLoaded || editor == null || sizeConfig.incognitoMode || isProtectedEditor() ||
            editor.packageName in clipboardPrivacy.excludedEditors
        ) {
            dismissRecentClipSuggestion()
            return
        }
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = clipboard.primaryClip ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
            clip.description.extras?.getBoolean(SENSITIVE_CLIP_KEY) == true
        ) {
            dismissRecentClipSuggestion()
            return
        }
        if (clip.description?.hasMimeType(ClipDescription.MIMETYPE_TEXT_PLAIN) == true ||
            clip.description?.hasMimeType(ClipDescription.MIMETYPE_TEXT_HTML) == true
        ) {
            val text = clip.getItemAt(0)?.coerceToText(this)?.toString()
            if (!text.isNullOrBlank()) {
                val timestamp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    clip.description?.timestamp ?: 0L
                } else 0L
                val signature = "$text|$timestamp"
                if (signature != lastSeenClipSignature) {
                    lastSeenClipSignature = signature
                    keyboardState.value = keyboardState.value.copy(recentClipSuggestion = text)
                    recentClipExpiry?.cancel()
                    if (clipboardPrivacy.retentionMinutes > 0) {
                        recentClipExpiry = serviceScope.launch {
                            delay(clipboardPrivacy.retentionMinutes * 60_000L)
                            keyboardState.value = keyboardState.value.copy(recentClipSuggestion = null)
                        }
                    }
                    // Bubble copies are saved with their source app's privacy settings by the bubble.
                    if (clip.description.extras?.getBoolean(BUBBLE_CLIP_KEY) != true) {
                        serviceScope.launch { repository.captureClipboardText(text) }
                    }
                }
            }
        }
    }

    private fun dismissRecentClipSuggestion() {
        recentClipExpiry?.cancel()
        recentClipExpiry = null
        if (keyboardState.value.recentClipSuggestion != null) {
            keyboardState.value = keyboardState.value.copy(recentClipSuggestion = null)
        }
    }

    private fun isDecorationActive(): Boolean {
        val state = keyboardState.value
        return state.decorationEnabled && state.decorationStyleIndex > 0
    }

    private fun composingTextForEditor(): String {
        val state = keyboardState.value
        return ArabicTextDecorator.transform(
            text = composingWord.toString(),
            styleIndex = state.decorationStyleIndex,
            styleExamples = decorationStyles,
            enabled = state.decorationEnabled,
            styleMaps = if (state.decorationEnabled && state.decorationStyleIndex > 0) decorationStyleMaps else emptyMap()
        )
    }

    private fun refreshDecorationComposition() {
        if (composingWord.isNotEmpty()) {
            currentInputConnection?.setComposingText(composingTextForEditor(), 1)
        }
        refreshSuggestions()
    }

    private fun handleGlideWord(path: String) {
        cancelGlide()
        if (!sizeConfig.glideTyping || isProtectedEditor() || isDecorationActive() ||
            currentInputEditorInfo.isTermuxTerminal() || keyboardState.value.panel != KeyboardPanel.KEYS
        ) return
        val connection = currentInputConnection ?: return
        val language = keyboardState.value.activeLanguage
        val generation = glideGeneration
        glideJob = serviceScope.launch {
            val candidates = repository.glideCandidates(path, language)
            if (generation != glideGeneration || currentInputConnection !== connection || !editorVisible ||
                isProtectedEditor() || !sizeConfig.glideTyping || keyboardState.value.activeLanguage != language ||
                keyboardState.value.panel != KeyboardPanel.KEYS
            ) return@launch
            val word = candidates.firstOrNull()
            if (word == null) {
                showTransientStatus(if (language == KeyboardLanguage.ARABIC) "لم تُعثر كلمة؛ جرّب الكتابة العادية" else "No word found; type it normally", isError = false)
                return@launch
            }
            val state = keyboardState.value
            val output = when {
                state.isCapsLocked -> word.uppercase()
                state.isShifted && language != KeyboardLanguage.ARABIC -> word.replaceFirstChar { it.titlecase() }
                else -> word
            }
            applySuggestion(SuggestionCandidate(text = output, replacesComposing = false))
            releaseOneShotShift()
        }
    }

    private fun handleTextInput(text: String) {
        cancelGlide()
        if (keyboardState.value.panel == KeyboardPanel.CLIPBOARD && keyboardState.value.isClipboardSearchVisible) {
            keyboardState.value = keyboardState.value.copy(
                clipboardSearchQuery = keyboardState.value.clipboardSearchQuery + text
            )
            return
        }
        val ic = currentInputConnection ?: return
        // Once the user proceeds to type/input without tapping the recent copied chip, hide it from suggestions
        dismissRecentClipSuggestion()

        val isBoundary = text.length == 1 && (text[0].isWhitespace() || text[0] in ".,!?;:،؛؟")
        TermuxTerminalInput.forEditor(currentInputEditorInfo, ic)?.let { terminal ->
            terminal.commit(text)
            if (!isBoundary) releaseOneShotShift()
            return
        }
        recordEditorUndoSnapshot()
        if (isBoundary) {
            val expansion = shortcutExpansion(composingWord.toString(), shortcutItems,
                currentInputEditorInfo?.inputType ?: InputType.TYPE_NULL, sizeConfig.incognitoMode)
            if (expansion != null && ic.commitShortcutExpansion(expansion, text)) {
                composingWord.clear()
                updateAutoCapitalizeState(currentInputEditorInfo)
                refreshSuggestions()
                return
            }
            val suggestions = keyboardState.value.suggestions
            if (text[0] == ' ' && !isDecorationActive() &&
                sizeConfig.autoCorrectEnabled && composingWord.isNotEmpty() &&
                suggestions.none { it.text.equals(composingWord.toString(), ignoreCase = true) }
            ) {
                val autoCandidate = suggestions.firstOrNull {
                    it.isSpellCorrection && !it.text.equals(composingWord.toString(), ignoreCase = true)
                }
                if (autoCandidate != null) {
                    ic.setComposingText(autoCandidate.text, 1)
                    composingWord.clear()
                    composingWord.append(autoCandidate.text)
                }
            }
            commitCurrentWordToDictionary()
            composingWord.clear()
            ic.finishComposingText()
            ic.commitText(text, 1)
            updateAutoCapitalizeState(currentInputEditorInfo)
        } else {
            val shouldAutoSwitch = sizeConfig.autoSwitchLanguage
            val hasArabic = text.any { it in '\u0600'..'\u06FF' }
            if (hasArabic && keyboardState.value.activeLanguage != KeyboardLanguage.ARABIC &&
                shouldAutoSwitch && enabledLanguages.contains(KeyboardLanguage.ARABIC)
            ) {
                setActiveLanguage(KeyboardLanguage.ARABIC)
            }
            composingWord.append(text)
            ic.setComposingText(composingTextForEditor(), 1)
            releaseOneShotShift()
        }
        refreshSuggestions()
    }

    private fun releaseOneShotShift() {
        val state = keyboardState.value
        if (state.isShifted && !state.isCapsLocked && state.activeLanguage != KeyboardLanguage.ARABIC) {
            keyboardState.value = state.copy(isShifted = false)
        }
    }

    private fun handleBackspace() {
        cancelGlide()
        if (keyboardState.value.panel == KeyboardPanel.CLIPBOARD && keyboardState.value.isClipboardSearchVisible) {
            val query = keyboardState.value.clipboardSearchQuery
            if (query.isNotEmpty()) {
                keyboardState.value = keyboardState.value.copy(clipboardSearchQuery = query.dropLast(1))
            }
            return
        }
        val ic = currentInputConnection ?: return
        TermuxTerminalInput.forEditor(currentInputEditorInfo, ic)?.let { terminal ->
            dismissRecentClipSuggestion()
            terminal.backspace()
            return
        }
        recordEditorUndoSnapshot()
        dismissRecentClipSuggestion()
        if (composingWord.isNotEmpty()) {
            composingWord.delete(previousGraphemeStart(composingWord.toString()), composingWord.length)
            if (composingWord.isEmpty()) {
                ic.commitText("", 1)
            } else {
                ic.setComposingText(composingTextForEditor(), 1)
            }
        } else {
            val selected = ic.getSelectedText(0)
            if (!selected.isNullOrEmpty()) {
                ic.commitText("", 1)
            } else {
                ic.deletePreviousGrapheme()
            }
        }
        refreshSuggestions()
    }

    private fun handleShiftToggle() {
        val current = keyboardState.value
        val now = System.currentTimeMillis()
        if (current.activeLanguage == KeyboardLanguage.ARABIC) {
            keyboardState.value = current.copy(isShifted = !current.isShifted)
            return
        }
        if (current.isCapsLocked) {
            keyboardState.value = current.copy(isShifted = false, isCapsLocked = false)
        } else if (current.isShifted && now - lastShiftTapTime < 350L) {
            keyboardState.value = current.copy(isShifted = true, isCapsLocked = true)
        } else {
            keyboardState.value = current.copy(isShifted = !current.isShifted, isCapsLocked = false)
        }
        lastShiftTapTime = now
    }

    private fun handleSymbolsToggle(label: String) {
        val current = keyboardState.value
        val numberPadSymbolsLabel = if (current.activeLanguage == KeyboardLanguage.ARABIC) "٣٢١؟" else "?123"
        val nextLayer = when (current.layer) {
            KeyboardLayer.LETTERS -> KeyboardLayer.SYMBOLS_1
            KeyboardLayer.SYMBOLS_1 -> if (label == "=\\<") KeyboardLayer.SYMBOLS_2 else KeyboardLayer.LETTERS
            KeyboardLayer.SYMBOLS_2 -> KeyboardLayer.LETTERS
            KeyboardLayer.NUMPAD -> if (label == numberPadSymbolsLabel) {
                KeyboardLayer.SYMBOLS_1
            } else KeyboardLayer.LETTERS
        }
        keyboardState.value = current.copy(layer = nextLayer)
    }

    private fun handleNumberPadToggle() {
        val current = keyboardState.value
        keyboardState.value = current.copy(
            layer = if (current.layer == KeyboardLayer.NUMPAD) KeyboardLayer.LETTERS else KeyboardLayer.NUMPAD,
            panel = KeyboardPanel.KEYS,
            isShifted = false,
            isCapsLocked = false
        )
    }

    private fun cycleLanguage(direction: Int) {
        if (enabledLanguages.size <= 1) return
        commitCurrentWordToDictionary()
        composingWord.clear()
        currentInputConnection?.finishComposingText()

        val currentIdx = enabledLanguages.indexOf(keyboardState.value.activeLanguage).coerceAtLeast(0)
        val nextIdx = (currentIdx + direction).mod(enabledLanguages.size)
        val nextLang = enabledLanguages[nextIdx]
        setActiveLanguage(nextLang)
        keyboardState.value = keyboardState.value.copy(
            layer = KeyboardLayer.LETTERS,
            isShifted = false,
            isCapsLocked = false
        )
        refreshSuggestions()
    }

    private fun setActiveLanguage(language: KeyboardLanguage) {
        keyboardState.value = keyboardState.value.copy(activeLanguage = language)
        serviceScope.launch { settings.setActiveLanguage(language) }
    }

    private fun handleEnter() {
        val ic = currentInputConnection ?: return
        dismissRecentClipSuggestion()
        TermuxTerminalInput.forEditor(currentInputEditorInfo, ic)?.let { terminal ->
            terminal.enter()
            return
        }
        commitCurrentWordToDictionary()
        composingWord.clear()
        ic.finishComposingText()

        val imeAction = currentInputEditorInfo?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val isMultiLine = (currentInputEditorInfo?.inputType ?: 0) and InputType.TYPE_TEXT_FLAG_MULTI_LINE != 0
        if (keyboardState.value.isSearchField) {
            ic.performEditorAction(EditorInfo.IME_ACTION_SEARCH)
        } else if (!isMultiLine && imeAction != EditorInfo.IME_ACTION_NONE && imeAction != EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.performEditorAction(imeAction)
        } else if (isMultiLine) {
            // Commit the newline directly. Sending a raw KeyEvent can make some
            // editors restart the input view, which visibly shifts the toolbar.
            ic.commitText("\n", 1)
        } else {
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER))
            ic.sendKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER))
        }
        refreshSuggestions()
    }

    private fun applySuggestion(candidate: SuggestionCandidate) {
        if (isDecorationActive()) return
        val ic = currentInputConnection ?: return
        val cursorContext = cursorWordContext()
        val replacesActiveComposition = candidate.replacesComposing && composingWord.isNotEmpty() && cursorContext?.suffix.isNullOrEmpty()
        val replacesCommittedWord = candidate.replacesComposing && !cursorContext?.currentWord.isNullOrBlank()
        val contextBeforeInsertion = cursorContext?.wordsBeforeCurrentWord
            ?: wordsBeforeCursor(excludeComposing = true).orEmpty()
        dismissRecentClipSuggestion()
        // Clear before any InputConnection operation: finishing composition may dispatch
        // onUpdateSelection synchronously, and must not re-enter composition finalization.
        composingWord.clear()
        ic.beginBatchEdit()
        if (replacesActiveComposition) {
            ic.setComposingText(candidate.text, 1)
            ic.finishComposingText()
            ic.commitText(" ", 1)
        } else if (replacesCommittedWord) {
            // The cursor can be inside a committed word. Remove only that word's
            // prefix/suffix around the cursor, then insert the selected word.
            ic.finishComposingText()
            ic.deleteSurroundingText(cursorContext?.prefix?.length ?: 0, cursorContext?.suffix?.length ?: 0)
            ic.commitText("${candidate.text} ", 1)
        } else {
            ic.finishComposingText()
            ic.commitText("${candidate.text} ", 1)
        }
        ic.endBatchEdit()

        val targetLang = candidate.targetLanguageSwitch ?: keyboardState.value.activeLanguage
        if (candidate.targetLanguageSwitch != null && sizeConfig.autoSwitchLanguage) {
            setActiveLanguage(candidate.targetLanguageSwitch)
        }
        learnAndRememberWord(candidate.text, targetLang, contextBeforeInsertion)

        refreshSuggestions()
    }

    private fun commitCurrentWordToDictionary() {
        val word = composingWord.toString().trim()
        learnAndRememberWord(word, keyboardState.value.activeLanguage)
    }

    private fun learnAndRememberWord(
        rawWord: String,
        activeLanguage: KeyboardLanguage,
        precedingWordsOverride: List<String>? = null
    ) {
        val word = rawWord.trim().trim { it in ".,!?;:\"'()[]{}،؛؟" }
        if (word.isEmpty() || (word.length < 2 && !word.all(Char::isDigit)) ||
            !sizeConfig.learningEnabled || sizeConfig.incognitoMode ||
            isProtectedEditor()
        ) return

        // Derive the sequence from the editor cursor, not just from the keyboard's prior session.
        val editorWords = if (precedingWordsOverride != null) precedingWordsOverride else wordsBeforeCursor(excludeComposing = true)
        val precedingWords = editorWords.orEmpty()
        val precedingWord = precedingWords.lastOrNull() ?: if (editorWords == null) previousWord else null
        val secondPrecedingWord = precedingWords.getOrNull(precedingWords.lastIndex - 1)
        previousWord = word
        serviceScope.launch {
            repository.learnCommittedWord(
                rawWord = word,
                previousWord = precedingWord,
                previousPreviousWord = secondPrecedingWord,
                activeLanguage = activeLanguage,
                enabledLanguages = enabledLanguages
            )
            refreshSuggestions()
        }
    }

    private fun insertPasswordCredential(value: String): Boolean {
        scheduleVaultRelock()
        if (vaultRequired != false && !vaultUnlocked.value) return false
        val connection = currentInputConnection ?: return false
        dismissRecentClipSuggestion()
        composingWord.clear()
        previousWord = null
        return connection.insertCredential(value, keyEventsOnly = currentInputEditorInfo?.inputType == InputType.TYPE_NULL)
    }

    private fun commitAndResetComposing(text: String) {
        val ic = currentInputConnection ?: return
        dismissRecentClipSuggestion()
        TermuxTerminalInput.forEditor(currentInputEditorInfo, ic)?.let { terminal ->
            terminal.commit(text)
            return
        }
        commitCurrentWordToDictionary()
        composingWord.clear()
        ic.finishComposingText()
        ic.commitText(text, 1)
        refreshSuggestions()
    }

    private fun cursorWordContext(): CursorWordContext? {
        val ic = currentInputConnection ?: return null
        val beforeCursor = ic.getTextBeforeCursor(512, 0)?.toString() ?: return null
        val afterCursor = ic.getTextAfterCursor(512, 0)?.toString().orEmpty()
        return CursorWordContext.from(beforeCursor, afterCursor)
    }

    private fun wordsBeforeCursor(excludeComposing: Boolean): List<String>? {
        val context = cursorWordContext() ?: return null
        if (excludeComposing) return context.wordsBeforeCurrentWord
        return Regex("[\\p{L}\\p{M}\\p{N}]+").findAll(
            currentInputConnection?.getTextBeforeCursor(512, 0)?.toString().orEmpty()
        ).map { it.value }.toList()
    }

    private fun deleteLearnedSuggestion(candidate: SuggestionCandidate) {
        val language = candidate.targetLanguageSwitch ?: keyboardState.value.activeLanguage
        keyboardState.value = keyboardState.value.copy(
            suggestions = keyboardState.value.suggestions.filterNot { it.text == candidate.text && it.isLearned }
        )
        serviceScope.launch {
            repository.deleteLearnedWord(candidate.text, language.code)
            refreshSuggestions()
        }
    }

    private fun refreshSuggestions() {
        suggestionJob?.cancel()
        if (isDecorationActive() || keyboardState.value.panel == KeyboardPanel.PASSWORDS ||
            currentInputEditorInfo.isTermuxTerminal() || isProtectedEditor()
        ) {
            keyboardState.value = keyboardState.value.copy(suggestions = emptyList())
            return
        }
        suggestionJob = serviceScope.launch {
            val cursorContext = cursorWordContext()
            val currentWord = cursorContext?.query ?: composingWord.toString()
            val editorWords = cursorContext?.wordsBeforeCurrentWord
                ?: wordsBeforeCursor(excludeComposing = currentWord.isNotEmpty())
            val contextWords = editorWords.orEmpty()
            val cursorPreviousWord = contextWords.lastOrNull() ?: if (editorWords == null) previousWord else null
            val cursorPreviousPreviousWord = contextWords.getOrNull(contextWords.lastIndex - 1)
            val list = repository.getSuggestions(
                composingWord = currentWord,
                previousWord = cursorPreviousWord,
                previousPreviousWord = cursorPreviousPreviousWord,
                activeLanguage = keyboardState.value.activeLanguage,
                enabledLanguages = enabledLanguages,
                autoSwitchEnabled = sizeConfig.autoSwitchLanguage
            )
            keyboardState.value = keyboardState.value.copy(suggestions = list)
        }
    }

    private fun updateAutoCapitalizeState(info: EditorInfo?) {
        if (!sizeConfig.autoCapitalize || info.isTermuxTerminal() ||
            keyboardState.value.activeLanguage == KeyboardLanguage.ARABIC
        ) return
        val ic = currentInputConnection ?: return
        val mode = info?.inputType ?: 0
        val capsMode = ic.getCursorCapsMode(mode)
        if (capsMode != 0) {
            keyboardState.value = keyboardState.value.copy(isShifted = true)
        }
    }

    private fun captureAiTextTarget(
        ic: InputConnection,
        selectedTextAtTrigger: String?
    ): Pair<AiTextTarget, ExtractedText?> {
        val extractedSnapshot = ic.getExtractedText(ExtractedTextRequest(), 0)
        val extractedText = extractedSnapshot?.text?.toString()
        val fullText = extractedText ?: (
            ic.getTextBeforeCursor(100_000, 0)?.toString().orEmpty() +
                ic.getTextAfterCursor(100_000, 0)?.toString().orEmpty()
            )
        val target = AiTextTargetResolver.resolve(
            fullText = fullText,
            selectedText = selectedTextAtTrigger,
            selectionStart = extractedSnapshot?.selectionStart,
            selectionEnd = extractedSnapshot?.selectionEnd,
            textStartOffset = extractedSnapshot?.startOffset?.coerceAtLeast(0) ?: 0
        )
        return target to extractedSnapshot
    }

    private fun stopAiGeneration() {
        if (!keyboardState.value.isAiBusy) return
        aiGenerationJob?.cancel()
        aiGenerationJob = null
        aiService.cancelActiveProviderRequest()
        keyboardState.value = keyboardState.value.copy(isAiBusy = false)
        showTransientStatus(
            if (keyboardState.value.activeLanguage == KeyboardLanguage.ARABIC) "تم إيقاف التوليد" else "Generation stopped",
            isError = false
        )
    }

    private fun handleAiProofread() {
        if (isProtectedEditor()) return
        val ic = currentInputConnection ?: return
        val selectedTextAtTrigger = ic.getSelectedText(0)?.toString()?.takeIf { it.isNotEmpty() }
        composingWord.clear()
        ic.finishComposingText()

        val (aiTarget, extractedSnapshot) = captureAiTextTarget(ic, selectedTextAtTrigger)
        val allFieldText = aiTarget.fullText
        val targetText = aiTarget.textToProcess
        val replaceWholeField = aiTarget.replaceWholeField

        if (targetText.isBlank()) {
            showTransientStatus(
                if (keyboardState.value.activeLanguage == KeyboardLanguage.ARABIC) "اكتب نصاً أولاً للتصحيح"
                else "Type some text first to proofread",
                isError = true
            )
            return
        }

        rememberAiUndoState(
            allFieldText,
            targetText.takeUnless { replaceWholeField },
            extractedSnapshot,
            aiTarget.selectionStartInText,
            aiTarget.selectionEndInText
        )
        retryCurrentAiOperation = { aiService.proofreadAndCorrect(targetText, aiConfig) }

        keyboardState.value = keyboardState.value.copy(
            isAiBusy = true,
            canUndoAi = false,
            statusMessage = if (keyboardState.value.activeLanguage == KeyboardLanguage.ARABIC) {
                if (replaceWholeField) "جاري تصحيح النص الكامل بالذكاء الاصطناعي..."
                else "جاري تصحيح النص المحدد بالذكاء الاصطناعي..."
            } else {
                val scope = if (replaceWholeField) "full text" else "selected text"
                "Proofreading the $scope with ${aiConfig.aiProvider.displayNameEn}..."
            },
            isErrorStatus = false
        )

        aiGenerationJob = serviceScope.launch {
            val result = aiService.proofreadAndCorrect(targetText, aiConfig)
            currentCoroutineContext().ensureActive()
            result.fold(
                onSuccess = { corrected ->
                    // Show colored diff review (Red = wrong, Green = corrected) with Copy / Apply buttons
                    keyboardState.value = keyboardState.value.copy(
                        isAiBusy = false,
                        statusMessage = null,
                        proofreadReview = ProofreadDiffReview(
                            originalText = targetText,
                            correctedText = corrected,
                            replaceWholeField = replaceWholeField,
                            selectionStartInEditor = aiTarget.selectionStartInEditor,
                            selectionEndInEditor = aiTarget.selectionEndInEditor,
                            selectionStartInText = aiTarget.selectionStartInText,
                            selectionEndInText = aiTarget.selectionEndInText
                        ),
                        panel = KeyboardPanel.PROOFREAD_DIFF
                    )
                },
                onFailure = { err ->
                    keyboardState.value = keyboardState.value.copy(isAiBusy = false)
                    showTransientStatus(err.message ?: "AI request failed", isError = true)
                }
            )
        }
    }

    private fun handleApplyProofreadDiff() {
        val review = keyboardState.value.proofreadReview ?: return
        if (review.isApplied || review.canRedo) return
        stopGradualPaste()
        val applied = replaceTextInEditor(
            review.correctedText,
            review.replaceWholeField,
            review.selectionStartInEditor,
            review.selectionEndInEditor,
            review.originalText
        )
        if (!applied) {
            showTransientStatus("تغير النص المحدد؛ أعد التصحيح أو الترجمة قبل التطبيق", isError = true)
            return
        }
        redoBackupFullText = buildAiResultSnapshot(review.correctedText) ?: getCurrentEditorText()
        keyboardState.value = keyboardState.value.copy(
            proofreadReview = review.copy(isApplied = true, canRedo = false),
            panel = KeyboardPanel.PROOFREAD_DIFF,
            canUndoAi = true
        )
        showTransientStatus(
            if (keyboardState.value.activeLanguage == KeyboardLanguage.ARABIC) "تم تطبيق النتيجة"
            else "Result applied",
            isError = false
        )
    }

    private fun handleApplyProofreadDiffGradually() {
        val review = keyboardState.value.proofreadReview ?: return
        val savedCfg = gradualPasteConfig
        val activeCfg = if (savedCfg.enabled) savedCfg else savedCfg.copy(enabled = true)
        if (!savedCfg.enabled) {
            gradualPasteConfig = activeCfg
            serviceScope.launch {
                settings.updateGradualPasteConfig { it.copy(enabled = true) }
            }
        }
        startGradualPaste(
            rawText = review.correctedText,
            cfg = activeCfg,
            replaceExistingTarget = true,
            replaceWholeField = review.replaceWholeField,
            selectionStartInEditor = review.selectionStartInEditor,
            selectionEndInEditor = review.selectionEndInEditor,
            expectedTargetText = review.originalText
        )
    }

    private fun handleCopyProofreadDiff() {
        val review = keyboardState.value.proofreadReview ?: return
        val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(review.title, review.correctedText))
        if (!sizeConfig.incognitoMode) {
            serviceScope.launch {
                repository.captureClipboardText(review.correctedText)
            }
        }
        keyboardState.value = keyboardState.value.copy(
            proofreadReview = null,
            panel = KeyboardPanel.KEYS
        )
        showTransientStatus(
            if (keyboardState.value.activeLanguage == KeyboardLanguage.ARABIC) "تم نسخ النتيجة إلى الحافظة"
            else "Result copied to clipboard",
            isError = false
        )
    }

    private fun handleDismissProofreadDiff() {
        keyboardState.value = keyboardState.value.copy(
            proofreadReview = null,
            panel = KeyboardPanel.KEYS
        )
    }

    private fun handleReviewUndo() {
        val review = keyboardState.value.proofreadReview ?: return
        val original = undoBackupFullText ?: return
        if (!review.isApplied) return
        replaceTextInEditor(original, replaceWholeField = true)
        keyboardState.value = keyboardState.value.copy(
            proofreadReview = review.copy(isApplied = false, canRedo = true),
            canUndoAi = false
        )
        showTransientStatus("تم التراجع عن تطبيق النتيجة", isError = false)
    }

    private fun handleReviewRedo() {
        val review = keyboardState.value.proofreadReview ?: return
        val applied = redoBackupFullText ?: return
        if (!review.canRedo) return
        replaceTextInEditor(applied, replaceWholeField = true)
        keyboardState.value = keyboardState.value.copy(
            proofreadReview = review.copy(isApplied = true, canRedo = false),
            canUndoAi = true
        )
        showTransientStatus("تمت إعادة تطبيق النتيجة", isError = false)
    }

    private fun handleRegenerateReview() {
        if (keyboardState.value.isAiBusy) return
        val review = keyboardState.value.proofreadReview ?: return
        val retry = retryCurrentAiOperation ?: return
        keyboardState.value = keyboardState.value.copy(
            isAiBusy = true,
            statusMessage = "جارٍ إعادة إنشاء النتيجة للنص الأصلي...",
            isErrorStatus = false
        )
        aiGenerationJob = serviceScope.launch {
            val result = retry()
            currentCoroutineContext().ensureActive()
            result.fold(
                onSuccess = { regenerated ->
                    if (review.isApplied) {
                        undoBackupFullText?.let { replaceTextInEditor(it, replaceWholeField = true) }
                    }
                    redoBackupFullText = null
                    keyboardState.value = keyboardState.value.copy(
                        isAiBusy = false,
                        statusMessage = null,
                        proofreadReview = review.copy(
                            correctedText = regenerated,
                            isApplied = false,
                            canRedo = false
                        ),
                        canUndoAi = false,
                        panel = KeyboardPanel.PROOFREAD_DIFF
                    )
                },
                onFailure = { error ->
                    keyboardState.value = keyboardState.value.copy(isAiBusy = false)
                    showTransientStatus(error.message ?: "تعذرت إعادة إنشاء النتيجة", isError = true)
                }
            )
        }
    }

    private fun handleRunCustomBot(bot: CustomBotItem) {
        if (isProtectedEditor()) return
        if (keyboardState.value.isAiBusy) return
        val ic = currentInputConnection
        commitCurrentWordToDictionary()
        composingWord.clear()
        ic?.finishComposingText()

        val extractedSnapshot = ic?.getExtractedText(ExtractedTextRequest(), 0)
        val extracted = extractedSnapshot?.text?.toString()
        val fullBefore = ic?.getTextBeforeCursor(100_000, 0)?.toString().orEmpty()
        val fullAfter = ic?.getTextAfterCursor(100_000, 0)?.toString().orEmpty()
        val allFieldText = extracted ?: (fullBefore + fullAfter)

        val targetText = allFieldText
        val replaceWholeField = true
        rememberAiUndoState(allFieldText, null, extractedSnapshot)
        retryCurrentAiOperation = { aiService.runCustomBot(targetText, bot, aiConfig) }

        keyboardState.value = keyboardState.value.copy(
            isAiBusy = true,
            canUndoAi = false,
            statusMessage = "جاري التشغيل بواسطة «${bot.name}»...",
            isErrorStatus = false
        )

        aiGenerationJob = serviceScope.launch {
            val result = aiService.runCustomBot(targetText, bot, aiConfig)
            currentCoroutineContext().ensureActive()
            result.fold(
                onSuccess = { output ->
                    keyboardState.value = keyboardState.value.copy(
                        isAiBusy = false,
                        statusMessage = null,
                        proofreadReview = ProofreadDiffReview(
                            originalText = targetText,
                            correctedText = output,
                            replaceWholeField = replaceWholeField
                        ),
                        panel = KeyboardPanel.PROOFREAD_DIFF
                    )
                },
                onFailure = { err ->
                    keyboardState.value = keyboardState.value.copy(isAiBusy = false)
                    showTransientStatus(err.message ?: "Bot request failed", isError = true)
                }
            )
        }
    }

    private fun handleGenerateReply() {
        if (isProtectedEditor()) return
        if (keyboardState.value.isAiBusy) return
        val replyState = keyboardState.value
        val source = replyState.replyDraft.trim()
        if (source.isBlank()) {
            showTransientStatus("الصق الرسالة المستلمة أو اكتب نصاً أولاً", isError = true)
            return
        }
        val ic = currentInputConnection
        val extractedSnapshot = ic?.getExtractedText(ExtractedTextRequest(), 0)
        rememberAiUndoState(source, null, extractedSnapshot)
        val request: suspend () -> Result<String> = {
            aiService.generateReply(
                sourceText = source,
                quickStyle = replyState.replyQuickStyle,
                textType = replyState.replyTextType,
                length = replyState.replyLength,
                tone = replyState.replyTone,
                config = aiConfig
            )
        }
        retryCurrentAiOperation = request
        keyboardState.value = keyboardState.value.copy(isAiBusy = true, statusMessage = "جاري إنشاء الرد الذكي...", isErrorStatus = false)
        aiGenerationJob = serviceScope.launch {
            val result = request()
            currentCoroutineContext().ensureActive()
            result.fold(
                onSuccess = { reply ->
                    keyboardState.value = keyboardState.value.copy(
                        isAiBusy = false,
                        statusMessage = null,
                        proofreadReview = ProofreadDiffReview(
                            originalText = source,
                            correctedText = reply,
                            replaceWholeField = true,
                            title = "الرد الذكي"
                        ),
                        panel = KeyboardPanel.PROOFREAD_DIFF
                    )
                },
                onFailure = { error ->
                    keyboardState.value = keyboardState.value.copy(isAiBusy = false)
                    showTransientStatus(error.message ?: "تعذر إنشاء الرد", isError = true)
                }
            )
        }
    }

    private fun handleRunBuiltinBotAction(action: BuiltinBotAction) {
        if (isProtectedEditor()) return
        if (keyboardState.value.isAiBusy) return
        if (action == BuiltinBotAction.REPLY) {
            val ic = currentInputConnection ?: return
            commitCurrentWordToDictionary()
            composingWord.clear()
            ic.finishComposingText()
            val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString()
            val source = extracted ?: (
                ic.getTextBeforeCursor(100_000, 0)?.toString().orEmpty() +
                    ic.getTextAfterCursor(100_000, 0)?.toString().orEmpty()
                )
            if (source.isBlank()) {
                showTransientStatus("الصق الرسالة المستلمة أو اكتب نصاً أولاً", isError = true)
                return
            }
            keyboardState.value = keyboardState.value.copy(
                panel = KeyboardPanel.REPLY,
                replyDraft = source,
                replyQuickStyle = "none",
                replyTextType = "text",
                replyLength = "medium",
                replyTone = "friendly"
            )
            return
        }
        if (action == BuiltinBotAction.PROOFREAD) {
            handleAiProofread()
            return
        }
        if (action == BuiltinBotAction.TRANSLATE) {
            keyboardState.value = keyboardState.value.copy(panel = KeyboardPanel.TRANSLATE_TARGET)
            return
        }

        val ic = currentInputConnection ?: return
        commitCurrentWordToDictionary()
        composingWord.clear()
        ic.finishComposingText()

        val extractedSnapshot = ic.getExtractedText(ExtractedTextRequest(), 0)
        val extracted = extractedSnapshot?.text?.toString()
        val fullBefore = ic.getTextBeforeCursor(100_000, 0)?.toString().orEmpty()
        val fullAfter = ic.getTextAfterCursor(100_000, 0)?.toString().orEmpty()
        val allFieldText = extracted ?: (fullBefore + fullAfter)

        val targetText = allFieldText
        if (targetText.isBlank()) {
            showTransientStatus("اكتب نصاً أولاً لتنفيذ «${action.labelAr}»", isError = true)
            return
        }

        val replaceWholeField = true
        rememberAiUndoState(allFieldText, null, extractedSnapshot)
        val targetLang = keyboardState.value.targetTranslateLang
        retryCurrentAiOperation = {
            aiService.runQuickBotAction(
                text = targetText,
                action = action,
                targetLanguage = targetLang,
                config = aiConfig
            )
        }

        keyboardState.value = keyboardState.value.copy(
            isAiBusy = true,
            canUndoAi = false,
            statusMessage = "جاري تنفيذ «${action.labelAr}»...",
            isErrorStatus = false
        )

        aiGenerationJob = serviceScope.launch {
            val result = aiService.runQuickBotAction(
                text = targetText,
                action = action,
                targetLanguage = targetLang,
                config = aiConfig
            )
            currentCoroutineContext().ensureActive()
            result.fold(
                onSuccess = { output ->
                    keyboardState.value = keyboardState.value.copy(
                        isAiBusy = false,
                        statusMessage = null,
                        proofreadReview = ProofreadDiffReview(
                            originalText = targetText,
                            correctedText = output,
                            replaceWholeField = replaceWholeField
                        ),
                        panel = KeyboardPanel.PROOFREAD_DIFF
                    )
                },
                onFailure = { err ->
                    keyboardState.value = keyboardState.value.copy(isAiBusy = false)
                    showTransientStatus(err.message ?: "AI request failed", isError = true)
                }
            )
        }
    }

    private fun openCreateBotInApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(MainActivity.EXTRA_CREATE_BOT, true)
        }
        startActivity(intent)
    }

    private fun openBotsManagerInApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(MainActivity.EXTRA_OPEN_BOTS, true)
        }
        startActivity(intent)
    }

    private fun handleVoiceClick() {
        if (isProtectedEditor()) return
        if (keyboardState.value.isVoiceListening) {
            stopVoiceListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) {
            showTransientStatus("يرجى منح إذن الميكروفون للكتابة بالصوت", isError = true)
            val intent = Intent(this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                putExtra(MainActivity.EXTRA_REQUEST_MIC, true)
            }
            startActivity(intent)
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            showTransientStatus("خدمة التعرف على الصوت غير متوفرة على هذا الجهاز", isError = true)
            return
        }

        val recognizer = speechRecognizer ?: SpeechRecognizer.createSpeechRecognizer(this).also {
            speechRecognizer = it
        }
        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                keyboardState.value = keyboardState.value.copy(
                    isVoiceListening = true,
                    statusMessage = "جاري الاستماع... تحدث الآن 🎤",
                    isErrorStatus = false
                )
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}

            override fun onError(error: Int) {
                keyboardState.value = keyboardState.value.copy(isVoiceListening = false)
                showTransientStatus("تعذر التقاط الصوت (رمز $error)، حاول مجدداً", isError = true)
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val spoken = matches?.firstOrNull()?.trim().orEmpty()
                keyboardState.value = keyboardState.value.copy(
                    isVoiceListening = false,
                    statusMessage = null
                )
                if (spoken.isNotBlank()) {
                    commitAndResetComposing("$spoken ")
                }
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (!partial.isNullOrBlank()) {
                    keyboardState.value = keyboardState.value.copy(
                        statusMessage = "🎤 $partial",
                        isErrorStatus = false
                    )
                }
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val langTag = when (keyboardState.value.activeLanguage) {
            KeyboardLanguage.ARABIC -> "ar-SA"
            KeyboardLanguage.ENGLISH -> "en-US"
            KeyboardLanguage.FRENCH -> "fr-FR"
            KeyboardLanguage.SPANISH -> "es-ES"
            KeyboardLanguage.TURKISH -> "tr-TR"
        }
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        keyboardState.value = keyboardState.value.copy(
            isVoiceListening = true,
            statusMessage = "جاري تشغيل الميكروفون...",
            isErrorStatus = false
        )
        recognizer.startListening(intent)
    }

    private fun stopVoiceListening() {
        if (keyboardState.value.isVoiceListening) {
            speechRecognizer?.stopListening()
            keyboardState.value = keyboardState.value.copy(
                isVoiceListening = false,
                statusMessage = null
            )
        }
    }

    private fun handleAiTranslate() {
        if (isProtectedEditor()) return
        val ic = currentInputConnection ?: return
        val selectedTextAtTrigger = ic.getSelectedText(0)?.toString()?.takeIf { it.isNotEmpty() }
        composingWord.clear()
        ic.finishComposingText()

        val (aiTarget, extractedSnapshot) = captureAiTextTarget(ic, selectedTextAtTrigger)
        val allFieldText = aiTarget.fullText
        val targetText = aiTarget.textToProcess
        val replaceWholeField = aiTarget.replaceWholeField

        if (targetText.isBlank()) {
            showTransientStatus(
                if (keyboardState.value.activeLanguage == KeyboardLanguage.ARABIC) "اكتب نصاً للترجمة"
                else "Type some text to translate",
                isError = true
            )
            return
        }

        rememberAiUndoState(
            allFieldText,
            targetText.takeUnless { replaceWholeField },
            extractedSnapshot,
            aiTarget.selectionStartInText,
            aiTarget.selectionEndInText
        )
        val targetLang = keyboardState.value.targetTranslateLang
        retryCurrentAiOperation = { aiService.translateText(targetText, targetLang, aiConfig) }

        keyboardState.value = keyboardState.value.copy(
            isAiBusy = true,
            canUndoAi = false,
            statusMessage = if (replaceWholeField) {
                "جاري ترجمة النص إلى ${targetLang.labelAr}..."
            } else {
                "جاري ترجمة النص المحدد إلى ${targetLang.labelAr}..."
            },
            isErrorStatus = false
        )

        aiGenerationJob = serviceScope.launch {
            val result = aiService.translateText(targetText, targetLang, aiConfig)
            currentCoroutineContext().ensureActive()
            result.fold(
                onSuccess = { translated ->
                    keyboardState.value = keyboardState.value.copy(
                        isAiBusy = false,
                        canUndoAi = false,
                        statusMessage = null,
                        proofreadReview = ProofreadDiffReview(
                            originalText = targetText,
                            correctedText = translated,
                            replaceWholeField = replaceWholeField,
                            title = "نتيجة الترجمة • ${targetLang.labelAr}",
                            targetLanguage = targetLang,
                            selectionStartInEditor = aiTarget.selectionStartInEditor,
                            selectionEndInEditor = aiTarget.selectionEndInEditor,
                            selectionStartInText = aiTarget.selectionStartInText,
                            selectionEndInText = aiTarget.selectionEndInText
                        ),
                        panel = KeyboardPanel.PROOFREAD_DIFF
                    )
                },
                onFailure = { err ->
                    keyboardState.value = keyboardState.value.copy(isAiBusy = false)
                    showTransientStatus(err.message ?: "Translation failed", isError = true)
                }
            )
        }
    }

    private fun selectTranslateTarget(target: TargetTranslateLanguage) {
        keyboardState.value = keyboardState.value.copy(
            targetTranslateLang = target,
            panel = KeyboardPanel.KEYS
        )
        serviceScope.launch { settings.setTargetTranslateLanguage(target) }
        handleAiTranslate()
    }

    private fun handleUndoAi() {
        if (keyboardState.value.proofreadReview?.isApplied == true) {
            handleReviewUndo()
            return
        }
        val backup = undoBackupFullText ?: return
        replaceTextInEditor(backup, replaceWholeField = true)
        undoBackupFullText = null
        redoBackupFullText = null
        keyboardState.value = keyboardState.value.copy(canUndoAi = false)
        showTransientStatus(
            if (keyboardState.value.activeLanguage == KeyboardLanguage.ARABIC) "تم التراجع عن التعديل"
            else "Reverted to original text",
            isError = false
        )
    }

    private fun readEditorText(): String? {
        val ic = currentInputConnection ?: return null
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString()
        return extracted ?: (ic.getTextBeforeCursor(100_000, 0)?.toString().orEmpty() +
            ic.getTextAfterCursor(100_000, 0)?.toString().orEmpty())
    }
    private fun recordEditorUndoSnapshot() {
        if (isProtectedEditor()) return
        // InputConnection text extraction can be expensive in terminal editors
        // (notably Termux). While composing a word, the editor text is already
        // managed through setComposingText; keep the pre-word snapshot instead
        // of synchronously fetching the entire editor on every keystroke.
        if (composingWord.isNotEmpty()) return
        editUndoSnapshot = readEditorText()
        editRedoSnapshot = null
    }
    private fun getCurrentEditorText(): String? {
        val ic = currentInputConnection ?: return null
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString()
        return extracted ?: (ic.getTextBeforeCursor(100_000, 0)?.toString().orEmpty() +
            ic.getTextAfterCursor(100_000, 0)?.toString().orEmpty())
    }

    private fun rememberAiUndoState(
        fullText: String,
        selectedText: String?,
        extracted: ExtractedText?,
        selectionStartInText: Int? = null,
        selectionEndInText: Int? = null
    ) {
        undoBackupFullText = fullText
        redoBackupFullText = null
        aiSourceWasWholeField = selectedText.isNullOrBlank()
        if (aiSourceWasWholeField) {
            aiSourceSelectionStart = 0
            aiSourceSelectionEnd = fullText.length
            return
        }
        val fallbackStart = fullText.indexOf(selectedText.orEmpty()).takeIf { it >= 0 } ?: 0
        val start = selectionStartInText ?: fallbackStart
        val end = selectionEndInText ?: (start + selectedText.orEmpty().length)
        aiSourceSelectionStart = minOf(start, end).coerceIn(0, fullText.length)
        aiSourceSelectionEnd = maxOf(start, end).coerceIn(aiSourceSelectionStart, fullText.length)
    }

    private fun buildAiResultSnapshot(resultText: String): String? {
        val original = undoBackupFullText ?: return null
        if (aiSourceWasWholeField) return resultText
        val start = aiSourceSelectionStart.coerceIn(0, original.length)
        val end = aiSourceSelectionEnd.coerceIn(start, original.length)
        return original.replaceRange(start, end, resultText)
    }

    private fun replaceTextInEditor(
        newText: String,
        replaceWholeField: Boolean,
        selectionStartInEditor: Int? = null,
        selectionEndInEditor: Int? = null,
        expectedTargetText: String? = null
    ): Boolean {
        val ic = currentInputConnection ?: return false
        ic.beginBatchEdit()
        if (!replaceWholeField) {
            val start = selectionStartInEditor
            val end = selectionEndInEditor
            if (start == null || end == null || start < 0 || end < start) {
                ic.endBatchEdit()
                return false
            }
            ic.setSelection(start, end)
            val selected = ic.getSelectedText(0)?.toString()
            if (selected == null || (expectedTargetText != null && selected != expectedTargetText)) {
                ic.endBatchEdit()
                return false
            }
        }
        if (replaceWholeField) {
            val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
            val textLength = extracted?.text?.length
            if (extracted != null && textLength != null) {
                val start = extracted.startOffset.coerceAtLeast(0)
                val end = start + textLength
                val alreadyAllSelected =
                    (extracted.selectionStart == start && extracted.selectionEnd == end) ||
                        (extracted.selectionEnd == start && extracted.selectionStart == end)
                if (!alreadyAllSelected) ic.setSelection(start, end)
            } else {
                // Ask the editor to select all when no reliable absolute text window is available.
                if (!ic.performContextMenuAction(android.R.id.selectAll)) {
                    ic.endBatchEdit()
                    return false
                }
            }
        }
        ic.commitText(newText, 1)
        ic.endBatchEdit()
        return true
    }

    private fun clearTargetTextForReplacement(
        ic: InputConnection,
        replaceWholeField: Boolean,
        selectionStartInEditor: Int? = null,
        selectionEndInEditor: Int? = null,
        expectedTargetText: String? = null
    ): Boolean {
        ic.beginBatchEdit()
        if (replaceWholeField) {
            val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
            val length = extracted?.text?.length ?: 0
            if (length > 0) {
                val start = extracted?.startOffset?.coerceAtLeast(0) ?: 0
                ic.setSelection(start, start + length)
                ic.commitText("", 1)
            }
        } else {
            val start = selectionStartInEditor
            val end = selectionEndInEditor
            if (start == null || end == null || start < 0 || end < start) {
                ic.endBatchEdit()
                return false
            }
            ic.setSelection(start, end)
            val selected = ic.getSelectedText(0)?.toString()
            if (selected == null || (expectedTargetText != null && selected != expectedTargetText)) {
                ic.endBatchEdit()
                return false
            }
            ic.commitText("", 1)
        }
        ic.endBatchEdit()
        return true
    }

    private fun handleGradualPaste(rawText: String) {
        if (rawText.isEmpty()) return
        dismissRecentClipSuggestion()
        val cfg = gradualPasteConfig
        if (!cfg.enabled) {
            val isAr = keyboardState.value.activeLanguage == KeyboardLanguage.ARABIC
            showTransientStatus(
                message = if (isAr) {
                    "اللصق التدريجي غير مفعّل — اضغط تفعيل ⚡ لتشغيله"
                } else {
                    "Gradual Paste is disabled — tap Enable ⚡ to turn it on"
                },
                isError = true,
                showGradualEnablePrompt = true
            )
            return
        }
        startGradualPaste(
            rawText = rawText,
            cfg = cfg,
            replaceExistingTarget = false,
            replaceWholeField = false
        )
    }

    private fun startGradualPaste(
        rawText: String,
        cfg: GradualPasteConfig,
        replaceExistingTarget: Boolean,
        replaceWholeField: Boolean,
        selectionStartInEditor: Int? = null,
        selectionEndInEditor: Int? = null,
        expectedTargetText: String? = null
    ) {
        if (rawText.isEmpty() && !replaceExistingTarget) return
        dismissRecentClipSuggestion()
        stopGradualPaste()
        val ic = currentInputConnection ?: return
        commitCurrentWordToDictionary()
        composingWord.clear()
        ic.finishComposingText()

        val isAr = keyboardState.value.activeLanguage == KeyboardLanguage.ARABIC
        statusJob?.cancel()
        keyboardState.value = keyboardState.value.copy(
            proofreadReview = if (replaceExistingTarget) null else keyboardState.value.proofreadReview,
            panel = KeyboardPanel.KEYS,
            isGradualPasting = true,
            gradualPasteDisabledPrompt = false,
            canUndoAi = keyboardState.value.canUndoAi || replaceExistingTarget,
            isErrorStatus = false,
            statusMessage = when {
                replaceExistingTarget && isAr -> "⚡ تم تفعيل اللصق التدريجي • جاري الاستبدال..."
                replaceExistingTarget -> "⚡ Gradual paste active • Replacing..."
                isAr -> "⚡ جاري اللصق التدريجي..."
                else -> "⚡ Gradual pasting..."
            }
        )

        gradualPasteJob = serviceScope.launch {
            var completedNormally = false
            var targetCleared = !replaceExistingTarget
            try {
                if (rawText.isEmpty() && replaceExistingTarget) {
                    val activeIc = currentInputConnection
                    if (activeIc != null) {
                        clearTargetTextForReplacement(
                            activeIc, replaceWholeField, selectionStartInEditor, selectionEndInEditor, expectedTargetText
                        )
                    }
                    completedNormally = true
                } else {
                    completedNormally = GradualPasteEngine.stream(rawText, cfg) { chunk ->
                        val activeIc = currentInputConnection ?: return@stream false
                        if (!targetCleared) {
                            if (!clearTargetTextForReplacement(
                                    activeIc, replaceWholeField, selectionStartInEditor, selectionEndInEditor, expectedTargetText
                                )) return@stream false
                            targetCleared = true
                        }
                        activeIc.commitText(chunk, 1)
                        true
                    }
                }
            } catch (_: CancellationException) {
                // Stopped by user or focus change
            } finally {
                keyboardState.value = keyboardState.value.copy(
                    isGradualPasting = false
                )
                if (completedNormally) {
                    refreshSuggestions()
                    showTransientStatus(
                        message = when {
                            replaceExistingTarget && isAr -> "تم استبدال النص باللصق التدريجي ⚡"
                            replaceExistingTarget -> "Text replaced via gradual paste ⚡"
                            isAr -> "تم اللصق التدريجي بنجاح ⚡"
                            else -> "Gradual paste complete ⚡"
                        },
                        isError = false
                    )
                }
            }
        }
    }

    private fun stopGradualPaste() {
        val wasRunning = gradualPasteJob?.isActive == true || keyboardState.value.isGradualPasting
        gradualPasteJob?.cancel()
        gradualPasteJob = null
        if (wasRunning) {
            keyboardState.value = keyboardState.value.copy(
                isGradualPasting = false,
                statusMessage = null
            )
        }
    }

    private fun openGradualPasteSettings() {
        statusJob?.cancel()
        keyboardState.value = keyboardState.value.copy(
            panel = KeyboardPanel.TOOLBAR_CUSTOMIZE,
            customizeTabIndex = 1,
            statusMessage = null,
            gradualPasteDisabledPrompt = false
        )
    }

    private fun showTransientStatus(
        message: String,
        isError: Boolean,
        showGradualEnablePrompt: Boolean = false
    ) {
        statusJob?.cancel()
        keyboardState.value = keyboardState.value.copy(
            statusMessage = message,
            isErrorStatus = isError,
            gradualPasteDisabledPrompt = showGradualEnablePrompt
        )
        statusJob = serviceScope.launch {
            delay(if (showGradualEnablePrompt) 5200 else 4200)
            keyboardState.value = keyboardState.value.copy(
                statusMessage = null,
                gradualPasteDisabledPrompt = false
            )
        }
    }

    private fun handleTextEditTool(tool: QuickInputTool, selecting: Boolean) {
        val connection = currentInputConnection ?: return
        when {
            tool == QuickInputTool.SELECT_ALL -> {
                val finishComposition = composingWord.isNotEmpty()
                composingWord.clear()
                connection.updateTextSelection(TextSelectionAction.TOGGLE_ALL, finishComposition)
            }
            connection.moveTextEditCursor(tool, selecting) -> Unit
            else -> handleQuickTool(tool)
        }
    }

    private fun handleQuickTool(tool: QuickInputTool) {
        val ic = currentInputConnection
        val isAr = keyboardState.value.activeLanguage == KeyboardLanguage.ARABIC
        when (tool) {
            QuickInputTool.SELECT_ALL, QuickInputTool.DESELECT_ALL -> {
                val finishComposition = composingWord.isNotEmpty()
                composingWord.clear()
                ic?.updateTextSelection(
                    if (tool == QuickInputTool.SELECT_ALL) TextSelectionAction.SELECT_ALL else TextSelectionAction.CLEAR,
                    finishComposition
                )
            }
            QuickInputTool.SELECT_WORD -> selectCurrentWord()
            QuickInputTool.COPY -> {
                val sel = ic?.getSelectedText(0)?.toString()
                ic?.performContextMenuAction(android.R.id.copy)
                if (!sel.isNullOrBlank()) {
                    val cb = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cb?.setPrimaryClip(ClipData.newPlainText("Bayan Copy", sel))
                    if (!sizeConfig.incognitoMode) {
                        serviceScope.launch { repository.captureClipboardText(sel) }
                    }
                    showTransientStatus(if (isAr) "تم النسخ" else "Copied", isError = false)
                }
            }
            QuickInputTool.CUT -> {
                val sel = ic?.getSelectedText(0)?.toString()
                if (!sel.isNullOrBlank()) {
                    val cb = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cb?.setPrimaryClip(ClipData.newPlainText("Bayan Cut", sel))
                    if (!sizeConfig.incognitoMode) {
                        serviceScope.launch { repository.captureClipboardText(sel) }
                    }
                }
                if (ic != null && !ic.performContextMenuAction(android.R.id.cut) && !sel.isNullOrEmpty()) {
                    ic.commitText("", 1)
                }
            }
            QuickInputTool.PASTE -> {
                dismissRecentClipSuggestion()
                if (ic != null) {
                    composingWord.clear()
                    ic.finishComposingText()
                    if (!ic.performContextMenuAction(android.R.id.paste)) {
                        val cb = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        val text = cb?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
                        if (!text.isNullOrEmpty()) {
                            ic.commitText(text, 1)
                        }
                    }
                }
            }
            QuickInputTool.UNDO -> {
                if (ic != null) {
                    val previous = editUndoSnapshot
                    if (previous != null) {
                        editRedoSnapshot = readEditorText()
                        replaceTextInEditor(previous, replaceWholeField = true)
                        editUndoSnapshot = null
                        composingWord.clear()
                    } else if (!ic.performContextMenuAction(android.R.id.undo)) {
                        sendModifiedKey(KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON)
                    }
                }
            }
            QuickInputTool.REDO -> {
                if (ic != null) {
                    val next = editRedoSnapshot
                    if (next != null) {
                        editUndoSnapshot = readEditorText()
                        replaceTextInEditor(next, replaceWholeField = true)
                        editRedoSnapshot = null
                        composingWord.clear()
                    } else if (!ic.performContextMenuAction(android.R.id.redo)) {
                        sendModifiedKey(KeyEvent.KEYCODE_Z, KeyEvent.META_CTRL_ON or KeyEvent.META_SHIFT_ON)
                    }
                }
            }
            QuickInputTool.CLEAR_CLIPBOARD -> {
                dismissRecentClipSuggestion()
                serviceScope.launch { repository.clearUnpinnedClipboard() }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val cb = getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cb?.clearPrimaryClip()
                }
                showTransientStatus(if (isAr) "تم مسح الحافظة غير المثبتة" else "Unpinned clipboard cleared", isError = false)
            }
            QuickInputTool.CURSOR_LEFT -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_LEFT)
            QuickInputTool.CURSOR_RIGHT -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_RIGHT)
            QuickInputTool.CURSOR_UP -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_UP)
            QuickInputTool.CURSOR_DOWN -> sendDownUpKeyEvents(KeyEvent.KEYCODE_DPAD_DOWN)
            QuickInputTool.WORD_LEFT -> sendModifiedKey(KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.META_CTRL_ON)
            QuickInputTool.WORD_RIGHT -> sendModifiedKey(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.META_CTRL_ON)
            QuickInputTool.LINE_START -> sendDownUpKeyEvents(KeyEvent.KEYCODE_MOVE_HOME)
            QuickInputTool.LINE_END -> sendDownUpKeyEvents(KeyEvent.KEYCODE_MOVE_END)
            QuickInputTool.PAGE_UP -> sendDownUpKeyEvents(KeyEvent.KEYCODE_PAGE_UP)
            QuickInputTool.PAGE_DOWN -> sendDownUpKeyEvents(KeyEvent.KEYCODE_PAGE_DOWN)
            QuickInputTool.DOC_START -> {
                val extracted = ic?.getExtractedText(ExtractedTextRequest(), 0)
                if (extracted != null) {
                    ic.setSelection(0, 0)
                } else {
                    sendModifiedKey(KeyEvent.KEYCODE_MOVE_HOME, KeyEvent.META_CTRL_ON)
                }
            }
            QuickInputTool.DOC_END -> {
                val extracted = ic?.getExtractedText(ExtractedTextRequest(), 0)
                if (extracted != null) {
                    val end = extracted.startOffset + (extracted.text?.length ?: 0)
                    ic.setSelection(end, end)
                } else {
                    sendModifiedKey(KeyEvent.KEYCODE_MOVE_END, KeyEvent.META_CTRL_ON)
                }
            }
            QuickInputTool.NUMPAD -> {
                handleNumberPadToggle()
            }
            QuickInputTool.ONE_HANDED -> {
                val nextMode = when (sizeConfig.oneHandedMode) {
                    OneHandedMode.OFF -> OneHandedMode.RIGHT
                    OneHandedMode.RIGHT -> OneHandedMode.LEFT
                    OneHandedMode.LEFT -> OneHandedMode.OFF
                }
                serviceScope.launch { settings.updateSizeConfig { it.copy(oneHandedMode = nextMode) } }
                keyboardState.value = keyboardState.value.copy(panel = KeyboardPanel.KEYS)
            }
            QuickInputTool.SPLIT_KEYBOARD -> {
                val next = !sizeConfig.splitKeyboard
                serviceScope.launch { settings.updateSizeConfig { it.copy(splitKeyboard = next) } }
                keyboardState.value = keyboardState.value.copy(panel = KeyboardPanel.KEYS)
            }
            QuickInputTool.INCOGNITO -> {
                val next = !sizeConfig.incognitoMode
                serviceScope.launch { settings.updateSizeConfig { it.copy(incognitoMode = next) } }
                showTransientStatus(
                    message = if (next) {
                        if (isAr) "تم تفعيل التصفح المتخفي — لن يتم حفظ الكلمات أو النسخ" else "Incognito active — typing & clips won't be saved"
                    } else {
                        if (isAr) "تم إيقاف التصفح المتخفي" else "Incognito disabled"
                    },
                    isError = false
                )
            }
            QuickInputTool.AUTO_CORRECT -> {
                val next = !sizeConfig.autoCorrectEnabled
                serviceScope.launch { settings.updateSizeConfig { it.copy(autoCorrectEnabled = next) } }
                showTransientStatus(
                    message = if (next) {
                        if (isAr) "تم تفعيل التصحيح التلقائي" else "Auto-Correct enabled"
                    } else {
                        if (isAr) "تم إيقاف التصحيح التلقائي" else "Auto-Correct disabled"
                    },
                    isError = false
                )
            }
            QuickInputTool.VOICE_INPUT -> {
                keyboardState.value = keyboardState.value.copy(panel = KeyboardPanel.KEYS)
                handleVoiceClick()
            }
        }
    }

    private fun selectCurrentWord() {
        val ic = currentInputConnection ?: return
        composingWord.clear()
        ic.finishComposingText()
        val extracted = ic.getExtractedText(ExtractedTextRequest(), 0)
        if (extracted != null && extracted.text != null) {
            val full = extracted.text.toString()
            val cursor = extracted.selectionStart.coerceIn(0, full.length)
            var start = cursor
            var end = cursor
            while (start > 0 && !full[start - 1].isWhitespace()) start--
            while (end < full.length && !full[end].isWhitespace()) end++
            if (end > start) {
                ic.setSelection(start, end)
            }
        } else {
            sendModifiedKey(KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.META_CTRL_ON)
            sendModifiedKey(KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.META_CTRL_ON or KeyEvent.META_SHIFT_ON)
        }
    }

    private fun sendModifiedKey(keyCode: Int, metaState: Int) {
        val ic = currentInputConnection ?: return
        val now = SystemClock.uptimeMillis()
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState))
    }

    private fun openKeyboardDestination(destination: KeyboardDestination) {
        startActivity(Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            putExtra(MainActivity.EXTRA_KEYBOARD_DESTINATION, destination.name)
        })
    }

    private fun openCompanionSettings() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun openPasswordVaultInApp() {
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(MainActivity.EXTRA_OPEN_PASSWORDS, true)
        }
        startActivity(intent)
    }
}

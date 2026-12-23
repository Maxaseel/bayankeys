package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ime.KeyboardDestination
import com.example.data.model.CustomBotItem
import com.example.data.model.ThemeMode
import com.example.ui.AppStrings.pick
import com.example.ui.BayanViewModel
import com.example.ui.TranscriptionViewModel
import com.example.ui.ThinkingParser
import com.example.ui.components.ProvideSafeTextToolbar
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.AiSettingsScreen
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.BotAssistantHubScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.ClipboardDictionaryScreen
import com.example.ui.screens.CreateOrEditBotScreen
import com.example.ui.screens.ExtensionsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PasswordManagerScreen
import com.example.ui.screens.StartupGate
import com.example.ui.screens.ThemeStudioScreen
import com.example.ui.screens.AppAppearanceScreen
import com.example.ui.screens.TranscriptionScreen
import com.example.ui.theme.BayanTheme
import com.example.ui.theme.appFontDensity

private object Routes {
    const val HOME = "home"
    const val CHAT = "chat"
    const val EXTENSIONS = "extensions"
    const val AI_API = "ai_api"
    const val THEME = "theme"
    const val APP_APPEARANCE = "app_appearance"
    const val CLIPBOARD = "clipboard"
    const val PASSWORDS = "passwords"
    const val NOTES = "notes"
    const val NEW_NOTE = "notes/new"
    const val BACKUP = "backup"
    const val BOTS = "bots"
    const val CREATE_BOT = "create_bot"
    const val ABOUT = "about"
    const val TRANSCRIPTION = "transcription"
}

private data class NavDestination(
    val route: String,
    val labelAr: String,
    val labelEn: String,
    val icon: ImageVector
)

private val destinations = listOf(
    NavDestination(Routes.HOME, "الرئيسية", "Home", Icons.Rounded.Home),
    NavDestination(Routes.CHAT, "الدردشة", "Chat", Icons.Rounded.ChatBubbleOutline),
    NavDestination(Routes.TRANSCRIPTION, "التفريغ الصوتي", "Transcription", Icons.Rounded.Mic),
    NavDestination(Routes.EXTENSIONS, "الإعدادات والملحقات", "Settings & Extensions", Icons.Rounded.Apps)
)

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_KEYBOARD_DESTINATION = "extra_keyboard_destination"
        const val EXTRA_REQUEST_MIC = "extra_request_mic"
        const val EXTRA_OPEN_PASSWORDS = "extra_open_passwords"
        const val EXTRA_OPEN_BOTS = "extra_open_bots"
        const val EXTRA_CREATE_BOT = "extra_create_bot"
    }

    private val viewModel: BayanViewModel by viewModels {
        BayanViewModel.Factory(application as BayanApplication)
    }
    private val transcriptionViewModel: TranscriptionViewModel
        get() = (application as BayanApplication).transcriptionCenter

    private val bypassStartup = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val pendingMicRequest = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val keyboardDestination = kotlinx.coroutines.flow.MutableStateFlow<KeyboardDestination?>(null)
    private val pendingOpenPasswords = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val pendingOpenTranscription = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val pendingOpenChat = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val pendingOpenBots = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val pendingCreateBot = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val micGrantedState = kotlinx.coroutines.flow.MutableStateFlow(false)
    private val imeSettingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            viewModel.refreshImeStatus(this@MainActivity)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        viewModel.refreshImeStatus(this)
        refreshMicStatus()
        val showStartup = isLauncherIntent(intent)
        consumeIntentExtras(intent)

        setContent {
            val appUiLang by viewModel.appUiLanguage.collectAsStateWithLifecycle()
            val appThemeMode by viewModel.appThemeMode.collectAsStateWithLifecycle()
            val appAccentColor by viewModel.appAccentColor.collectAsStateWithLifecycle()
            val appBackgroundStyle by viewModel.appBackgroundStyle.collectAsStateWithLifecycle()
            val appFontScale by viewModel.appFontScale.collectAsStateWithLifecycle()
            val themeConfig by viewModel.themeConfig.collectAsStateWithLifecycle()
            val bypassIntro by bypassStartup.collectAsStateWithLifecycle()
            val pendingMic by pendingMicRequest.collectAsStateWithLifecycle()
            val openKeyboardDestination by keyboardDestination.collectAsStateWithLifecycle()
            val openPasswords by pendingOpenPasswords.collectAsStateWithLifecycle()
            val openTranscription by pendingOpenTranscription.collectAsStateWithLifecycle()
            val openChat by pendingOpenChat.collectAsStateWithLifecycle()
            val openBots by pendingOpenBots.collectAsStateWithLifecycle()
            val createBot by pendingCreateBot.collectAsStateWithLifecycle()
            val micGranted by micGrantedState.collectAsStateWithLifecycle()
            val isAr = appUiLang == "ar"
            val systemDensity = LocalDensity.current
            val appDensity = remember(systemDensity, appFontScale) { appFontDensity(systemDensity, appFontScale) }

            BayanTheme(
                themeMode = appThemeMode,
                customAccentColor = appAccentColor?.let { Color(it) }
                    ?: Color(themeConfig.accentArgb).takeIf { appThemeMode == ThemeMode.CUSTOM },
                backgroundStyle = appBackgroundStyle,
                fontStyle = themeConfig.fontStyle,
                customFontPath = themeConfig.customFontPath
            ) {
                CompositionLocalProvider(
                    LocalDensity provides appDensity,
                    LocalLayoutDirection provides if (isAr) LayoutDirection.Rtl else LayoutDirection.Ltr
                ) {
                    ProvideSafeTextToolbar {
                        StartupGate(showOnLaunch = showStartup, bypass = bypassIntro, isAr = isAr) {
                            BayanAppShell(
                                isAr = isAr,
                                viewModel = viewModel,
                                transcriptionViewModel = transcriptionViewModel,
                                micPermissionGranted = micGranted,
                                pendingMicRequest = pendingMic,
                                keyboardDestination = openKeyboardDestination,
                                onKeyboardDestinationHandled = { keyboardDestination.value = null },
                                pendingOpenPasswords = openPasswords,
                                pendingOpenBots = openBots,
                                pendingOpenTranscription = openTranscription,
                                onOpenTranscriptionHandled = { pendingOpenTranscription.value = false },
                                pendingOpenChat = openChat,
                                onOpenChatHandled = { pendingOpenChat.value = false },
                                pendingCreateBot = createBot,
                                onMicRequestHandled = { granted ->
                                    pendingMicRequest.value = false
                                    micGrantedState.value = granted
                                },
                                onOpenPasswordsHandled = {
                                    pendingOpenPasswords.value = false
                                },
                                onOpenBotsHandled = {
                                    pendingOpenBots.value = false
                                },
                                onCreateBotHandled = {
                                    pendingCreateBot.value = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (!isLauncherIntent(intent)) bypassStartup.value = true
        consumeIntentExtras(intent)
    }

    private fun consumeIntentExtras(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(TranscriptionService.EXTRA_OPEN_TRANSCRIPTION, false)) {
            pendingOpenTranscription.value = true
            intent.removeExtra(TranscriptionService.EXTRA_OPEN_TRANSCRIPTION)
        }
        if (intent.getBooleanExtra(ChatGenerationService.EXTRA_OPEN_CHAT, false)) {
            pendingOpenChat.value = true
            intent.removeExtra(ChatGenerationService.EXTRA_OPEN_CHAT)
        }
        intent.getStringExtra(EXTRA_KEYBOARD_DESTINATION)?.let { name ->
            keyboardDestination.value = KeyboardDestination.entries.find { it.name == name }
            intent.removeExtra(EXTRA_KEYBOARD_DESTINATION)
        }
        if (intent.getBooleanExtra(EXTRA_REQUEST_MIC, false)) {
            pendingMicRequest.value = true
            intent.removeExtra(EXTRA_REQUEST_MIC)
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_PASSWORDS, false)) {
            pendingOpenPasswords.value = true
            intent.removeExtra(EXTRA_OPEN_PASSWORDS)
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_BOTS, false)) {
            pendingOpenBots.value = true
            intent.removeExtra(EXTRA_OPEN_BOTS)
        }
        if (intent.getBooleanExtra(EXTRA_CREATE_BOT, false)) {
            pendingCreateBot.value = true
            intent.removeExtra(EXTRA_CREATE_BOT)
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshImeStatus(this)
        refreshMicStatus()
    }

    override fun onStart() {
        super.onStart()
        contentResolver.registerContentObserver(Settings.Secure.getUriFor(Settings.Secure.DEFAULT_INPUT_METHOD), false, imeSettingsObserver)
        contentResolver.registerContentObserver(Settings.Secure.getUriFor(Settings.Secure.ENABLED_INPUT_METHODS), false, imeSettingsObserver)
        viewModel.refreshImeStatus(this)
    }

    override fun onStop() {
        contentResolver.unregisterContentObserver(imeSettingsObserver)
        super.onStop()
    }

    private fun refreshMicStatus() {
        micGrantedState.value = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BayanAppShell(
    isAr: Boolean,
    viewModel: BayanViewModel,
    transcriptionViewModel: TranscriptionViewModel,
    micPermissionGranted: Boolean,
    pendingMicRequest: Boolean,
    keyboardDestination: KeyboardDestination?,
    onKeyboardDestinationHandled: () -> Unit,
    pendingOpenPasswords: Boolean,
    pendingOpenBots: Boolean,
    pendingOpenTranscription: Boolean,
    onOpenTranscriptionHandled: () -> Unit,
    pendingOpenChat: Boolean,
    onOpenChatHandled: () -> Unit,
    pendingCreateBot: Boolean,
    onMicRequestHandled: (Boolean) -> Unit,
    onOpenPasswordsHandled: () -> Unit,
    onOpenBotsHandled: () -> Unit,
    onCreateBotHandled: () -> Unit
) {
    val vaultScope = rememberCoroutineScope()
    val passwordVaultSession = remember { com.example.util.VaultSession(vaultScope) }
    val backupVaultSession = remember { com.example.util.VaultSession(vaultScope) }
    LaunchedEffect(viewModel) {
        viewModel.vaultLock.collect { lock ->
            passwordVaultSession.bind(lock)
            backupVaultSession.bind(lock)
        }
    }
    val vaultContext = androidx.compose.ui.platform.LocalContext.current.applicationContext
    DisposableEffect(vaultContext) {
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(context: android.content.Context, intent: Intent) {
                when (intent.action) {
                    Intent.ACTION_SCREEN_OFF -> { passwordVaultSession.screenOff(); backupVaultSession.screenOff() }
                    Intent.ACTION_SCREEN_ON -> { passwordVaultSession.screenOn(); backupVaultSession.screenOn() }
                }
            }
        }
        ContextCompat.registerReceiver(vaultContext, receiver, android.content.IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
        if (vaultContext.getSystemService(android.os.PowerManager::class.java)?.isInteractive != true) {
            passwordVaultSession.screenOff()
            backupVaultSession.screenOff()
        }
        onDispose {
            vaultContext.unregisterReceiver(receiver)
            passwordVaultSession.lock()
            backupVaultSession.lock()
        }
    }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME
    var editingBot by remember { mutableStateOf<CustomBotItem?>(null) }
    var newBotGroupId by rememberSaveable { mutableStateOf<Long?>(null) }
    var themeSection by rememberSaveable { mutableStateOf("APPEARANCE") }
    var themeGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var themeSearchItem by rememberSaveable { mutableStateOf<String?>(null) }
    var aiSearchGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var chatSearchId by rememberSaveable { mutableStateOf(0) }
    var chatSearchGroup by rememberSaveable { mutableStateOf<String?>(null) }
    var clipboardSearchDialog by rememberSaveable { mutableStateOf<String?>(null) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onMicRequestHandled(granted)
    }

    LaunchedEffect(pendingMicRequest) {
        if (pendingMicRequest) {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val imeStatus by viewModel.imeStatus.collectAsStateWithLifecycle()
    val aiConfig by viewModel.aiConfig.collectAsStateWithLifecycle()
    val customTranslationLanguages by viewModel.customTranslationLanguages.collectAsStateWithLifecycle()
    val chatAiConfig by viewModel.chatAiConfig.collectAsStateWithLifecycle()
    val chatWebSearchEnabled by viewModel.chatWebSearchEnabled.collectAsStateWithLifecycle()
    val chatDeepThinkingEnabled by viewModel.chatDeepThinkingEnabled.collectAsStateWithLifecycle()
    val chatShowReasoning by viewModel.chatShowReasoning.collectAsStateWithLifecycle()
    val chatFetchedModelsState by viewModel.chatFetchedModelsState.collectAsStateWithLifecycle()
    val chatModelPricing by viewModel.chatModelPricing.collectAsStateWithLifecycle()
    val chatModelCapabilities by viewModel.chatModelCapabilities.collectAsStateWithLifecycle()
    val themeConfig by viewModel.themeConfig.collectAsStateWithLifecycle()
    val importedFonts by viewModel.importedFonts.collectAsStateWithLifecycle()
    val userKeyboardThemes by viewModel.userKeyboardThemes.collectAsStateWithLifecycle()
    val keyboardProfiles by viewModel.keyboardProfiles.collectAsStateWithLifecycle(initialValue = emptyList())
    val appThemeMode by viewModel.appThemeMode.collectAsStateWithLifecycle()
    val appAccentColor by viewModel.appAccentColor.collectAsStateWithLifecycle()
    val appBackgroundStyle by viewModel.appBackgroundStyle.collectAsStateWithLifecycle()
    val appFontScale by viewModel.appFontScale.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = when (appThemeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.CUSTOM -> systemDark
    }
    val sizeConfig by viewModel.sizeConfig.collectAsStateWithLifecycle()
    val toolbarConfig by viewModel.toolbarVisibility.collectAsStateWithLifecycle()
    val builtinBotOrder by viewModel.builtinBotOrder.collectAsStateWithLifecycle()
    val builtinBotHidden by viewModel.builtinBotHidden.collectAsStateWithLifecycle()
    val gradualPasteConfig by viewModel.gradualPasteConfig.collectAsStateWithLifecycle()
    val enabledLanguages by viewModel.enabledLanguages.collectAsStateWithLifecycle()
    val clipboardItems by viewModel.clipboardItems.collectAsStateWithLifecycle()
    val customBots by viewModel.customBots.collectAsStateWithLifecycle()
    val botGroups by viewModel.botGroups.collectAsStateWithLifecycle()
    val botTestBusy by viewModel.botTestBusy.collectAsStateWithLifecycle()
    val botTestResult by viewModel.botTestResult.collectAsStateWithLifecycle()
    val learnedWords by viewModel.learnedWords.collectAsStateWithLifecycle()
    val learnedWordsCount by viewModel.learnedWordsCount.collectAsStateWithLifecycle()
    val playgroundText by viewModel.playgroundText.collectAsStateWithLifecycle()
    val playgroundDiffReview by viewModel.playgroundDiffReview.collectAsStateWithLifecycle()
    val playgroundUndo by viewModel.playgroundUndoText.collectAsStateWithLifecycle()
    val playgroundBusy by viewModel.playgroundBusy.collectAsStateWithLifecycle()
    val playgroundStatus by viewModel.playgroundStatus.collectAsStateWithLifecycle()
    val aiTestState by viewModel.aiTestState.collectAsStateWithLifecycle()
    val translationTestState by viewModel.translationTestState.collectAsStateWithLifecycle()
    val customProviders by viewModel.customProviders.collectAsStateWithLifecycle()
    val fetchedModelsState by viewModel.fetchedModelsState.collectAsStateWithLifecycle()
    val previewState by viewModel.previewKeyboardState.collectAsStateWithLifecycle()
    val chatWorkspace by viewModel.chatWorkspace.collectAsStateWithLifecycle()
    val chatSessions by viewModel.chatSessions.collectAsStateWithLifecycle()
    val transcriptionState by transcriptionViewModel.uiState.collectAsStateWithLifecycle()
    var pendingProofreadHistoryId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingProofreadUserMessageId by rememberSaveable { mutableStateOf<Long?>(null) }
    var pendingProofreadWindowId by rememberSaveable { mutableStateOf<Long?>(null) }

    val focusManager = LocalFocusManager.current
    val textToolbar = LocalTextToolbar.current

    val navigateTo: (String) -> Unit = { route ->
        textToolbar.hide()
        focusManager.clearFocus(force = true)
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val navigateToChild: (String) -> Unit = { route ->
        textToolbar.hide()
        focusManager.clearFocus(force = true)
        navController.navigate(route) { launchSingleTop = true }
    }

    val proofreadWindow = chatWorkspace.windows[pendingProofreadWindowId]
    LaunchedEffect(proofreadWindow, pendingProofreadHistoryId, pendingProofreadUserMessageId) {
        val sourceId = pendingProofreadHistoryId ?: return@LaunchedEffect
        val userId = pendingProofreadUserMessageId ?: return@LaunchedEffect
        if (proofreadWindow?.busy == true) return@LaunchedEffect
        val messages = proofreadWindow?.messages.orEmpty()
        val index = messages.indexOfFirst { it.isUser && it.id == userId }
        val response = messages.getOrNull(index + 1)?.takeIf { index >= 0 && !it.isUser }
        if (response?.responseIncomplete == true) return@LaunchedEffect
        val corrected = response?.let { ThinkingParser.parse(it.text, it.reasoning).answer.trim() }.orEmpty()
        if (corrected.isNotBlank()) transcriptionViewModel.stageCorrectedAlternative(sourceId, corrected)
        pendingProofreadHistoryId = null
        pendingProofreadUserMessageId = null
        pendingProofreadWindowId = null
    }

    LaunchedEffect(pendingOpenTranscription) {
        if (pendingOpenTranscription) {
            if (currentRoute != Routes.TRANSCRIPTION) navigateTo(Routes.TRANSCRIPTION)
            onOpenTranscriptionHandled()
        }
    }

    LaunchedEffect(pendingOpenChat) {
        if (pendingOpenChat) {
            if (currentRoute != Routes.CHAT) navigateTo(Routes.CHAT)
            onOpenChatHandled()
        }
    }

    LaunchedEffect(keyboardDestination) {
        val destination = keyboardDestination ?: return@LaunchedEffect
        when (destination) {
            KeyboardDestination.NOTES -> navigateToChild(Routes.NOTES)
            KeyboardDestination.NEW_NOTE -> navigateToChild(Routes.NEW_NOTE)
            KeyboardDestination.DICTIONARY -> {
                clipboardSearchDialog = "dictionary"
                navigateToChild(Routes.CLIPBOARD)
            }
            else -> {
                themeSection = if (destination == KeyboardDestination.THEMES) "APPEARANCE" else "KEYBOARD"
                themeGroup = when (destination) {
                    KeyboardDestination.THEMES -> "presets"
                    KeyboardDestination.HEIGHT -> "size"
                    KeyboardDestination.LANGUAGE -> "languages"
                    else -> null
                }
                themeSearchItem = null
                navigateToChild(Routes.THEME)
            }
        }
        onKeyboardDestinationHandled()
    }
    LaunchedEffect(pendingOpenPasswords) {
        if (pendingOpenPasswords) {
            navigateToChild(Routes.PASSWORDS)
            onOpenPasswordsHandled()
        }
    }
    LaunchedEffect(pendingOpenBots) {
        if (pendingOpenBots) {
            navController.navigate(Routes.BOTS) { launchSingleTop = true }
            onOpenBotsHandled()
        }
    }
    LaunchedEffect(pendingCreateBot) {
        if (pendingCreateBot) {
            editingBot = null
            newBotGroupId = null
            navController.navigate(Routes.CREATE_BOT) { launchSingleTop = true }
            onCreateBotHandled()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 700.dp
        val density = LocalDensity.current
        val isKeyboardOpen = WindowInsets.ime.getBottom(density) > WindowInsets.navigationBars.getBottom(density)

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                if (currentRoute !in setOf(Routes.CHAT, Routes.NOTES, Routes.NEW_NOTE)) TopAppBar(
                    navigationIcon = if (currentRoute !in setOf(Routes.HOME, Routes.CHAT, Routes.TRANSCRIPTION, Routes.EXTENSIONS)) {
                        {
                            IconButton(onClick = { navController.popBackStack() }) {
                                Icon(
                                    Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = pick(isAr, "رجوع", "Back")
                                )
                            }
                        }
                    } else {
                        {}
                    },
                    title = {
                        Row(
                            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(10.dp),
                            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Keyboard,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(8.dp).size(21.dp)
                                )
                            }
                            androidx.compose.foundation.layout.Column(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(0.dp)) {
                                Text(pick(isAr, "بيان", "Bayan"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text(pick(isAr, "ذكاء أقرب لك", "AI, closer to you"), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background,
                        scrolledContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    actions = {
                        IconButton(
                            onClick = {
                                textToolbar.hide()
                                focusManager.clearFocus(force = true)
                                viewModel.setAppThemeMode(if (effectiveDark) ThemeMode.LIGHT else ThemeMode.DARK)
                            },
                            modifier = Modifier.testTag("theme_mode_toggle")
                        ) {
                            Icon(
                                imageVector = if (effectiveDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = pick(
                                    isAr,
                                    if (effectiveDark) "التبديل إلى الوضع الفاتح" else "التبديل إلى الوضع الداكن",
                                    if (effectiveDark) "Switch to light mode" else "Switch to dark mode"
                                )
                            )
                        }
                        IconButton(
                            onClick = { navigateToChild(Routes.ABOUT) },
                            modifier = Modifier.testTag("about_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = pick(isAr, "حول التطبيق", "About")
                            )
                        }
                        Surface(
                            onClick = {
                                textToolbar.hide()
                                focusManager.clearFocus(force = true)
                                viewModel.toggleAppUiLanguage()
                            },
                            shape = RoundedCornerShape(99.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .testTag("ui_language_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
                                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Translate,
                                    contentDescription = "Switch UI Language",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(0.dp)
                                )
                                Text(
                                    text = if (isAr) "EN" else "عربي",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavRail && !isKeyboardOpen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 4.dp
                    ) {
                        destinations.forEach { dest ->
                            NavigationBarItem(
                                selected = currentRoute == dest.route,
                                alwaysShowLabel = true,
                                onClick = { navigateTo(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = null) },
                                label = {
                                    Text(
                                        text = if (isAr) dest.labelAr else dest.labelEn,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .imePadding()
            ) {
                if (useNavRail) {
                    NavigationRail {
                        destinations.forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest.route,
                                alwaysShowLabel = true,
                                onClick = { navigateTo(dest.route) },
                                icon = { Icon(dest.icon, contentDescription = null) },
                                label = {
                                    Text(
                                        text = if (isAr) dest.labelAr else dest.labelEn,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag("rail_${dest.route}")
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.HOME,
                    modifier = Modifier.weight(1f).fillMaxSize()
                ) {
                    composable(Routes.HOME) {
                        HomeScreen(
                            isAr = isAr,
                            imeStatus = imeStatus,
                            micPermissionGranted = micPermissionGranted,
                            aiConfig = aiConfig,
                            customTranslationLanguages = customTranslationLanguages,
                            customBots = customBots,
                            learnedWordsCount = learnedWordsCount,
                            pinnedClipsCount = clipboardItems.count { it.isPinned },
                            playgroundText = playgroundText,
                            playgroundDiffReview = playgroundDiffReview,
                            canUndoPlayground = playgroundUndo != null,
                            playgroundBusy = playgroundBusy,
                            playgroundStatus = playgroundStatus,
                            onPlaygroundTextChange = viewModel::updatePlaygroundText,
                            onProofreadPlayground = viewModel::proofreadPlayground,
                            onApplyPlaygroundDiff = viewModel::applyPlaygroundDiff,
                            onApplyPlaygroundDiffGradually = viewModel::applyPlaygroundDiffGradually,
                            onCopyPlaygroundDiff = viewModel::onPlaygroundDiffCopied,
                            onDismissPlaygroundDiff = viewModel::dismissPlaygroundDiff,
                            onTranslatePlayground = viewModel::translatePlayground,
                            onUndoPlayground = viewModel::undoPlayground,
                            onRunCustomBotPlayground = viewModel::runCustomBotPlayground,
                            onOpenBotsHub = { navigateToChild(Routes.BOTS) },
                            onOpenChat = { navigateTo(Routes.CHAT) },
                            onOpenClipboard = { clipboardSearchDialog = null; navigateToChild(Routes.CLIPBOARD) },
                            onRequestMicPermission = {
                                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            },
                            onOpenAiSettings = { aiSearchGroup = null; navigateToChild(Routes.AI_API) }
                        )
                    }
                    composable(Routes.CHAT) {
                        ChatScreen(
                            isAr = isAr,
                            messages = chatWorkspace.active.messages,
                            sessions = chatSessions,
                            activeChatSessionId = chatWorkspace.activeId,
                            isBusy = chatWorkspace.active.busy,
                            errorMessage = chatWorkspace.active.error,
                            temporaryChat = chatWorkspace.active.temporary,
                            chatAiConfig = chatAiConfig,
                            searchRequestId = chatSearchId,
                            searchGroup = chatSearchGroup,
                            onSearchConsumed = { chatSearchId = 0; chatSearchGroup = null },
                            webSearchEnabled = chatWebSearchEnabled,
                            deepThinkingEnabled = chatDeepThinkingEnabled,
                            showReasoning = chatShowReasoning,
                            chatModelsState = chatFetchedModelsState,
                            chatModelPricing = chatModelPricing,
                            chatModelCapabilities = chatModelCapabilities,
                            customProviders = customProviders,
                            onSelectChatAiProvider = viewModel::selectChatAiProvider,
                            onSelectSavedChatCustomProvider = viewModel::activateSavedChatCustomProvider,
                            onSelectChatAiModel = viewModel::selectChatAiModel,
                            onSaveChatAiCredentials = viewModel::saveChatAiCredentials,
                            onFetchChatModels = viewModel::fetchChatModels,
                            onSend = viewModel::sendChatMessage,
                            onToggleWebSearch = viewModel::setChatWebSearchEnabled,
                            onToggleDeepThinking = viewModel::setChatDeepThinkingEnabled,
                            onToggleReasoningVisibility = viewModel::setChatShowReasoning,
                            onOpenAiSettings = { aiSearchGroup = null; navigateToChild(Routes.AI_API) },
                            onStopGeneration = viewModel::stopChatGeneration,
                            onRegenerate = viewModel::regenerateChatReply,
                            onContinueResponse = viewModel::continueChatResponse,
                            onClear = viewModel::clearChat,
                            windows = chatWorkspace.windows.values.toList(),
                            onSelectWindow = viewModel::selectChatWindow,
                            onCloseWindow = viewModel::closeChatWindow,
                            onStartNewChat = viewModel::startNewChat,
                            onOpenSession = viewModel::openChatSession,
                            onTogglePinSession = viewModel::toggleChatSessionPinned,
                            onDeleteSession = viewModel::deleteChatSession,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    composable(Routes.EXTENSIONS) {
                        ExtensionsScreen(
                            isAr = isAr,
                            onOpenAiSettings = { aiSearchGroup = null; navigateToChild(Routes.AI_API) },
                            onOpenTheme = { themeSection = "APPEARANCE"; themeGroup = null; themeSearchItem = null; navigateToChild(Routes.THEME) },
                            onOpenThemeSection = { themeSection = it; themeGroup = null; themeSearchItem = null; navigateToChild(Routes.THEME) },
                            userThemes = userKeyboardThemes,
                            keyboardProfiles = keyboardProfiles,
                            onOpenSetting = { destination, section, group, target ->
                                when (destination) {
                                    "THEME" -> { themeSection = section; themeGroup = group; themeSearchItem = target.takeIf(String::isNotEmpty); navigateToChild(Routes.THEME) }
                                    "AI" -> { aiSearchGroup = group; navigateToChild(Routes.AI_API) }
                                    "APP_APPEARANCE" -> navigateToChild(Routes.APP_APPEARANCE)
                                    "CHAT" -> { chatSearchGroup = group; chatSearchId++; navigateToChild(Routes.CHAT) }
                                    "CLIPBOARD" -> { clipboardSearchDialog = group.takeIf { it.isNotEmpty() }; navigateToChild(Routes.CLIPBOARD) }
                                    "BACKUP" -> navigateToChild(Routes.BACKUP)
                                    "PASSWORDS" -> navigateToChild(Routes.PASSWORDS)
                                    "NOTES" -> navigateToChild(Routes.NOTES)
                                    "BOTS" -> navigateToChild(Routes.BOTS)
                                    "ABOUT" -> navigateToChild(Routes.ABOUT)
                                }
                            },
                            onOpenAppAppearance = { navigateToChild(Routes.APP_APPEARANCE) },
                            onOpenClipboard = { clipboardSearchDialog = null; navigateToChild(Routes.CLIPBOARD) },
                            onOpenBackup = { navigateToChild(Routes.BACKUP) },
                            onOpenPasswords = { navigateToChild(Routes.PASSWORDS) },
                            onOpenNotes = { navigateToChild(Routes.NOTES) },
                            onOpenBots = { navigateToChild(Routes.BOTS) },
                            onOpenTranscription = { navigateTo(Routes.TRANSCRIPTION) },
                            onOpenAbout = { navigateToChild(Routes.ABOUT) },
                            transcriptionState = transcriptionState,
                            onSaveAudioApiKey = transcriptionViewModel::saveApiKey,
                            onTestAudioApiKey = transcriptionViewModel::testApiKey,
                            onDeleteAudioApiKey = transcriptionViewModel::deleteApiKey,
                            onSetAudioLanguage = transcriptionViewModel::setLanguage,
                            onSetAudioSmartFormat = transcriptionViewModel::setSmartFormatEnabled,
                            onSetAudioPunctuate = transcriptionViewModel::setPunctuateEnabled,
                            onSetAudioParagraphs = transcriptionViewModel::setParagraphsEnabled,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    composable(Routes.AI_API) {
                        AiSettingsScreen(
                            isAr = isAr,
                            aiConfig = aiConfig,
                            customTranslationLanguages = customTranslationLanguages,
                            initialSearchGroup = aiSearchGroup,
                            customProviders = customProviders,
                            aiTestState = aiTestState,
                            translationTestState = translationTestState,
                            fetchedModelsState = fetchedModelsState,
                            onSelectAiProvider = viewModel::selectAiProvider,
                            onSaveAiCredentials = viewModel::saveAiCredentials,
                            onTestAiConnection = viewModel::testAiConnection,
                            onFetchAvailableModels = viewModel::fetchModels,
                            onResetFetchedModels = viewModel::resetFetchedModelsState,
                            onSaveAndActivateCustomProvider = viewModel::saveAndActivateCustomProvider,
                            onActivateSavedCustomProvider = viewModel::activateSavedCustomProvider,
                            onDeleteCustomProvider = viewModel::deleteCustomProvider,
                            onSaveTranslationConfig = viewModel::saveTranslationConfig,
                            onTestTranslationConnection = viewModel::testTranslationConnection,
                            onSaveYouSearchApiKey = viewModel::saveYouSearchApiKey
                        )
                    }
                    composable(Routes.APP_APPEARANCE) {
                        AppAppearanceScreen(
                            isAr = isAr,
                            themeMode = appThemeMode,
                            accentColor = appAccentColor,
                            backgroundStyle = appBackgroundStyle,
                            isDark = effectiveDark,
                            onSetThemeMode = viewModel::setAppThemeMode,
                            onSetAccentColor = viewModel::setAppAccentColor,
                            onSetBackgroundStyle = viewModel::setAppBackgroundStyle,
                            fontScale = appFontScale,
                            onSetFontScale = viewModel::setAppFontScale
                        )
                    }
                    composable(Routes.THEME) {
                        ThemeStudioScreen(
                            isAr = isAr,
                            initialSection = themeSection,
                            initialGroup = themeGroup,
                            initialItem = themeSearchItem,
                            onOpenAppAppearance = { navigateToChild(Routes.APP_APPEARANCE) },
                            themeConfig = themeConfig,
                            userKeyboardThemes = userKeyboardThemes,
                            keyboardProfiles = keyboardProfiles,
                            onSaveProfile = viewModel::saveKeyboardProfile,
                            onApplyProfile = viewModel::applyKeyboardProfile,
                            onDeleteProfile = viewModel::deleteKeyboardProfile,
                            sizeConfig = sizeConfig,
                            toolbarConfig = toolbarConfig,
                            builtinBotOrder = builtinBotOrder,
                            builtinBotHidden = builtinBotHidden,
                            gradualPasteConfig = gradualPasteConfig,
                            enabledLanguages = enabledLanguages,
                            previewState = previewState,
                            clipboardItems = clipboardItems,
                            passwordEntries = emptyList(),
                            onSetThemeMode = viewModel::setThemeMode,
                            onApplyPreset = viewModel::applyThemePreset,
                            onUpdateKeyboardBackground = viewModel::updateKeyboardBackground,
                            onUpdateKeyboardImageOptions = viewModel::updateKeyboardImageOptions,
                            onSaveUserKeyboardTheme = viewModel::saveUserKeyboardTheme,
                            onApplyUserKeyboardTheme = viewModel::applyUserKeyboardTheme,
                            onDeleteUserKeyboardTheme = viewModel::deleteUserKeyboardTheme,
                            onUpdateCustomColors = viewModel::updateCustomColors,
                            onUpdateSizeConfig = viewModel::updateSizeConfig,
                            onUpdateToolbarConfig = viewModel::updateToolbarVisibility,
                            onUpdateBuiltinBotOrder = viewModel::updateBuiltinBotOrder,
                            onUpdateBuiltinBotHidden = viewModel::updateBuiltinBotHidden,
                            onSetKeyShape = viewModel::setKeyShape,
                            onSetFontStyle = viewModel::setKeyboardFontStyle,
                            importedFonts = importedFonts,
                            onImportFonts = viewModel::importFonts,
                            onSelectFont = viewModel::selectImportedFont,
                            onDeleteFont = viewModel::deleteImportedFont,
                            onUpdateGradualPasteConfig = viewModel::updateGradualPasteConfig,
                            onToggleLanguage = viewModel::toggleLanguageEnabled,
                            onPreviewSwitchLanguage = viewModel::onPreviewSwitchLanguage,
                            onPreviewShift = viewModel::onPreviewShift,
                            onPreviewSymbols = viewModel::onPreviewSymbols,
                            onPreviewPanel = viewModel::onPreviewPanel
                        )
                    }
                    composable(Routes.BACKUP) {
                        val lock by viewModel.vaultLock.collectAsStateWithLifecycle(initialValue = null)
                        val duration by viewModel.vaultUnlockDuration.collectAsStateWithLifecycle(initialValue = 60)
                        com.example.ui.components.common.VaultAccess(lock, isAr, duration, { navController.popBackStack() }, onReset = { viewModel.setVaultLock(true, it) }, session = backupVaultSession) {
                            BackupScreen(
                                isAr = isAr,
                                onExportBackup = viewModel::exportBackup,
                                onImportBackup = { raw, password, sections ->
                                    viewModel.importBackup(raw, password, sections).also { result ->
                                        if (result.isSuccess) transcriptionViewModel.refreshApiKey()
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    composable(Routes.CLIPBOARD) {
                        ClipboardDictionaryScreen(
                            isAr = isAr,
                            initialDialog = clipboardSearchDialog,
                            clipboardItems = clipboardItems,
                            learnedWords = learnedWords,
                            onAddManualClip = viewModel::addManualClip,
                            onTogglePinClip = viewModel::togglePinClipboard,
                            onSetShortcut = viewModel::setClipboardShortcut,
                            privacy = viewModel.clipboardPrivacy.collectAsStateWithLifecycle().value,
                            onSavePrivacy = viewModel::setClipboardPrivacy,
                            onDeleteClip = viewModel::deleteClipboard,
                            onMovePinnedClip = viewModel::movePinnedClipboard,
                            onMovePinnedClipTo = viewModel::movePinnedClipboardTo,
                            onClearUnpinned = viewModel::clearUnpinnedClipboard,
                            onAddCustomWord = viewModel::addCustomWord,
                            onDeleteLearnedWord = viewModel::deleteLearnedWord,
                            onResetDictionary = viewModel::resetLearnedDictionary,
                            importedDictionaries = viewModel.importedDictionaries.collectAsStateWithLifecycle(initialValue = emptyList()).value,
                            onImportDictionary = viewModel::importDictionary,
                            onDeleteDictionary = viewModel::deleteDictionary,
                            onOpenBackup = { navigateToChild(Routes.BACKUP) },
                            onBack = { navController.popBackStack() }
                        )
                    }
                    composable(Routes.NOTES) {
                        val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as BayanApplication
                        com.example.ui.screens.NotesScreen(isAr, app.database.bayanDao(), onBack = { navController.popBackStack() })
                    }
                    composable(Routes.NEW_NOTE) {
                        val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as BayanApplication
                        com.example.ui.screens.NotesScreen(isAr, app.database.bayanDao(), startNew = true, onBack = { navController.popBackStack() })
                    }
                    composable(Routes.PASSWORDS) {
                        val lock by viewModel.vaultLock.collectAsStateWithLifecycle(initialValue = null)
                        val duration by viewModel.vaultUnlockDuration.collectAsStateWithLifecycle(initialValue = 60)
                        com.example.ui.components.common.VaultAccess(lock, isAr, duration, { navController.popBackStack() }, onReset = { viewModel.setVaultLock(true, it) }, session = passwordVaultSession) {
                            val passwordEntries by viewModel.passwordEntries.collectAsStateWithLifecycle()
                            PasswordManagerScreen(
                                lockSettings = {
                                    com.example.ui.components.common.VaultLockSetting(
                                        checkNotNull(lock), isAr, duration, viewModel::setVaultUnlockDuration, viewModel::setVaultLock
                                    )
                                },
                                isAr = isAr,
                                entries = passwordEntries,
                                onSaveEntry = { id, site, url, user, pass, brand ->
                                    viewModel.savePasswordEntry(id, site, url, user, pass, brand)
                                },
                                onSaveEntryWithIcon = { id, site, url, user, pass, brand, localIconPath ->
                                    viewModel.savePasswordEntry(id, site, url, user, pass, brand, localIconPath)
                                },
                                onSaveEntryWithNotes = { id, site, url, user, pass, brand, localIconPath, notes ->
                                    viewModel.savePasswordEntry(id, site, url, user, pass, brand, localIconPath, notes)
                                },
                                onBack = { navController.popBackStack() },
                                onDeleteEntry = viewModel::deletePasswordEntry
                            )
                        }
                    }
                    composable(Routes.ABOUT) {
                        AboutScreen(
                            isAr = isAr,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    composable(Routes.TRANSCRIPTION) {
                        TranscriptionScreen(
                            isAr = isAr,
                            state = transcriptionState,
                            onSelectFiles = transcriptionViewModel::selectFiles,
                            onTranscribe = transcriptionViewModel::transcribe,
                            onRetryFailed = transcriptionViewModel::retryFailed,
                            onCancelBatch = transcriptionViewModel::cancelBatch,
                            onIdentifySpeakers = transcriptionViewModel::setIdentifySpeakers,
                            onSetLanguage = transcriptionViewModel::setLanguage,
                            onSetSmartFormat = transcriptionViewModel::setSmartFormatEnabled,
                            onSetPunctuate = transcriptionViewModel::setPunctuateEnabled,
                            onSetParagraphs = transcriptionViewModel::setParagraphsEnabled,
                            onToggleFavorite = transcriptionViewModel::toggleFavorite,
                            onRenameSpeaker = transcriptionViewModel::renameSpeaker,
                            onSaveCueTiming = transcriptionViewModel::saveCueTiming,
                            onSaveCueText = transcriptionViewModel::saveCueText,
                            onResetCueTimings = transcriptionViewModel::resetCueTimings,
                            onDeleteHistory = transcriptionViewModel::deleteHistory,
                            onSelectHistory = transcriptionViewModel::selectHistory,
                            onSetMaxWordsPerLine = transcriptionViewModel::setMaxWordsPerLine,
                            onSaveEditedTranscript = transcriptionViewModel::saveEditedTranscript,
                            onSaveCorrectedAlternative = transcriptionViewModel::saveCorrectedAlternative,
                            onDiscardCorrectedAlternative = transcriptionViewModel::discardCorrectedAlternative,
                            onCorrectedAlternativeSaveAcknowledged = transcriptionViewModel::acknowledgeCorrectedAlternativeSaved,
                            onOpenProviderSettings = { navigateTo(Routes.EXTENSIONS) },
                            onChatWithTranscript = { name, transcript ->
                                viewModel.startChatWithContext(name, transcript)
                                navigateTo(Routes.CHAT)
                            },
                            onProofreadTranscript = { sourceId, instructions, attachment ->
                                viewModel.startNewChat(temporary = false)
                                viewModel.sendChatMessage(instructions, listOf(attachment))
                                val sentWindow = viewModel.chatWorkspace.value.active
                                pendingProofreadHistoryId = sourceId
                                pendingProofreadUserMessageId = sentWindow.messages.lastOrNull { it.isUser }?.id
                                pendingProofreadWindowId = sentWindow.id
                                navigateTo(Routes.CHAT)
                            },
                            onClearMessage = transcriptionViewModel::clearMessage,
                            onCompletionNoticeConsumed = transcriptionViewModel::acknowledgeCompletionNotice,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    composable(Routes.BOTS) {
                        BotAssistantHubScreen(
                            isAr = isAr,
                            customBots = customBots,
                            botGroups = botGroups,
                            botTestBusy = botTestBusy,
                            botTestResult = botTestResult,
                            onBack = { navController.popBackStack() },
                            onCreateBotClick = { groupId ->
                                editingBot = null
                                newBotGroupId = groupId
                                navController.navigate(Routes.CREATE_BOT)
                            },
                            onEditBotClick = { bot ->
                                editingBot = bot
                                newBotGroupId = null
                                navController.navigate(Routes.CREATE_BOT)
                            },
                            onTogglePinBot = viewModel::toggleBotPinnedToToolbar,
                            onDeleteBot = viewModel::deleteCustomBot,
                            onCreateBotGroup = viewModel::saveBotGroup,
                            onDeleteBotGroup = viewModel::deleteBotGroup,
                            onChangeBotGroup = viewModel::setCustomBotGroup,
                            onToggleBotVisibility = viewModel::toggleBotVisibility,
                            onToggleGroupVisibility = viewModel::toggleGroupVisibility,
                            onReorderGroupBots = viewModel::reorderGroupBots,
                            onCreateWritingGroup = viewModel::createWritingBotGroup,
                            onTestBot = viewModel::testCustomBot,
                            onClearBotTestResult = viewModel::clearBotTestResult,
                            onRunBuiltinActionInPlayground = { action ->
                                viewModel.runBuiltinActionPlayground(action)
                                navController.popBackStack(Routes.HOME, inclusive = false)
                            }
                        )
                    }
                    composable(Routes.CREATE_BOT) {
                        CreateOrEditBotScreen(
                            isAr = isAr,
                            editingBot = editingBot,
                            onBack = { navController.popBackStack() },
                            onSaveBot = { id, name, prompt, iconOption, accentArgb, sources, pinned ->
                                viewModel.saveCustomBot(
                                    id = id,
                                    name = name,
                                    prompt = prompt,
                                    iconOption = iconOption,
                                    accentArgb = accentArgb,
                                    knowledgeSources = sources,
                                    isPinnedToToolbar = pinned,
                                    groupId = if (id == 0L) newBotGroupId else null
                                )
                                editingBot = null
                                newBotGroupId = null
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }
}

internal fun isLauncherIntent(intent: Intent?): Boolean =
    intent?.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER)

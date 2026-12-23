package com.example.ui.components.common

import android.os.CancellationSignal
import androidx.compose.foundation.background
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import android.os.SystemClock
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.password
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.AppStrings.pick
import com.example.util.*
import kotlinx.coroutines.launch
import kotlin.math.floor

@Composable
internal fun VaultAccess(
    lock: VaultLock?, isAr: Boolean, duration: Int, onClose: () -> Unit,
    onReset: ((String) -> Unit)? = null, session: VaultSession? = null, content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val localSession = remember { VaultSession(scope) }
    val vault = session ?: localSession
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val unlocked by vault.unlocked.collectAsState()
    val generationState by vault.generation.collectAsState()
    val generation = generationState
    var recovering by remember(lock) { mutableStateOf(false) }
    LaunchedEffect(vault, lock) { vault.bind(lock) }
    LaunchedEffect(vault, duration) { vault.setDuration(duration) }
    LaunchedEffect(generation) { recovering = false }
    DisposableEffect(vault, lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> vault.enter()
                Lifecycle.Event.ON_STOP -> vault.leave()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) vault.enter()
        onDispose {
            lifecycle.removeObserver(observer)
            vault.leave()
        }
    }
    if (lock?.enabled == false || (unlocked && vault.matches(lock))) {
        content()
    } else if (recovering) {
        VaultSetup(isAr, { recovering = false }, onSaved = { encoded ->
            if (vault.generation.value == generation) onReset?.invoke(encoded)
            recovering = false
        })
    } else {
        key(generation) {
            VaultChallenge(lock, isAr, onClose, onRecovered = onReset?.let { { if (vault.generation.value == generation) recovering = true } },
                onApproved = { if (vault.generation.value == generation && vault.matches(lock)) vault.approve() })
        }
    }
}

@Composable
internal fun VaultChallenge(
    lock: VaultLock?, isAr: Boolean, onClose: () -> Unit,
    externalBusy: Boolean = false, externalFailed: Boolean = false,
    onSystemPrompt: ((disable: Boolean, recovery: Boolean) -> Unit)? = null,
    onRecovered: (() -> Unit)? = null,
    onDisable: (() -> Unit)? = null,
    scrollContent: Boolean = true,
    onApproved: () -> Unit
) {
    if (lock == null) {
        VaultForm(scrollContent) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(pick(isAr, "جارٍ تحميل إعدادات الخزنة…", "Loading vault settings…"), Modifier.weight(1f))
                IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = pick(isAr, "إغلاق", "Close"))
                }
            }
        }
        return
    }
    var disabling by remember(lock) { mutableStateOf(false) }
    var busy by remember(lock) { mutableStateOf(false) }
    var enteringRecoveryCode by remember(lock) { mutableStateOf(false) }
    var failed by remember(lock) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val deviceSecure = canUseVaultDeviceCredential(context)
    var signal by remember(lock) { mutableStateOf<CancellationSignal?>(null) }
    DisposableEffect(lock) { onDispose { signal?.cancel() } }
    fun approved() {
        if (disabling && onDisable != null) onDisable() else onApproved()
    }
    fun prompt(recovery: Boolean) {
        failed = false
        if (onSystemPrompt != null) {
            onSystemPrompt(disabling && !recovery, recovery)
        } else {
            busy = true
            signal = requestVaultDeviceCredential(context, isAr) { ok ->
                busy = false
                failed = !ok
                if (ok) {
                    if (recovery) onRecovered?.invoke() else approved()
                }
            }
        }
    }
    VaultForm(scrollContent) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(pick(isAr, "خزنة كلمات المرور مقفلة", "Password vault is locked"), Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = pick(isAr, "إغلاق", "Close"))
            }
        }
        if (failed || externalFailed) Text(pick(isAr, "تعذر التحقق. تحقق من اختيارك أو انتظر قليلاً ثم حاول مجدداً.", "Could not verify. Check your entry or wait briefly and try again."))
        if (busy && !externalBusy) Text(pick(isAr, "جارٍ التحقق…", "Verifying…"))
        @Composable
        fun ColumnScope.passwordEntry(credential: VaultLock, recovery: Boolean = false) {
            InlineVaultEntry(credential.method, isAr, busy || externalBusy, digitsOnly = recovery, directUnlock = true) { value ->
                busy = true
                failed = false
                scope.launch {
                    val matched = LocalVaultCredential.verify(credential, value)
                    busy = false
                    failed = !matched
                    if (matched) {
                        if (recovery) onRecovered?.invoke() else approved()
                    }
                }
            }
        }
        val recoveryCredential = lock.recoveryCredential
        if (enteringRecoveryCode && recoveryCredential != null) {
            Text(pick(isAr, "أدخل رمز الاسترداد المكوّن من ١٦ رقماً", "Enter your 16-digit recovery code"))
            key("recovery-code") { passwordEntry(recoveryCredential, recovery = true) }
        } else when (lock.method) {
            VaultMethod.PASSWORD, VaultMethod.PATTERN -> passwordEntry(lock)
            VaultMethod.BIOMETRIC, VaultMethod.DEVICE -> {
                val fallback = lock.biometricFallback
                if (fallback != null) {
                    Text(pick(isAr, "أو أدخل كلمة المرور البديلة", "Or enter the backup password"))
                    passwordEntry(VaultLock(true, fallback))
                } else {
                    Button(enabled = deviceSecure && !busy && !externalBusy, onClick = { prompt(false) }) {
                        Text(pick(isAr, "فتح بقفل الجهاز", "Unlock with device screen lock"))
                    }
                    if (!deviceSecure) Text(pick(isAr, "يلزم قفل شاشة على أندرويد 11 أو أحدث.", "A screen lock on Android 11 or later is required."))
                }
            }
        }
        if (lock.enabled && onRecovered != null) {
            TextButton(enabled = !busy && !externalBusy && (recoveryCredential != null || deviceSecure), onClick = {
                failed = false
                if (recoveryCredential != null) enteringRecoveryCode = !enteringRecoveryCode else prompt(true)
            }) {
                Text(if (enteringRecoveryCode) pick(isAr, "العودة إلى فتح الخزنة", "Back to unlock")
                    else pick(isAr, "نسيت النقش أو كلمة المرور؟", "Forgot your pattern or password?"))
            }
            if (enteringRecoveryCode && deviceSecure) {
                TextButton(enabled = !busy && !externalBusy, onClick = { prompt(true) }) {
                    Text(pick(isAr, "الاسترداد بقفل الجهاز", "Recover with device screen lock"))
                }
            }
            if (!deviceSecure && recoveryCredential == null) Text(pick(isAr,
                "لا يوجد رمز استرداد محفوظ. يلزم قفل شاشة على أندرويد 11 أو أحدث للاسترداد.",
                "No recovery code is saved. Recovery requires a screen lock on Android 11 or later."))
        }
        Row {
            if (!enteringRecoveryCode && onDisable != null && lock.enabled) {
                TextButton(enabled = !busy && !externalBusy, onClick = { disabling = !disabling }) {
                    Text(if (disabling) pick(isAr, "طلب إلغاء القفل ✓", "Disable requested ✓")
                        else pick(isAr, "إلغاء القفل", "Disable lock"))
                }
            }
        }
    }
}

@Composable
internal fun VaultLockSetting(
    lock: VaultLock, isAr: Boolean, duration: Int, onDuration: (Int) -> Unit,
    onChange: (Boolean, String?) -> Unit
) {
    var action by remember(lock) { mutableIntStateOf(0) }
    var changing by remember(lock) { mutableStateOf(false) }
    var durations by remember { mutableStateOf(false) }
    // The host owns vertical scrolling so the forms receive bounded constraints.
    when {
        changing -> VaultSetup(isAr, { changing = false; action = 0 }, scrollContent = false, onSaved = { onChange(true, it) })
        action != 0 -> VaultChallenge(lock, isAr, { action = 0 }, scrollContent = false, onApproved = {
            when (action) {
                1 -> changing = true
                else -> onChange(false, null)
            }
        })
        else -> Column(modifier = Modifier.fillMaxWidth()) {
            if (lock.enabled) {
                Text(when (lock.method) {
                    VaultMethod.BIOMETRIC -> pick(isAr, "قفل سابق — اختر قفلاً جديداً", "Legacy lock — choose a new lock")
                    VaultMethod.PASSWORD -> pick(isAr, "كلمة مرور", "Password")
                    VaultMethod.PATTERN -> pick(isAr, "نقش", "Pattern")
                    VaultMethod.DEVICE -> pick(isAr, "قفل الجهاز", "Device lock")
                })
                TextButton(onClick = { action = 1 }) { Text(pick(isAr, "تغيير نوع القفل", "Change lock method")) }
                TextButton(onClick = { action = 2 }) { Text(pick(isAr, "إلغاء قفل الخزنة", "Disable vault lock")) }
                TextButton(onClick = { durations = !durations }) {
                    Text(pick(isAr, "مدة فتح الخزنة: ", "Unlock duration: ") + com.example.data.model.vaultDurationLabel(duration, isAr))
                }
                if (durations) {
                    Text(pick(isAr, "تبدأ المدة عند مغادرة الخزنة. تبقى مفتوحة أثناء استخدامها.",
                        "The vault stays open while in use; the timer starts when you leave."), style = MaterialTheme.typography.bodySmall)
                    com.example.data.model.VAULT_UNLOCK_DURATIONS.forEach { seconds ->
                        Row(Modifier.fillMaxWidth().selectable(selected = duration == seconds, role = androidx.compose.ui.semantics.Role.RadioButton,
                            onClick = { onDuration(seconds); durations = false }), verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(selected = duration == seconds, onClick = null)
                            Text(com.example.data.model.vaultDurationLabel(seconds, isAr))
                        }
                    }
                }
            } else TextButton(onClick = { changing = true }) { Text(pick(isAr, "تفعيل قفل الخزنة", "Enable vault lock")) }
        }
    }
}

@Composable
internal fun VaultSetup(
    isAr: Boolean, onClose: () -> Unit,
    scrollContent: Boolean = true,
    onSaved: (String) -> Unit
) {
    var method by remember { mutableStateOf<VaultMethod?>(null) }
    var first by remember(method) { mutableStateOf<String?>(null) }
    var failed by remember(method) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    var pending by remember { mutableStateOf<Pair<String, String>?>(null) }
    VaultForm(scrollContent) {
        val recovery = pending
        if (recovery != null) {
            Text(pick(isAr, "رمز استرداد الخزنة", "Vault recovery code"), style = MaterialTheme.typography.titleMedium)
            Text(pick(isAr, "احتفظ بهذا الرمز خارج التطبيق. سيُعرض الآن فقط.", "Save this code outside the app. It is shown only now."))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(recovery.first.chunked(4).joinToString(" "), modifier = Modifier.semantics { password() },
                    style = MaterialTheme.typography.titleLarge)
            }
            Button(onClick = { onSaved(recovery.second); pending = null }) {
                Text(pick(isAr, "حفظت الرمز — تفعيل القفل", "I saved the code — enable lock"))
            }
            TextButton(onClick = { pending = null; onClose() }) { Text(pick(isAr, "إلغاء", "Cancel")) }
            return@VaultForm
        }
        Text(pick(isAr, "اختر قفل خزنة كلمات المرور", "Choose a vault lock"))
        if (failed) Text(pick(isAr, "تعذر التحقق أو الإدخال غير مطابق.", "Verification failed or entries don't match."))
        when (val selected = method) {
            null -> {
                TextButton(enabled = !busy, onClick = { method = VaultMethod.PASSWORD }) { Text(pick(isAr, "كلمة مرور", "Password")) }
                TextButton(enabled = !busy, onClick = { method = VaultMethod.PATTERN }) { Text(pick(isAr, "نقش", "Pattern")) }
            }
            else -> {
                Text(if (first != null) pick(isAr, "أعد الإدخال للتأكيد", "Enter again to confirm")
                    else if (selected == VaultMethod.PASSWORD) pick(isAr, "أدخل ٨ أحرف أو أكثر", "Enter at least 8 characters")
                    else pick(isAr, "صِل أربع نقاط مختلفة على الأقل", "Connect at least four distinct dots"))
                InlineVaultEntry(selected, isAr, busy) { value ->
                    failed = false
                    if (first == null) first = value
                    else if (first != value) {
                        failed = true
                        first = null
                    } else {
                        first = null
                        busy = true
                        scope.launch {
                            val encoded = try {
                                val code = LocalVaultCredential.newRecoveryCode()
                                val primary = LocalVaultCredential.create(selected, value)
                                val backup = LocalVaultCredential.create(VaultMethod.PASSWORD, code)
                                code to "$primary|$backup"
                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                null
                            }
                            busy = false
                            if (encoded == null) failed = true else pending = encoded
                        }
                    }
                }
            }
        }
        TextButton(onClick = { if (method != null && !busy) method = null else onClose() }) {
            Text(pick(isAr, "رجوع", "Back"))
        }
    }
}

@Composable
private fun VaultForm(scrollContent: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val scrollModifier = if (scrollContent) Modifier.verticalScroll(rememberScrollState()) else Modifier
    Column(Modifier.fillMaxWidth().padding(8.dp).then(scrollModifier), content = content)
}

@Composable
private fun ColumnScope.InlineVaultEntry(method: VaultMethod, isAr: Boolean, busy: Boolean, digitsOnly: Boolean = false, directUnlock: Boolean = false, submit: (String) -> Unit) {
    var value by remember(method) { mutableStateOf("") }
    val onSubmit by rememberUpdatedState(submit)
    fun submitEntry() {
        if (busy || !(if (digitsOnly) value.length == 16 else LocalVaultCredential.valid(method, value))) return
        val entered = value
        value = ""
        onSubmit(entered)
    }
    fun add(key: String) {
        if (!busy && value.length + key.length <= (if (digitsOnly) 16 else 64)) {
            value += key
            if (directUnlock && digitsOnly && value.length == 16) submitEntry()
        }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        if (method == VaultMethod.PATTERN) {
            val appendDot = { dot: String -> if (dot !in value) add(dot) }
            val lineColor = MaterialTheme.colorScheme.onSurfaceVariant
            val patternBackground = MaterialTheme.colorScheme.surfaceVariant
            Column(
                Modifier.align(Alignment.CenterHorizontally).widthIn(max = 280.dp).fillMaxWidth(.88f)
                    .height(210.dp).clip(MaterialTheme.shapes.large).background(patternBackground).drawBehind {
                    fun center(dot: Char): Offset {
                        val index = dot.digitToInt() - 1
                        return Offset((index % 3 + .5f) * size.width / 3, (index / 3 + .5f) * size.height / 3)
                    }
                    value.zipWithNext().forEach { (start, end) ->
                        drawLine(lineColor, center(start), center(end), strokeWidth = 2.dp.toPx())
                    }
                }.pointerInput(busy, directUnlock) {
                    if (busy) return@pointerInput
                    fun track(offset: Offset) {
                        val x = offset.x * 3 / size.width
                        val y = offset.y * 3 / size.height
                        if (x >= 0 && y >= 0 && x < 3 && y < 3 &&
                            kotlin.math.abs(x - floor(x) - .5f) < .33f &&
                            kotlin.math.abs(y - floor(y) - .5f) < .33f
                        ) appendDot((y.toInt() * 3 + x.toInt() + 1).toString())
                    }
                    fun trackLine(from: Offset, to: Offset) {
                        val delta = to - from
                        val steps = (delta.getDistance() / (minOf(size.width, size.height) / 12f)).toInt() + 1
                        for (step in 0..steps) track(from + delta * (step.toFloat() / steps))
                    }
                    awaitEachGesture {
                        val down = awaitFirstDown(pass = PointerEventPass.Initial)
                        down.consume()
                        var last = down.position
                        var dragging = false
                        while (true) {
                            val change = awaitPointerEvent(PointerEventPass.Initial).changes
                                .firstOrNull { it.id == down.id } ?: break
                            change.consume()
                            if (!change.pressed) {
                                if (!dragging) track(down.position)
                                else if (directUnlock) {
                                    submitEntry()
                                    value = ""
                                }
                                break
                            }
                            if (!dragging && (change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                                dragging = true
                                value = ""
                            }
                            if (dragging) {
                                trackLine(last, change.position)
                                last = change.position
                            }
                        }
                    }
                }
            ) {
                (0..2).forEach { row ->
                    Row(Modifier.weight(1f)) {
                        (1..3).forEach { col ->
                            val dot = (row * 3 + col).toString()
                            Box(Modifier.weight(1f).fillMaxHeight().semantics {
                                contentDescription = pick(isAr, "النقطة $dot", "Dot $dot")
                                if (!busy) onClick { appendDot(dot); true }
                            },
                                contentAlignment = Alignment.Center) {
                                Box(Modifier.size(18.dp).border(2.dp, lineColor, CircleShape)
                                    .background(if (dot in value) lineColor else patternBackground, CircleShape))
                            }
                        }
                    }
                }
            }
        } else {
            var layout by remember { mutableIntStateOf(if (isAr) 2 else 0) }
            Text("•".repeat(value.length), maxLines = 1)
            val rows = if (digitsOnly) listOf("1234567890") else when (layout) {
                1 -> listOf("QWERTYUIOP", "ASDFGHJKL", "ZXCVBNM")
                2 -> listOf("ضصثقفغعهخحج", "شسيبلاتنمكط", "ئءؤرأىةوزظد", "ذإآ")
                3 -> listOf("1234567890", "!@#\$%^&*()", "-_=+[]{}:;", ".,?/'\"\\")
                else -> listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
            }
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    row.forEach { key ->
                        Surface(
                            onClick = { add(key.toString()) }, enabled = !busy,
                            modifier = Modifier.weight(1f).height(30.dp),
                            shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.surfaceVariant
                        ) { Box(contentAlignment = Alignment.Center) { Text(key.toString()) } }
                    }
                }
            }
            if (!digitsOnly) Row {
                listOf("abc", "ABC", "ع", "123", "␣", "⌫").forEachIndexed { index, key ->
                    TextButton(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(0.dp),
                        enabled = !busy && (index != 5 || value.isNotEmpty()),
                        onClick = {
                            when (index) {
                                4 -> add(" ")
                                5 -> value = value.dropLast(1)
                                else -> layout = index
                            }
                        }
                    ) { Text(key) }
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
            TextButton(enabled = !busy && value.isNotEmpty(), onClick = { value = "" }) {
                Text(pick(isAr, "مسح", "Clear"))
            }
            if (!directUnlock) {
                Button(enabled = !busy && LocalVaultCredential.valid(method, value), onClick = ::submitEntry) {
                    Text(pick(isAr, "تأكيد", "Confirm"))
                }
            } else if (!digitsOnly && (method != VaultMethod.PATTERN || value.isNotEmpty())) {
                // A variable-length password, or individually selected pattern dots, needs an end signal.
                TextButton(
                    enabled = !busy && LocalVaultCredential.valid(method, value),
                    onClick = ::submitEntry,
                    modifier = Modifier.semantics { contentDescription = pick(isAr, "إدخال", "Enter") }
                ) { Text("↵") }
            }
        }
    }
}

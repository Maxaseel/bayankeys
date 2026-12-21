package com.example.ui.components.common

import android.os.CancellationSignal
import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.drag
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.AppStrings.pick
import com.example.util.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlin.math.floor

@Composable
internal fun VaultAccess(lock: VaultLock?, isAr: Boolean, duration: Int, onClose: () -> Unit, content: @Composable () -> Unit) {
    var openedAt by remember(lock) { mutableStateOf<Long?>(null) }
    val remaining = openedAt?.let {
        com.example.ime.vaultRemainingMillis(it, SystemClock.elapsedRealtime(), duration)
    }
    LaunchedEffect(openedAt, duration) {
        if (remaining != null) {
            delay(remaining)
            openedAt = null
        }
    }
    if (lock?.enabled == false || (remaining ?: 0) > 0) {
        content()
    } else {
        VaultChallenge(lock, isAr, onClose, onApproved = { openedAt = SystemClock.elapsedRealtime() })
    }
}

@Composable
internal fun VaultChallenge(
    lock: VaultLock?, isAr: Boolean, onClose: () -> Unit,
    externalBusy: Boolean = false, externalFailed: Boolean = false,
    onSystemPrompt: ((disable: Boolean) -> Unit)? = null,
    onDisable: (() -> Unit)? = null,
    scrollContent: Boolean = true,
    onApproved: () -> Unit
) {
    var disabling by remember(lock) { mutableStateOf(false) }
    var busy by remember(lock) { mutableStateOf(false) }
    var failed by remember(lock) { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var signal by remember { mutableStateOf<CancellationSignal?>(null) }
    DisposableEffect(lock) { onDispose { signal?.cancel() } }
    fun approved() {
        if (disabling && onDisable != null) onDisable() else onApproved()
    }
    VaultForm(scrollContent) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(pick(isAr, "خزنة كلمات المرور مقفلة", "Password vault is locked"), Modifier.weight(1f))
            IconButton(onClick = onClose, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Close, contentDescription = pick(isAr, "إغلاق", "Close"))
            }
        }
        if (failed || externalFailed) Text(pick(isAr, "تعذر التحقق. تحقق من اختيارك أو انتظر قليلاً ثم حاول مجدداً.", "Could not verify. Check your entry or wait briefly and try again."))
        @Composable
        fun passwordEntry(credential: VaultLock) {
            InlineVaultEntry(credential.method, isAr, busy || externalBusy) { value ->
                busy = true
                failed = false
                scope.launch {
                    val matched = LocalVaultCredential.verify(credential, value)
                    busy = false
                    failed = !matched
                    if (matched) approved()
                }
            }
        }
        when (lock?.method) {
            VaultMethod.PASSWORD, VaultMethod.PATTERN -> passwordEntry(lock)
            VaultMethod.BIOMETRIC, VaultMethod.DEVICE -> {
                Button(enabled = !busy && !externalBusy, onClick = {
                failed = false
                if (onSystemPrompt != null) onSystemPrompt(disabling)
                else {
                    busy = true
                    signal = requestVaultAuthentication(context, isAr, lock.method) { ok ->
                        busy = false
                        failed = !ok
                        if (ok) approved()
                    }
                }
                }) { Text(if (lock.method == VaultMethod.BIOMETRIC) pick(isAr, "التحقق بالبصمة", "Use biometrics") else pick(isAr, "فتح الخزنة", "Unlock vault")) }
                lock.biometricFallback?.let { fallback ->
                    Text(pick(isAr, "أو أدخل كلمة المرور البديلة", "Or enter the backup password"))
                    passwordEntry(VaultLock(true, fallback))
                }
            }
            null -> Unit
        }
        Row {
            if (onDisable != null && lock?.enabled == true) {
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
    var addingFallback by remember(lock) { mutableStateOf(false) }
    var durations by remember { mutableStateOf(false) }
    // The host owns vertical scrolling so the forms receive bounded constraints.
    when {
        addingFallback -> VaultSetup(
            isAr, { addingFallback = false; action = 0 }, initialMethod = VaultMethod.PASSWORD,
            isBiometricFallback = true, scrollContent = false, onSaved = { onChange(true, "BIOMETRIC:$it") }
        )
        changing -> VaultSetup(isAr, { changing = false; action = 0 }, scrollContent = false, onSaved = { onChange(true, it) })
        action != 0 -> VaultChallenge(lock, isAr, { action = 0 }, scrollContent = false, onApproved = {
            when (action) {
                1 -> changing = true
                3 -> addingFallback = true
                else -> onChange(false, null)
            }
        })
        else -> Column(modifier = Modifier.fillMaxWidth()) {
            if (lock.enabled) {
                Text(when (lock.method) {
                    VaultMethod.BIOMETRIC -> pick(isAr, "البصمة", "Biometrics")
                    VaultMethod.PASSWORD -> pick(isAr, "كلمة مرور", "Password")
                    VaultMethod.PATTERN -> pick(isAr, "نقش", "Pattern")
                    VaultMethod.DEVICE -> pick(isAr, "قفل الجهاز", "Device lock")
                })
                TextButton(onClick = { action = 1 }) { Text(pick(isAr, "تغيير نوع القفل", "Change lock method")) }
                if (lock.method == VaultMethod.BIOMETRIC) {
                    TextButton(onClick = { action = 3 }) {
                        Text(if (lock.biometricFallback == null) pick(isAr, "إضافة كلمة مرور بديلة", "Add backup password")
                            else pick(isAr, "تغيير كلمة المرور البديلة", "Change backup password"))
                    }
                }
                TextButton(onClick = { action = 2 }) { Text(pick(isAr, "إلغاء قفل الخزنة", "Disable vault lock")) }
                TextButton(onClick = { durations = !durations }) {
                    Text(pick(isAr, "مدة فتح الخزنة: $duration ثانية", "Unlock duration: $duration seconds"))
                }
                if (durations) {
                    com.example.data.model.VAULT_UNLOCK_DURATIONS.forEach { seconds ->
                        FilterChip(selected = duration == seconds, onClick = { onDuration(seconds); durations = false },
                            label = { Text(pick(isAr, "$seconds ثانية", "$seconds seconds")) })
                    }
                }
            } else TextButton(onClick = { changing = true }) { Text(pick(isAr, "تفعيل قفل الخزنة", "Enable vault lock")) }
        }
    }
}

@Composable
internal fun VaultSetup(
    isAr: Boolean, onClose: () -> Unit,
    onBiometric: (() -> Unit)? = null,
    initialMethod: VaultMethod? = null,
    isBiometricFallback: Boolean = false,
    scrollContent: Boolean = true,
    onSaved: (String) -> Unit
) {
    var method by remember { mutableStateOf(initialMethod) }
    var biometricFallback by remember { mutableStateOf(isBiometricFallback) }
    var first by remember(method) { mutableStateOf<String?>(null) }
    var failed by remember(method) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var signal by remember { mutableStateOf<CancellationSignal?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    DisposableEffect(Unit) { onDispose { signal?.cancel() } }
    VaultForm(scrollContent) {
        Text(pick(isAr, "اختر قفل خزنة كلمات المرور", "Choose a vault lock"))
        if (failed) Text(pick(isAr, "تعذر التحقق أو الإدخال غير مطابق.", "Verification failed or entries don't match."))
        when (val selected = method) {
            null -> {
                TextButton(enabled = !busy, onClick = { method = VaultMethod.PASSWORD }) { Text(pick(isAr, "كلمة مرور", "Password")) }
                TextButton(enabled = !busy, onClick = { method = VaultMethod.PATTERN }) { Text(pick(isAr, "نقش", "Pattern")) }
                TextButton(enabled = !busy, onClick = {
                    if (onBiometric != null) onBiometric()
                    else {
                        busy = true
                        failed = false
                        signal = requestVaultAuthentication(context, isAr, VaultMethod.BIOMETRIC) {
                            busy = false
                            failed = !it
                            if (it) {
                                biometricFallback = true
                                method = VaultMethod.PASSWORD
                            }
                        }
                    }
                }) { Text(pick(isAr, "بصمة", "Biometrics")) }
            }
            else -> {
                if (biometricFallback) Text(pick(isAr, "أنشئ كلمة مرور بديلة للبصمة", "Create a backup password for biometrics"))
                Text(if (first != null) pick(isAr, "أعد الإدخال للتأكيد", "Enter again to confirm")
                    else if (selected == VaultMethod.PASSWORD) pick(isAr, "أدخل ٨ أحرف أو أكثر", "Enter at least 8 characters")
                    else pick(isAr, "صِل ست نقاط مختلفة على الأقل", "Connect at least six distinct dots"))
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
                                LocalVaultCredential.create(selected, value)
                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                throw cancelled
                            } catch (_: Exception) {
                                null
                            }
                            busy = false
                            if (encoded == null) failed = true else onSaved(
                                if (biometricFallback && !isBiometricFallback) "BIOMETRIC:$encoded" else encoded
                            )
                        }
                    }
                }
            }
        }
        TextButton(onClick = { if (method != null && !busy && initialMethod == null && !biometricFallback) method = null else onClose() }) {
            Text(pick(isAr, "رجوع", "Back"))
        }
    }
}

@Composable
private fun VaultForm(scrollContent: Boolean, content: @Composable ColumnScope.() -> Unit) {
    val scrollModifier = if (scrollContent) Modifier.verticalScroll(rememberScrollState()) else Modifier
    Column(Modifier.padding(8.dp).then(scrollModifier), content = content)
}

@Composable
private fun InlineVaultEntry(method: VaultMethod, isAr: Boolean, busy: Boolean, submit: (String) -> Unit) {
    var value by remember(method) { mutableStateOf("") }
    fun add(key: String) {
        if (!busy && value.length + key.length <= 64) value += key
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        if (method == VaultMethod.PATTERN) {
            val appendDot = { dot: String -> if (dot !in value) add(dot) }
            val lineColor = MaterialTheme.colorScheme.primary.copy(alpha = .5f)
            Column(
                Modifier.width(144.dp).height(132.dp).drawBehind {
                    fun center(dot: Char): Offset {
                        val index = dot.digitToInt() - 1
                        return Offset((index % 3 + .5f) * size.width / 3, (index / 3 + .5f) * size.height / 3)
                    }
                    value.zipWithNext().forEach { (start, end) ->
                        drawLine(lineColor, center(start), center(end), strokeWidth = 2.dp.toPx())
                    }
                }.pointerInput(busy) {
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
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val start = awaitTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                        if (start != null) {
                            value = ""
                            trackLine(down.position, start.position)
                            drag(start.id) { change ->
                                trackLine(change.previousPosition, change.position)
                                change.consume()
                            }
                        }
                    }
                }
            ) {
                (0..2).forEach { row ->
                    Row(Modifier.weight(1f)) {
                        (1..3).forEach { col ->
                            val dot = (row * 3 + col).toString()
                            Box(Modifier.weight(1f).fillMaxHeight().clickable(enabled = !busy) { appendDot(dot) }
                                .semantics { contentDescription = pick(isAr, "النقطة $dot", "Dot $dot") },
                                contentAlignment = Alignment.Center) {
                                Text(if (dot in value) "●" else "○", color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        } else {
            var layout by remember { mutableIntStateOf(if (isAr) 2 else 0) }
            Text("•".repeat(value.length), maxLines = 1)
            val rows = when (layout) {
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
            Row {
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
        Row {
            TextButton(enabled = !busy && value.isNotEmpty(), onClick = { value = "" }) {
                Text(pick(isAr, "مسح", "Clear"))
            }
            Button(enabled = !busy && LocalVaultCredential.valid(method, value), onClick = {
                val entered = value
                value = ""
                submit(entered)
            }) { Text(pick(isAr, "تأكيد", "Confirm")) }
        }
    }
}

package com.example.ui.components.common

import android.os.CancellationSignal
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.ui.AppStrings.pick
import com.example.util.requestVaultAuthentication

@Composable
internal fun VaultAccess(
    required: Boolean?,
    isAr: Boolean,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    var unlocked by remember(required) { mutableStateOf(false) }
    if (required == false || unlocked) {
        content()
        return
    }
    val context = LocalContext.current
    var signal by remember { mutableStateOf<CancellationSignal?>(null) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { onDispose { signal?.cancel() } }
    VaultUnlockControls(required == true && !busy, failed, isAr, onClose) {
        failed = false
        busy = true
        signal = requestVaultAuthentication(context, isAr) { success ->
            unlocked = success
            failed = !success
            busy = false
        }
    }
}

@Composable
internal fun VaultUnlockControls(canRequest: Boolean, failed: Boolean, isAr: Boolean, onClose: () -> Unit, onDisable: (() -> Unit)? = null, onUnlock: () -> Unit) {
    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(pick(isAr, "خزنة كلمات المرور مقفلة", "Password vault is locked"))
        if (failed) Text(pick(isAr, "لم تكتمل المصادقة أو لا يتوفر قفل مدعوم.", "Authentication was canceled or is unavailable."))
        Button(enabled = canRequest, onClick = onUnlock) { Text(pick(isAr, "فتح الخزنة", "Unlock vault")) }
        if (onDisable != null) {
            TextButton(enabled = canRequest, onClick = onDisable) {
                Text(pick(isAr, "إلغاء القفل", "Disable vault lock"))
            }
        }
        TextButton(onClick = onClose) { Text(pick(isAr, "إغلاق", "Close")) }
    }
}

@Composable
internal fun VaultLockSetting(enabled: Boolean, isAr: Boolean, onChange: (Boolean) -> Unit) {
    val context = LocalContext.current
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var signal by remember { mutableStateOf<CancellationSignal?>(null) }
    DisposableEffect(Unit) { onDispose { signal?.cancel() } }
    TextButton(enabled = !busy, onClick = {
        busy = true
        failed = false
        signal = requestVaultAuthentication(context, isAr) { success ->
            if (success) onChange(!enabled)
            busy = false
            failed = !success
        }
    }) {
        Text(if (enabled) pick(isAr, "تعطيل قفل الخزنة", "Disable vault lock")
             else pick(isAr, "تفعيل قفل الخزنة", "Enable vault lock"))
    }
    if (failed) Text(pick(isAr, "تعذر التحقق من قفل الجهاز.", "Could not verify the device lock."))
}

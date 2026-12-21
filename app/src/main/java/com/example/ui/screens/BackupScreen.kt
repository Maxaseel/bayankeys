package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Checkbox
import androidx.compose.ui.Alignment
import com.example.data.model.BackupSection
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.ui.AppStrings.pick
import com.example.ui.components.common.BayanCard
import com.example.ui.components.common.BayanPrimaryButton
import com.example.ui.theme.BayanDimens
import com.example.util.BackupCrypto
import com.example.util.BackupFiles
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun BackupScreen(
    isAr: Boolean,
    onExportBackup: suspend (String) -> String,
    onImportBackup: suspend (String, String, Set<BackupSection>) -> Result<Int>,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var dialog by remember { mutableStateOf<String?>(null) }
    var password by remember { mutableStateOf("") }
    var confirmation by remember { mutableStateOf("") }
    var pendingBackup by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var backupEncrypted by remember { mutableStateOf(false) }
    var sections by remember { mutableStateOf(BackupSection.entries.toSet()) }

    suspend fun restore(raw: String, secret: String, selected: Set<BackupSection>) {
            busy = true
            message = try {
                onImportBackup(raw, secret, selected).getOrThrow()
                pick(isAr, "تمت استعادة الأقسام المختارة", "Selected sections restored")
            } catch (_: Exception) {
                pick(isAr, "تعذرت الاستعادة. تحقق من كلمة المرور وصلاحية الملف.", "Restore failed. Check the password and backup file.")
            } finally { busy = false }
    }

    fun export(secret: String) {
        busy = true
        scope.launch {
            message = try {
                val encrypted = onExportBackup(secret)
                val name = withContext(Dispatchers.IO) { BackupFiles.save(context, encrypted) }
                pick(isAr, "حُفظت النسخة المشفرة في Downloads/bayankeys/$name",
                    "Encrypted backup saved in Downloads/bayankeys/$name")
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                pick(isAr, "تعذر حفظ النسخة في Downloads/bayankeys", "Could not save the backup in Downloads/bayankeys")
            } finally {
                busy = false
            }
        }
    }

    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) dialog = "export"
        else message = pick(isAr, "يلزم إذن التخزين لحفظ النسخة في التنزيلات.", "Storage permission is needed to save the backup in Downloads.")
    }

    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            busy = true
            try {
                val (raw, encrypted) = withContext(Dispatchers.IO) {
                    val contents = BackupFiles.read(context, uri)
                    contents to BackupCrypto.isEncrypted(contents)
                }
                pendingBackup = raw
                backupEncrypted = encrypted
                sections = BackupSection.entries.toSet()
                dialog = "import"
            } catch (_: Exception) {
                message = pick(isAr, "ملف النسخة الاحتياطية غير صالح", "Invalid backup file")
            } finally { busy = false }
        }
    }

    if (dialog != null) {
        val exporting = dialog == "export"
        AlertDialog(
            onDismissRequest = { dialog = null; password = ""; confirmation = ""; pendingBackup = null },
            title = { Text(if (exporting) pick(isAr, "كلمة مرور النسخة", "Backup password") else pick(isAr, "اختر ما تريد استعادته", "Choose what to restore")) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(BayanDimens.spacingSm)) {
                    if (exporting) Text(pick(isAr, "اختر كلمة مرور من 8 أحرف على الأقل واحتفظ بها؛ ستحتاجها للاستعادة.", "Choose a password of at least 8 characters and keep it; you will need it to restore."))
                    if (exporting || backupEncrypted) OutlinedTextField(value = password, onValueChange = { password = it }, singleLine = true,
                        label = { Text(pick(isAr, "كلمة المرور", "Password")) },
                        visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                    if (!exporting) {
                        Text(pick(isAr, "ستُستبدل البيانات في الأقسام المختارة.", "Data in selected sections will be replaced."))
                        BackupSection.entries.forEach { section ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(section in sections, { checked ->
                                    sections = if (checked) sections + section else sections - section
                                })
                                Text(pick(isAr, section.ar, section.en))
                            }
                        }
                    }
                    if (exporting) OutlinedTextField(value = confirmation, onValueChange = { confirmation = it }, singleLine = true,
                        label = { Text(pick(isAr, "تأكيد كلمة المرور", "Confirm password")) },
                        visualTransformation = PasswordVisualTransformation(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
                }
            },
            confirmButton = {
                TextButton(enabled = if (exporting) password.length >= 8 && password == confirmation else sections.isNotEmpty() && (!backupEncrypted || password.isNotEmpty()), onClick = {
                    dialog = null
                    confirmation = ""
                    if (exporting) {
                        val secret = password
                        password = ""
                        export(secret)
                    }
                    else {
                        val raw = pendingBackup
                        val secret = password
                        pendingBackup = null
                        password = ""
                        val selected = sections
                        if (raw != null) scope.launch { restore(raw, secret, selected) }
                    }
                }) { Text(pick(isAr, "متابعة", "Continue")) }
            },
            dismissButton = { TextButton(onClick = { dialog = null; password = ""; confirmation = ""; pendingBackup = null }) { Text(pick(isAr, "إلغاء", "Cancel")) } }
        )
    }

    Column(modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(BayanDimens.spacingMd),
        verticalArrangement = Arrangement.spacedBy(BayanDimens.spacingMd)) {
        BayanCard {
            Text(pick(isAr, "النسخ الاحتياطي والاستعادة", "Backup and restore"), style = MaterialTheme.typography.titleLarge)
            Text(pick(isAr, "يُحفظ ملف مشفر واحد في Downloads/bayankeys. تشمل النسخة كلمات المرور وأيقوناتها ومفاتيح API والنصوص المثبتة والكلمات المتعلمة والإعدادات.",
                "One encrypted file is saved in Downloads/bayankeys. It includes passwords and their icons, API keys, pinned text, learned words, and settings."),
                color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
            Text(pick(isAr, "احتفظ بكلمة المرور في مكان آمن؛ لا يمكن استعادة النسخة دونها. النسخ القديمة غير المشفرة تظل قابلة للاستعادة.",
                "Keep the password safe; the backup cannot be restored without it. Older unencrypted backups can still be restored."),
                style = MaterialTheme.typography.bodyMedium)
        }
        BayanPrimaryButton(text = pick(isAr, "تصدير نسخة مشفرة", "Export encrypted backup"),
            onClick = {
                if (Build.VERSION.SDK_INT < 29 &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
                ) {
                    storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                } else {
                    password = ""
                    confirmation = ""
                    dialog = "export"
                }
            },
            icon = Icons.Rounded.CloudUpload, enabled = !busy, modifier = Modifier.fillMaxWidth())
        BayanPrimaryButton(text = pick(isAr, "استعادة نسخة احتياطية", "Restore backup"),
            onClick = { if (!busy) importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) },
            icon = Icons.Rounded.CloudDownload, enabled = !busy, modifier = Modifier.fillMaxWidth())
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium) }
    }
}

package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.AppStrings.pick
import com.example.ui.components.common.BayanCard
import com.example.ui.components.common.BayanPrimaryButton
import com.example.ui.theme.BayanDimens
import com.example.ui.theme.BayanShapes
import kotlinx.coroutines.launch

@Composable
fun BackupScreen(
    isAr: Boolean,
    onExportBackup: suspend () -> String,
    onImportBackup: suspend (String) -> Result<Int>,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
        if (uri != null) scope.launch {
            message = try {
                val json = onExportBackup()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(json) }
                    ?: error("Unable to open file")
                pick(isAr, "تم تصدير النسخة الاحتياطية بنجاح", "Backup exported successfully")
            } catch (_: Throwable) {
                pick(isAr, "تعذر تصدير النسخة الاحتياطية", "Could not export backup")
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) scope.launch {
            message = try {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Unable to read file")
                val count = onImportBackup(json).getOrThrow()
                pick(isAr, "تمت الاستعادة بنجاح ($count كلمة)", "Restore completed ($count words)")
            } catch (_: Throwable) {
                pick(isAr, "ملف النسخة الاحتياطية غير صالح", "Invalid backup file")
            }
        }
    }

    Column(
        modifier = modifier.fillMaxSize().padding(BayanDimens.spacingMd),
        verticalArrangement = Arrangement.spacedBy(BayanDimens.spacingMd)
    ) {
        BayanCard {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(BayanDimens.spacingSm)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(BayanDimens.iconTileLarge)
                ) {
                    androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Rounded.CloudUpload,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Text(pick(isAr, "النسخ الاحتياطي والاستعادة", "Backup and restore"), style = MaterialTheme.typography.titleLarge)
            }
            Text(
                pick(
                    isAr,
                    "يحفظ كلمات المرور والنصوص المثبتة وترتيبها والكلمات المتعلمة والتخصيص الكامل للوحة المفاتيح، بما في ذلك الثيم وحجم الأيقونات وأزرار الشريط.",
                    "Saves passwords, pinned clipboard text and order, learned words, and complete keyboard customization including theme, icon size, and toolbar buttons."
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        BayanPrimaryButton(
            text = pick(isAr, "تصدير نسخة احتياطية", "Export backup"),
            onClick = { exportLauncher.launch("bayan-keys-backup.json") },
            icon = Icons.Rounded.CloudUpload,
            modifier = Modifier.fillMaxWidth()
        )
        BayanPrimaryButton(
            text = pick(isAr, "استعادة نسخة احتياطية", "Restore backup"),
            onClick = { importLauncher.launch(arrayOf("application/json", "text/plain")) },
            icon = Icons.Rounded.CloudDownload,
            modifier = Modifier.fillMaxWidth()
        )

        Surface(
            shape = BayanShapes.medium,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(BayanDimens.cardPadding),
                verticalArrangement = Arrangement.spacedBy(BayanDimens.spacingSm)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(BayanDimens.spacingSm)
                ) {
                    Icon(Icons.Rounded.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                    Text(
                        pick(isAr, "تنبيه أمني", "Security warning"),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                Text(
                    pick(isAr, "ملف النسخة يحتوي على كلمات المرور. احفظه في مكان آمن ولا تشاركه.", "The backup contains passwords. Keep it secure and do not share it."),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.bodyMedium) }
    }
}

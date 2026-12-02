package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.AppStrings.pick

private data class ExtensionCard(
    val icon: ImageVector,
    val ar: String,
    val en: String,
    val onClick: () -> Unit
)

@Composable
fun ExtensionsScreen(
    isAr: Boolean,
    onOpenAiSettings: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenClipboard: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenPasswords: () -> Unit,
    onOpenBots: () -> Unit,
    onOpenAbout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cards = listOf(
        ExtensionCard(Icons.Rounded.Settings, "الإعدادات والذكاء", "Settings & AI", onOpenAiSettings),
        ExtensionCard(Icons.Rounded.Palette, "المظهر واللوحة", "Appearance & Keyboard", onOpenTheme),
        ExtensionCard(Icons.Rounded.ContentPaste, "الحافظة والقاموس", "Clipboard & Dictionary", onOpenClipboard),
        ExtensionCard(Icons.Rounded.CloudUpload, "النسخ الاحتياطي", "Backup & Restore", onOpenBackup),
        ExtensionCard(Icons.Rounded.Lock, "مدير كلمات المرور", "Password Manager", onOpenPasswords),
        ExtensionCard(Icons.Rounded.SmartToy, "المساعد والروبوتات", "Bots & Assistant", onOpenBots),
        ExtensionCard(Icons.Rounded.AutoAwesome, "أدوات الذكاء", "AI Tools", onOpenAiSettings),
        ExtensionCard(Icons.Rounded.Info, "حول بيان", "About Bayan", onOpenAbout)
    )
    androidx.compose.foundation.layout.Column(modifier = modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp)) {
        Text(
            pick(isAr, "الإعدادات والملحقات", "Settings & Extensions"),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        Text(
            pick(isAr, "كل أدوات التطبيق في مكان واحد", "All app tools in one place"),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            modifier = Modifier.padding(bottom = 10.dp)
        )
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(cards) { card ->
                Surface(
                    onClick = card.onClick,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 2.dp,
                    modifier = Modifier.fillMaxSize()
                ) {
                    androidx.compose.foundation.layout.Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Icon(card.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            pick(isAr, card.ar, card.en),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            maxLines = 2
                        )
                    }
                }
            }
        }
    }
}

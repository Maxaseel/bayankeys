package com.example.ime

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.BotIconOption
import com.example.ui.screens.botIconVector

internal data class ToolbarIconChoice(val id: String, val labelAr: String, val labelEn: String, val icon: ImageVector)

internal val toolbarIconChoices: List<ToolbarIconChoice> = listOf(
    ToolbarIconChoice("clipboard", "حافظة", "Clipboard", Icons.Rounded.ContentPaste),
    ToolbarIconChoice("copy", "نسخ", "Copy", Icons.Rounded.ContentCopy),
    ToolbarIconChoice("cut", "قص", "Cut", Icons.Rounded.ContentCut),
    ToolbarIconChoice("edit", "قلم", "Edit", Icons.Rounded.Edit),
    ToolbarIconChoice("text", "نص", "Text", Icons.Rounded.TextFields),
    ToolbarIconChoice("magic", "عصا سحرية", "Magic", Icons.Rounded.AutoFixHigh),
    ToolbarIconChoice("spellcheck", "تدقيق", "Spellcheck", Icons.Rounded.Spellcheck),
    ToolbarIconChoice("translate", "ترجمة", "Translate", Icons.Rounded.Translate),
    ToolbarIconChoice("language", "لغة", "Language", Icons.Rounded.Language),
    ToolbarIconChoice("emoji", "وجه", "Emoji", Icons.Rounded.EmojiEmotions),
    ToolbarIconChoice("grid", "شبكة", "Grid", Icons.Rounded.GridView),
    ToolbarIconChoice("keyboard", "لوحة مفاتيح", "Keyboard", Icons.Rounded.Keyboard),
    ToolbarIconChoice("mic", "ميكروفون", "Microphone", Icons.Rounded.Mic),
    ToolbarIconChoice("lock", "قفل", "Lock", Icons.Rounded.Lock),
    ToolbarIconChoice("search", "بحث", "Search", Icons.Rounded.Search),
    ToolbarIconChoice("settings", "إعدادات", "Settings", Icons.Rounded.Settings),
    ToolbarIconChoice("tune", "ضبط", "Adjust", Icons.Rounded.Tune)
) + BotIconOption.entries.map { option ->
    ToolbarIconChoice("bot:${option.id}", option.labelAr, option.labelEn, botIconVector(option))
}

internal fun toolbarIconFor(id: String?): ImageVector? = toolbarIconChoices.firstOrNull { it.id == id }?.icon
internal const val CUSTOMIZE_TOOLBAR_ICON_KEY = "control:customize"

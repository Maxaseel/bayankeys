package com.example.ime

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.Assignment
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.NoteAdd
import androidx.compose.material.icons.automirrored.rounded.Notes
import androidx.compose.material.icons.automirrored.rounded.Segment
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.ShortText
import androidx.compose.material.icons.automirrored.rounded.Subject
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.EmojiObjects
import androidx.compose.material.icons.rounded.EmojiSymbols
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.FormatAlignCenter
import androidx.compose.material.icons.rounded.FormatAlignLeft
import androidx.compose.material.icons.rounded.FormatAlignRight
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatColorText
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.FormatStrikethrough
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewModule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.data.model.BotIconOption
import com.example.ui.screens.botIconVector

internal data class ToolbarIconChoice(val id: String, val labelAr: String, val labelEn: String, val icon: ImageVector)

@Suppress("DEPRECATION") // Left and right alignment icons must match their explicit labels in RTL.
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
} + listOf(
    ToolbarIconChoice("format_bold", "عريض", "Bold", Icons.Rounded.FormatBold),
    ToolbarIconChoice("format_italic", "مائل", "Italic", Icons.Rounded.FormatItalic),
    ToolbarIconChoice("format_underlined", "تحته خط", "Underline", Icons.Rounded.FormatUnderlined),
    ToolbarIconChoice("format_strikethrough", "يتوسطه خط", "Strikethrough", Icons.Rounded.FormatStrikethrough),
    ToolbarIconChoice("format_color_text", "لون النص", "Text color", Icons.Rounded.FormatColorText),
    ToolbarIconChoice("format_size", "حجم النص", "Text size", Icons.Rounded.FormatSize),
    ToolbarIconChoice("align_left", "محاذاة لليسار", "Align left", Icons.Rounded.FormatAlignLeft),
    ToolbarIconChoice("align_center", "توسيط", "Align center", Icons.Rounded.FormatAlignCenter),
    ToolbarIconChoice("align_right", "محاذاة لليمين", "Align right", Icons.Rounded.FormatAlignRight),
    ToolbarIconChoice("bulleted_list", "قائمة نقطية", "Bulleted list", Icons.AutoMirrored.Rounded.FormatListBulleted),
    ToolbarIconChoice("numbered_list", "قائمة مرقمة", "Numbered list", Icons.Rounded.FormatListNumbered),
    ToolbarIconChoice("quote", "اقتباس", "Quote", Icons.Rounded.FormatQuote),
    ToolbarIconChoice("title", "عنوان", "Title", Icons.Rounded.Title),
    ToolbarIconChoice("notes", "ملاحظات", "Notes", Icons.AutoMirrored.Rounded.Notes),
    ToolbarIconChoice("subject", "موضوع", "Subject", Icons.AutoMirrored.Rounded.Subject),
    ToolbarIconChoice("short_text", "نص قصير", "Short text", Icons.AutoMirrored.Rounded.ShortText),
    ToolbarIconChoice("segment", "فقرات", "Paragraphs", Icons.AutoMirrored.Rounded.Segment),
    ToolbarIconChoice("article", "مقال", "Article", Icons.AutoMirrored.Rounded.Article),
    ToolbarIconChoice("description", "مستند", "Document", Icons.Rounded.Description),
    ToolbarIconChoice("note_add", "ملاحظة جديدة", "New note", Icons.AutoMirrored.Rounded.NoteAdd),
    ToolbarIconChoice("assignment", "مهام", "Tasks", Icons.AutoMirrored.Rounded.Assignment),
    ToolbarIconChoice("bookmark", "علامة مرجعية", "Bookmark", Icons.Rounded.Bookmark),
    ToolbarIconChoice("star", "نجمة", "Star", Icons.Rounded.Star),
    ToolbarIconChoice("favorite", "قلب", "Heart", Icons.Rounded.Favorite),
    ToolbarIconChoice("thumb_up", "إعجاب", "Like", Icons.Rounded.ThumbUp),
    ToolbarIconChoice("flag", "علم", "Flag", Icons.Rounded.Flag),
    ToolbarIconChoice("push_pin", "دبوس", "Pin", Icons.Rounded.PushPin),
    ToolbarIconChoice("link", "رابط", "Link", Icons.Rounded.Link),
    ToolbarIconChoice("link_off", "إزالة الرابط", "Unlink", Icons.Rounded.LinkOff),
    ToolbarIconChoice("share", "مشاركة", "Share", Icons.Rounded.Share),
    ToolbarIconChoice("send", "إرسال", "Send", Icons.AutoMirrored.Rounded.Send),
    ToolbarIconChoice("email", "بريد", "Email", Icons.Rounded.Email),
    ToolbarIconChoice("chat", "محادثة", "Chat", Icons.AutoMirrored.Rounded.Chat),
    ToolbarIconChoice("forum", "نقاش", "Discussion", Icons.Rounded.Forum),
    ToolbarIconChoice("alternate_email", "إشارة", "Mention", Icons.Rounded.AlternateEmail),
    ToolbarIconChoice("tag", "وسم", "Tag", Icons.Rounded.Tag),
    ToolbarIconChoice("numbers", "أرقام", "Numbers", Icons.Rounded.Numbers),
    ToolbarIconChoice("emoji_symbols", "رموز", "Symbols", Icons.Rounded.EmojiSymbols),
    ToolbarIconChoice("emoji_objects", "فكرة", "Idea", Icons.Rounded.EmojiObjects),
    ToolbarIconChoice("palette", "لوحة ألوان", "Palette", Icons.Rounded.Palette),
    ToolbarIconChoice("color_lens", "ألوان", "Colors", Icons.Rounded.ColorLens),
    ToolbarIconChoice("auto_awesome", "لمعان", "Sparkles", Icons.Rounded.AutoAwesome),
    ToolbarIconChoice("extension", "إضافة", "Extension", Icons.Rounded.Extension),
    ToolbarIconChoice("widgets", "أدوات", "Widgets", Icons.Rounded.Widgets),
    ToolbarIconChoice("dashboard", "لوحة تحكم", "Dashboard", Icons.Rounded.Dashboard),
    ToolbarIconChoice("apps", "تطبيقات", "Apps", Icons.Rounded.Apps),
    ToolbarIconChoice("view_module", "مربعات", "Tiles", Icons.Rounded.ViewModule),
    ToolbarIconChoice("view_list", "قائمة", "List", Icons.AutoMirrored.Rounded.ViewList),
    ToolbarIconChoice("menu", "قائمة رئيسية", "Menu", Icons.Rounded.Menu),
    ToolbarIconChoice("more_horiz", "المزيد", "More", Icons.Rounded.MoreHoriz)
)

internal fun toolbarIconFor(id: String?): ImageVector? = toolbarIconChoices.firstOrNull { it.id == id }?.icon
internal const val CUSTOMIZE_TOOLBAR_ICON_KEY = "control:customize"

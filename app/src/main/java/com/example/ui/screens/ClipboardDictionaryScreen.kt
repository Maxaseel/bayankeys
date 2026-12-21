package com.example.ui.screens

import com.example.ui.components.common.BayanSectionHeader
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Book
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import com.example.data.local.ClipboardEntity
import com.example.data.local.LearnedWordEntity
import com.example.data.model.KeyboardLanguage
import com.example.ui.AppStrings.pick
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun ClipboardDictionaryScreen(
    isAr: Boolean,
    clipboardItems: List<ClipboardEntity>,
    learnedWords: List<LearnedWordEntity>,
    onAddManualClip: (String, Boolean) -> Unit,
    onTogglePinClip: (ClipboardEntity) -> Unit,
    onSetShortcut: (Long, String) -> Unit = { _, _ -> },
    privacy: com.example.data.local.ClipboardPrivacy = com.example.data.local.ClipboardPrivacy(),
    onSavePrivacy: (Int, String) -> Unit = { _, _ -> },
    onDeleteClip: (Long) -> Unit,
    onMovePinnedClip: (ClipboardEntity, Int) -> Unit = { _, _ -> },
    onMovePinnedClipTo: (ClipboardEntity, Int) -> Unit = { _, _ -> },
    onClearUnpinned: () -> Unit,
    onAddCustomWord: (String, KeyboardLanguage) -> Unit,
    onDeleteLearnedWord: (String, String) -> Unit,
    onResetDictionary: () -> Unit,
    onOpenBackup: () -> Unit = {},
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    initialDialog: String? = null
) {
    val clipboard = LocalClipboardManager.current
    var dialog by remember(initialDialog) { mutableStateOf(initialDialog.orEmpty()) }
    var searchQuery by remember { mutableStateOf("") }
    var newClipText by remember { mutableStateOf("") }
    var newWordText by remember { mutableStateOf("") }
    var newWordLang by remember { mutableStateOf(KeyboardLanguage.ARABIC) }
    var editingShortcut by remember { mutableStateOf<ClipboardEntity?>(null) }
    var shortcutText by remember { mutableStateOf("") }

    editingShortcut?.let { clip ->
        val trimmed = shortcutText.trim()
        val valid = trimmed.isEmpty() || (trimmed.all { it.isLetterOrDigit() || Character.getType(it) == Character.NON_SPACING_MARK.toInt() } &&
            clipboardItems.none { it.id != clip.id && it.isPinned && it.shortcut == trimmed })
        AlertDialog(
            onDismissRequest = { editingShortcut = null },
            title = { Text(pick(isAr, "اختصار النص", "Text shortcut")) },
            text = {
                Column {
                    OutlinedTextField(value = shortcutText, onValueChange = { shortcutText = it }, singleLine = true,
                        label = { Text(pick(isAr, "الاختصار", "Shortcut")) }, isError = !valid)
                    Text(pick(isAr, "حروف وأرقام فقط. اتركه فارغاً لإزالة الاختصار.", "Letters and numbers only. Leave empty to remove."))
                    if (!valid) Text(pick(isAr, "الاختصار غير صالح أو مستخدم مسبقاً.", "Invalid or already used."), color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = { TextButton(enabled = valid, onClick = { onSetShortcut(clip.id, trimmed); editingShortcut = null }) { Text(pick(isAr, "حفظ", "Save")) } },
            dismissButton = { TextButton(onClick = { editingShortcut = null }) { Text(pick(isAr, "إلغاء", "Cancel")) } }
        )
    }

    if (dialog == "privacy") {
        var minutes by remember { mutableStateOf(privacy.retentionMinutes.toString()) }
        var packages by remember { mutableStateOf(privacy.excludedEditors.joinToString(", ")) }
        val validMinutes = minutes.toIntOrNull()?.takeIf { it in 0..10080 }
        AlertDialog(
            onDismissRequest = { dialog = "" },
            title = { Text(pick(isAr, "حماية الحافظة", "Clipboard privacy")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(minutes, { minutes = it }, singleLine = true,
                        label = { Text(pick(isAr, "مدة الاحتفاظ بالدقائق (0 للتعطيل)", "Keep for minutes (0 to disable)")) })
                    OutlinedTextField(packages, { packages = it },
                        label = { Text(pick(isAr, "معرّفات التطبيقات المستثناة", "Excluded app package names")) },
                        placeholder = { Text("com.example.app, com.example.other") })
                    Text(pick(isAr, "التنظيف يشمل السجل غير المثبت فقط. تُوقَف إضافة النصوص للسجل أثناء استخدام لوحة المفاتيح في التطبيقات المستثناة.",
                        "Only unpinned history expires. Clipboard capture is paused while using the keyboard in excluded apps."))
                }
            },
            confirmButton = { TextButton(enabled = validMinutes != null, onClick = {
                validMinutes?.let { onSavePrivacy(it, packages) }
                dialog = ""
            }) { Text(pick(isAr, "حفظ", "Save")) } },
            dismissButton = { TextButton(onClick = { dialog = "" }) { Text(pick(isAr, "إلغاء", "Cancel")) } }
        )
    }

    if (dialog == "search") {
        AlertDialog(
            onDismissRequest = { dialog = "" },
            title = { Text(pick(isAr, "فتح البحث", "Search")) },
            text = {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    placeholder = { Text(pick(isAr, "بحث في الحافظة...", "Search clipboard...")) },
                    singleLine = true
                )
            },
            confirmButton = { TextButton(onClick = { dialog = "" }) { Text(pick(isAr, "تم", "Done")) } },
            dismissButton = { TextButton(onClick = { searchQuery = ""; dialog = "" }) { Text(pick(isAr, "مسح", "Clear")) } }
        )
    }

    if (dialog == "addClip") {
        AlertDialog(
            onDismissRequest = { dialog = "" },
            title = { Text(pick(isAr, "إضافة نص ثابت", "Add a saved snippet")) },
            text = {
                OutlinedTextField(
                    value = newClipText,
                    onValueChange = { newClipText = it },
                    placeholder = { Text(pick(isAr, "أدخل النص...", "Enter text...")) }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newClipText.isNotBlank()) onAddManualClip(newClipText, true)
                    newClipText = ""
                    dialog = ""
                }) { Text(pick(isAr, "تثبيت", "Pin")) }
            },
            dismissButton = { TextButton(onClick = { dialog = "" }) { Text(pick(isAr, "إلغاء", "Cancel")) } }
        )
    }

    if (dialog == "dictionary") {
        AlertDialog(
            onDismissRequest = { dialog = "" },
            title = { Text(pick(isAr, "القاموس", "Dictionary")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newWordText,
                        onValueChange = { newWordText = it },
                        placeholder = { Text(pick(isAr, "أضف كلمة أو اسماً...", "Add a word or name...")) },
                        singleLine = true
                    )
                    Button(onClick = { dialog = ""; onOpenBackup() }, modifier = Modifier.fillMaxWidth()) {
                        Text(pick(isAr, "النسخ الاحتياطي والاستعادة", "Backup and restore"))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        KeyboardLanguage.entries.forEach { lang ->
                            FilterChip(
                                selected = newWordLang == lang,
                                onClick = { newWordLang = lang },
                                label = { Text(if (isAr) lang.labelAr else lang.labelEn) }
                            )
                        }
                    }
                    Button(onClick = {
                        if (newWordText.isNotBlank()) onAddCustomWord(newWordText, newWordLang)
                        newWordText = ""
                    }) { Icon(Icons.Rounded.Add, contentDescription = null); Text(pick(isAr, "إضافة كلمة", "Add word")) }
                    Text(
                        pick(
                            isAr,
                            "الكلمات التي يتعلمها التطبيق محفوظة داخليًا للاقتراحات ولا تُعرض هنا.",
                            "Words learned from typing are kept privately for suggestions and are not displayed here."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { dialog = "reset" }) { Text(pick(isAr, "مسح الذاكرة المتعلمة", "Clear learned memory")) }
                }
            },
            confirmButton = { TextButton(onClick = { dialog = "" }) { Text(pick(isAr, "إغلاق", "Close")) } }
        )
    }

    if (dialog == "reset") {
        AlertDialog(
            onDismissRequest = { dialog = "dictionary" },
            title = { Text(pick(isAr, "إعادة ضبط القاموس؟", "Reset dictionary?")) },
            text = { Text(pick(isAr, "سيتم مسح الكلمات المتعلمة.", "Learned words will be cleared.")) },
            confirmButton = {
                TextButton(onClick = { onResetDictionary(); dialog = "dictionary" }) {
                    Text(pick(isAr, "إعادة ضبط", "Reset"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { dialog = "dictionary" }) { Text(pick(isAr, "إلغاء", "Cancel")) } }
        )
    }

    val clips = clipboardItems.filter { searchQuery.isBlank() || it.text.contains(searchQuery, ignoreCase = true) }
    val current = clips.filterNot { it.isPinned }
    val pinned = clips.filter { it.isPinned }
    val allPinned = clipboardItems.filter { it.isPinned }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (isAr) {
                        ClipboardHeaderActions(
                            isAr = isAr,
                            showClear = clipboardItems.any { !it.isPinned },
                            onDictionary = { dialog = "dictionary" },
                            onSearch = { dialog = "search" },
                            onBackup = onOpenBackup,
                            onClear = onClearUnpinned
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(pick(isAr, "الحافظة", "Clipboard"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            IconButton(onClick = onBack) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = pick(isAr, "رجوع", "Back"))
                            }
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.Rounded.ArrowBack, contentDescription = pick(isAr, "رجوع", "Back"))
                            }
                            Text(pick(isAr, "الحافظة", "Clipboard"), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        ClipboardHeaderActions(
                            isAr = isAr,
                            showClear = clipboardItems.any { !it.isPinned },
                            onDictionary = { dialog = "dictionary" },
                            onSearch = { dialog = "search" },
                            onBackup = onOpenBackup,
                            onClear = onClearUnpinned
                        )
                    }
                }
            }
        }

        item {
            BayanSectionHeader(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                title = pick(isAr, "الحالي (${current.size})", "Current (${current.size})"),
                trailingContent = {
                    TextButton(onClick = { current.forEach(onTogglePinClip) }, enabled = current.isNotEmpty()) {
                        Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(pick(isAr, "تثبيت الكل", "Pin all"))
                    }
                }
            )
        }
        item {
            TextButton(onClick = { dialog = "privacy" }) { Text(pick(isAr, "حماية الحافظة", "Clipboard privacy")) }
        }
        item {
            if (current.isEmpty()) EmptyStateCard(pick(isAr, "لا توجد عناصر حالية.", "No current items."))
            else LazyRow(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(current, key = { "current_${it.id}" }) { clip ->
                    ClipCard(
                        clip = clip,
                        isAr = isAr,
                        pinned = false,
                        onPin = { onTogglePinClip(clip) },
                        onCopy = { clipboard.setText(AnnotatedString(clip.text)) },
                        onDelete = { onDeleteClip(clip.id) },
                        modifier = Modifier.width(210.dp).height(108.dp)
                    )
                }
            }
        }

        item {
            BayanSectionHeader(
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                title = pick(isAr, "المثبتة (${pinned.size})", "Pinned (${pinned.size})"),
                trailingContent = {
                    IconButton(onClick = { dialog = "addClip" }) {
                        Icon(Icons.Rounded.Add, contentDescription = pick(isAr, "إضافة نص ثابت", "Add snippet"))
                    }
                }
            )
        }
        if (pinned.isEmpty()) item { EmptyStateCard(pick(isAr, "لا توجد نصوص مثبتة.", "No pinned items.")) }
        else items(pinned, key = { "pinned_${it.id}" }) { clip ->
            val index = allPinned.indexOfFirst { it.id == clip.id }
            ClipCard(
                clip = clip,
                isAr = isAr,
                pinned = true,
                onPin = { onTogglePinClip(clip) },
                onCopy = { clipboard.setText(AnnotatedString(clip.text)) },
                onDelete = { onDeleteClip(clip.id) },
                onShortcut = { editingShortcut = clip; shortcutText = clip.shortcut },
                onMove = { direction -> onMovePinnedClip(clip, direction) },
                onMoveTo = { target -> onMovePinnedClipTo(clip, target) },
                startIndex = index,
                itemCount = allPinned.size,
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()
            )
        }
    }
}

@Composable
private fun ClipboardHeaderActions(
    isAr: Boolean,
    showClear: Boolean,
    onDictionary: () -> Unit,
    onSearch: () -> Unit,
    onBackup: () -> Unit,
    onClear: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onDictionary) {
            Icon(Icons.Rounded.Book, contentDescription = pick(isAr, "القاموس", "Dictionary"))
        }
        IconButton(onClick = onSearch) {
            Icon(Icons.Rounded.Search, contentDescription = pick(isAr, "فتح البحث", "Search"))
        }
        IconButton(onClick = onBackup) {
            Icon(Icons.Rounded.CloudUpload, contentDescription = pick(isAr, "النسخ الاحتياطي", "Backup"))
        }
        if (showClear) {
            IconButton(onClick = onClear) {
                Icon(Icons.Rounded.DeleteSweep, contentDescription = pick(isAr, "مسح السجل", "Clear history"), tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun ClipCard(
    clip: ClipboardEntity,
    isAr: Boolean,
    pinned: Boolean,
    onPin: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    onShortcut: () -> Unit = {},
    onMove: (Int) -> Unit = {},
    onMoveTo: (Int) -> Unit = {},
    startIndex: Int = -1,
    itemCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    var isDragging by remember(clip.id) { mutableStateOf(false) }
    var dragX by remember(clip.id) { mutableStateOf(0f) }
    var dragY by remember(clip.id) { mutableStateOf(0f) }
    var expanded by remember(clip.id) { mutableStateOf(false) }
    var measuredCardHeightPx by remember(clip.id) { mutableStateOf(0) }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = if (pinned) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
        border = BorderStroke(if (pinned) 1.5.dp else 1.dp, if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
        modifier = modifier
            .graphicsLayer {
                translationX = if (isDragging) dragX else 0f
                translationY = if (isDragging) dragY else 0f
                rotationZ = if (isDragging) (kotlin.math.sin((dragX + dragY) / 24f) * 3f).toFloat() else 0f
                shadowElevation = if (isDragging) 18.dp.toPx() else 0f
            }
            .onSizeChanged { measuredCardHeightPx = it.height }
            .pointerInput(pinned, clip.id, startIndex, itemCount, expanded) {
            if (pinned) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        isDragging = true
                        dragX = 0f
                        dragY = 0f
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        dragX += amount.x
                        dragY += amount.y
                    },
                    onDragEnd = {
                        val fallbackHeightPx = (if (expanded) 240f else 86f) * density
                        val cardStep = (measuredCardHeightPx.takeIf { it > 0 }?.toFloat() ?: fallbackHeightPx) + 14f * density
                        val verticalShift = (dragY / cardStep).roundToInt()
                        val target = (startIndex + verticalShift)
                            .coerceIn(0, (itemCount - 1).coerceAtLeast(0))
                        isDragging = false
                        dragX = 0f
                        dragY = 0f
                        if (itemCount > 0 && target != startIndex) onMoveTo(target)
                    },
                    onDragCancel = {
                        isDragging = false
                        dragX = 0f
                        dragY = 0f
                    }
                )
            }
        }
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            if (pinned && clip.shortcut.isNotEmpty()) {
                Text(pick(isAr, "الاختصار: ", "Shortcut: ") + clip.shortcut, style = MaterialTheme.typography.labelSmall)
            }
            Text(
                text = clip.text,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.5.sp, lineHeight = 17.sp),
                textAlign = TextAlign.Start,
                maxLines = if (pinned && expanded) Int.MAX_VALUE else 3,
                overflow = if (pinned && !expanded) TextOverflow.Ellipsis else TextOverflow.Clip,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (pinned && expanded) Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()) else Modifier)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                if (pinned && clip.text.length > 120) {
                    IconButton(onClick = { expanded = !expanded }, modifier = Modifier.size(34.dp)) {
                        Icon(
                            if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = pick(isAr, if (expanded) "طي النص" else "عرض النص كاملاً", if (expanded) "Collapse text" else "Expand text"),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = onPin, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.PushPin, contentDescription = pick(isAr, if (pinned) "إلغاء التثبيت" else "تثبيت", if (pinned) "Unpin" else "Pin"), tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                }
                if (pinned) {
                    TextButton(onClick = onShortcut) { Text(pick(isAr, "اختصار", "Shortcut")) }
                    IconButton(onClick = { onMove(-1) }, enabled = startIndex > 0, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Move up", modifier = Modifier.size(18.dp)) }
                    IconButton(onClick = { onMove(1) }, enabled = startIndex in 0 until itemCount - 1, modifier = Modifier.size(34.dp)) { Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Move down", modifier = Modifier.size(18.dp)) }
                }
                IconButton(onClick = onCopy, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = pick(isAr, "نسخ", "Copy"), modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = pick(isAr, "حذف", "Delete"), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(text: String) {
    Box(
        modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth().padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.BayanDao
import com.example.data.local.NoteEntity
import com.example.data.local.NoteFolderEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun NotesScreen(
    isAr: Boolean,
    dao: BayanDao,
    startNew: Boolean = false,
    topInsets: WindowInsets = WindowInsets.safeDrawing,
    onBack: () -> Unit
) {
    Box(Modifier.fillMaxSize().windowInsetsPadding(topInsets.only(WindowInsetsSides.Top))) {
        NotesScreenContent(isAr, dao, startNew, onBack)
    }
}

@Composable
private fun NotesScreenContent(isAr: Boolean, dao: BayanDao, startNew: Boolean, onBack: () -> Unit) {
    fun label(ar: String, en: String) = if (isAr) ar else en
    val loadedNotes by remember(dao) { dao.observeNotes() }.collectAsState<List<NoteEntity>, List<NoteEntity>?>(initial = null)
    val notes = loadedNotes.orEmpty()
    val folders by remember(dao) { dao.observeNoteFolders() }.collectAsState(initial = emptyList())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedFolder by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingId by rememberSaveable { mutableLongStateOf(if (startNew) 0L else -1L) }
    var newFolder by remember { mutableStateOf(false) }
    var movingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var deletingNote by remember { mutableStateOf<NoteEntity?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun copy(value: String) {
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText(label("ملاحظة", "Note"), value))
        Toast.makeText(context, label("تم النسخ", "Copied"), Toast.LENGTH_SHORT).show()
    }
    fun write(block: suspend () -> Unit, done: () -> Unit = {}) {
        if (busy) return
        busy = true
        scope.launch {
            try { block(); done() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { Toast.makeText(context, label("تعذر حفظ التغييرات", "Could not save changes"), Toast.LENGTH_LONG).show() }
            finally { busy = false }
        }
    }
    if (newFolder) {
        NoteFolderForm(isAr, dao, onDismiss = { newFolder = false }, onCreated = { id ->
            selectedFolder = id
            newFolder = false
        })
        return
    }
    deletingNote?.let { note ->
        AlertDialog(onDismissRequest = { deletingNote = null },
            title = { Text(label("حذف الملاحظة؟", "Delete note?")) },
            text = { Text(note.title) },
            confirmButton = { TextButton(enabled = !busy, onClick = { write({ dao.deleteNote(note.id) }) { deletingNote = null; if (editingId == note.id) editingId = -1 } }) { Text(label("حذف", "Delete")) } },
            dismissButton = { TextButton(onClick = { deletingNote = null }) { Text(label("إلغاء", "Cancel")) } })
    }
    movingNote?.let { note ->
        AlertDialog(onDismissRequest = { movingNote = null }, title = { Text(label("تغيير المجلد", "Move to folder")) },
            text = {
                Column(Modifier.heightIn(max = 350.dp).verticalScroll(rememberScrollState())) {
                    TextButton(onClick = { write({ dao.moveNote(note.id, null) }) { movingNote = null } }) { Text(label("بدون مجلد", "No folder")) }
                    folders.forEach { folder ->
                        TextButton(onClick = { write({ dao.moveNote(note.id, folder.id) }) { movingNote = null } }) { Text(folder.name) }
                    }
                }
            }, confirmButton = { TextButton(onClick = { movingNote = null }) { Text(label("إلغاء", "Cancel")) } })
    }
    if (editingId >= 0) {
        val note = notes.firstOrNull { it.id == editingId }
        if (editingId == 0L || note != null) {
            NoteEditor(isAr, note, folders, selectedFolder, dao, busy,
                onBack = { editingId = -1 }, onCopy = ::copy, onDelete = { if (note != null) deletingNote = note },
                onSave = { title, content, folderId, pinned ->
                    write({
                        if (note == null) dao.insertNote(NoteEntity(title = title, content = content, folderId = folderId, isPinned = pinned))
                        else check(dao.updateNote(note.copy(title = title, content = content, folderId = folderId, isPinned = pinned, updatedAt = System.currentTimeMillis())) == 1)
                    }) { editingId = -1 }
                })
        } else {
            BackHandler { editingId = -1 }
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (loadedNotes == null) CircularProgressIndicator()
                else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label("الملاحظة غير متاحة", "Note is unavailable"))
                    TextButton(onClick = { editingId = -1 }) { Text(label("رجوع", "Back")) }
                }
            }
        }
    } else {
        BackHandler(onBack = onBack)
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, label("رجوع", "Back")) }
                Text(label("ملاحظاتي", "Notes"), modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = { newFolder = true }, modifier = Modifier.testTag("note_add_folder")) { Icon(Icons.Outlined.CreateNewFolder, label("مجلد جديد", "New folder")) }
                IconButton(onClick = { editingId = 0L }, modifier = Modifier.testTag("note_add")) { Icon(Icons.Rounded.Add, label("ملاحظة جديدة", "New note")) }
            }
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                item { FilterChip(selected = selectedFolder == null, onClick = { selectedFolder = null }, label = { Text(label("الكل", "All")) }) }
                items(folders, key = { it.id }) { folder ->
                    FilterChip(selected = selectedFolder == folder.id, onClick = { selectedFolder = folder.id }, label = { Text(folder.name) })
                }
            }
            val visible = if (selectedFolder == null) notes else notes.filter { it.folderId == selectedFolder }
            if (visible.isEmpty()) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(label("لا توجد ملاحظات بعد", "No notes yet"), color = MaterialTheme.colorScheme.onSurfaceVariant) }
            else LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                items(visible, key = { it.id }) { note ->
                    var menu by remember { mutableStateOf(false) }
                    Surface(onClick = { editingId = note.id }, shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = Modifier.fillMaxWidth().testTag("note_${note.id}")) {
                        Column(Modifier.padding(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(note.title, Modifier.weight(1f), fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                if (note.isPinned) Icon(Icons.Rounded.PushPin, label("مثبتة", "Pinned"), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                IconButton(onClick = { copy(note.content) }) { Icon(Icons.Rounded.ContentCopy, label("نسخ الملاحظة", "Copy note")) }
                                Box {
                                    IconButton(onClick = { menu = true }, modifier = Modifier.testTag("note_menu_${note.id}")) { Icon(Icons.Rounded.MoreVert, label("خيارات الملاحظة", "Note options")) }
                                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                        DropdownMenuItem(text = { Text(label("تحرير", "Edit")) }, onClick = { menu = false; editingId = note.id })
                                        DropdownMenuItem(text = { Text(if (note.isPinned) label("إلغاء التثبيت", "Unpin") else label("تثبيت", "Pin")) }, onClick = { menu = false; write({ dao.setNotePinned(note.id, !note.isPinned) }) })
                                        DropdownMenuItem(text = { Text(label("نسخ", "Copy")) }, onClick = { menu = false; copy(note.content) })
                                        DropdownMenuItem(text = { Text(label("تغيير المجلد", "Move to folder")) }, onClick = { menu = false; movingNote = note })
                                        DropdownMenuItem(text = { Text(label("حذف", "Delete"), color = MaterialTheme.colorScheme.error) }, onClick = { menu = false; deletingNote = note })
                                    }
                                }
                            }
                            if (note.content.isNotBlank()) Text(note.content, maxLines = 2, overflow = TextOverflow.Ellipsis, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(note.updatedAt)), style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 6.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoteFolderForm(isAr: Boolean, dao: BayanDao, onDismiss: () -> Unit, onCreated: (Long) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    BackHandler(onBack = onDismiss)
    Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (isAr) "مجلد جديد" else "New folder", style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(name, { name = it; error = false }, label = { Text(if (isAr) "اسم المجلد" else "Folder name") }, singleLine = true, isError = error, modifier = Modifier.fillMaxWidth().testTag("note_folder_name"))
            if (error) Text(if (isAr) "الاسم مستخدم أو تعذر الحفظ" else "Name already used or could not be saved", color = MaterialTheme.colorScheme.error)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text(if (isAr) "إلغاء" else "Cancel") }
                TextButton(enabled = name.isNotBlank() && !busy, onClick = {
                    busy = true
                    scope.launch {
                        try { val id = dao.insertNoteFolder(NoteFolderEntity(name = name.trim())); if (id > 0) onCreated(id) else error = true }
                        catch (e: CancellationException) { throw e }
                        catch (_: Exception) { error = true }
                        finally { busy = false }
                    }
                }, modifier = Modifier.testTag("note_folder_save")) { Text(if (isAr) "إنشاء" else "Create") }
            }
        }
    }
}

@Composable
private fun NoteEditor(isAr: Boolean, note: NoteEntity?, folders: List<NoteFolderEntity>, defaultFolder: Long?, dao: BayanDao, busy: Boolean,
    onBack: () -> Unit, onCopy: (String) -> Unit, onDelete: () -> Unit,
    onSave: (String, String, Long?, Boolean) -> Unit) {
    fun label(ar: String, en: String) = if (isAr) ar else en
    var title by rememberSaveable(note?.id) { mutableStateOf(note?.title.orEmpty()) }
    var content by rememberSaveable(note?.id) { mutableStateOf(note?.content.orEmpty()) }
    var folderId by rememberSaveable(note?.id) { mutableStateOf(note?.folderId ?: if (note == null) defaultFolder else null) }
    var pinned by rememberSaveable(note?.id) { mutableStateOf(note?.isPinned ?: false) }
    var showFolder by remember { mutableStateOf(false) }
    var createFolder by remember { mutableStateOf(false) }
    var discard by remember { mutableStateOf(false) }
    val dirty = title != note?.title.orEmpty() || content != note?.content.orEmpty() || folderId != (note?.folderId ?: if (note == null) defaultFolder else null) || pinned != (note?.isPinned ?: false)
    fun requestBack() { if (dirty) discard = true else onBack() }
    BackHandler { requestBack() }
    if (discard) AlertDialog(onDismissRequest = { discard = false }, title = { Text(label("تجاهل التعديلات؟", "Discard changes?")) },
        confirmButton = { TextButton(onClick = onBack) { Text(label("تجاهل", "Discard")) } }, dismissButton = { TextButton(onClick = { discard = false }) { Text(label("متابعة التحرير", "Keep editing")) } })
    if (createFolder) {
        NoteFolderForm(isAr, dao, onDismiss = { createFolder = false }, onCreated = { folderId = it; createFolder = false })
        return
    }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = ::requestBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, label("رجوع", "Back")) }
            Text(label("الملاحظة", "Note"), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            IconButton(onClick = { pinned = !pinned }) { Icon(Icons.Rounded.PushPin, if (pinned) label("إلغاء التثبيت", "Unpin") else label("تثبيت", "Pin"), tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface) }
            IconButton(onClick = { onCopy(content) }, enabled = content.isNotEmpty()) { Icon(Icons.Rounded.ContentCopy, label("نسخ الملاحظة", "Copy note")) }
            if (note != null) IconButton(onClick = onDelete) { Icon(Icons.Rounded.DeleteOutline, label("حذف", "Delete")) }
            TextButton(enabled = title.isNotBlank() && !busy, onClick = { onSave(title.trim(), content, folderId, pinned) }, modifier = Modifier.testTag("note_save")) { Text(label("حفظ", "Save")) }
        }
        OutlinedTextField(title, { title = it }, modifier = Modifier.fillMaxWidth().testTag("note_title"), label = { Text(label("العنوان *", "Title *")) }, singleLine = true)
        Box {
            TextButton(onClick = { showFolder = true }, modifier = Modifier.testTag("note_choose_folder")) { Text(folders.firstOrNull { it.id == folderId }?.name ?: label("بدون مجلد", "No folder")) }
            DropdownMenu(expanded = showFolder, onDismissRequest = { showFolder = false }) {
                DropdownMenuItem(text = { Text(label("بدون مجلد", "No folder")) }, onClick = { folderId = null; showFolder = false })
                folders.forEach { folder -> DropdownMenuItem(text = { Text(folder.name) }, onClick = { folderId = folder.id; showFolder = false }) }
                DropdownMenuItem(text = { Text(label("مجلد جديد", "New folder")) }, onClick = { showFolder = false; createFolder = true })
            }
        }
        OutlinedTextField(content, { content = it }, modifier = Modifier.fillMaxWidth().weight(1f).padding(bottom = 12.dp).testTag("note_content"), label = { Text(label("الملاحظة", "Note")) })
    }
}

package com.masahati.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masahati.app.AppContainer
import com.masahati.app.data.local.AttachmentEntity
import com.masahati.app.data.local.NoteEntity
import com.masahati.app.data.repo.NoteDetail
import com.masahati.app.ui.components.Chip
import com.masahati.app.ui.components.ConfirmDialog
import com.masahati.app.ui.components.EmptyState
import com.masahati.app.ui.components.GhostButton
import com.masahati.app.ui.components.MasahatiCard
import com.masahati.app.ui.components.StatusChip
import com.masahati.app.ui.components.appViewModel
import com.masahati.app.ui.components.fmtDate
import com.masahati.app.ui.components.fmtDateTime
import com.masahati.app.ui.components.fmtSize
import com.masahati.app.ui.components.parseFormatted
import com.masahati.app.ui.components.smallShape
import com.masahati.app.ui.theme.MasahatiTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class NoteDetailViewModel(private val container: AppContainer, noteId: String) : ViewModel() {
    private val _detail = MutableStateFlow<NoteDetail?>(null)
    val detail: StateFlow<NoteDetail?> = _detail
    private val _note = MutableStateFlow<NoteEntity?>(null)
    val note: StateFlow<NoteEntity?> = _note

    init {
        viewModelScope.launch {
            container.notes.observeNote(noteId).collect { n ->
                _note.value = n
                if (n != null) _detail.value = container.notes.loadDetail(noteId)
            }
        }
        viewModelScope.launch { container.notes.markOpened(noteId) }
    }

    fun toggleTask(taskId: String, done: Boolean) =
        viewModelScope.launch { container.notes.toggleTask(taskId, done) }

    fun trash() = viewModelScope.launch { _note.value?.let { container.notes.trash(it.id) } }
    fun restore() = viewModelScope.launch { _note.value?.let { container.notes.restore(it.id) } }
    fun archive() = viewModelScope.launch { _note.value?.let { container.notes.archive(it.id) } }
    fun unarchive() = viewModelScope.launch { _note.value?.let { container.notes.unarchive(it.id) } }
    fun deleteForever() = viewModelScope.launch { _note.value?.let { container.notes.deleteForever(it.id) } }
}

@Composable
fun NoteDetailScreen(
    container: AppContainer,
    noteId: String,
    onEdit: () -> Unit,
    onOpenNote: (String) -> Unit,
    onBack: () -> Unit
) {
    val vm: NoteDetailViewModel = appViewModel { NoteDetailViewModel(container, noteId) }
    val detail by vm.detail.collectAsState()
    val note by vm.note.collectAsState()
    val c = MasahatiTheme.colors
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val n = note
    if (n == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("الملاحظة غير موجودة", color = c.muted)
        }
        return
    }
    val d = detail

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, "رجوع", tint = c.text)
                }
                Spacer(Modifier.weight(1f))
                if (!n.trashed) {
                    GhostButton("✎ تعديل", onClick = onEdit, icon = Icons.Filled.Edit)
                    Spacer(Modifier.width(8.dp))
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Filled.MoreVert, "خيارات", tint = c.text)
                    }
                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                        if (n.trashed) {
                            DropdownMenuItem(text = { Text("↩ استعادة") }, onClick = { vm.restore(); menuOpen = false })
                            DropdownMenuItem(text = { Text("✕ حذف نهائي", color = c.danger) }, onClick = { confirmDelete = true; menuOpen = false })
                        } else {
                            DropdownMenuItem(text = { Text("✎ تعديل") }, onClick = { onEdit(); menuOpen = false })
                            if (n.archived) {
                                DropdownMenuItem(text = { Text("↩ إلغاء الأرشفة") }, onClick = { vm.unarchive(); menuOpen = false })
                            } else {
                                DropdownMenuItem(text = { Text("▣ أرشفة") }, onClick = { vm.archive(); menuOpen = false })
                            }
                            DropdownMenuItem(text = { Text("♲ نقل إلى السلة", color = c.danger) }, onClick = { vm.trash(); menuOpen = false })
                        }
                    }
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Text(
                        n.title.ifBlank { "ملاحظة بدون عنوان" },
                        color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusChip(n.status)
                        if (n.category.isNotBlank()) Chip(n.category, color = c.primary, bg = c.primary.copy(alpha = 0.12f))
                        d?.folder?.let { Chip("▤ ${it.name}", color = Color(it.color)) }
                        if (n.reminderOn && n.reminderAt != null) {
                            Chip("⏰ ${fmtDateTime(n.reminderAt)}", color = c.warn, bg = c.warn.copy(alpha = 0.13f))
                        }
                        if (n.archived) Chip("▣ مؤرشفة")
                        if (n.trashed) Chip("♲ في السلة", color = c.warn, bg = c.warn.copy(alpha = 0.13f))
                    }
                    if (n.tags.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            n.tags.forEach { Chip("#$it", color = c.accent, bg = c.accent.copy(alpha = 0.11f)) }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    val body = parseFormatted(n.content.ifBlank { "لا نص في هذه الملاحظة." }, c.warn)
                    Text(
                        body,
                        color = c.text, fontSize = 15.sp, lineHeight = 24.sp,
                        modifier = Modifier.clickable {
                            // Mention tap: find first mention annotation and open it.
                            body.getStringAnnotations("mention", 0, body.length).firstOrNull()?.let { ann ->
                                val target = d?.links?.firstOrNull { it.title == ann.item }
                                if (target != null) onOpenNote(target.id)
                            }
                        }
                    )
                    Spacer(Modifier.height(12.dp))
                    Text("أُنشئت: ${fmtDate(n.createdAt)}", color = c.faint, fontSize = 11.5.sp)
                    Text("آخر تعديل: ${fmtDateTime(n.updatedAt)}", color = c.faint, fontSize = 11.5.sp)
                }
            }
        }

        if (d != null && d.tasks.isNotEmpty()) {
            item {
                MasahatiCard {
                    Column {
                        Text("☑ قائمة المهام", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        d.tasks.forEach { t ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = t.done,
                                    enabled = !n.trashed,
                                    onCheckedChange = { vm.toggleTask(t.id, it) },
                                    colors = CheckboxDefaults.colors(checkedColor = c.primary)
                                )
                                Text(
                                    t.text,
                                    color = if (t.done) c.faint else c.text,
                                    fontSize = 14.sp,
                                    textDecoration = if (t.done) TextDecoration.LineThrough else TextDecoration.None
                                )
                            }
                        }
                    }
                }
            }
        }

        if (d != null && d.images.isNotEmpty()) {
            item {
                MasahatiCard {
                    Column {
                        Text("🖼 الصور", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(d.images, key = { it.id }) { img ->
                                AttachmentImage(container = container, attachment = img)
                            }
                        }
                    }
                }
            }
        }

        if (d != null && d.files.isNotEmpty()) {
            item {
                MasahatiCard {
                    Column {
                        Text("⎘ الملفات والمرفقات", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        d.files.forEach { f ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                            ) {
                                Icon(Icons.Filled.AttachFile, null, tint = c.primary)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(f.fileName, color = c.text, fontSize = 13.5.sp, maxLines = 1)
                                    Text(fmtSize(f.sizeBytes), color = c.muted, fontSize = 11.5.sp)
                                }
                                GhostButton(
                                    "⬇ فتح",
                                    onClick = {
                                        val file = container.notes.attachmentFile(f)
                                        if (file.exists()) {
                                            val uri = FileProvider.getUriForFile(
                                                context, "${context.packageName}.fileprovider", file
                                            )
                                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                                setDataAndType(uri, f.mimeType.ifBlank { "*/*" })
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            try { context.startActivity(intent) } catch (e: Exception) { }
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (d != null && d.urls.isNotEmpty()) {
            item {
                MasahatiCard {
                    Column {
                        Text("🔗 الروابط", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        d.urls.forEach { u ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                                Icon(Icons.Filled.Link, null, tint = c.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    u.url,
                                    color = c.accent, fontSize = 13.sp, maxLines = 1,
                                    modifier = Modifier.clickable {
                                        try {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(u.url)))
                                        } catch (e: Exception) { }
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (d != null && d.links.isNotEmpty()) {
            item {
                MasahatiCard {
                    Column {
                        Text("⇄ الملاحظات المرتبطة", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            d.links.forEach { l ->
                                Chip(
                                    l.title, color = c.primary, bg = c.primary.copy(alpha = 0.12f),
                                    onClick = { onOpenNote(l.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "حذف نهائي",
            body = "سيتم حذف «${n.title}» نهائياً ولا يمكن التراجع عن هذه الخطوة.",
            confirmText = "حذف نهائي",
            danger = true,
            onConfirm = { vm.deleteForever(); confirmDelete = false; onBack() },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun AttachmentImage(container: AppContainer, attachment: AttachmentEntity) {
    val c = MasahatiTheme.colors
    var bitmap by remember { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(attachment.id) {
        val file = container.notes.attachmentFile(attachment)
        bitmap = withContext(Dispatchers.IO) {
            decodeSampled(file)
        }
    }
    val bmp = bitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = attachment.fileName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 140.dp, height = 100.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.dp, c.line, RoundedCornerShape(12.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(width = 140.dp, height = 100.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(c.surface2),
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Filled.Image, null, tint = c.muted) }
    }
}

private fun decodeSampled(file: File): androidx.compose.ui.graphics.ImageBitmap? {
    if (!file.exists()) return null
    val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
    android.graphics.BitmapFactory.decodeFile(file.absolutePath, opts)
    var sample = 1
    while (opts.outWidth / sample > 560 || opts.outHeight / sample > 400) sample *= 2
    val opts2 = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
    val bmp = android.graphics.BitmapFactory.decodeFile(file.absolutePath, opts2) ?: return null
    return bmp.asImageBitmap()
}

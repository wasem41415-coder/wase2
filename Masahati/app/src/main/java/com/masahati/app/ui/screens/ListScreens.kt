package com.masahati.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masahati.app.AppContainer
import com.masahati.app.data.local.NoteEntity
import com.masahati.app.ui.components.ConfirmDialog
import com.masahati.app.ui.components.EmptyState
import com.masahati.app.ui.components.GhostButton
import com.masahati.app.ui.components.MasahatiCard
import com.masahati.app.ui.components.NoteCard
import com.masahati.app.ui.components.appViewModel
import com.masahati.app.ui.components.relTime
import com.masahati.app.ui.theme.MasahatiTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@Composable
private fun noteCardFor(
    note: NoteEntity,
    folderName: String?,
    folderColor: Color?,
    onOpenNote: (String) -> Unit,
    actions: @Composable (NoteEntity) -> Unit = {}
) {
    NoteCard(
        note = note,
        folderName = folderName,
        folderColor = folderColor,
        taskDone = 0, taskTotal = 0, attachmentCount = 0, linkCount = 0,
        onClick = { onOpenNote(note.id) }
    )
    actions(note)
}

// ---------- Recent ----------

class RecentViewModel(private val container: AppContainer) : ViewModel() {
    val recent = container.notes.observeRecent()
    suspend fun resolve(id: String) = container.notes.getNote(id)
}

@Composable
fun RecentScreen(container: AppContainer, onOpenNote: (String) -> Unit) {
    val vm: RecentViewModel = appViewModel { RecentViewModel(container) }
    val recent by vm.recent.collectAsState(initial = emptyList())
    val c = MasahatiTheme.colors

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }
        if (recent.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.History,
                    title = "لا يوجد سجل فتح بعد",
                    hint = "افتح أي ملاحظة وستظهر هنا في الأعلى."
                )
            }
        }
        items(recent, key = { it.noteId }) { r ->
            androidx.compose.runtime.LaunchedEffect(r.noteId) { }
            RecentRow(container = container, noteId = r.noteId, at = r.at, onOpenNote = onOpenNote)
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun RecentRow(container: AppContainer, noteId: String, at: Long, onOpenNote: (String) -> Unit) {
    val note by container.notes.observeNote(noteId).collectAsState(initial = null)
    val c = MasahatiTheme.colors
    val n = note
    if (n == null || n.trashed) return
    MasahatiCard(onClick = { onOpenNote(n.id) }) {
        androidx.compose.foundation.layout.Column {
            Text(n.title.ifBlank { "ملاحظة بدون عنوان" }, color = c.text, fontSize = 14.5.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text("فُتحت ${relTime(at)}", color = c.muted, fontSize = 12.sp)
        }
    }
}

// ---------- Archive ----------

class ArchiveViewModel(private val container: AppContainer) : ViewModel() {
    val archived = container.notes.observeArchived()
    fun unarchive(id: String) = viewModelScope.launch { container.notes.unarchive(id) }
    fun trash(id: String) = viewModelScope.launch { container.notes.trash(id) }
}

@Composable
fun ArchiveScreen(container: AppContainer, onOpenNote: (String) -> Unit) {
    val vm: ArchiveViewModel = appViewModel { ArchiveViewModel(container) }
    val notes by vm.archived.collectAsState(initial = emptyList())
    val c = MasahatiTheme.colors

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }
        if (notes.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Archive,
                    title = "الأرشيف فارغ",
                    hint = "الملاحظات المؤرشفة تظهر هنا ويمكن استعادتها في أي وقت."
                )
            }
        }
        items(notes, key = { it.id }) { note ->
            noteCardFor(note, null, null, onOpenNote) {
                androidx.compose.foundation.layout.Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    GhostButton("↩ إلغاء الأرشفة", onClick = { vm.unarchive(note.id) })
                    GhostButton("♲ نقل إلى السلة", onClick = { vm.trash(note.id) }, danger = true)
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

// ---------- Trash ----------

class TrashViewModel(private val container: AppContainer) : ViewModel() {
    val trashed = container.notes.observeTrashed()
    fun restore(id: String) = viewModelScope.launch { container.notes.restore(id) }
    fun deleteForever(id: String) = viewModelScope.launch { container.notes.deleteForever(id) }
    fun emptyTrash() = viewModelScope.launch { container.notes.emptyTrash() }
}

@Composable
fun TrashScreen(container: AppContainer, onOpenNote: (String) -> Unit) {
    val vm: TrashViewModel = appViewModel { TrashViewModel(container) }
    val notes by vm.trashed.collectAsState(initial = emptyList())
    val c = MasahatiTheme.colors
    var confirmEmpty by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf<NoteEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Text("سلة المحذوفات", color = c.text, fontSize = 17.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                GhostButton("إفراغ السلة", onClick = { confirmEmpty = true }, danger = true)
            }
        }
        item {
            MasahatiCard {
                Text(
                    "♲ العناصر هنا قابلة للاستعادة، وتُحذف نهائياً عند إفراغ السلة.",
                    color = c.muted, fontSize = 12.5.sp
                )
            }
        }
        if (notes.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Delete,
                    title = "السلة فارغة",
                    hint = "الملاحظات المحذوفة تظهر هنا قبل الحذف النهائي."
                )
            }
        }
        items(notes, key = { it.id }) { note ->
            noteCardFor(note, null, null, onOpenNote) {
                androidx.compose.foundation.layout.Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    GhostButton("↩ استعادة", onClick = { vm.restore(note.id) })
                    GhostButton("✕ حذف نهائي", onClick = { confirmDelete = note }, danger = true)
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    if (confirmEmpty) {
        ConfirmDialog(
            title = "إفراغ السلة",
            body = "سيتم حذف ${notes.size} ملاحظة نهائياً. لا يمكن التراجع.",
            confirmText = "إفراغ السلة",
            danger = true,
            onConfirm = { vm.emptyTrash(); confirmEmpty = false },
            onDismiss = { confirmEmpty = false }
        )
    }
    confirmDelete?.let { n ->
        ConfirmDialog(
            title = "حذف نهائي",
            body = "سيتم حذف «${n.title}» نهائياً ولا يمكن التراجع عن هذه الخطوة.",
            confirmText = "حذف نهائي",
            danger = true,
            onConfirm = { vm.deleteForever(n.id); confirmDelete = null },
            onDismiss = { confirmDelete = null }
        )
    }
}

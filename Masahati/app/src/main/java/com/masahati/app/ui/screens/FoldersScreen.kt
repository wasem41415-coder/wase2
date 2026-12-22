package com.masahati.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masahati.app.AppContainer
import com.masahati.app.data.local.FolderEntity
import com.masahati.app.data.local.NoteEntity
import com.masahati.app.ui.components.ConfirmDialog
import com.masahati.app.ui.components.EmptyState
import com.masahati.app.ui.components.GhostButton
import com.masahati.app.ui.components.MasahatiCard
import com.masahati.app.ui.components.NoteCard
import com.masahati.app.ui.components.PrimaryButton
import com.masahati.app.ui.components.appViewModel
import com.masahati.app.ui.theme.MasahatiTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class FoldersUiState(
    val folders: List<FolderEntity> = emptyList(),
    val counts: Map<String, Int> = emptyMap()
)

class FoldersViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(FoldersUiState())
    val state: StateFlow<FoldersUiState> = _state

    init {
        viewModelScope.launch {
            combine(container.folders.observeAll(), container.notes.observeActive()) { folders, notes ->
                val counts = folders.associate { f -> f.id to notes.count { it.folderId == f.id } }
                FoldersUiState(folders, counts)
            }.collect { _state.value = it }
        }
    }

    fun create(name: String, color: Long) =
        viewModelScope.launch { container.folders.create(name, color) }

    fun rename(id: String, name: String) =
        viewModelScope.launch { container.folders.rename(id, name) }

    fun delete(id: String) = viewModelScope.launch { container.folders.delete(id) }
}

private val FOLDER_COLORS = listOf(
    0xFFC05621L, 0xFF8B5CF6L, 0xFF0EA5E9L, 0xFF2DD4BFL, 0xFFD4AF37L,
    0xFFB84746L, 0xFF2F6D5FL, 0xFF7652A6L, 0xFF0284C7L, 0xFFC2410CL
)

@Composable
fun FoldersScreen(container: AppContainer, onOpenFolder: (String) -> Unit) {
    val vm: FoldersViewModel = appViewModel { FoldersViewModel(container) }
    val state by vm.state.collectAsState()
    val c = MasahatiTheme.colors
    var showCreate by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FolderEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<FolderEntity?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("المجلدات", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                PrimaryButton("＋ مجلد جديد", onClick = { showCreate = true }, icon = Icons.Filled.Add)
            }
        }
        if (state.folders.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Folder,
                    title = "لا توجد مجلدات",
                    hint = "أنشئ مجلدًا لتنظيم ملاحظاتك حسب المشاريع أو المواضيع.",
                    action = { GhostButton("＋ مجلد جديد", { showCreate = true }) }
                )
            }
        }
        items(state.folders, key = { it.id }) { folder ->
            val color = Color(folder.color)
            MasahatiCard(onClick = { onOpenFolder(folder.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(color.copy(alpha = 0.16f))
                            .border(1.dp, color.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Folder, null, tint = color, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(folder.name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("${state.counts[folder.id] ?: 0} ملاحظة", color = c.muted, fontSize = 12.sp)
                    }
                    IconButton(onClick = { renameTarget = folder }) {
                        Icon(Icons.Filled.Edit, "إعادة تسمية", tint = c.muted)
                    }
                    IconButton(onClick = { deleteTarget = folder }) {
                        Icon(Icons.Filled.Delete, "حذف", tint = c.danger)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    if (showCreate) {
        FolderDialog(
            title = "مجلد جديد",
            onDismiss = { showCreate = false },
            onConfirm = { name, color -> vm.create(name, color); showCreate = false }
        )
    }
    renameTarget?.let { f ->
        FolderDialog(
            title = "إعادة تسمية المجلد",
            initial = f.name,
            onDismiss = { renameTarget = null },
            onConfirm = { name, _ -> vm.rename(f.id, name); renameTarget = null }
        )
    }
    deleteTarget?.let { f ->
        ConfirmDialog(
            title = "حذف المجلد",
            body = "سيتم حذف مجلد «${f.name}» وستبقى الملاحظات داخله دون مجلد.",
            confirmText = "حذف",
            danger = true,
            onConfirm = { vm.delete(f.id); deleteTarget = null },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun FolderDialog(
    title: String,
    initial: String = "",
    onDismiss: () -> Unit,
    onConfirm: (String, Long) -> Unit
) {
    val c = MasahatiTheme.colors
    var name by remember { mutableStateOf(initial) }
    var color by remember { mutableStateOf(FOLDER_COLORS[0]) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = c.text, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("اسم المجلد") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                Text("لون المجلد", color = c.muted, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FOLDER_COLORS.forEach { col ->
                        androidx.compose.foundation.clickable(
                            onClick = { color = col },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(col))
                                    .border(if (color == col) 2.dp else 0.dp, c.text, CircleShape)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { if (name.isNotBlank()) onConfirm(name.trim(), color) }) {
                Text("حفظ", color = c.primary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء", color = c.muted) }
        },
        containerColor = c.surface
    )
}

// ---------- Folder detail ----------

class FolderDetailViewModel(private val container: AppContainer, folderId: String) : ViewModel() {
    val notes = container.notes.observeByFolder(folderId)
    val folder = kotlinx.coroutines.flow.MutableStateFlow<FolderEntity?>(null)

    init {
        viewModelScope.launch { folder.value = container.folders.getById(folderId) }
    }
}

@Composable
fun FolderDetailScreen(
    container: AppContainer,
    folderId: String,
    onOpenNote: (String) -> Unit,
    onBack: () -> Unit
) {
    val vm: FolderDetailViewModel = appViewModel { FolderDetailViewModel(container, folderId) }
    val notes by vm.notes.collectAsState(initial = emptyList())
    val folder by vm.folder.collectAsState()
    val c = MasahatiTheme.colors

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, "رجوع", tint = c.text)
                }
                Text(folder?.name ?: "مجلد", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(8.dp))
                Text("${notes.size}", color = c.primary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (notes.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Folder,
                    title = "لا توجد ملاحظات في هذا المجلد",
                    hint = "اختر هذا المجلد عند إنشاء ملاحظة جديدة."
                )
            }
        }
        items(notes, key = { it.id }) { note: NoteEntity ->
            NoteCard(
                note = note,
                folderName = folder?.name,
                folderColor = folder?.let { Color(it.color) },
                taskDone = 0, taskTotal = 0, attachmentCount = 0, linkCount = 0,
                onClick = { onOpenNote(note.id) }
            )
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

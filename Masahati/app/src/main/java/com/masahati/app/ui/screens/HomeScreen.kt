package com.masahati.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masahati.app.AppContainer
import com.masahati.app.data.local.FolderEntity
import com.masahati.app.data.local.NoteEntity
import com.masahati.app.data.local.RecentEntity
import com.masahati.app.data.prefs.AppPrefs
import com.masahati.app.ui.components.EmptyState
import com.masahati.app.ui.components.GhostButton
import com.masahati.app.ui.components.HeroCard
import com.masahati.app.ui.components.MasahatiCard
import com.masahati.app.ui.components.NoteCard
import com.masahati.app.ui.components.SectionTitle
import com.masahati.app.ui.components.appViewModel
import com.masahati.app.ui.components.smallShape
import com.masahati.app.ui.theme.MasahatiTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class HomeUiState(
    val notes: List<NoteEntity> = emptyList(),
    val folders: List<FolderEntity> = emptyList(),
    val recent: List<Pair<NoteEntity, Long>> = emptyList(),
    val taskCounts: Map<String, Pair<Int, Int>> = emptyMap(),
    val attCounts: Map<String, Int> = emptyMap(),
    val linkCounts: Map<String, Int> = emptyMap(),
    val prefs: AppPrefs = AppPrefs()
)

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state

    init {
        viewModelScope.launch {
            combine(
                container.notes.observeActive(),
                container.folders.observeAll(),
                container.notes.observeRecent(),
                container.prefs.prefs
            ) { notes, folders, recent, prefs ->
                val recentPairs = recent.mapNotNull { r ->
                    val n = notes.firstOrNull { it.id == r.noteId } ?: container.notes.getNote(r.noteId)?.takeIf { !it.trashed }
                    n?.let { it to r.at }
                }.take(6)
                val taskCounts = mutableMapOf<String, Pair<Int, Int>>()
                val attCounts = mutableMapOf<String, Int>()
                val linkCounts = mutableMapOf<String, Int>()
                notes.forEach { n ->
                    val d = container.notes.loadDetail(n.id)
                    if (d != null) {
                        taskCounts[n.id] = d.tasks.count { it.done } to d.tasks.size
                        attCounts[n.id] = d.images.size + d.files.size
                        linkCounts[n.id] = d.linkedIds.size
                    }
                }
                HomeUiState(notes, folders, recentPairs, taskCounts, attCounts, linkCounts, prefs)
            }.collect { _state.value = it }
        }
    }

    fun setSort(s: String) = viewModelScope.launch { container.prefs.setSort(s) }
    fun setGroup(g: String) = viewModelScope.launch { container.prefs.setGroup(g) }
}

fun sortNotes(notes: List<NoteEntity>, sort: String): List<NoteEntity> = when (sort) {
    "oldest" -> notes.sortedBy { it.createdAt }
    "name" -> notes.sortedBy { it.title }
    "updated" -> notes.sortedByDescending { it.updatedAt }
    else -> notes.sortedByDescending { it.createdAt }
}

data class NoteGroup(val name: String, val color: Color?, val items: List<NoteEntity>)

fun groupNotes(
    notes: List<NoteEntity>, group: String,
    folders: List<FolderEntity>, categories: List<String>, tags: List<String>
): List<NoteGroup> {
    return when (group) {
        "folder" -> {
            val out = folders.mapNotNull { f ->
                val items = notes.filter { it.folderId == f.id }
                if (items.isNotEmpty()) NoteGroup(f.name, Color(f.color), items) else null
            }.toMutableList()
            val no = notes.filter { n -> folders.none { it.id == n.folderId } }
            if (no.isNotEmpty()) out.add(NoteGroup("بدون مجلد", null, no))
            out
        }
        "category" -> {
            val out = categories.mapNotNull { cat ->
                val items = notes.filter { it.category == cat }
                if (items.isNotEmpty()) NoteGroup(cat, null, items) else null
            }.toMutableList()
            val no = notes.filter { it.category !in categories }
            if (no.isNotEmpty()) out.add(NoteGroup("بدون تصنيف", null, no))
            out
        }
        "tags" -> {
            val out = tags.mapNotNull { t ->
                val items = notes.filter { t in it.tags }
                if (items.isNotEmpty()) NoteGroup("#$t", null, items) else null
            }.toMutableList()
            val no = notes.filter { it.tags.isEmpty() }
            if (no.isNotEmpty()) out.add(NoteGroup("بدون وسوم", null, no))
            out
        }
        "status" -> com.masahati.app.data.local.NoteStatus.ALL.mapNotNull { s ->
            val items = notes.filter { it.status == s }
            if (items.isNotEmpty()) NoteGroup(s, null, items) else null
        }
        else -> emptyList()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    container: AppContainer,
    onOpenNote: (String) -> Unit,
    onNewNote: () -> Unit,
    onSearch: () -> Unit,
    onRandom: (String) -> Unit,
    onRecentAll: () -> Unit
) {
    val vm: HomeViewModel = appViewModel { HomeViewModel(container) }
    val state by vm.state.collectAsState()
    val c = MasahatiTheme.colors
    var sortOpen by remember { mutableStateOf(false) }
    var page by remember { mutableStateOf(1) }
    val pageSize = 6

    val sorted = remember(state.notes, state.prefs.sort) { sortNotes(state.notes, state.prefs.sort) }
    val folderById = remember(state.folders) { state.folders.associateBy { it.id } }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            HeroCard(
                notesCount = state.notes.size,
                foldersCount = state.folders.size,
                onNew = onNewNote,
                onSearch = onSearch,
                onRandom = {
                    val n = state.notes.randomOrNull()
                    if (n != null) onRandom(n.id)
                }
            )
        }

        item {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                SectionTitle("ملاحظاتي", state.notes.size)
                Spacer(Modifier.weight(1f))
                GhostButton(
                    text = if (sortOpen) "إخفاء" else "فرز وتنظيم",
                    onClick = { sortOpen = !sortOpen },
                    icon = Icons.Filled.ArrowDropDown
                )
            }
        }

        if (sortOpen) {
            item {
                MasahatiCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SortDropdown(
                            label = "الفرز بحسب",
                            options = listOf("newest" to "الأحدث", "oldest" to "الأقدم", "name" to "الاسم", "updated" to "آخر تعديل"),
                            selected = state.prefs.sort,
                            onPick = { vm.setSort(it) }
                        )
                        SortDropdown(
                            label = "التنظيم بحسب",
                            options = listOf("none" to "بدون تنظيم", "folder" to "المجلدات", "category" to "التصنيفات", "tags" to "الوسوم", "status" to "الحالة"),
                            selected = state.prefs.group,
                            onPick = { vm.setGroup(it) }
                        )
                    }
                }
            }
        }

        if (state.notes.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Edit,
                    title = "لا توجد ملاحظات بعد",
                    hint = "ابدأ بأول فكرة — كل شيء يُحفظ محلياً على جهازك.",
                    action = { GhostButton("＋ إضافة ملاحظة", onNewNote) }
                )
            }
        } else if (state.prefs.group == "none") {
            val pages = maxOf(1, (sorted.size + pageSize - 1) / pageSize)
            val safePage = page.coerceIn(1, pages)
            val slice = sorted.drop((safePage - 1) * pageSize).take(pageSize)
            items(slice, key = { it.id }) { note ->
                val f = note.folderId?.let { folderById[it] }
                val tc = state.taskCounts[note.id] ?: (0 to 0)
                NoteCard(
                    note = note,
                    folderName = f?.name,
                    folderColor = f?.let { Color(it.color) },
                    taskDone = tc.first, taskTotal = tc.second,
                    attachmentCount = state.attCounts[note.id] ?: 0,
                    linkCount = state.linkCounts[note.id] ?: 0,
                    onClick = { onOpenNote(note.id) }
                )
            }
            if (pages > 1) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                    ) {
                        GhostButton("→ السابق", onClick = { page = maxOf(1, safePage - 1) })
                        Text("صفحة $safePage من $pages", color = c.muted, fontSize = 12.5.sp)
                        GhostButton("التالي ←", onClick = { page = minOf(pages, safePage + 1) })
                    }
                }
            }
        } else {
            // Grouped view (categories/tags loaded lazily via taxonomy flows inside groupNotes callers).
            val groups = run {
                // Categories/tags for grouping are read from notes themselves to avoid extra flows here.
                val cats = sorted.map { it.category }.filter { it.isNotBlank() }.distinct()
                val tags = sorted.flatMap { it.tags }.distinct()
                groupNotes(sorted, state.prefs.group, state.folders, cats, tags)
            }
            groups.forEach { g ->
                item {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        Text(g.name, color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Text("${g.items.size}", color = c.primary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                items(g.items, key = { it.id }) { note ->
                    val f = note.folderId?.let { folderById[it] }
                    val tc = state.taskCounts[note.id] ?: (0 to 0)
                    NoteCard(
                        note = note,
                        folderName = f?.name,
                        folderColor = f?.let { Color(it.color) },
                        taskDone = tc.first, taskTotal = tc.second,
                        attachmentCount = state.attCounts[note.id] ?: 0,
                        linkCount = state.linkCounts[note.id] ?: 0,
                        onClick = { onOpenNote(note.id) }
                    )
                }
            }
        }

        item {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                SectionTitle("آخر ما فتحته")
                Spacer(Modifier.weight(1f))
                GhostButton("عرض الكل", onRecentAll)
            }
        }
        if (state.recent.isEmpty()) {
            item { Text("لا توجد ملاحظات مفتوحة بعد.", color = c.faint, fontSize = 13.sp) }
        } else {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(state.recent, key = { it.first.id }) { (note, at) ->
                        MasahatiCard(onClick = { onOpenNote(note.id) }) {
                            Column {
                                Text(note.title, color = c.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                Spacer(Modifier.height(4.dp))
                                Text("فُتحت ${com.masahati.app.ui.components.relTime(at)}", color = c.muted, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SortDropdown(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onPick: (String) -> Unit
) {
    val c = MasahatiTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selected }?.second ?: ""
    Column {
        Text(label, color = c.muted, fontSize = 12.sp)
        Spacer(Modifier.height(4.dp))
        ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
            TextField(
                value = selectedLabel,
                onValueChange = {},
                readOnly = true,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                modifier = Modifier.fillMaxWidth().menuAnchor(),
                shape = smallShape(),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = c.surface2, unfocusedContainerColor = c.surface2,
                    focusedIndicatorColor = c.primary, unfocusedIndicatorColor = c.line,
                    focusedTextColor = c.text, unfocusedTextColor = c.text
                )
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { (key, labelText) ->
                    DropdownMenuItem(
                        text = { Text(labelText) },
                        onClick = { onPick(key); expanded = false }
                    )
                }
            }
        }
    }
}

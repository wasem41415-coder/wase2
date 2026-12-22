package com.masahati.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masahati.app.AppContainer
import com.masahati.app.data.local.FolderEntity
import com.masahati.app.data.local.NoteEntity
import com.masahati.app.data.local.NoteStatus
import com.masahati.app.ui.components.Chip
import com.masahati.app.ui.components.EmptyState
import com.masahati.app.ui.components.MasahatiCard
import com.masahati.app.ui.components.NoteCard
import com.masahati.app.ui.components.appViewModel
import com.masahati.app.ui.components.smallShape
import com.masahati.app.ui.theme.MasahatiTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class SearchUiState(
    val results: List<NoteEntity> = emptyList(),
    val folders: List<FolderEntity> = emptyList(),
    val categories: List<String> = emptyList(),
    val tags: List<String> = emptyList()
)

class SearchViewModel(private val container: AppContainer) : ViewModel() {
    private val _query = MutableStateFlow("")
    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state

    init {
        viewModelScope.launch {
            combine(
                _query,
                container.folders.observeAll(),
                container.taxonomy.observeCategories(),
                container.taxonomy.observeTags()
            ) { q, folders, cats, tags ->
                val results = if (q.isBlank()) emptyList()
                else container.notes.search(q).let { flow ->
                    // Collect first emission (search is a Flow query).
                    kotlinx.coroutines.flow.first(flow)
                }
                SearchUiState(results, folders, cats.map { it.name }, tags.map { it.name })
            }.collect { _state.value = it }
        }
    }

    fun setQuery(q: String) { _query.value = q }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(container: AppContainer, onOpenNote: (String) -> Unit) {
    val vm: SearchViewModel = appViewModel { SearchViewModel(container) }
    val state by vm.state.collectAsState()
    val c = MasahatiTheme.colors
    var query by remember { mutableStateOf("") }
    var folderFilter by remember { mutableStateOf<String?>(null) }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var tagFilter by remember { mutableStateOf<String?>(null) }
    var statusFilter by remember { mutableStateOf<String?>(null) }

    val folderById = remember(state.folders) { state.folders.associateBy { it.id } }
    val filtered = remember(state.results, folderFilter, categoryFilter, tagFilter, statusFilter) {
        state.results.filter { n ->
            (folderFilter == null || n.folderId == folderFilter) &&
                (categoryFilter == null || n.category == categoryFilter) &&
                (tagFilter == null || tagFilter in n.tags) &&
                (statusFilter == null || n.status == statusFilter)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            TextField(
                value = query,
                onValueChange = { query = it; vm.setQuery(it) },
                placeholder = { Text("ابحث في العناوين والنصوص والوسوم…") },
                leadingIcon = { Icon(Icons.Filled.Search, null, tint = c.muted) },
                singleLine = true,
                shape = smallShape(),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = c.surface, unfocusedContainerColor = c.surface,
                    focusedIndicatorColor = c.primary, unfocusedIndicatorColor = c.line,
                    focusedTextColor = c.text, unfocusedTextColor = c.text
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterDropdown(
                    label = "المجلد",
                    options = listOf(null to "الكل") + state.folders.map { it.id to it.name },
                    selected = folderFilter,
                    onPick = { folderFilter = it }
                )
                FilterDropdown(
                    label = "التصنيف",
                    options = listOf(null to "الكل") + state.categories.map { it to it },
                    selected = categoryFilter,
                    onPick = { categoryFilter = it }
                )
                FilterDropdown(
                    label = "الوسم",
                    options = listOf(null to "الكل") + state.tags.map { it to "#$it" },
                    selected = tagFilter,
                    onPick = { tagFilter = it }
                )
                FilterDropdown(
                    label = "الحالة",
                    options = listOf(null to "الكل") + NoteStatus.ALL.map { it to it },
                    selected = statusFilter,
                    onPick = { statusFilter = it }
                )
            }
        }

        if (query.isNotBlank()) {
            item {
                Text(
                    if (filtered.isEmpty()) "لا توجد نتائج مطابقة."
                    else "تم العثور على ${filtered.size} ملاحظة",
                    color = c.muted, fontSize = 13.sp
                )
            }
        }

        if (query.isNotBlank() && filtered.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Search,
                    title = "لا نتائج",
                    hint = "جرّب كلمات مختلفة أو أزل بعض عوامل التصفية."
                )
            }
        }

        items(filtered, key = { it.id }) { note ->
            val f = note.folderId?.let { folderById[it] }
            NoteCard(
                note = note,
                folderName = f?.name,
                folderColor = f?.let { Color(it.color) },
                taskDone = 0, taskTotal = 0,
                attachmentCount = 0, linkCount = 0,
                onClick = { onOpenNote(note.id) }
            )
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FilterDropdown(
    label: String,
    options: List<Pair<String?, String>>,
    selected: String?,
    onPick: (String?) -> Unit
) {
    val c = MasahatiTheme.colors
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == selected }?.second ?: "الكل"
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Text(label, color = c.muted, fontSize = 12.5.sp, modifier = Modifier.padding(end = 8.dp))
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

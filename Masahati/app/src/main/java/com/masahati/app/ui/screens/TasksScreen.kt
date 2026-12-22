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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masahati.app.AppContainer
import com.masahati.app.data.local.NoteEntity
import com.masahati.app.data.local.TaskEntity
import com.masahati.app.ui.components.EmptyState
import com.masahati.app.ui.components.MasahatiCard
import com.masahati.app.ui.components.appViewModel
import com.masahati.app.ui.components.smallShape
import com.masahati.app.ui.theme.MasahatiTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class TaskRow(val note: NoteEntity, val task: TaskEntity)

data class TasksUiState(
    val rows: List<TaskRow> = emptyList(),
    val done: Int = 0,
    val total: Int = 0
)

class TasksViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(TasksUiState())
    val state: StateFlow<TasksUiState> = _state

    init {
        viewModelScope.launch {
            combine(container.notes.observeActive(), container.notes.observeRecent()) { notes, _ ->
                val rows = mutableListOf<TaskRow>()
                notes.forEach { n ->
                    val d = container.notes.loadDetail(n.id)
                    d?.tasks?.forEach { t -> rows.add(TaskRow(n, t)) }
                }
                TasksUiState(rows, rows.count { it.task.done }, rows.size)
            }.collect { _state.value = it }
        }
    }

    fun toggle(taskId: String, done: Boolean) =
        viewModelScope.launch { container.notes.toggleTask(taskId, done) }
}

@Composable
fun TasksScreen(container: AppContainer, onOpenNote: (String) -> Unit) {
    val vm: TasksViewModel = appViewModel { TasksViewModel(container) }
    val state by vm.state.collectAsState()
    val c = MasahatiTheme.colors
    var filter by remember { mutableStateOf("all") }

    val filtered = remember(state.rows, filter) {
        when (filter) {
            "todo" -> state.rows.filter { !it.task.done }
            "done" -> state.rows.filter { it.task.done }
            else -> state.rows
        }
    }
    val progress = if (state.total > 0) state.done.toFloat() / state.total else 0f

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            Text("المهام", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }
        item {
            MasahatiCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (state.total > 0) "${state.done}/${state.total} منجزة (${(progress * 100).toInt()}%)" else "لا توجد مهام بعد",
                            color = c.text, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)),
                        color = c.primary,
                        trackColor = c.surface3
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("all" to "الكل", "todo" to "المتبقية", "done" to "المنجزة").forEach { (key, label) ->
                    val selected = filter == key
                    Box(
                        modifier = Modifier
                            .clip(smallShape())
                            .background(if (selected) c.primary else c.surface2)
                            .border(1.dp, if (selected) c.primary else c.line, smallShape())
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        androidx.compose.foundation.clickable(onClick = { filter = key }) {
                            Text(
                                label,
                                color = if (selected) c.onPrimary else c.muted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.CheckCircle,
                    title = if (state.rows.isEmpty()) "لا توجد مهام" else "لا عناصر ضمن هذا التصفية",
                    hint = "أضف مهام داخل أي ملاحظة من المحرر وستظهر هنا."
                )
            }
        }
        items(filtered, key = { it.task.id }) { row ->
            MasahatiCard(onClick = { onOpenNote(row.note.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = row.task.done,
                        onCheckedChange = { vm.toggle(row.task.id, it) },
                        colors = CheckboxDefaults.colors(checkedColor = c.primary)
                    )
                    Column(Modifier.weight(1f)) {
                        Text(
                            row.task.text,
                            color = if (row.task.done) c.faint else c.text,
                            fontSize = 14.sp,
                            textDecoration = if (row.task.done) TextDecoration.LineThrough else TextDecoration.None
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(row.note.title, color = c.muted, fontSize = 11.5.sp, maxLines = 1)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

package com.masahati.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masahati.app.AppContainer
import com.masahati.app.data.local.ActivityEntity
import com.masahati.app.data.local.NoteEntity
import com.masahati.app.data.local.NoteStatus
import com.masahati.app.ui.components.MasahatiCard
import com.masahati.app.ui.components.appViewModel
import com.masahati.app.ui.components.relTime
import com.masahati.app.ui.theme.MasahatiTheme
import com.masahati.app.ui.theme.statusColor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class StatsUiState(
    val notes: List<NoteEntity> = emptyList(),
    val foldersCount: Int = 0,
    val taskDone: Int = 0,
    val taskTotal: Int = 0,
    val attachments: Int = 0,
    val activity: List<ActivityEntity> = emptyList(),
    val allNotes: List<NoteEntity> = emptyList()
)

class StatsViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(StatsUiState())
    val state: StateFlow<StatsUiState> = _state

    init {
        viewModelScope.launch {
            combine(
                container.notes.observeActive(),
                container.folders.observeAll(),
                container.notes.observeActivity()
            ) { notes, folders, activity ->
                var done = 0; var total = 0; var atts = 0
                notes.forEach { n ->
                    val d = container.notes.loadDetail(n.id)
                    if (d != null) {
                        done += d.tasks.count { it.done }
                        total += d.tasks.size
                        atts += d.images.size + d.files.size
                    }
                }
                val all = container.notes.getAllNotes()
                StatsUiState(notes, folders.size, done, total, atts, activity, all)
            }.collect { _state.value = it }
        }
    }
}

@Composable
fun StatsScreen(container: AppContainer) {
    val vm: StatsViewModel = appViewModel { StatsViewModel(container) }
    val state by vm.state.collectAsState()
    val c = MasahatiTheme.colors

    val taskPct = if (state.taskTotal > 0) (state.taskDone * 100 / state.taskTotal) else 0

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            Text("الإحصائيات والنشاط", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("ملاحظات نشطة", "${state.notes.size}", Modifier.weight(1f))
                StatTile("المجلدات", "${state.foldersCount}", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("إنجاز المهام", "$taskPct%", Modifier.weight(1f))
                StatTile("المرفقات", "${state.attachments}", Modifier.weight(1f))
            }
        }

        item {
            MasahatiCard {
                Column {
                    Text("حالات الملاحظات", color = c.text, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    Text("توزيع الملاحظات النشطة حسب الحالة", color = c.muted, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    StatusDonut(notes = state.notes)
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Text("التصنيفات", color = c.text, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    Text("نسب الملاحظات حسب التصنيف", color = c.muted, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    CategoryBars(notes = state.notes)
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Text("نشاط آخر ٧ أيام", color = c.text, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    Text("الملاحظات المُنشأة يومياً", color = c.muted, fontSize = 12.sp)
                    Spacer(Modifier.height(12.dp))
                    WeekBars(allNotes = state.allNotes)
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Text("سجل النشاط", color = c.text, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                    Text("آخر الأحداث داخل مساحتك", color = c.muted, fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    if (state.activity.isEmpty()) {
                        Text("لا يوجد نشاط مسجل بعد.", color = c.faint, fontSize = 12.5.sp)
                    } else {
                        state.activity.take(30).forEach { a ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(vertical = 5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(c.primary.copy(alpha = 0.7f))
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(a.text, color = c.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Text(relTime(a.at), color = c.faint, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    val c = MasahatiTheme.colors
    MasahatiCard(modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(value, color = c.primary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(label, color = c.muted, fontSize = 12.sp)
        }
    }
}

@Composable
private fun StatusDonut(notes: List<NoteEntity>) {
    val c = MasahatiTheme.colors
    val counts = NoteStatus.ALL.map { s -> s to notes.count { it.status == s } }
    val total = notes.size.coerceAtLeast(1)
    // Precompute colors in composable context (Canvas draw lambda is not @Composable).
    val sliceColors = counts.map { (s, _) -> statusColor(s) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(120.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(120.dp)) {
                var start = -90f
                if (notes.isEmpty()) {
                    drawArc(c.surface3, start, 360f, false, style = Stroke(18f, cap = StrokeCap.Round))
                } else {
                    counts.forEachIndexed { idx, (_, n) ->
                        if (n > 0) {
                            val sweep = (n.toFloat() / total) * 360f
                            drawArc(
                                color = sliceColors[idx],
                                startAngle = start,
                                sweepAngle = sweep - 2f,
                                useCenter = false,
                                style = Stroke(18f, cap = StrokeCap.Round)
                            )
                            start += sweep
                        }
                    }
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${notes.size}", color = c.text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("ملاحظة", color = c.muted, fontSize = 11.sp)
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            counts.forEachIndexed { idx, (s, n) ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(sliceColors[idx])
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(s, color = c.text, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Text("$n", color = c.muted, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun CategoryBars(notes: List<NoteEntity>) {
    val c = MasahatiTheme.colors
    val cats = notes.map { it.category }.filter { it.isNotBlank() }.distinct()
    val rows = cats.map { cat -> cat to notes.count { it.category == cat } }
        .filter { it.second > 0 }
        .sortedByDescending { it.second }
    if (rows.isEmpty()) {
        Text("لا توجد تصنيفات مستخدمة بعد.", color = c.faint, fontSize = 12.5.sp)
        return
    }
    val max = rows.maxOf { it.second }.coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { (cat, n) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(cat, color = c.text, fontSize = 13.sp, modifier = Modifier.width(80.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(c.surface3)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(n.toFloat() / max)
                            .height(10.dp)
                            .clip(CircleShape)
                            .background(c.primary)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text("$n", color = c.muted, fontSize = 12.5.sp)
            }
        }
    }
}

@Composable
private fun WeekBars(allNotes: List<NoteEntity>) {
    val c = MasahatiTheme.colors
    val days = remember(allNotes) {
        val cal = Calendar.getInstance()
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale("ar"))
        val weekday = SimpleDateFormat("EEE", Locale("ar"))
        (6 downTo 0).map { offset ->
            cal.timeInMillis = System.currentTimeMillis()
            cal.add(Calendar.DAY_OF_YEAR, -offset)
            val key = fmt.format(cal.time)
            val label = weekday.format(cal.time)
            val count = allNotes.count { !it.trashed && fmt.format(it.createdAt) == key }
            label to count
        }
    }
    val max = days.maxOf { it.second }.coerceAtLeast(1)
    Row(
        modifier = Modifier.fillMaxWidth().height(110.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        days.forEach { (label, count) ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$count", color = c.muted, fontSize = 11.sp)
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height((count.toFloat() / max * 60f).coerceAtLeast(6f).dp)
                        .clip(CircleShape)
                        .background(if (count == 0) c.surface3 else c.primary)
                )
                Spacer(Modifier.height(4.dp))
                Text(label, color = c.faint, fontSize = 10.5.sp)
            }
        }
    }
}

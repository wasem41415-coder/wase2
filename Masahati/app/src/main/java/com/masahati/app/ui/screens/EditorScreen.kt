package com.masahati.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerState
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masahati.app.AppContainer
import com.masahati.app.data.ai.SummaryLength
import com.masahati.app.data.local.AttachmentEntity
import com.masahati.app.data.local.AttachmentKind
import com.masahati.app.data.local.FolderEntity
import com.masahati.app.data.local.JsonTags
import com.masahati.app.data.local.NoteEntity
import com.masahati.app.data.local.NoteStatus
import com.masahati.app.data.local.UrlEntity
import com.masahati.app.data.local.newId
import com.masahati.app.ui.components.Chip
import com.masahati.app.ui.components.GhostButton
import com.masahati.app.ui.components.MasahatiCard
import com.masahati.app.ui.components.PrimaryButton
import com.masahati.app.ui.components.appViewModel
import com.masahati.app.ui.components.smallShape
import com.masahati.app.ui.components.wrapSelection
import com.masahati.app.ui.theme.MasahatiTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

data class DraftTask(val id: String, val text: String, val done: Boolean)

data class EditorUiState(
    val categories: List<String> = emptyList(),
    val allTags: List<String> = emptyList(),
    val folders: List<FolderEntity> = emptyList(),
    val allNotes: List<NoteEntity> = emptyList()
)

class EditorViewModel(private val container: AppContainer, noteId: String?) : ViewModel() {
    val noteId: String = noteId ?: newId()
    val isNew: Boolean = noteId == null

    private val _ui = MutableStateFlow(EditorUiState())
    val ui: StateFlow<EditorUiState> = _ui

    var initial: NoteEntity? = null
        private set
    var initialTasks: List<DraftTask> = emptyList()
        private set
    var initialUrls: List<String> = emptyList()
        private set
    var initialLinks: List<String> = emptyList()
        private set
    var images: List<AttachmentEntity> = emptyList()
        private set
    var files: List<AttachmentEntity> = emptyList()
        private set

    init {
        viewModelScope.launch {
            _ui.value = EditorUiState(
                categories = container.taxonomy.getCategories().map { it.name },
                allTags = container.taxonomy.getTags().map { it.name },
                folders = container.folders.getAll(),
                allNotes = container.notes.getAllNotes().filter { !it.trashed && it.id != this@EditorViewModel.noteId }
            )
            if (!isNew) {
                val d = container.notes.loadDetail(this@EditorViewModel.noteId)
                if (d != null) {
                    initial = d.note
                    initialTasks = d.tasks.map { DraftTask(it.id, it.text, it.done) }
                    initialUrls = d.urls.map { it.url }
                    initialLinks = d.linkedIds
                    images = d.images
                    files = d.files
                }
            }
        }
    }

    fun refreshAttachments() {
        viewModelScope.launch {
            val d = container.notes.loadDetail(noteId)
            if (d != null) { images = d.images; files = d.files }
        }
    }

    fun importImage(uri: Uri, name: String, mime: String) {
        viewModelScope.launch {
            container.notes.importAttachment(noteId, uri, AttachmentKind.IMAGE, name, mime)
            refreshAttachments()
        }
    }

    fun importFile(uri: Uri, name: String, mime: String) {
        viewModelScope.launch {
            container.notes.importAttachment(noteId, uri, AttachmentKind.FILE, name, mime)
            refreshAttachments()
        }
    }

    fun removeAttachment(a: AttachmentEntity) {
        viewModelScope.launch {
            container.notes.deleteAttachment(a)
            refreshAttachments()
        }
    }

    fun addCategory(name: String) = viewModelScope.launch { container.taxonomy.addCategory(name) }

    suspend fun save(
        title: String, content: String, category: String, folderId: String?,
        status: String, tags: List<String>, tasks: List<DraftTask>,
        urls: List<String>, links: List<String>,
        reminderOn: Boolean, reminderAt: Long?
    ): String {
        val now = System.currentTimeMillis()
        val existing = if (!isNew) container.notes.getNote(noteId) else null
        val note = NoteEntity(
            id = noteId,
            title = title.ifBlank { "ملاحظة بدون عنوان" },
            content = content,
            category = category,
            folderId = folderId,
            status = status,
            tagsJson = JsonTags.encode(tags),
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
            archived = existing?.archived ?: false,
            trashed = false,
            reminderOn = reminderOn,
            reminderAt = if (reminderOn) reminderAt else null,
            reminderFired = false
        )
        container.notes.saveNote(note)
        container.notes.replaceTasks(noteId, tasks.map { it.text to it.done })
        container.notes.replaceUrls(noteId, urls)
        // Sync links both ways (reference keeps bidirectional links).
        val current = container.notes.loadDetail(noteId)?.linkedIds ?: emptyList()
        (links - current.toSet()).forEach {
            container.notes.setLinked(noteId, it, true)
            container.notes.setLinked(it, noteId, true)
        }
        (current.toSet() - links.toSet()).forEach {
            container.notes.setLinked(noteId, it, false)
            container.notes.setLinked(it, noteId, false)
        }
        if (isNew) container.notes.log("create", "إنشاء ملاحظة «${note.title}»")
        else container.notes.log("edit", "تعديل ملاحظة «${note.title}»")
        return noteId
    }

    fun cleanupIfNew() {
        if (!isNew) return
        viewModelScope.launch {
            val d = container.notes.loadDetail(noteId)
            d?.let { detail ->
                (detail.images + detail.files).forEach { container.notes.deleteAttachment(it) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    container: AppContainer,
    noteId: String?,
    onSaved: (String) -> Unit,
    onBack: () -> Unit
) {
    val vm: EditorViewModel = appViewModel { EditorViewModel(container, noteId) }
    val ui by vm.ui.collectAsState()
    val c = MasahatiTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf(TextFieldValue("")) }
    var category by remember { mutableStateOf("") }
    var folderId by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf(NoteStatus.NEW) }
    var tags by remember { mutableStateOf<List<String>>(emptyList()) }
    var tasks by remember { mutableStateOf<List<DraftTask>>(emptyList()) }
    var urls by remember { mutableStateOf<List<String>>(emptyList()) }
    var links by remember { mutableStateOf<List<String>>(emptyList()) }
    var reminderOn by remember { mutableStateOf(false) }
    var reminderAt by remember { mutableStateOf<Long?>(null) }
    var loaded by remember { mutableStateOf(false) }
    var showCatAdd by remember { mutableStateOf(false) }
    var newCatName by remember { mutableStateOf("") }
    var newUrl by remember { mutableStateOf("") }
    var newTask by remember { mutableStateOf("") }
    var aiLength by remember { mutableStateOf(SummaryLength.SHORT) }
    var aiResult by remember { mutableStateOf("") }
    var aiRunning by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    var showTagsPicker by remember { mutableStateOf(false) }

    // Load initial values once.
    androidx.compose.runtime.LaunchedEffect(vm.initial, loaded) {
        if (!loaded && vm.initial != null) {
            val n = vm.initial!!
            title = n.title
            content = TextFieldValue(n.content)
            category = n.category
            folderId = n.folderId
            status = n.status
            tags = n.tags
            tasks = vm.initialTasks
            urls = vm.initialUrls
            links = vm.initialLinks
            reminderOn = n.reminderOn
            reminderAt = n.reminderAt
            loaded = true
        } else if (!loaded && vm.isNew && ui.categories.isNotEmpty()) {
            category = ui.categories.firstOrNull() ?: ""
            loaded = true
        }
    }

    val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val name = queryDisplayName(context, uri) ?: "image.jpg"
            val mime = context.contentResolver.getType(uri) ?: "image/*"
            vm.importImage(uri, name, mime)
        }
    }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val name = queryDisplayName(context, uri) ?: "file"
            val mime = context.contentResolver.getType(uri) ?: "*/*"
            vm.importFile(uri, name, mime)
        }
    }

    // @mention detection.
    val text = content.text
    val sel = content.selection
    val mentionQuery: String? = remember(text, sel) {
        if (sel.start == sel.end && sel.start > 0) {
            val before = text.substring(0, sel.start)
            val at = before.lastIndexOf('@')
            if (at >= 0) {
                val q = before.substring(at + 1)
                if (q.none { it.isWhitespace() } && !q.contains('[')) q else null
            } else null
        } else null
    }
    val mentionCandidates = remember(mentionQuery, ui.allNotes) {
        if (mentionQuery == null) emptyList()
        else ui.allNotes.filter { it.title.contains(mentionQuery, ignoreCase = true) }.take(6)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { vm.cleanupIfNew(); onBack() }) {
                    Icon(Icons.Filled.ArrowBack, "رجوع", tint = c.text)
                }
                Text(
                    if (vm.isNew) "ملاحظة جديدة" else "تعديل الملاحظة",
                    color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold
                )
            }
        }

        item {
            MasahatiCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان الملاحظة") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.weight(1f)) {
                            DropdownField(
                                label = "التصنيف",
                                options = ui.categories.map { it to it },
                                selected = category,
                                onPick = { category = it }
                            )
                        }
                        IconButton(onClick = { showCatAdd = true }) {
                            Icon(Icons.Filled.Add, "تصنيف جديد", tint = c.primary)
                        }
                    }
                    DropdownField(
                        label = "المجلد",
                        options = listOf("" to "بدون مجلد") + ui.folders.map { it.id to it.name },
                        selected = folderId ?: "",
                        onPick = { folderId = it.ifBlank { null } }
                    )
                    Column {
                        Text("الحالة", color = c.muted, fontSize = 12.sp)
                        Spacer(Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NoteStatus.ALL.forEach { s ->
                                val selected = status == s
                                Box(
                                    modifier = Modifier
                                        .clip(smallShape())
                                        .background(if (selected) c.primary else c.surface2)
                                        .border(1.dp, if (selected) c.primary else c.line, smallShape())
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    androidx.compose.foundation.clickable(onClick = { status = s }) {
                                        Text(
                                            s,
                                            color = if (selected) c.onPrimary else c.muted,
                                            fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("الوسوم", color = c.muted, fontSize = 12.sp)
                            Spacer(Modifier.weight(1f))
                            GhostButton(
                                if (showTagsPicker) "إخفاء" else "＋ إضافة",
                                onClick = { showTagsPicker = !showTagsPicker }
                            )
                        }
                        if (showTagsPicker) {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ui.allTags.forEach { t ->
                                    val selected = t in tags
                                    Chip(
                                        (if (selected) "✓ " else "") + "#$t",
                                        color = if (selected) c.onPrimary else c.accent,
                                        bg = if (selected) c.accent else c.accent.copy(alpha = 0.11f),
                                        onClick = {
                                            tags = if (selected) tags - t else tags + t
                                        }
                                    )
                                }
                            }
                        }
                        if (tags.isNotEmpty()) {
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                tags.forEach { t ->
                                    Chip("#$t ✕", color = c.accent, bg = c.accent.copy(alpha = 0.11f), onClick = { tags = tags - t })
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Text("النص والمحتوى", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    // Formatting toolbar.
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FmtButton("B", FontWeight.Bold, FontStyle.Normal, TextDecoration.None) {
                            applyFmt(content, "**") { content = it }
                        }
                        FmtButton("I", FontWeight.Normal, FontStyle.Italic, TextDecoration.None) {
                            applyFmt(content, "*") { content = it }
                        }
                        FmtButton("U", FontWeight.Normal, FontStyle.Normal, TextDecoration.Underline) {
                            applyFmt(content, "__") { content = it }
                        }
                        FmtButton("S", FontWeight.Normal, FontStyle.Normal, TextDecoration.LineThrough) {
                            applyFmt(content, "~~") { content = it }
                        }
                        FmtButton("==م==", FontWeight.SemiBold, FontStyle.Normal, TextDecoration.None) {
                            applyFmt(content, "==") { content = it }
                        }
                        GhostButton("إزالة التنسيق", onClick = {
                            val s = content.selection
                            if (s.start < s.end) {
                                val t = content.text
                                val unwrapped = t.substring(s.start, s.end)
                                    .removePrefix("**").removeSuffix("**")
                                    .removePrefix("__").removeSuffix("__")
                                    .removePrefix("~~").removeSuffix("~~")
                                    .removePrefix("==").removeSuffix("==")
                                    .removePrefix("*").removeSuffix("*")
                                content = TextFieldValue(
                                    t.substring(0, s.start) + unwrapped + t.substring(s.end),
                                    androidx.compose.ui.text.TextRange(s.start + unwrapped.length)
                                )
                            }
                        })
                    }
                    Spacer(Modifier.height(8.dp))
                    Box {
                        TextField(
                            value = content,
                            onValueChange = { content = it },
                            placeholder = { Text("اكتب هنا… يمكنك كتابة @ للإشارة إلى ملاحظة أخرى.") },
                            minLines = 6,
                            shape = smallShape(),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = c.surface2, unfocusedContainerColor = c.surface2,
                                focusedIndicatorColor = c.primary, unfocusedIndicatorColor = c.line,
                                focusedTextColor = c.text, unfocusedTextColor = c.text
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (mentionCandidates.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(c.surface3)
                                    .border(1.dp, c.line2, RoundedCornerShape(10.dp))
                                    .padding(6.dp)
                            ) {
                                Text("اختر ملاحظة للإشارة إليها", color = c.muted, fontSize = 11.sp, modifier = Modifier.padding(6.dp))
                                mentionCandidates.forEach { cand ->
                                    Text(
                                        cand.title,
                                        color = c.text, fontSize = 13.5.sp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                val at = text.lastIndexOf('@', sel.start - 1)
                                                val newText = text.substring(0, at) + "@[${cand.title}]" + text.substring(sel.start)
                                                content = TextFieldValue(
                                                    newText,
                                                    androidx.compose.ui.text.TextRange(at + cand.title.length + 3)
                                                )
                                            }
                                            .padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        "يمكنك كتابة @ داخل النص واختيار ملاحظة للإشارة إليها من قائمة الربط.",
                        color = c.faint, fontSize = 11.5.sp
                    )
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Text("التنبيه والتذكير لهذه الملاحظة", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("تفعيل التنبيه", color = c.text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text("يُحفظ التذكير ضمن هذه الملاحظة ويصلك إشعار في الموعد.", color = c.muted, fontSize = 12.sp)
                        }
                        Switch(
                            checked = reminderOn,
                            onCheckedChange = {
                                reminderOn = it
                                if (it && reminderAt == null) {
                                    reminderAt = System.currentTimeMillis() + 3_600_000
                                }
                            }
                        )
                    }
                    if (reminderOn) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GhostButton(
                                "📅 ${reminderAt?.let { com.masahati.app.ui.components.fmtDateTime(it) } ?: "اختر الموعد"}",
                                onClick = { showDatePicker = true }
                            )
                            GhostButton("⏰ الوقت", onClick = { showTimePicker = true })
                        }
                    }
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("قائمة مهام داخل الملاحظة", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = {
                            if (newTask.isNotBlank()) {
                                tasks = tasks + DraftTask(newId(), newTask.trim(), false)
                                newTask = ""
                            }
                        }) { Icon(Icons.Filled.Add, "إضافة مهمة", tint = c.primary) }
                    }
                    tasks.forEach { t ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = t.done,
                                onCheckedChange = { done ->
                                    tasks = tasks.map { if (it.id == t.id) it.copy(done = done) else it }
                                }
                            )
                            OutlinedTextField(
                                value = t.text,
                                onValueChange = { v -> tasks = tasks.map { if (it.id == t.id) it.copy(text = v) else it } },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { tasks = tasks.filter { it.id != t.id } }) {
                                Icon(Icons.Filled.Close, "حذف", tint = c.danger)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newTask,
                            onValueChange = { newTask = it },
                            label = { Text("مهمة جديدة…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        GhostButton("＋ إضافة", onClick = {
                            if (newTask.isNotBlank()) {
                                tasks = tasks + DraftTask(newId(), newTask.trim(), false)
                                newTask = ""
                            }
                        })
                    }
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Text("الملاحظات المرتبطة", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    DropdownField(
                        label = "اختر ملاحظة لربطها",
                        options = listOf("" to "اختر ملاحظة…") + ui.allNotes.filter { it.id !in links }.map { it.id to it.title },
                        selected = "",
                        onPick = { id -> if (id.isNotBlank()) links = links + id }
                    )
                    if (links.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            links.forEach { id ->
                                val t = ui.allNotes.firstOrNull { it.id == id }?.title ?: id
                                Chip("$t ✕", color = c.primary, bg = c.primary.copy(alpha = 0.12f), onClick = { links = links - id })
                            }
                        }
                    }
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("الصور (قسم مستقل)", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        GhostButton("＋ إضافة صور", onClick = { imgPicker.launch("image/*") }, icon = Icons.Filled.Image)
                    }
                    if (vm.images.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        vm.images.forEach { img ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                                Icon(Icons.Filled.Image, null, tint = c.primary)
                                Spacer(Modifier.width(8.dp))
                                Text(img.fileName, color = c.text, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
                                IconButton(onClick = { vm.removeAttachment(img) }) {
                                    Icon(Icons.Filled.Close, "إزالة", tint = c.danger)
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("الملفات والمرفقات (قسم مستقل)", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.weight(1f))
                        GhostButton("＋ إرفاق ملف", onClick = { filePicker.launch("*/*") }, icon = Icons.Filled.AttachFile)
                    }
                    if (vm.files.isNotEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        vm.files.forEach { f ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                                Icon(Icons.Filled.AttachFile, null, tint = c.primary)
                                Spacer(Modifier.width(8.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(f.fileName, color = c.text, fontSize = 13.sp, maxLines = 1)
                                    Text(com.masahati.app.ui.components.fmtSize(f.sizeBytes), color = c.muted, fontSize = 11.5.sp)
                                }
                                IconButton(onClick = { vm.removeAttachment(f) }) {
                                    Icon(Icons.Filled.Close, "إزالة", tint = c.danger)
                                }
                            }
                        }
                    }
                    Text("تُنسخ الملفات إلى التخزين الداخلي للتطبيق وتبقى متاحة دون اتصال.", color = c.faint, fontSize = 11.5.sp)
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Text("الروابط (قسم مستقل)", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newUrl,
                            onValueChange = { newUrl = it },
                            label = { Text("https://…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        GhostButton("إضافة", onClick = {
                            val u = newUrl.trim()
                            if (u.isNotBlank()) { urls = urls + u; newUrl = "" }
                        }, icon = Icons.Filled.Link)
                    }
                    urls.forEach { u ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
                            Icon(Icons.Filled.Link, null, tint = c.accent, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(u, color = c.accent, fontSize = 13.sp, modifier = Modifier.weight(1f), maxLines = 1)
                            IconButton(onClick = { urls = urls - u }) {
                                Icon(Icons.Filled.Close, "إزالة", tint = c.danger)
                            }
                        }
                    }
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("أدوات الذكاء الاصطناعي", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        Chip("محلي", color = c.primary, bg = c.primary.copy(alpha = 0.12f))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "تلخيص محلي داخل جهازك دون إرسال بيانات إلى أي خدمة خارجية. البنية جاهزة لربط خدمة ذكاء اصطناعي حقيقية مستقبلاً.",
                        color = c.muted, fontSize = 12.sp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(SummaryLength.SHORT to "مختصر جداً", SummaryLength.MID to "متوسط", SummaryLength.FULL to "مفصل").forEach { (len, label) ->
                            val selected = aiLength == len
                            Box(
                                modifier = Modifier
                                    .clip(smallShape())
                                    .background(if (selected) c.primary else c.surface2)
                                    .border(1.dp, if (selected) c.primary else c.line, smallShape())
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                androidx.compose.foundation.clickable(onClick = { aiLength = len }) {
                                    Text(label, color = if (selected) c.onPrimary else c.muted, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                    if (aiResult.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(smallShape())
                                .background(c.surface2)
                                .border(1.dp, c.line, smallShape())
                                .padding(12.dp)
                        ) { Text(aiResult, color = c.text, fontSize = 13.5.sp) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton(
                            if (aiRunning) "جارٍ التلخيص…" else "✦ تلخيص",
                            onClick = {
                                aiRunning = true
                                scope.launch {
                                    aiResult = container.ai.summarize(content.text, aiLength)
                                    aiRunning = false
                                }
                            },
                            enabled = !aiRunning
                        )
                        GhostButton("إدراج في النص", onClick = {
                            if (aiResult.isNotBlank()) {
                                content = TextFieldValue(content.text + "\n" + aiResult)
                            }
                        })
                        GhostButton("نسخ النتيجة", onClick = {
                            val clipboard = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                            clipboard.setPrimaryClip(android.content.ClipData.newPlainText("ملخص", aiResult))
                        })
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton("حفظ الملاحظة", onClick = {
                    scope.launch {
                        val id = vm.save(
                            title = title, content = content.text, category = category,
                            folderId = folderId, status = status, tags = tags,
                            tasks = tasks, urls = urls, links = links,
                            reminderOn = reminderOn, reminderAt = reminderAt
                        )
                        onSaved(id)
                    }
                }, modifier = Modifier.weight(1f))
                GhostButton("إلغاء", onClick = { vm.cleanupIfNew(); onBack() })
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    if (showCatAdd) {
        AlertDialog(
            onDismissRequest = { showCatAdd = false },
            title = { Text("تصنيف جديد", color = c.text, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(value = newCatName, onValueChange = { newCatName = it }, label = { Text("اسم التصنيف") }, singleLine = true)
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newCatName.isNotBlank()) {
                        vm.addCategory(newCatName.trim())
                        category = newCatName.trim()
                        newCatName = ""
                        showCatAdd = false
                    }
                }) { Text("إضافة", color = c.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showCatAdd = false }) { Text("إلغاء", color = c.muted) } },
            containerColor = c.surface
        )
    }

    if (showDatePicker) {
        val dateState = rememberDatePickerState(
            initialSelectedDateMillis = reminderAt ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val sel = dateState.selectedDateMillis
                    if (sel != null) {
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = reminderAt ?: System.currentTimeMillis()
                            val selCal = Calendar.getInstance().apply { timeInMillis = sel }
                            set(Calendar.YEAR, selCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, selCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, selCal.get(Calendar.DAY_OF_MONTH))
                        }
                        reminderAt = cal.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("تأكيد", color = c.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text("إلغاء", color = c.muted) } }
        ) { DatePicker(state = dateState) }
    }

    if (showTimePicker) {
        val cal = Calendar.getInstance().apply { timeInMillis = reminderAt ?: System.currentTimeMillis() }
        val timeState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("اختر الوقت", color = c.text, fontWeight = FontWeight.Bold) },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val c2 = Calendar.getInstance().apply {
                        timeInMillis = reminderAt ?: System.currentTimeMillis()
                        set(Calendar.HOUR_OF_DAY, timeState.hour)
                        set(Calendar.MINUTE, timeState.minute)
                    }
                    reminderAt = c2.timeInMillis
                    showTimePicker = false
                }) { Text("تأكيد", color = c.primary, fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showTimePicker = false }) { Text("إلغاء", color = c.muted) } },
            containerColor = c.surface
        )
    }
}

private fun applyFmt(
    content: TextFieldValue,
    marker: String,
    set: (TextFieldValue) -> Unit
) {
    val s = content.selection
    if (s.start < s.end) {
        val (newText, cursor) = wrapSelection(content.text, s.start, s.end, marker)
        set(TextFieldValue(newText, androidx.compose.ui.text.TextRange(cursor)))
    }
}

@Composable
private fun FmtButton(
    label: String,
    weight: FontWeight,
    style: FontStyle,
    decoration: TextDecoration,
    onClick: () -> Unit
) {
    val c = MasahatiTheme.colors
    Box(
        modifier = Modifier
            .clip(smallShape())
            .background(c.surface2)
            .border(1.dp, c.line, smallShape())
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        androidx.compose.foundation.clickable(onClick = onClick) {
            Text(label, color = c.text, fontSize = 14.sp, fontWeight = weight, fontStyle = style, textDecoration = decoration)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DropdownField(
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

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val idx = cursor.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
        }
    } catch (e: Exception) {
        null
    }
}

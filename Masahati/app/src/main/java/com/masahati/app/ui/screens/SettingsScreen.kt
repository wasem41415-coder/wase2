package com.masahati.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.masahati.app.AppContainer
import com.masahati.app.data.pdf.PdfExporter
import com.masahati.app.ui.components.Chip
import com.masahati.app.ui.components.ConfirmDialog
import com.masahati.app.ui.components.GhostButton
import com.masahati.app.ui.components.MasahatiCard
import com.masahati.app.ui.components.PrimaryButton
import com.masahati.app.ui.components.appViewModel
import com.masahati.app.ui.theme.MasahatiTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import java.io.File

data class SettingsUiState(
    val categories: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val notesCount: Int = 0,
    val storageBytes: Long = 0L
)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val _state = MutableStateFlow(SettingsUiState())
    val state: StateFlow<SettingsUiState> = _state

    init {
        viewModelScope.launch {
            combine(
                container.taxonomy.observeCategories(),
                container.taxonomy.observeTags(),
                container.notes.observeActive()
            ) { cats, tags, notes ->
                val bytes = container.notes.getAllAttachments().sumOf { it.sizeBytes }
                SettingsUiState(cats.map { it.name }, tags.map { it.name }, notes.size, bytes)
            }.collect { _state.value = it }
        }
    }

    fun addCategory(name: String) = viewModelScope.launch { container.taxonomy.addCategory(name) }
    fun removeCategory(name: String) = viewModelScope.launch { container.taxonomy.removeCategory(name) }
    fun addTag(name: String) = viewModelScope.launch { container.taxonomy.addTag(name) }
    fun removeTag(name: String) = viewModelScope.launch { container.taxonomy.removeTag(name) }
    fun clearAll() = viewModelScope.launch { container.notes.clearAllData() }
}

@Composable
fun SettingsScreen(container: AppContainer) {
    val vm: SettingsViewModel = appViewModel { SettingsViewModel(container) }
    val state by vm.state.collectAsState()
    val c = MasahatiTheme.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var catInput by remember { mutableStateOf("") }
    var tagInput by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    var confirmImport by remember { mutableStateOf<Uri?>(null) }
    var statusMsg by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = container.backup.exportJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(json.toByteArray()) }
                    container.notes.log("backup", "تصدير نسخة احتياطية")
                    statusMsg = "تم تصدير النسخة الاحتياطية بنجاح"
                } catch (e: Exception) {
                    statusMsg = "تعذّر التصدير: ${e.message}"
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) confirmImport = uri
    }
    val pdfLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val notes = container.notes.getAllNotes().filter { !it.trashed }
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        PdfExporter.export(notes, out)
                    }
                    container.notes.log("backup", "تصدير PDF (${notes.size} ملاحظة)")
                    statusMsg = "تم تصدير PDF بنجاح"
                } catch (e: Exception) {
                    statusMsg = "تعذّر تصدير PDF: ${e.message}"
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(Modifier.height(4.dp))
            Text("الإعدادات", color = c.text, fontSize = 17.sp, fontWeight = FontWeight.Bold)
        }

        item {
            MasahatiCard {
                Column {
                    Text("إدارة التصنيفات", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.categories.forEach { cat ->
                            Chip(
                                "$cat ✕",
                                onClick = { vm.removeCategory(cat) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = catInput,
                            onValueChange = { catInput = it },
                            label = { Text("تصنيف جديد…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        GhostButton("إضافة", onClick = {
                            if (catInput.isNotBlank()) { vm.addCategory(catInput); catInput = "" }
                        })
                    }
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Text("إدارة الوسوم", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        state.tags.forEach { t ->
                            Chip(
                                "#$t ✕",
                                color = c.accent, bg = c.accent.copy(alpha = 0.11f),
                                onClick = { vm.removeTag(t) }
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = tagInput,
                            onValueChange = { tagInput = it },
                            label = { Text("وسم جديد…") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        GhostButton("إضافة", onClick = {
                            if (tagInput.isNotBlank()) { vm.addTag(tagInput); tagInput = "" }
                        })
                    }
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Text("النسخ الاحتياطي والاستعادة", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "تصدير جميع بياناتك (الملاحظات، المجلدات، المهام، المرفقات، الروابط، الإعدادات) إلى ملف JSON، واستعادتها لاحقاً.",
                        color = c.muted, fontSize = 12.5.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton("⇩ تصدير نسخة احتياطية", onClick = {
                            exportLauncher.launch("masahati-backup-${System.currentTimeMillis()}.json")
                        })
                        GhostButton("⇪ استيراد", onClick = { importLauncher.launch(arrayOf("application/json")) })
                    }
                    if (statusMsg.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(statusMsg, color = c.ok, fontSize = 12.5.sp)
                    }
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Text("تصدير PDF", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "تصدير جميع الملاحظات النشطة إلى ملف PDF حقيقي قابل للمشاركة والطباعة.",
                        color = c.muted, fontSize = 12.5.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    GhostButton("🖶 تصدير جميع الملاحظات PDF", onClick = {
                        pdfLauncher.launch("masahati-notes-${System.currentTimeMillis()}.pdf")
                    })
                }
            }
        }

        item {
            MasahatiCard {
                Column {
                    Text("إعدادات عامة", color = c.text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "البيانات محفوظة محلياً على جهازك في قاعدة بيانات Room — لا تغادر الجهاز أبداً.",
                        color = c.muted, fontSize = 12.5.sp
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "المساحة المستخدمة تقريباً للمرفقات: ${com.masahati.app.ui.components.fmtSize(state.storageBytes)} · عدد الملاحظات النشطة: ${state.notesCount}",
                        color = c.muted, fontSize = 12.5.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    GhostButton(
                        "✕ مسح جميع البيانات",
                        onClick = { confirmClear = true },
                        danger = true,
                        icon = Icons.Filled.Delete
                    )
                }
            }
        }
        item { Spacer(Modifier.height(8.dp)) }
    }

    if (confirmClear) {
        ConfirmDialog(
            title = "مسح جميع البيانات",
            body = "سيتم حذف جميع الملاحظات والمجلدات والمرفقات نهائياً. لا يمكن التراجع.",
            confirmText = "مسح الكل",
            danger = true,
            onConfirm = { vm.clearAll(); confirmClear = false; statusMsg = "تم مسح البيانات" },
            onDismiss = { confirmClear = false }
        )
    }
    confirmImport?.let { uri ->
        ConfirmDialog(
            title = "استيراد نسخة احتياطية",
            body = "هل تريد استبدال البيانات الحالية بالنسخة المستوردة؟ سيتم حذف البيانات الحالية.",
            confirmText = "استبدال",
            onConfirm = {
                scope.launch {
                    try {
                        val text = context.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
                        val count = container.backup.importJson(text)
                        container.notes.log("backup", "استيراد نسخة احتياطية ($count ملاحظة)")
                        statusMsg = "تم استيراد $count ملاحظة بنجاح"
                    } catch (e: Exception) {
                        statusMsg = "تعذّر قراءة ملف النسخة الاحتياطية"
                    }
                }
                confirmImport = null
            },
            onDismiss = { confirmImport = null }
        )
    }
}

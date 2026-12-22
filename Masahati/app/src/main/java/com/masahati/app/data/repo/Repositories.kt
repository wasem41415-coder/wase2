package com.masahati.app.data.repo

import android.content.Context
import android.net.Uri
import com.masahati.app.data.local.ActivityEntity
import com.masahati.app.data.local.AttachmentEntity
import com.masahati.app.data.local.AttachmentKind
import com.masahati.app.data.local.CategoryEntity
import com.masahati.app.data.local.FolderEntity
import com.masahati.app.data.local.JsonTags
import com.masahati.app.data.local.MasahatiDatabase
import com.masahati.app.data.local.NoteEntity
import com.masahati.app.data.local.NoteLinkEntity
import com.masahati.app.data.local.RecentEntity
import com.masahati.app.data.local.TagEntity
import com.masahati.app.data.local.TaskEntity
import com.masahati.app.data.local.UrlEntity
import com.masahati.app.data.local.newId
import com.masahati.app.workers.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** Full note detail bundle used by the detail/editor screens. */
data class NoteDetail(
    val note: NoteEntity,
    val tasks: List<TaskEntity> = emptyList(),
    val links: List<NoteEntity> = emptyList(),
    val linkedIds: List<String> = emptyList(),
    val images: List<AttachmentEntity> = emptyList(),
    val files: List<AttachmentEntity> = emptyList(),
    val urls: List<UrlEntity> = emptyList(),
    val folder: FolderEntity? = null
)

class NotesRepository(
    private val db: MasahatiDatabase,
    private val context: Context
) {
    private val noteDao = db.noteDao()
    private val taskDao = db.taskDao()
    private val linkDao = db.linkDao()
    private val attDao = db.attachmentDao()
    private val urlDao = db.urlDao()
    private val activityDao = db.activityDao()
    private val recentDao = db.recentDao()
    private val folderDao = db.folderDao()

    fun observeActive(): Flow<List<NoteEntity>> = noteDao.observeActive()
    fun observeArchived(): Flow<List<NoteEntity>> = noteDao.observeArchived()
    fun observeTrashed(): Flow<List<NoteEntity>> = noteDao.observeTrashed()
    fun observeByFolder(folderId: String): Flow<List<NoteEntity>> = noteDao.observeByFolder(folderId)
    fun observeNote(id: String): Flow<NoteEntity?> = noteDao.observeById(id)
    fun observeTasks(noteId: String): Flow<List<TaskEntity>> = taskDao.observeByNote(noteId)
    fun observeAttachments(noteId: String): Flow<List<AttachmentEntity>> = attDao.observeByNote(noteId)
    fun observeUrls(noteId: String): Flow<List<UrlEntity>> = urlDao.observeByNote(noteId)
    fun observeLinkedIds(noteId: String): Flow<List<String>> = linkDao.observeLinkedIds(noteId)
    fun observeRecent(): Flow<List<RecentEntity>> = recentDao.observeRecent()
    fun observeActivity(): Flow<List<ActivityEntity>> = activityDao.observeRecent()
    fun search(q: String): Flow<List<NoteEntity>> = noteDao.searchActive(q.trim())

    suspend fun getNote(id: String): NoteEntity? = noteDao.getById(id)
    suspend fun getAllNotes(): List<NoteEntity> = noteDao.getAll()
    suspend fun getAllTasks(): List<TaskEntity> = taskDao.getAll()
    suspend fun getAllAttachments(): List<AttachmentEntity> = attDao.getAll()
    suspend fun getAllUrls(): List<UrlEntity> = urlDao.getAll()
    suspend fun getAllLinks(): List<NoteLinkEntity> = linkDao.getAll()
    suspend fun getRecent(): List<RecentEntity> = recentDao.getRecent()
    suspend fun getActivity(): List<ActivityEntity> = activityDao.getRecent()

    suspend fun loadDetail(id: String): NoteDetail? = withContext(Dispatchers.IO) {
        val note = noteDao.getById(id) ?: return@withContext null
        val tasks = taskDao.getByNote(id)
        val linkedIds = linkDao.getLinkedIds(id)
        val linked = linkedIds.mapNotNull { noteDao.getById(it) }.filter { !it.trashed }
        val atts = attDao.getByNote(id)
        NoteDetail(
            note = note,
            tasks = tasks,
            links = linked,
            linkedIds = linkedIds,
            images = atts.filter { it.kind == AttachmentKind.IMAGE.name },
            files = atts.filter { it.kind == AttachmentKind.FILE.name },
            urls = urlDao.getByNote(id),
            folder = note.folderId?.let { folderDao.getById(it) }
        )
    }

    suspend fun log(type: String, text: String) {
        activityDao.insert(ActivityEntity(type = type, text = text))
    }

    suspend fun markOpened(id: String) {
        recentDao.upsert(RecentEntity(noteId = id, at = System.currentTimeMillis()))
    }

    suspend fun saveNote(note: NoteEntity) = withContext(Dispatchers.IO) {
        noteDao.upsert(note.copy(updatedAt = System.currentTimeMillis()))
        if (note.reminderOn && note.reminderAt != null && note.reminderAt > System.currentTimeMillis()) {
            ReminderScheduler.schedule(context, note.id, note.reminderAt)
        } else if (!note.reminderOn) {
            ReminderScheduler.cancel(context, note.id)
        }
    }

    suspend fun createNote(
        title: String, content: String, category: String, folderId: String?,
        status: String, tags: List<String>
    ): String {
        val note = NoteEntity(
            title = title.ifBlank { "ملاحظة بدون عنوان" },
            content = content,
            category = category,
            folderId = folderId,
            status = status,
            tagsJson = JsonTags.encode(tags)
        )
        noteDao.upsert(note)
        log("create", "إنشاء ملاحظة «${note.title}»")
        return note.id
    }

    suspend fun trash(id: String) = withContext(Dispatchers.IO) {
        val n = noteDao.getById(id) ?: return@withContext
        noteDao.setTrashed(id, true)
        log("trash", "نقل «${n.title}» إلى السلة")
    }

    suspend fun restore(id: String) = withContext(Dispatchers.IO) {
        val n = noteDao.getById(id) ?: return@withContext
        noteDao.setTrashed(id, false)
        log("restore", "استعادة «${n.title}»")
    }

    suspend fun archive(id: String) = withContext(Dispatchers.IO) {
        val n = noteDao.getById(id) ?: return@withContext
        noteDao.setArchived(id, true)
        log("archive", "أرشفة «${n.title}»")
    }

    suspend fun unarchive(id: String) = withContext(Dispatchers.IO) {
        val n = noteDao.getById(id) ?: return@withContext
        noteDao.setArchived(id, false)
        log("unarchive", "استعادة «${n.title}» من الأرشيف")
    }

    suspend fun deleteForever(id: String) = withContext(Dispatchers.IO) {
        val n = noteDao.getById(id) ?: return@withContext
        deleteAttachmentsOf(id)
        taskDao.deleteByNote(id)
        urlDao.deleteByNote(id)
        linkDao.removeForNote(id)
        recentDao.remove(id)
        noteDao.deleteById(id)
        ReminderScheduler.cancel(context, id)
        log("trash", "حذف نهائي لملاحظة «${n.title}»")
    }

    suspend fun emptyTrash() = withContext(Dispatchers.IO) {
        val trashed = noteDao.getAll().filter { it.trashed }
        trashed.forEach { deleteAttachmentsOf(it.id) }
        val ids = trashed.map { it.id }
        ids.forEach {
            taskDao.deleteByNote(it)
            urlDao.deleteByNote(it)
            linkDao.removeForNote(it)
            ReminderScheduler.cancel(context, it)
        }
        if (ids.isNotEmpty()) recentDao.removeMany(ids)
        noteDao.deleteTrashed()
        log("trash", "إفراغ سلة المحذوفات (${ids.size})")
    }

    suspend fun toggleTask(taskId: String, done: Boolean) {
        taskDao.setDone(taskId, done)
    }

    suspend fun addTask(noteId: String, text: String) {
        val pos = taskDao.getByNote(noteId).size
        taskDao.upsert(TaskEntity(noteId = noteId, text = text, position = pos))
    }

    suspend fun updateTaskText(taskId: String, text: String) {
        taskDao.setText(taskId, text)
    }

    suspend fun deleteTask(taskId: String) {
        taskDao.deleteById(taskId)
    }

    suspend fun replaceTasks(noteId: String, texts: List<Pair<String, Boolean>>) =
        withContext(Dispatchers.IO) {
            taskDao.deleteByNote(noteId)
            texts.forEachIndexed { i, (text, done) ->
                taskDao.upsert(TaskEntity(noteId = noteId, text = text, done = done, position = i))
            }
        }

    suspend fun setLinked(noteId: String, linkedId: String, linked: Boolean) {
        if (linked) linkDao.add(NoteLinkEntity(noteId, linkedId))
        else linkDao.remove(noteId, linkedId)
    }

    suspend fun addUrl(noteId: String, url: String) {
        val pos = urlDao.getByNote(noteId).size
        urlDao.insert(UrlEntity(noteId = noteId, url = url, position = pos))
    }

    suspend fun deleteUrl(id: String) {
        urlDao.deleteById(id)
    }

    suspend fun replaceUrls(noteId: String, urls: List<String>) = withContext(Dispatchers.IO) {
        urlDao.deleteByNote(noteId)
        urls.forEachIndexed { i, u -> urlDao.insert(UrlEntity(noteId = noteId, url = u, position = i)) }
    }

    // ---------- Attachments (copied into internal storage) ----------

    fun attachmentFile(a: AttachmentEntity): File =
        File(context.filesDir, "attachments/${a.noteId}/${a.storedName}")

    suspend fun importAttachment(
        noteId: String, uri: Uri, kind: AttachmentKind, displayName: String, mimeType: String
    ): AttachmentEntity? = withContext(Dispatchers.IO) {
        try {
            val dir = File(context.filesDir, "attachments/$noteId")
            if (!dir.exists()) dir.mkdirs()
            val stored = "${newId()}_${displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")}"
            val out = File(dir, stored)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(out).use { output -> input.copyTo(output) }
            } ?: return@withContext null
            val att = AttachmentEntity(
                noteId = noteId,
                kind = kind.name,
                fileName = displayName,
                storedName = stored,
                mimeType = mimeType,
                sizeBytes = out.length(),
                position = attDao.getByNote(noteId).size
            )
            attDao.insert(att)
            att
        } catch (e: Exception) {
            null
        }
    }

    suspend fun deleteAttachment(a: AttachmentEntity) = withContext(Dispatchers.IO) {
        attachmentFile(a).delete()
        attDao.deleteById(a.id)
    }

    private suspend fun deleteAttachmentsOf(noteId: String) {
        attDao.getByNote(noteId).forEach { attachmentFile(it).delete() }
        attDao.deleteByNote(noteId)
        val dir = File(context.filesDir, "attachments/$noteId")
        if (dir.exists()) dir.delete()
    }

    suspend fun markReminderFired(id: String) {
        noteDao.markReminderFired(id)
    }

    suspend fun clearReminder(id: String) {
        noteDao.clearReminder(id)
        ReminderScheduler.cancel(context, id)
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        val all = noteDao.getAll()
        all.forEach { deleteAttachmentsOf(it.id) }
        taskDao.getAll().forEach { taskDao.deleteByNote(it.noteId) }
        urlDao.getAll().forEach { urlDao.deleteByNote(it.noteId) }
        linkDao.getAll().forEach { linkDao.removeForNote(it.noteId) }
        all.forEach { noteDao.deleteById(it.id) }
        activityDao.clear()
        log("settings", "مسح جميع البيانات")
    }
}

class FoldersRepository(private val db: MasahatiDatabase) {
    private val dao = db.folderDao()
    private val noteDao = db.noteDao()

    fun observeAll(): Flow<List<FolderEntity>> = dao.observeAll()
    suspend fun getAll(): List<FolderEntity> = dao.getAll()
    suspend fun getById(id: String): FolderEntity? = dao.getById(id)

    suspend fun create(name: String, color: Long): String {
        val f = FolderEntity(name = name, color = color)
        dao.upsert(f)
        return f.id
    }

    suspend fun rename(id: String, name: String) {
        dao.getById(id)?.let { dao.upsert(it.copy(name = name)) }
    }

    suspend fun delete(id: String) {
        noteDao.clearFolder(id)
        dao.deleteById(id)
    }
}

class TaxonomyRepository(private val db: MasahatiDatabase) {
    private val dao = db.taxonomyDao()
    private val noteDao = db.noteDao()

    fun observeCategories(): Flow<List<CategoryEntity>> = dao.observeCategories()
    fun observeTags(): Flow<List<TagEntity>> = dao.observeTags()
    suspend fun getCategories(): List<CategoryEntity> = dao.getCategories()
    suspend fun getTags(): List<TagEntity> = dao.getTags()

    suspend fun addCategory(name: String) {
        val v = name.trim()
        if (v.isNotEmpty()) dao.addCategory(CategoryEntity(v))
    }

    suspend fun removeCategory(name: String) {
        noteDao.clearCategory(name)
        dao.removeCategory(name)
    }

    suspend fun addTag(name: String) {
        val v = name.trim().trimStart('#')
        if (v.isNotEmpty()) dao.addTag(TagEntity(v))
    }

    suspend fun removeTag(name: String) {
        dao.removeTag(name)
    }
}

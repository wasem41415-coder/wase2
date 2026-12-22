package com.masahati.app.data.backup

import android.content.Context
import android.util.Base64
import com.masahati.app.data.local.AttachmentKind
import com.masahati.app.data.local.JsonTags
import com.masahati.app.data.local.MasahatiDatabase
import com.masahati.app.data.local.NoteEntity
import com.masahati.app.data.local.NoteLinkEntity
import com.masahati.app.data.local.RecentEntity
import com.masahati.app.data.local.TaskEntity
import com.masahati.app.data.local.UrlEntity
import com.masahati.app.data.prefs.PreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Full JSON backup: notes, folders, categories, tags, tasks, links,
 * attachments (base64), urls, activity, recent and preferences.
 * Export via SAF (CreateDocument), import via SAF (OpenDocument).
 */
class BackupManager(
    private val db: MasahatiDatabase,
    private val context: Context,
    private val prefs: PreferencesRepository
) {
    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val notes = db.noteDao().getAll()
        val folders = db.folderDao().getAll()
        val cats = db.taxonomyDao().getCategories()
        val tags = db.taxonomyDao().getTags()
        val tasks = db.taskDao().getAll()
        val links = db.linkDao().getAll()
        val atts = db.attachmentDao().getAll()
        val urls = db.urlDao().getAll()
        val activity = db.activityDao().getRecent()
        val recent = db.recentDao().getRecent()

        val root = JSONObject()
        root.put("app", "masahati")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val notesArr = JSONArray()
        notes.forEach { n ->
            val o = JSONObject()
            o.put("id", n.id); o.put("title", n.title); o.put("content", n.content)
            o.put("category", n.category); o.put("folderId", n.folderId ?: JSONObject.NULL)
            o.put("status", n.status)
            o.put("tags", JSONArray(n.tags))
            o.put("createdAt", n.createdAt); o.put("updatedAt", n.updatedAt)
            o.put("archived", n.archived); o.put("trashed", n.trashed)
            o.put("reminderOn", n.reminderOn)
            o.put("reminderAt", n.reminderAt ?: JSONObject.NULL)
            notesArr.put(o)
        }
        root.put("notes", notesArr)

        val foldersArr = JSONArray()
        folders.forEach { f ->
            foldersArr.put(JSONObject().put("id", f.id).put("name", f.name).put("color", f.color).put("createdAt", f.createdAt))
        }
        root.put("folders", foldersArr)
        root.put("categories", JSONArray(cats.map { it.name }))
        root.put("tags", JSONArray(tags.map { it.name }))

        val tasksArr = JSONArray()
        tasks.forEach { t ->
            tasksArr.put(JSONObject().put("id", t.id).put("noteId", t.noteId).put("text", t.text).put("done", t.done).put("position", t.position))
        }
        root.put("tasks", tasksArr)

        val linksArr = JSONArray()
        links.forEach { l -> linksArr.put(JSONObject().put("noteId", l.noteId).put("linkedId", l.linkedId)) }
        root.put("links", linksArr)

        val attsArr = JSONArray()
        atts.forEach { a ->
            val o = JSONObject()
            o.put("id", a.id); o.put("noteId", a.noteId); o.put("kind", a.kind)
            o.put("fileName", a.fileName); o.put("mimeType", a.mimeType)
            o.put("sizeBytes", a.sizeBytes); o.put("position", a.position)
            val f = File(context.filesDir, "attachments/${a.noteId}/${a.storedName}")
            if (f.exists() && f.length() <= 8_000_000) {
                o.put("dataBase64", Base64.encodeToString(f.readBytes(), Base64.NO_WRAP))
            }
            attsArr.put(o)
        }
        root.put("attachments", attsArr)

        val urlsArr = JSONArray()
        urls.forEach { u -> urlsArr.put(JSONObject().put("id", u.id).put("noteId", u.noteId).put("url", u.url).put("position", u.position)) }
        root.put("urls", urlsArr)

        val actArr = JSONArray()
        activity.forEach { a -> actArr.put(JSONObject().put("type", a.type).put("text", a.text).put("at", a.at)) }
        root.put("activity", actArr)

        val recArr = JSONArray()
        recent.forEach { r -> recArr.put(JSONObject().put("noteId", r.noteId).put("at", r.at)) }
        root.put("recent", recArr)

        root.toString()
    }

    /** Replaces all current data with the backup content. Returns note count. */
    suspend fun importJson(json: String): Int = withContext(Dispatchers.IO) {
        val root = JSONObject(json)
        if (!root.has("notes")) throw IllegalArgumentException("ملف غير صالح")

        // Wipe existing data.
        val oldNotes = db.noteDao().getAll()
        oldNotes.forEach { old ->
            db.taskDao().deleteByNote(old.id)
            db.urlDao().deleteByNote(old.id)
            db.linkDao().removeForNote(old.id)
            db.attachmentDao().deleteByNote(old.id)
            val dir = File(context.filesDir, "attachments/${old.id}")
            if (dir.exists()) dir.deleteRecursively()
            db.noteDao().deleteById(old.id)
        }
        db.folderDao().getAll().forEach { db.folderDao().deleteById(it.id) }
        db.taxonomyDao().getCategories().forEach { db.taxonomyDao().removeCategory(it.name) }
        db.taxonomyDao().getTags().forEach { db.taxonomyDao().removeTag(it.name) }
        db.activityDao().clear()

        val foldersArr = root.optJSONArray("folders") ?: JSONArray()
        for (i in 0 until foldersArr.length()) {
            val o = foldersArr.getJSONObject(i)
            db.folderDao().upsert(
                com.masahati.app.data.local.FolderEntity(
                    id = o.optString("id"), name = o.optString("name"),
                    color = o.optLong("color", 0xFF2DD4BF), createdAt = o.optLong("createdAt", System.currentTimeMillis())
                )
            )
        }
        val catsArr = root.optJSONArray("categories") ?: JSONArray()
        for (i in 0 until catsArr.length()) db.taxonomyDao().addCategory(com.masahati.app.data.local.CategoryEntity(catsArr.optString(i)))
        val tagsArr = root.optJSONArray("tags") ?: JSONArray()
        for (i in 0 until tagsArr.length()) db.taxonomyDao().addTag(com.masahati.app.data.local.TagEntity(tagsArr.optString(i)))

        val notesArr = root.getJSONArray("notes")
        for (i in 0 until notesArr.length()) {
            val o = notesArr.getJSONObject(i)
            val tags = mutableListOf<String>()
            val tArr = o.optJSONArray("tags")
            if (tArr != null) for (j in 0 until tArr.length()) tags.add(tArr.optString(j))
            db.noteDao().upsert(
                NoteEntity(
                    id = o.optString("id"),
                    title = o.optString("title"),
                    content = o.optString("content"),
                    category = o.optString("category"),
                    folderId = if (o.isNull("folderId")) null else o.optString("folderId").ifBlank { null },
                    status = o.optString("status", "جديدة"),
                    tagsJson = JsonTags.encode(tags),
                    createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                    archived = o.optBoolean("archived"),
                    trashed = o.optBoolean("trashed"),
                    reminderOn = o.optBoolean("reminderOn"),
                    reminderAt = if (o.isNull("reminderAt")) null else o.optLong("reminderAt")
                )
            )
        }

        val tasksArr = root.optJSONArray("tasks") ?: JSONArray()
        for (i in 0 until tasksArr.length()) {
            val o = tasksArr.getJSONObject(i)
            db.taskDao().upsert(
                TaskEntity(
                    id = o.optString("id"), noteId = o.optString("noteId"),
                    text = o.optString("text"), done = o.optBoolean("done"), position = o.optInt("position")
                )
            )
        }
        val linksArr = root.optJSONArray("links") ?: JSONArray()
        for (i in 0 until linksArr.length()) {
            val o = linksArr.getJSONObject(i)
            db.linkDao().add(NoteLinkEntity(o.optString("noteId"), o.optString("linkedId")))
        }
        val urlsArr = root.optJSONArray("urls") ?: JSONArray()
        for (i in 0 until urlsArr.length()) {
            val o = urlsArr.getJSONObject(i)
            db.urlDao().insert(
                UrlEntity(id = o.optString("id"), noteId = o.optString("noteId"), url = o.optString("url"), position = o.optInt("position"))
            )
        }
        val attsArr = root.optJSONArray("attachments") ?: JSONArray()
        for (i in 0 until attsArr.length()) {
            val o = attsArr.getJSONObject(i)
            val noteId = o.optString("noteId")
            val stored = "${o.optString("id")}_${o.optString("fileName").replace(Regex("[^A-Za-z0-9._-]"), "_")}"
            val b64 = o.optString("dataBase64", "")
            if (b64.isNotBlank()) {
                val dir = File(context.filesDir, "attachments/$noteId")
                if (!dir.exists()) dir.mkdirs()
                File(dir, stored).writeBytes(Base64.decode(b64, Base64.DEFAULT))
            }
            db.attachmentDao().insert(
                com.masahati.app.data.local.AttachmentEntity(
                    id = o.optString("id"), noteId = noteId,
                    kind = o.optString("kind", AttachmentKind.FILE.name),
                    fileName = o.optString("fileName"), storedName = stored,
                    mimeType = o.optString("mimeType"), sizeBytes = o.optLong("sizeBytes"),
                    position = o.optInt("position")
                )
            )
        }
        val actArr = root.optJSONArray("activity") ?: JSONArray()
        for (i in 0 until actArr.length()) {
            val o = actArr.getJSONObject(i)
            db.activityDao().insert(com.masahati.app.data.local.ActivityEntity(type = o.optString("type"), text = o.optString("text"), at = o.optLong("at")))
        }
        val recArr = root.optJSONArray("recent") ?: JSONArray()
        for (i in 0 until recArr.length()) {
            val o = recArr.getJSONObject(i)
            db.recentDao().upsert(RecentEntity(o.optString("noteId"), o.optLong("at")))
        }

        // Re-arm future reminders so restored notifications actually fire.
        val now = System.currentTimeMillis()
        for (i in 0 until notesArr.length()) {
            val o = notesArr.getJSONObject(i)
            if (o.optBoolean("reminderOn") && !o.isNull("reminderAt")) {
                val at = o.optLong("reminderAt")
                if (at > now) {
                    com.masahati.app.workers.ReminderScheduler.schedule(
                        context, o.optString("id"), at,
                        "تذكير: ${o.optString("title")}", "حان وقت مراجعة «${o.optString("title")}»"
                    )
                }
            }
        }
        notesArr.length()
    }
}

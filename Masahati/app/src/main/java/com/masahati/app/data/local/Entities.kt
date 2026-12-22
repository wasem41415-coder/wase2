package com.masahati.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

fun newId(): String = UUID.randomUUID().toString()

/** Note statuses (match the reference app). */
object NoteStatus {
    const val NEW = "جديدة"
    const val IN_PROGRESS = "قيد العمل"
    const val POSTPONED = "مؤجلة"
    const val DONE = "مكتملة"
    val ALL = listOf(NEW, IN_PROGRESS, POSTPONED, DONE)
}

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey val id: String = newId(),
    val title: String = "",
    /** Plain text with inline formatting markers (**bold**, *italic*, __underline__, ~~strike~~, ==highlight==, @[title] mentions). */
    val content: String = "",
    val category: String = "",
    val folderId: String? = null,
    val status: String = NoteStatus.NEW,
    /** JSON array of tag names. */
    val tagsJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val archived: Boolean = false,
    val trashed: Boolean = false,
    val reminderOn: Boolean = false,
    val reminderAt: Long? = null,
    val reminderFired: Boolean = false
) {
    val tags: List<String>
        get() = JsonTags.decode(tagsJson)
}

@Entity(tableName = "folders")
data class FolderEntity(
    @PrimaryKey val id: String = newId(),
    val name: String,
    /** ARGB color. */
    val color: Long = 0xFF2DD4BF,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tags")
data class TagEntity(
    @PrimaryKey val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String = newId(),
    val noteId: String,
    val text: String,
    val done: Boolean = false,
    val position: Int = 0
)

@Entity(tableName = "note_links", primaryKeys = ["noteId", "linkedId"])
data class NoteLinkEntity(
    val noteId: String,
    val linkedId: String
)

enum class AttachmentKind { IMAGE, FILE }

@Entity(tableName = "attachments")
data class AttachmentEntity(
    @PrimaryKey val id: String = newId(),
    val noteId: String,
    val kind: String = AttachmentKind.FILE.name,
    val fileName: String,
    /** File name inside internal storage (attachments/<noteId>/). */
    val storedName: String,
    val mimeType: String = "",
    val sizeBytes: Long = 0L,
    val position: Int = 0
)

@Entity(tableName = "urls")
data class UrlEntity(
    @PrimaryKey val id: String = newId(),
    val noteId: String,
    val url: String,
    val position: Int = 0
)

@Entity(tableName = "activity")
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: String,
    val text: String,
    val at: Long = System.currentTimeMillis()
)

@Entity(tableName = "recent")
data class RecentEntity(
    @PrimaryKey val noteId: String,
    val at: Long = System.currentTimeMillis()
)

/** Minimal JSON-array codec for tags (avoids an extra serialization dependency). */
object JsonTags {
    fun encode(tags: List<String>): String {
        val sb = StringBuilder("[")
        tags.forEachIndexed { i, t ->
            if (i > 0) sb.append(",")
            sb.append('"')
            for (c in t) {
                when (c) {
                    '"' -> sb.append("\\\"")
                    '\\' -> sb.append("\\\\")
                    '\n' -> sb.append("\\n")
                    '\r' -> sb.append("\\r")
                    '\t' -> sb.append("\\t")
                    else -> sb.append(c)
                }
            }
            sb.append('"')
        }
        sb.append("]")
        return sb.toString()
    }

    fun decode(json: String): List<String> {
        val out = mutableListOf<String>()
        var i = 0
        val s = json.trim()
        while (i < s.length) {
            if (s[i] == '"') {
                i++
                val sb = StringBuilder()
                while (i < s.length && s[i] != '"') {
                    if (s[i] == '\\' && i + 1 < s.length) {
                        i++
                        when (s[i]) {
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            else -> sb.append(s[i])
                        }
                        i++
                    } else {
                        sb.append(s[i]); i++
                    }
                }
                i++ // closing quote
                out.add(sb.toString())
            } else i++
        }
        return out
    }
}

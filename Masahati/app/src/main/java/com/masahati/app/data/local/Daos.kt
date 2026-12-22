package com.masahati.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE trashed = 0 AND archived = 0 ORDER BY updatedAt DESC")
    fun observeActive(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE trashed = 0 AND archived = 1 ORDER BY updatedAt DESC")
    fun observeArchived(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE trashed = 1 ORDER BY updatedAt DESC")
    fun observeTrashed(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): NoteEntity?

    @Query("SELECT * FROM notes WHERE folderId = :folderId AND trashed = 0 ORDER BY updatedAt DESC")
    fun observeByFolder(folderId: String): Flow<List<NoteEntity>>

    @Query(
        "SELECT * FROM notes WHERE trashed = 0 AND archived = 0 AND (" +
            "title LIKE '%' || :q || '%' OR content LIKE '%' || :q || '%' OR tagsJson LIKE '%' || :q || '%')" +
            " ORDER BY updatedAt DESC"
    )
    fun searchActive(q: String): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes")
    suspend fun getAll(): List<NoteEntity>

    @Query("SELECT COUNT(*) FROM notes WHERE trashed = 0 AND archived = 0")
    suspend fun countActive(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: NoteEntity)

    @Query("UPDATE notes SET archived = :archived WHERE id = :id")
    suspend fun setArchived(id: String, archived: Boolean)

    @Query("UPDATE notes SET trashed = :trashed, archived = 0 WHERE id = :id")
    suspend fun setTrashed(id: String, trashed: Boolean)

    @Query("UPDATE notes SET reminderFired = 1 WHERE id = :id")
    suspend fun markReminderFired(id: String)

    @Query("UPDATE notes SET reminderOn = 0, reminderAt = NULL WHERE id = :id")
    suspend fun clearReminder(id: String)

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM notes WHERE trashed = 1")
    suspend fun deleteTrashed()

    @Query("UPDATE notes SET category = '' WHERE category = :category")
    suspend fun clearCategory(category: String)

    @Query("UPDATE notes SET folderId = NULL WHERE folderId = :folderId")
    suspend fun clearFolder(folderId: String)
}

@Dao
interface FolderDao {
    @Query("SELECT * FROM folders ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<FolderEntity>>

    @Query("SELECT * FROM folders ORDER BY createdAt ASC")
    suspend fun getAll(): List<FolderEntity>

    @Query("SELECT * FROM folders WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): FolderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(folder: FolderEntity)

    @Query("DELETE FROM folders WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface TaxonomyDao {
    @Query("SELECT * FROM categories ORDER BY createdAt ASC")
    fun observeCategories(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY createdAt ASC")
    suspend fun getCategories(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addCategory(c: CategoryEntity)

    @Query("DELETE FROM categories WHERE name = :name")
    suspend fun removeCategory(name: String)

    @Query("SELECT * FROM tags ORDER BY createdAt ASC")
    fun observeTags(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags ORDER BY createdAt ASC")
    suspend fun getTags(): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addTag(t: TagEntity)

    @Query("DELETE FROM tags WHERE name = :name")
    suspend fun removeTag(name: String)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE noteId = :noteId ORDER BY position ASC")
    fun observeByNote(noteId: String): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE noteId = :noteId ORDER BY position ASC")
    suspend fun getByNote(noteId: String): List<TaskEntity>

    @Query("SELECT * FROM tasks ORDER BY noteId ASC, position ASC")
    suspend fun getAll(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<TaskEntity>)

    @Query("UPDATE tasks SET done = :done WHERE id = :id")
    suspend fun setDone(id: String, done: Boolean)

    @Query("UPDATE tasks SET text = :text WHERE id = :id")
    suspend fun setText(id: String, text: String)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM tasks WHERE noteId = :noteId")
    suspend fun deleteByNote(noteId: String)
}

@Dao
interface LinkDao {
    @Query("SELECT linkedId FROM note_links WHERE noteId = :noteId")
    suspend fun getLinkedIds(noteId: String): List<String>

    @Query("SELECT linkedId FROM note_links WHERE noteId = :noteId")
    fun observeLinkedIds(noteId: String): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun add(link: NoteLinkEntity)

    @Query("DELETE FROM note_links WHERE noteId = :noteId AND linkedId = :linkedId")
    suspend fun remove(noteId: String, linkedId: String)

    @Query("DELETE FROM note_links WHERE noteId = :noteId OR linkedId = :noteId")
    suspend fun removeForNote(noteId: String)

    @Query("SELECT * FROM note_links")
    suspend fun getAll(): List<NoteLinkEntity>
}

@Dao
interface AttachmentDao {
    @Query("SELECT * FROM attachments WHERE noteId = :noteId ORDER BY position ASC")
    fun observeByNote(noteId: String): Flow<List<AttachmentEntity>>

    @Query("SELECT * FROM attachments WHERE noteId = :noteId ORDER BY position ASC")
    suspend fun getByNote(noteId: String): List<AttachmentEntity>

    @Query("SELECT * FROM attachments")
    suspend fun getAll(): List<AttachmentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(a: AttachmentEntity)

    @Query("DELETE FROM attachments WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM attachments WHERE noteId = :noteId")
    suspend fun deleteByNote(noteId: String)
}

@Dao
interface UrlDao {
    @Query("SELECT * FROM urls WHERE noteId = :noteId ORDER BY position ASC")
    fun observeByNote(noteId: String): Flow<List<UrlEntity>>

    @Query("SELECT * FROM urls WHERE noteId = :noteId ORDER BY position ASC")
    suspend fun getByNote(noteId: String): List<UrlEntity>

    @Query("SELECT * FROM urls")
    suspend fun getAll(): List<UrlEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(u: UrlEntity)

    @Query("DELETE FROM urls WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM urls WHERE noteId = :noteId")
    suspend fun deleteByNote(noteId: String)
}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activity ORDER BY at DESC LIMIT 200")
    fun observeRecent(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activity ORDER BY at DESC LIMIT 200")
    suspend fun getRecent(): List<ActivityEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(a: ActivityEntity)

    @Query("DELETE FROM activity")
    suspend fun clear()
}

@Dao
interface RecentDao {
    @Query("SELECT * FROM recent ORDER BY at DESC LIMIT 30")
    fun observeRecent(): Flow<List<RecentEntity>>

    @Query("SELECT * FROM recent ORDER BY at DESC LIMIT 30")
    suspend fun getRecent(): List<RecentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(r: RecentEntity)

    @Query("DELETE FROM recent WHERE noteId = :noteId")
    suspend fun remove(noteId: String)

    @Query("DELETE FROM recent WHERE noteId IN (:ids)")
    suspend fun removeMany(ids: List<String>)
}

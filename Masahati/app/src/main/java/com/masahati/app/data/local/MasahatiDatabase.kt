package com.masahati.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        NoteEntity::class,
        FolderEntity::class,
        CategoryEntity::class,
        TagEntity::class,
        TaskEntity::class,
        NoteLinkEntity::class,
        AttachmentEntity::class,
        UrlEntity::class,
        ActivityEntity::class,
        RecentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MasahatiDatabase : RoomDatabase() {
    abstract fun noteDao(): NoteDao
    abstract fun folderDao(): FolderDao
    abstract fun taxonomyDao(): TaxonomyDao
    abstract fun taskDao(): TaskDao
    abstract fun linkDao(): LinkDao
    abstract fun attachmentDao(): AttachmentDao
    abstract fun urlDao(): UrlDao
    abstract fun activityDao(): ActivityDao
    abstract fun recentDao(): RecentDao

    companion object {
        @Volatile private var INSTANCE: MasahatiDatabase? = null

        fun getInstance(context: Context, scope: CoroutineScope): MasahatiDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MasahatiDatabase::class.java,
                    "masahati.db"
                ).addCallback(object : RoomDatabase.Callback() {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        super.onCreate(db)
                        scope.launch(Dispatchers.IO) { seed(getInstanceNoCallback(context)) }
                    }
                }).build().also { INSTANCE = it }
            }

        private fun getInstanceNoCallback(context: Context): MasahatiDatabase =
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                MasahatiDatabase::class.java,
                "masahati.db"
            ).build().also { INSTANCE = it }

        /** First-run demo content (mirrors the reference app's sample workspace). */
        private suspend fun seed(db: MasahatiDatabase) {
            if (db.noteDao().countActive() > 0) return
            val now = System.currentTimeMillis()
            val d = 86_400_000L
            val h = 3_600_000L

            val fPrj = FolderEntity(id = "f-prj", name = "مشاريع", color = 0xFFC05621)
            val fIns = FolderEntity(id = "f-ins", name = "إلهام", color = 0xFF8B5CF6)
            val fMtg = FolderEntity(id = "f-mtg", name = "اجتماعات", color = 0xFF0EA5E9)
            db.folderDao().upsert(fPrj); db.folderDao().upsert(fIns); db.folderDao().upsert(fMtg)

            listOf("عمل", "أفكار", "شخصي", "دراسة").forEach { db.taxonomyDao().addCategory(CategoryEntity(it)) }
            listOf("مهم", "لاحقاً").forEach { db.taxonomyDao().addTag(TagEntity(it)) }

            val n1 = NoteEntity(
                id = "n1", title = "واجهة الفيلا — حي النرجس",
                content = "الفكرة الأساسية: **مشربية معاصرة** بألواح معدنية مثقّبة تتحكم بالضوء الغربي دون حجب الإطلالة.\n• نسبة الفتحات المقترحة 38% مع تكثيف النمط عند غرفة المعيشة.\n• الحجر الرياضي بلون رملي فاتح، والفواصل نحاسية داكنة.\n• ==دراسة الظلال عصرًا ضرورية قبل اعتماد العمق النهائي==.",
                category = "عمل", folderId = "f-prj", status = NoteStatus.IN_PROGRESS,
                tagsJson = JsonTags.encode(listOf("تصميم", "واجهات", "عميل")),
                createdAt = now - 6 * d, updatedAt = now - 1 * d,
                reminderOn = true, reminderAt = now + d
            )
            val n2 = NoteEntity(
                id = "n2", title = "محضر اجتماع العميل — معرض الأثاث",
                content = "**القرارات المعتمدة:**\n1. اعتماد المسار المفتوح للزوار بدل الممر الخطي.\n2. سقف مكشوف بطلاء فحمي مع إضاءة خطية معلقة.\n3. تأجيل قرار واجهة المحل لاجتماع الخميس القادم.",
                category = "عمل", folderId = "f-mtg", status = NoteStatus.DONE,
                tagsJson = JsonTags.encode(listOf("عميل")),
                createdAt = now - 5 * d, updatedAt = now - 4 * d
            )
            val n3 = NoteEntity(
                id = "n3", title = "إلهام: المشربية المعاصرة",
                content = "تحويل المشربية من عنصر زخرفي إلى *مرشّح ضوئي بارامتري*:\n• تتغير كثافة التثقيب حسب زاوية سقوط الشمس على كل واجهة.\n• إمكانية تنفيذها بألواح ألمنيوم مقطوعة بالليزر أو خرسانة GFRC.\nمرجع مبدئي لدراسة الحالات المشابهة في المناخ الحار.",
                category = "أفكار", folderId = "f-ins", status = NoteStatus.NEW,
                tagsJson = JsonTags.encode(listOf("تصميم", "إضاءة")),
                createdAt = now - 4 * d, updatedAt = now - 3 * d
            )
            val n4 = NoteEntity(
                id = "n4", title = "قائمة مواد التشطيب — الدور الأرضي",
                content = "قائمة أولية قابلة للتعديل بعد اعتماد العينات من المورد.",
                category = "عمل", folderId = "f-prj", status = NoteStatus.IN_PROGRESS,
                tagsJson = JsonTags.encode(listOf("مواد")),
                createdAt = now - 3 * d, updatedAt = now - 2 * h
            )
            listOf(n1, n2, n3, n4).forEach { db.noteDao().upsert(it) }

            db.taskDao().upsertAll(
                listOf(
                    TaskEntity(noteId = "n1", text = "رفع المخطط الأولية", done = true, position = 0),
                    TaskEntity(noteId = "n1", text = "دراسة الظلال — الساعة 4 عصرًا", done = false, position = 1),
                    TaskEntity(noteId = "n1", text = "تجهيز لوحة المواد للعميل", done = false, position = 2),
                    TaskEntity(noteId = "n2", text = "إرسال المحضر موقّعًا", done = true, position = 0),
                    TaskEntity(noteId = "n2", text = "تحديث الجدول الزمني", done = true, position = 1),
                    TaskEntity(noteId = "n4", text = "أرضيات بورسلان 120×60 — مطفي", done = true, position = 0),
                    TaskEntity(noteId = "n4", text = "دهان جدران — أبيض دافئ NCS S0502-Y", done = false, position = 1),
                    TaskEntity(noteId = "n4", text = "إضاءة خطية 3000K للممرات", done = false, position = 2),
                    TaskEntity(noteId = "n4", text = "مقابض أبواب — نحاس معتّق", done = false, position = 3)
                )
            )
            db.linkDao().add(NoteLinkEntity("n1", "n3"))
            db.linkDao().add(NoteLinkEntity("n3", "n1"))
            db.urlDao().insert(UrlEntity(noteId = "n1", url = "https://www.archdaily.com", position = 0))
            db.urlDao().insert(UrlEntity(noteId = "n3", url = "https://www.dezeen.com", position = 0))
            db.activityDao().insert(ActivityEntity(type = "seed", text = "تهيئة مساحة العمل الأولى", at = now - 6 * d))
        }
    }
}

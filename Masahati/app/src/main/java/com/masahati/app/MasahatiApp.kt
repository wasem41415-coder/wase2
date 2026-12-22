package com.masahati.app

import android.app.Application
import com.masahati.app.data.ai.AiService
import com.masahati.app.data.ai.LocalSummaryService
import com.masahati.app.data.backup.BackupManager
import com.masahati.app.data.local.MasahatiDatabase
import com.masahati.app.data.prefs.PreferencesRepository
import com.masahati.app.data.repo.FoldersRepository
import com.masahati.app.data.repo.NotesRepository
import com.masahati.app.data.repo.TaxonomyRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.util.Locale

/** Manual dependency container (no DI framework needed). */
class AppContainer(context: android.content.Context) {
    private val appContext = context.applicationContext
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val db: MasahatiDatabase = MasahatiDatabase.getInstance(appContext, appScope)
    val prefs = PreferencesRepository(appContext)
    val notes = NotesRepository(db, appContext)
    val folders = FoldersRepository(db)
    val taxonomy = TaxonomyRepository(db)
    val backup = BackupManager(db, appContext, prefs)
    val ai: AiService = LocalSummaryService()
}

class MasahatiApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        // Arabic-first experience (RTL layouts are handled by Compose).
        Locale.setDefault(Locale("ar"))
        container = AppContainer(this)
    }
}

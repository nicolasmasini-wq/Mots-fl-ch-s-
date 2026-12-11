package fr.motsfleches.app

import android.app.Application
import fr.motsfleches.app.data.AppDatabase
import fr.motsfleches.app.data.PuzzleRepository
import fr.motsfleches.app.data.SettingsRepository
import fr.motsfleches.app.sync.RemoteCatalog
import fr.motsfleches.app.sync.SyncWorker

class MotsFlechesApp : Application() {
    lateinit var repository: PuzzleRepository
        private set
    lateinit var settings: SettingsRepository
        private set

    override fun onCreate() {
        super.onCreate()
        settings = SettingsRepository(this)
        val db = AppDatabase.create(this)
        repository = PuzzleRepository(
            context = this,
            puzzleDao = db.puzzleDao(),
            progressDao = db.progressDao(),
            scoreDao = db.scoreDao(),
            remote = RemoteCatalog(BuildConfig.PUZZLE_SERVER_URL),
        )
        // Hors ligne d'abord : les grilles embarquées sont copiées en base au premier lancement,
        // puis la synchro (quand le réseau est là) ajoute les nouvelles grilles du serveur.
        SyncWorker.schedule(this)
    }
}

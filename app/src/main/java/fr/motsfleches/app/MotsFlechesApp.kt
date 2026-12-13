package fr.motsfleches.app

import android.app.Application
import fr.motsfleches.app.data.AppDatabase
import fr.motsfleches.app.data.PuzzleRepository
import fr.motsfleches.app.data.SettingsRepository
import fr.motsfleches.app.billing.PremiumManager
import fr.motsfleches.app.sync.RemoteCatalog
import fr.motsfleches.app.sync.SyncWorker

class MotsFlechesApp : Application() {
    lateinit var repository: PuzzleRepository
        private set
    lateinit var settings: SettingsRepository
        private set
    lateinit var premium: PremiumManager
        private set
    /** Limites de la version gratuite. */
    val gate by lazy { fr.motsfleches.app.billing.Gate(repository, premium) }

    override fun onCreate() {
        super.onCreate()
        settings = SettingsRepository(this)
        premium = PremiumManager(this).also { it.connect() }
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

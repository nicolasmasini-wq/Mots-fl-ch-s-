package fr.motsfleches.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Couleur de surlignage des cases (mot en cours et case sélectionnée). */
enum class CellTheme(val label: String) { JAUNE("Jaune"), BLEU("Bleu"), VERT("Vert"), ROSE("Rose"), VIOLET("Violet") }

enum class NightMode(val label: String) { SYSTEME("Comme le téléphone"), CLAIR("Clair"), SOMBRE("Sombre") }

data class Settings(
    val cellTheme: CellTheme = CellTheme.JAUNE,
    val nightMode: NightMode = NightMode.SYSTEME,
    val sound: Boolean = true,
    val vibration: Boolean = true,
    /** Le tutoriel a déjà été montré (il s'affiche au premier lancement). */
    val tutorialSeen: Boolean = false,
    /** Clavier du téléphone (vrai) ou clavier AZERTY intégré à l'appli (faux). */
    val systemKeyboard: Boolean = true,
)

/** Réglages du joueur, gardés sur le téléphone (SharedPreferences). */
class SettingsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("reglages", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private fun load() = Settings(
        cellTheme = runCatching { CellTheme.valueOf(prefs.getString("cellTheme", null)!!) }.getOrDefault(CellTheme.JAUNE),
        nightMode = runCatching { NightMode.valueOf(prefs.getString("nightMode", null)!!) }.getOrDefault(NightMode.SYSTEME),
        sound = prefs.getBoolean("sound", true),
        vibration = prefs.getBoolean("vibration", true),
        tutorialSeen = prefs.getBoolean("tutorialSeen", false),
        systemKeyboard = prefs.getBoolean("systemKeyboard", true),
    )

    fun update(transform: (Settings) -> Settings) {
        val s = transform(_settings.value)
        prefs.edit()
            .putString("cellTheme", s.cellTheme.name)
            .putString("nightMode", s.nightMode.name)
            .putBoolean("sound", s.sound)
            .putBoolean("vibration", s.vibration)
            .putBoolean("tutorialSeen", s.tutorialSeen)
            .putBoolean("systemKeyboard", s.systemKeyboard)
            .apply()
        _settings.value = s
    }
}

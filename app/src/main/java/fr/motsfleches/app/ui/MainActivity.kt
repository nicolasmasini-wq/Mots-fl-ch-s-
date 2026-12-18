package fr.motsfleches.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import fr.motsfleches.app.MotsFlechesApp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        // Un code promo utilisé dans le Play Store est pris en compte dès le retour dans l'appli.
        (application as MotsFlechesApp).premium.restore()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MotsFlechesApp
        setContent {
            val settings by app.settings.settings.collectAsStateWithLifecycle()
            MotsFlechesTheme(settings) {
                val nav = rememberNavController()
                val scope = rememberCoroutineScope()
                NavHost(navController = nav, startDestination = "list") {
                    composable("list") {
                        PuzzleListScreen(
                            onOpen = { id -> nav.navigate("game/$id") },
                            onRecords = { nav.navigate("records") },
                            onSettings = { nav.navigate("settings") },
                            onStats = { nav.navigate("stats") },
                            onBadges = { nav.navigate("badges") },
                            showTutorial = !settings.tutorialSeen,
                            onTutorialDone = { app.settings.update { it.copy(tutorialSeen = true) } },
                        )
                    }
                    composable("badges") {
                        BadgesScreen(onBack = { nav.popBackStack() })
                    }
                    composable("stats") {
                        StatsScreen(onBack = { nav.popBackStack() })
                    }
                    composable("game/{puzzleId}") {
                        GameScreen(
                            onBack = { nav.popBackStack() },
                            onNewPuzzle = { level, theme ->
                                // Enchaîner : nouvelle grille du même niveau et du même thème.
                                scope.launch {
                                    if (!app.gate.check(level, theme)) {
                                        // Limite gratuite atteinte : retour à l'accueil, qui affiche l'offre Premium.
                                        nav.popBackStack("list", inclusive = false)
                                        return@launch
                                    }
                                    runCatching { app.repository.generate(level, theme) }.onSuccess { id ->
                                        nav.navigate("game/$id") { popUpTo("list") }
                                    }
                                }
                            },
                            onSettings = { nav.navigate("settings") },
                            soundEnabled = settings.sound,
                            vibrationEnabled = settings.vibration,
                            systemKeyboard = settings.systemKeyboard,
                        )
                    }
                    composable("records") {
                        RecordsScreen(onBack = { nav.popBackStack() })
                    }
                    composable("settings") {
                        SettingsScreen(
                            settings = settings,
                            onChange = app.settings::update,
                            onBack = { nav.popBackStack() },
                        )
                    }
                }
            }
        }
    }
}

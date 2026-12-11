package fr.motsfleches.app.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import fr.motsfleches.app.MotsFlechesApp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MotsFlechesTheme {
                val nav = rememberNavController()
                val scope = rememberCoroutineScope()
                val repo = (LocalContext.current.applicationContext as MotsFlechesApp).repository
                NavHost(navController = nav, startDestination = "list") {
                    composable("list") {
                        PuzzleListScreen(
                            onOpen = { id -> nav.navigate("game/$id") },
                            onRecords = { nav.navigate("records") },
                        )
                    }
                    composable("game/{puzzleId}") {
                        GameScreen(
                            onBack = { nav.popBackStack() },
                            onNewPuzzle = { level ->
                                // Enchaîner : nouvelle grille du même niveau, à la place de celle-ci.
                                scope.launch {
                                    runCatching { repo.generate(level) }.onSuccess { id ->
                                        nav.navigate("game/$id") { popUpTo("list") }
                                    }
                                }
                            },
                        )
                    }
                    composable("records") {
                        RecordsScreen(onBack = { nav.popBackStack() })
                    }
                }
            }
        }
    }
}

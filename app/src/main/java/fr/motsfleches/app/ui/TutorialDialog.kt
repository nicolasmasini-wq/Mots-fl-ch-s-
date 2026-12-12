package fr.motsfleches.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private data class TutoPage(val emoji: String, val title: String, val text: String)

private val PAGES = listOf(
    TutoPage("👋", "Bienvenue !", "Chaque grille est créée pour toi, au hasard, et se joue même sans internet."),
    TutoPage(
        "➡️",
        "Les définitions",
        "Les cases foncées contiennent les définitions. La flèche montre où va le mot : vers la droite ou vers le bas.",
    ),
    TutoPage(
        "👆",
        "Jouer",
        "Touche une case pour la choisir, touche-la encore pour changer de sens, puis tape les lettres au clavier. " +
            "Une lettre fausse devient rouge 2 secondes.",
    ),
    TutoPage(
        "🔤",
        "Le mot mystère",
        "En haut, les cases numérotées forment le mot mystère. Ses lettres apparaissent au fur et à mesure que tu remplis la grille.",
    ),
    TutoPage(
        "⏱️",
        "Chrono et étoiles",
        "Finis avant la fin du compte à rebours et sans aide pour gagner 3 étoiles. En mode 🧘 zen, pas de chrono.",
    ),
    TutoPage(
        "💡",
        "Les outils",
        "✏️ Crayon pour les lettres dont tu n'es pas sûr, gomme pour effacer, 💡 Aide pour une lettre ou un mot (ça coûte des points).",
    ),
    TutoPage(
        "📅",
        "Chaque jour",
        "La grille du jour est la même pour tout le monde : réussis-la chaque jour pour faire grimper ta série 🔥 " +
            "et gagner des badges 🎖. Avec 📤, défie un ami sur ta grille !",
    ),
)

/** Tutoriel en quelques pages, montré au premier lancement (et depuis les réglages). */
@Composable
fun TutorialDialog(onDone: () -> Unit) {
    var page by rememberSaveable { mutableIntStateOf(0) }
    val p = PAGES[page]
    val last = page == PAGES.lastIndex
    AlertDialog(
        onDismissRequest = {},
        title = { Text("${page + 1} / ${PAGES.size}", style = MaterialTheme.typography.labelLarge) },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(p.emoji, fontSize = 48.sp)
                Text(p.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                Text(p.text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
            }
        },
        confirmButton = {
            Button(onClick = { if (last) onDone() else page++ }) { Text(if (last) "C'est parti !" else "Suivant") }
        },
        dismissButton = {
            if (!last) TextButton(onClick = onDone) { Text("Passer") }
            else if (page > 0) TextButton(onClick = { page-- }) { Text("Retour") }
        },
    )
}

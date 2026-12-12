package fr.motsfleches.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.motsfleches.core.Puzzle
import kotlin.math.roundToInt

/** Statistiques du joueur : grilles terminées, temps moyen, étoiles et aides, par niveau. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(onBack: () -> Unit, vm: RecordsViewModel = viewModel(factory = RecordsViewModel.Factory)) {
    val stats by vm.stats.collectAsStateWithLifecycle()
    val total = stats.sumOf { it.finished }
    val maxFinished = (stats.maxOfOrNull { it.finished } ?: 0).coerceAtLeast(1)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("📊 Statistiques", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = { TextButton(onClick = onBack) { Text("‹ Grilles", color = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.topBar, titleContentColor = Color.White),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tile("Grilles terminées", "$total", Modifier.weight(1f))
                Tile("Étoiles gagnées", "${stats.sumOf { it.totalStars }} ★", Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                val avg = if (total == 0) 0 else (stats.sumOf { it.avgSeconds * it.finished } / total).roundToInt()
                Tile("Temps moyen", if (total == 0) "—" else formatTime(avg), Modifier.weight(1f))
                Tile("Lettres révélées", "${stats.sumOf { it.totalRevealed }}", Modifier.weight(1f))
            }
            if (total == 0) {
                Text(
                    "Termine une grille (hors mode zen) pour voir tes statistiques ici.",
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            Text("Par niveau", style = MaterialTheme.typography.titleMedium, color = Palette.ink)
            Puzzle.DIFFICULTY_LEVELS.forEach { level ->
                val s = stats.firstOrNull { it.level == level }
                Card(colors = CardDefaults.cardColors(containerColor = Palette.card), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            LevelBadge(level)
                            Spacer(Modifier.width(10.dp))
                            Text(LEVEL_NAMES.getValue(level), fontWeight = FontWeight.Bold, color = Palette.ink, modifier = Modifier.weight(1f))
                            Text("${s?.finished ?: 0} grille(s)", color = Palette.ink)
                        }
                        Spacer(Modifier.height(8.dp))
                        // Barre de progression relative au niveau le plus joué.
                        Box(Modifier.fillMaxWidth().height(8.dp).background(Palette.gridLine, RoundedCornerShape(4.dp))) {
                            Box(
                                Modifier
                                    .fillMaxWidth(((s?.finished ?: 0).toFloat() / maxFinished).coerceIn(0f, 1f))
                                    .height(8.dp)
                                    .background(Palette.level(level), RoundedCornerShape(4.dp)),
                            )
                        }
                        if (s != null) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                "Temps moyen ${formatTime(s.avgSeconds.roundToInt())} · record ${formatTime(s.bestSeconds)} · " +
                                    "meilleur score ${s.bestScore} · ${"%.1f".format(s.totalStars.toDouble() / s.finished)} ★ en moyenne",
                                style = MaterialTheme.typography.bodySmall,
                                color = Palette.ink,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Tile(label: String, value: String, modifier: Modifier) {
    Card(colors = CardDefaults.cardColors(containerColor = Palette.card), modifier = modifier) {
        Column(Modifier.padding(14.dp)) {
            Text(value, fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Palette.mystery)
            Text(label, style = MaterialTheme.typography.bodySmall, color = Palette.ink)
        }
    }
}

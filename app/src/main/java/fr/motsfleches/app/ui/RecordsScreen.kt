package fr.motsfleches.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.motsfleches.core.Puzzle

/** Meilleurs scores enregistrés sur ce téléphone, par niveau. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordsScreen(onBack: () -> Unit, vm: RecordsViewModel = viewModel(factory = RecordsViewModel.Factory)) {
    var level by rememberSaveable { mutableIntStateOf(1) }
    val flow = remember(level) { vm.top(level) }
    val scores by flow.collectAsState(initial = emptyList())

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("🏆 Records", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = { TextButton(onClick = onBack) { Text("‹ Grilles", color = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.topBar, titleContentColor = Color.White),
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            TabRow(selectedTabIndex = level - 1, containerColor = Palette.level(level), contentColor = Color.White) {
                Puzzle.DIFFICULTY_LEVELS.forEach { lvl ->
                    Tab(selected = lvl == level, onClick = { level = lvl }, text = { Text(LEVEL_NAMES.getValue(lvl)) })
                }
            }
            if (scores.isEmpty()) {
                Text(
                    "Pas encore de score à ce niveau. Termine une grille pour entrer au palmarès !",
                    modifier = Modifier.padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
            LazyColumn(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(scores, key = { _, s -> s.id }) { i, s ->
                    Card(colors = CardDefaults.cardColors(containerColor = Palette.card), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                when (i) { 0 -> "🥇"; 1 -> "🥈"; 2 -> "🥉"; else -> "${i + 1}." },
                                fontSize = 22.sp,
                                modifier = Modifier.width(40.dp),
                            )
                            Column(Modifier.weight(1f)) {
                                Text("${s.score} points", fontWeight = FontWeight.Bold, color = Palette.ink, fontSize = 18.sp)
                                Text(
                                    "⏱ ${formatTime(s.seconds)} · 💡 ${s.revealed}",
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("★".repeat(s.stars) + "☆".repeat(3 - s.stars), color = Palette.gold, fontSize = 20.sp)
                        }
                    }
                }
            }
        }
    }
}

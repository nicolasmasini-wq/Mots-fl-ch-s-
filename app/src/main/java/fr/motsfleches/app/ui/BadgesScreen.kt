package fr.motsfleches.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.motsfleches.core.Badge

/** Badges gagnés (en couleur) et à gagner (grisés), avec la série de grilles du jour. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BadgesScreen(onBack: () -> Unit, vm: RecordsViewModel = viewModel(factory = RecordsViewModel.Factory)) {
    val progression by vm.progression.collectAsStateWithLifecycle()
    val earned = progression?.badges.orEmpty()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Badges · ${earned.size} / ${Badge.entries.size}") },
                navigationIcon = { TextButton(onClick = onBack) { Text("‹ Retour", color = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.topBar, titleContentColor = Color.White),
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.padding(padding),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = Palette.mystery), modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("🔥", fontSize = 32.sp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Série en cours : ${progression?.currentStreak ?: 0} j", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Meilleure série : ${progression?.bestStreak ?: 0} j", color = Color.White)
                            Text("Grilles du jour réussies : ${progression?.dailyDone?.size ?: 0}", color = Color.White)
                        }
                    }
                }
            }
            items(Badge.entries) { b ->
                val has = b in earned
                Card(
                    colors = CardDefaults.cardColors(containerColor = Palette.card),
                    modifier = Modifier.fillMaxWidth().alpha(if (has) 1f else 0.45f),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (has) b.emoji else "🔒", fontSize = 30.sp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(b.label, style = MaterialTheme.typography.titleMedium, color = Palette.ink)
                            Text(b.description, style = MaterialTheme.typography.bodyMedium, color = Palette.inkLight)
                        }
                        if (has) Text("✓", color = Palette.revealed, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

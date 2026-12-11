package fr.motsfleches.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.motsfleches.app.data.PuzzleSummary
import fr.motsfleches.core.Puzzle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleListScreen(
    onOpen: (String) -> Unit,
    onRecords: () -> Unit,
    onSettings: () -> Unit,
    vm: PuzzleListViewModel = viewModel(factory = PuzzleListViewModel.Factory),
) {
    val puzzles by vm.puzzles.collectAsStateWithLifecycle()
    val level by vm.level.collectAsStateWithLifecycle()
    val generating by vm.generating.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    var askLevel by remember { mutableStateOf(false) }

    if (askLevel) {
        NewPuzzleDialog(
            onPick = { lvl -> askLevel = false; vm.generate(lvl, onOpen) },
            onDismiss = { askLevel = false },
        )
    }
    error?.let { msg ->
        AlertDialog(
            onDismissRequest = vm::dismissError,
            confirmButton = { TextButton(onClick = vm::dismissError) { Text("OK") } },
            text = { Text(msg) },
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Mots fléchés", style = MaterialTheme.typography.headlineSmall) },
                actions = {
                    TextButton(onClick = onRecords) { Text("🏆 Records", color = Color.White) }
                    TextButton(onClick = onSettings) { Text("⚙", color = Color.White, fontSize = 20.sp) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Palette.topBar,
                    titleContentColor = Color.White,
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    // Niveau déjà choisi dans le filtre : on génère directement, sinon on demande.
                    val lvl = level
                    if (lvl != null) vm.generate(lvl, onOpen) else askLevel = true
                },
                containerColor = Palette.mystery,
                contentColor = Color.White,
                icon = {
                    if (generating) CircularProgressIndicator(Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    else Text("＋", fontSize = 20.sp)
                },
                text = { Text(if (generating) "Génération…" else "Nouvelle grille", fontWeight = FontWeight.Bold) },
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            LevelPicker(level, onSelect = vm::selectLevel)
            val list = puzzles
            when {
                list == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                list.isEmpty() -> Text(
                    "Aucune grille de ce niveau pour l'instant. Touche « Nouvelle grille » pour en créer une !",
                    modifier = Modifier.padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )
                else -> PuzzleList(list, onOpen)
            }
        }
    }
}

/** Choix du niveau de la grille à générer. */
@Composable
private fun NewPuzzleDialog(onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle grille", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Puzzle.DIFFICULTY_LEVELS.forEach { lvl ->
                    OutlinedButton(onClick = { onPick(lvl) }, modifier = Modifier.fillMaxWidth()) {
                        LevelBadge(lvl)
                        Spacer(Modifier.width(12.dp))
                        Text(LEVEL_NAMES.getValue(lvl), modifier = Modifier.weight(1f))
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

@Composable
fun LevelBadge(level: Int) {
    Box(
        Modifier.size(28.dp).background(Palette.level(level), RoundedCornerShape(50)),
        contentAlignment = Alignment.Center,
    ) { Text("$level", color = Color.White, fontWeight = FontWeight.Bold) }
}

/** Choix du niveau de difficulté : Tous, 1, 2, 3 ou 4. */
@Composable
private fun LevelPicker(selected: Int?, onSelect: (Int?) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(selected = selected == null, onClick = { onSelect(null) }, label = { Text("Tous") })
        Puzzle.DIFFICULTY_LEVELS.forEach { lvl ->
            FilterChip(
                selected = selected == lvl,
                onClick = { onSelect(lvl) },
                label = { Text("$lvl · ${LEVEL_NAMES.getValue(lvl)}") },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Palette.level(lvl),
                    selectedLabelColor = Color.White,
                ),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PuzzleList(list: List<PuzzleSummary>, onOpen: (String) -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(list, key = { it.id }) { p ->
            Card(
                onClick = { onOpen(p.id) },
                colors = CardDefaults.cardColors(containerColor = Palette.card),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    LevelBadge(p.difficulty)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.title, style = MaterialTheme.typography.titleMedium, color = Palette.ink)
                        Text(
                            LEVEL_NAMES.getValue(p.difficulty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.level(p.difficulty),
                        )
                    }
                    when {
                        p.solved -> Text(
                            "★".repeat(p.stars) + "☆".repeat(3 - p.stars),
                            color = Palette.gold,
                            fontSize = 22.sp,
                        )
                        p.started -> Text("En cours", color = Palette.inkLight, fontWeight = FontWeight.SemiBold)
                        else -> Text("Nouvelle", color = Palette.mystery, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

package fr.motsfleches.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import fr.motsfleches.app.data.PuzzleSummary
import fr.motsfleches.core.Puzzle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleListScreen(
    onOpen: (String) -> Unit,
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
        topBar = { TopAppBar(title = { Text("Mots fléchés") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    // Niveau déjà choisi dans le filtre : on génère directement, sinon on demande.
                    val lvl = level
                    if (lvl != null) vm.generate(lvl, onOpen) else askLevel = true
                },
                icon = {
                    if (generating) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    else Text("＋")
                },
                text = { Text(if (generating) "Génération…" else "Nouvelle grille") },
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
                    "Aucune grille de ce niveau pour l'instant.",
                    modifier = Modifier.padding(16.dp),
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
        title = { Text("Nouvelle grille aléatoire") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Puzzle.DIFFICULTY_LEVELS.forEach { lvl ->
                    OutlinedButton(onClick = { onPick(lvl) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Niveau $lvl · ${LEVEL_NAMES.getValue(lvl)}")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

private val LEVEL_NAMES = mapOf(1 to "Facile", 2 to "Moyen", 3 to "Difficile", 4 to "Expert")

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
            )
        }
    }
}

@Composable
private fun PuzzleList(list: List<PuzzleSummary>, onOpen: (String) -> Unit) {
    LazyColumn {
        items(list, key = { it.id }) { p ->
            ListItem(
                headlineContent = { Text(p.title) },
                supportingContent = { Text("Niveau ${p.difficulty} · " + "★".repeat(p.difficulty) + "☆".repeat(4 - p.difficulty)) },
                trailingContent = {
                    Text(
                        when {
                            p.solved -> "Terminée ✓"
                            p.started -> "En cours"
                            else -> "Nouvelle"
                        },
                    )
                },
                modifier = Modifier.clickable { onOpen(p.id) },
            )
            HorizontalDivider()
        }
    }
}

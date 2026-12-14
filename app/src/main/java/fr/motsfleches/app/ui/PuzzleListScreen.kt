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
import fr.motsfleches.core.Theme
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Switch
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.KeyboardCapitalization
import fr.motsfleches.app.data.Progression
import fr.motsfleches.core.Daily
import fr.motsfleches.app.billing.Access

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PuzzleListScreen(
    onOpen: (String) -> Unit,
    onRecords: () -> Unit,
    onSettings: () -> Unit,
    onStats: () -> Unit,
    onBadges: () -> Unit,
    showTutorial: Boolean,
    onTutorialDone: () -> Unit,
    vm: PuzzleListViewModel = viewModel(factory = PuzzleListViewModel.Factory),
) {
    val puzzles by vm.puzzles.collectAsStateWithLifecycle()
    val level by vm.level.collectAsStateWithLifecycle()
    val generating by vm.generating.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val lastUnfinished by vm.lastUnfinished.collectAsStateWithLifecycle()
    val progression by vm.progression.collectAsStateWithLifecycle()
    var askLevel by remember { mutableStateOf(false) }
    /** Thème présélectionné dans « Nouvelle grille » (Ados depuis le bouton de l'espace Ados). */
    var askTheme by remember { mutableStateOf<Theme?>(null) }
    var askCode by remember { mutableStateOf(false) }

    if (showTutorial) TutorialDialog(onDone = onTutorialDone)
    val premium = premiumManager()
    val offer by premium.offer.collectAsStateWithLifecycle()
    val premiumState by premium.state.collectAsStateWithLifecycle()
    offer?.let { reason -> PremiumOfferDialog(reason, onDismiss = premium::dismissOffer) }
    if (askLevel) {
        NewPuzzleDialog(
            initialLevel = level ?: 1,
            initialTheme = askTheme,
            premium = premiumState.premium,
            onCreate = { lvl, theme, zen -> askLevel = false; vm.generate(lvl, theme, zen, onOpen) },
            onCode = { askLevel = false; askCode = true },
            onDismiss = { askLevel = false },
        )
    }
    if (askCode) {
        CodeDialog(
            onSubmit = { text -> vm.openCode(text) { id -> askCode = false; onOpen(id) } },
            onDismiss = { askCode = false },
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
                title = { Text("Mots Fléchés Infini", style = MaterialTheme.typography.headlineSmall) },
                actions = {
                    TextButton(onClick = onBadges) { Text("🎖", fontSize = 20.sp) }
                    TextButton(onClick = onRecords) { Text("🏆", fontSize = 20.sp) }
                    TextButton(onClick = onStats) { Text("📊", fontSize = 20.sp) }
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
                onClick = { if (!generating) { askTheme = null; askLevel = true } },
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
            DailyCard(vm.daily, progression, onPlay = { vm.openDaily(onOpen) })
            OutlinedButton(
                onClick = { if (!generating) { askTheme = Theme.ADOS; askLevel = true } },
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp),
            ) {
                Text("${Theme.ADOS.emoji} Espace Ados 13-16 ans · 3 niveaux", fontWeight = FontWeight.SemiBold)
            }
            lastUnfinished?.takeIf { !it.id.startsWith(Daily.ID_PREFIX) || progression?.today == null }
                ?.let { p -> ContinueCard(p, onOpen) }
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

/** Reprendre la dernière partie commencée. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContinueCard(p: PuzzleSummary, onOpen: (String) -> Unit) {
    Card(
        onClick = { onOpen(p.id) },
        colors = CardDefaults.cardColors(containerColor = Palette.highlight),
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("▶", fontSize = 26.sp, color = Palette.onCursor)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Continuer", fontWeight = FontWeight.Bold, color = Palette.onCursor)
                Text(p.title, style = MaterialTheme.typography.bodyMedium, color = Palette.onCursor)
            }
            LevelBadge(p.difficulty)
        }
    }
}

/** Nouvelle grille : choix du niveau, du thème (ou sans thème) et du mode zen. */
@Composable
private fun NewPuzzleDialog(
    initialLevel: Int,
    initialTheme: Theme?,
    premium: Boolean,
    onCreate: (Int, Theme?, Boolean) -> Unit,
    onCode: () -> Unit,
    onDismiss: () -> Unit,
) {
    var lvl by rememberSaveable { mutableIntStateOf(initialLevel) }
    var themeName by rememberSaveable { mutableStateOf(initialTheme?.name) }
    var zen by rememberSaveable { mutableStateOf(false) }
    val theme = Theme.entries.firstOrNull { it.name == themeName }
    // L'espace Ados n'a que 3 niveaux.
    val levels = if (theme == Theme.ADOS) Theme.ADOS_LEVELS else Puzzle.DIFFICULTY_LEVELS
    val chosen = lvl.coerceIn(levels.first, levels.last)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle grille", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Niveau", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    levels.forEach { l ->
                        FilterChip(
                            selected = l == chosen,
                            onClick = { lvl = l },
                            label = { Text(if (premium || Access.levelFree(l)) "$l" else "$l 🔒") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = Palette.level(l),
                                selectedLabelColor = Color.White,
                            ),
                        )
                    }
                }
                Text(LEVEL_NAMES.getValue(chosen), color = Palette.level(chosen), fontWeight = FontWeight.SemiBold)
                if (!premium) {
                    Text(
                        "🔒 = Premium. Version gratuite : ${Access.FREE_PER_DAY} grilles par jour, plus la grille du jour.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text("Thème", style = MaterialTheme.typography.titleMedium)
                FilterChip(
                    selected = theme == null,
                    onClick = { themeName = null },
                    label = { Text("🎲 Sans thème") },
                )
                Theme.entries.forEach { t ->
                    FilterChip(
                        selected = t == theme,
                        onClick = { themeName = t.name },
                        label = { Text("${t.emoji} ${t.label}" + if (premium || Access.themeFree(t)) "" else " 🔒") },
                    )
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("🧘 Mode zen", style = MaterialTheme.typography.titleMedium)
                        Text("Sans chrono ni score", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = zen, onCheckedChange = { zen = it })
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = onCode, modifier = Modifier.fillMaxWidth()) {
                    Text("🔑 J'ai un code")
                }
            }
        },
        confirmButton = { Button(onClick = { onCreate(chosen, theme, zen) }) { Text("Créer la grille") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

/** Grille du jour : la même pour tout le monde, avec la série de jours réussis. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DailyCard(daily: Daily, progression: Progression?, onPlay: () -> Unit) {
    val done = progression?.today
    val streak = progression?.currentStreak ?: 0
    val theme = daily.code.theme
    Card(
        onClick = onPlay,
        colors = CardDefaults.cardColors(containerColor = Palette.mystery),
        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("📅", fontSize = 28.sp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Grille du jour", fontWeight = FontWeight.Bold, color = Color.White, fontSize = 18.sp)
                Text(
                    (if (theme == null) "🎲 Sans thème" else "${theme.emoji} ${theme.label}") + " · " + LEVEL_NAMES.getValue(Daily.LEVEL),
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    if (streak > 0) "🔥 Série : $streak jour" + (if (streak > 1) "s" else "") else "Lance ta série de jours !",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (done != null) {
                Text("★".repeat(done.stars) + "☆".repeat(3 - done.stars), color = Palette.gold, fontSize = 22.sp)
            } else {
                Text("Jouer ›", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** Saisie du code d'une grille partagée par un ami. */
@Composable
private fun CodeDialog(onSubmit: (String) -> Boolean, onDismiss: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Grille d'un ami") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tape le code reçu, par exemple 21-K7Q2M9.")
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.uppercase(); invalid = false },
                    singleLine = true,
                    isError = invalid,
                    label = { Text("Code") },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                )
                if (invalid) Text("Ce code n'existe pas. Vérifie-le.", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = { Button(onClick = { invalid = !onSubmit(text) }) { Text("Jouer") } },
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
                            LEVEL_NAMES.getValue(p.difficulty) + if (p.zen) " · 🧘 zen" else "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Palette.level(p.difficulty),
                        )
                    }
                    when {
                        p.solved && p.zen -> Text("Terminée ✓", color = Palette.revealed, fontWeight = FontWeight.SemiBold)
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

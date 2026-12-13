package fr.motsfleches.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.motsfleches.core.Cell
import fr.motsfleches.core.Clue
import fr.motsfleches.core.Direction
import fr.motsfleches.core.GameState
import fr.motsfleches.core.Pos
import fr.motsfleches.core.Scoring
import fr.motsfleches.core.Theme
import kotlinx.coroutines.delay
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.ui.draw.shadow
import fr.motsfleches.core.Badge
import fr.motsfleches.core.PuzzleCode
import android.content.Context
import android.content.Intent

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GameScreen(
    onBack: () -> Unit,
    onNewPuzzle: (level: Int, theme: Theme?) -> Unit,
    onSettings: () -> Unit,
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    /** Clavier du téléphone (par défaut) ou clavier AZERTY intégré. */
    systemKeyboard: Boolean,
    vm: GameViewModel = viewModel(factory = GameViewModel.Factory),
) {
    val ui by vm.ui.collectAsStateWithLifecycle()

    // Sons du jeu, si activés dans les réglages.
    val context = LocalContext.current
    val player = remember { SoundPlayer(context) }
    DisposableEffect(player) { onDispose { player.release() } }
    val currentSoundEnabled by rememberUpdatedState(soundEnabled)
    val currentVibrationEnabled by rememberUpdatedState(vibrationEnabled)
    LaunchedEffect(vm) {
        vm.sounds.collect { player.play(it, currentSoundEnabled, currentVibrationEnabled) }
    }

    // Chrono : avance d'une seconde tant que l'écran est au premier plan.
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                delay(1_000)
                vm.tick()
            }
        }
    }

    val current = ui
    val level = current?.game?.puzzle?.difficulty ?: 1
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Niveau $level · ${LEVEL_NAMES[level]}", style = MaterialTheme.typography.titleMedium)
                        current?.game?.puzzle?.theme?.let { theme ->
                            Text("${theme.emoji} ${theme.label}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                },
                navigationIcon = { TextButton(onClick = onBack) { Text("‹ Grilles", color = Color.White) } },
                actions = {
                    if (current != null) {
                        if (current.zen) ZenChip() else TimerChip(current.game)
                        current.code?.let { code ->
                            TextButton(onClick = { shareCode(context, code) }) { Text("📤", fontSize = 18.sp) }
                        }
                    }
                    TextButton(onClick = onSettings) { Text("⚙", color = Color.White, fontSize = 20.sp) }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Palette.level(level),
                    titleContentColor = Color.White,
                ),
            )
        },
    ) { padding ->
        if (current == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        val game = current.game
        val errors = if (current.showErrors) game.errors() else emptySet()
        // Clavier du téléphone : un champ invisible reçoit les lettres, une par une.
        val focus = remember { FocusRequester() }
        val keyboard = LocalSoftwareKeyboardController.current
        fun openKeyboard() {
            if (!systemKeyboard || game.isSolved) return
            runCatching { focus.requestFocus() }
            keyboard?.show()
        }
        LaunchedEffect(systemKeyboard) { if (systemKeyboard) { delay(300); openKeyboard() } }
        LaunchedEffect(current.victory != null) { if (current.victory != null) keyboard?.hide() }
        Column(
            Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding()
                .padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            MysteryBar(game, compact = systemKeyboard || WindowInsets.isImeVisible)
            PuzzleGrid(
                game, errors + current.flashing, current.flashing,
                onTap = { vm.tap(it); openKeyboard() },
                modifier = Modifier.weight(1f).padding(vertical = 6.dp),
            )
            ClueBar(game.currentClue, solved = game.isSolved)
            Toolbar(game = game, zen = current.zen, vm = vm)
            if (systemKeyboard) {
                SystemKeyboardInput(focus, onLetter = vm::type, onBackspace = vm::backspace)
            } else {
                AzertyKeyboard(onLetter = vm::type, onBackspace = vm::backspace)
            }
        }
        current.victory?.let { result ->
            VictoryDialog(
                result = result,
                zen = current.zen,
                mystery = game.puzzle.mystery?.word,
                newBadges = current.newBadges,
                onShare = current.code?.let { code -> { shareCode(context, code) } },
                onNewPuzzle = { vm.dismissVictory(); onNewPuzzle(level, game.puzzle.theme) },
                onBackToList = { vm.dismissVictory(); onBack() },
                onClose = vm::dismissVictory,
            )
        }
    }
}

/** Barre d'outils : vérifier, crayon, gomme et aides. */
@Composable
private fun Toolbar(game: GameState, zen: Boolean, vm: GameViewModel) {
    var eraserMenu by remember { mutableStateOf(false) }
    var helpMenu by remember { mutableStateOf(false) }
    fun cost(n: Int) = if (zen) "" else "  (−${100 * n})"
    val wordLeft = game.currentClue?.cells?.count {
        game.entries[it] != (game.puzzle[it] as Cell.LetterCell).solution
    } ?: 0
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        OutlinedButton(onClick = vm::check, modifier = Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) {
            Text("✔ Vérif.", fontSize = 13.sp)
        }
        val pencilOn = game.pencilMode
        OutlinedButton(
            onClick = vm::togglePencil,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(4.dp),
            colors = if (pencilOn) ButtonDefaults.outlinedButtonColors(containerColor = Palette.highlight) else ButtonDefaults.outlinedButtonColors(),
        ) { Text(if (pencilOn) "✏ Crayon ✓" else "✏ Crayon", fontSize = 13.sp) }
        Box(Modifier.weight(1f)) {
            OutlinedButton(onClick = { eraserMenu = true }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(4.dp)) {
                Text("🧽 Gomme", fontSize = 13.sp)
            }
            DropdownMenu(expanded = eraserMenu, onDismissRequest = { eraserMenu = false }) {
                DropdownMenuItem(text = { Text("Effacer le mot") }, onClick = { eraserMenu = false; vm.eraseWord() })
                DropdownMenuItem(
                    text = { Text("Effacer les lettres au crayon") },
                    enabled = game.pencil.isNotEmpty(),
                    onClick = { eraserMenu = false; vm.erasePencil() },
                )
            }
        }
        Box(Modifier.weight(1f)) {
            OutlinedButton(onClick = { helpMenu = true }, modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(4.dp)) {
                Text("💡 Aide", fontSize = 13.sp)
            }
            DropdownMenu(expanded = helpMenu, onDismissRequest = { helpMenu = false }) {
                DropdownMenuItem(text = { Text("Révéler cette lettre${cost(1)}") }, onClick = { helpMenu = false; vm.reveal() })
                DropdownMenuItem(
                    text = { Text("1re lettre du mot${cost(1)}") },
                    onClick = { helpMenu = false; vm.revealFirstLetter() },
                )
                DropdownMenuItem(
                    text = { Text("Révéler tout le mot${cost(wordLeft)}") },
                    enabled = wordLeft > 0,
                    onClick = { helpMenu = false; vm.revealWord() },
                )
            }
        }
    }
}

@Composable
private fun ZenChip() {
    Surface(color = Color.White.copy(alpha = 0.2f), shape = RoundedCornerShape(50), modifier = Modifier.padding(end = 4.dp)) {
        Text("🧘 Zen", color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

/** Compte à rebours du bonus de temps, puis chrono une fois le temps cible dépassé. */
@Composable
private fun TimerChip(game: GameState) {
    val remaining = Scoring.remainingSeconds(game)
    val text = when {
        game.isSolved -> "⏱ ${formatTime(game.elapsedSeconds)}"
        remaining > 0 -> "⏳ ${formatTime(remaining)}"
        else -> "⚠ +${formatTime(Scoring.overtimeSeconds(game))}"
    }
    Surface(
        color = when {
            game.isSolved -> Color.White.copy(alpha = 0.2f)
            remaining == 0 -> Palette.error // en retard : chaque seconde coûte des points
            remaining <= 30 -> Palette.mystery
            else -> Color.White.copy(alpha = 0.2f)
        },
        shape = RoundedCornerShape(50),
        modifier = Modifier.padding(end = 12.dp),
    ) {
        Text(text, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

/** Le mot mystère : une case numérotée par lettre, remplie au fur et à mesure. */
@Composable
private fun MysteryBar(game: GameState, compact: Boolean = false) {
    val mystery = game.puzzle.mystery ?: return
    val letters = game.mysteryLetters
    if (compact) {
        // Clavier ouvert : version sur une ligne, pour laisser de la place à la grille.
        Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(10.dp), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(mystery.hint, style = MaterialTheme.typography.labelMedium, color = Palette.ink, maxLines = 1, modifier = Modifier.weight(1f))
                Spacer(Modifier.width(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    letters.forEachIndexed { i, ch ->
                        Box(
                            Modifier.size(22.dp)
                                .background(if (ch != null) Palette.mystery else Palette.cell, RoundedCornerShape(4.dp))
                                .border(1.dp, Palette.mystery, RoundedCornerShape(4.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (ch != null) Text("$ch", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            else Text("${i + 1}", color = Palette.mystery, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        return
    }
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                "Mot mystère · ${mystery.hint}",
                style = MaterialTheme.typography.labelLarge,
                color = Palette.ink,
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                letters.forEachIndexed { i, ch ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            Modifier
                                .size(30.dp)
                                .background(if (ch != null) Palette.mystery else Palette.cell, RoundedCornerShape(6.dp))
                                .border(1.5.dp, Palette.mystery, RoundedCornerShape(6.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(ch?.toString() ?: "", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                        }
                        Text("${i + 1}", fontSize = 10.sp, color = Palette.mystery, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun PuzzleGrid(
    game: GameState,
    errors: Set<Pos>,
    flashing: Set<Pos>,
    onTap: (Pos) -> Unit,
    modifier: Modifier = Modifier,
) {
    val puzzle = game.puzzle
    val word = game.currentClue?.cells.orEmpty().toSet()
    // Zoom à deux doigts (jusqu'à ×3), puis déplacement au doigt une fois la grille agrandie.
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(
        modifier.fillMaxWidth().clipToBounds().pointerInput(Unit) {
            // Les gestes sont lus avant les cases (passe « Initial ») : sinon le clic des cases
            // annule le geste. Deux doigts = zoom ; un doigt qui glisse = déplacement si agrandie.
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var dragged = 0f
                do {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val fingers = event.changes.count { it.pressed }
                    val zoom = event.calculateZoom()
                    val pan = event.calculatePan()
                    dragged += pan.getDistance()
                    val pinching = fingers >= 2
                    val panning = fingers == 1 && scale > 1.01f && dragged > viewConfiguration.touchSlop
                    if (pinching || panning) {
                        val newScale = if (pinching) (scale * zoom).coerceIn(1f, 3f) else scale
                        val maxX = size.width * (newScale - 1f) / 2f
                        val maxY = size.height * (newScale - 1f) / 2f
                        offset = if (newScale <= 1.01f) Offset.Zero
                        else Offset((offset.x + pan.x).coerceIn(-maxX, maxX), (offset.y + pan.y).coerceIn(-maxY, maxY))
                        scale = newScale
                        // Le geste n'est pas un clic sur une case.
                        event.changes.forEach { it.consume() }
                    }
                } while (event.changes.any { it.pressed })
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        // La grille prend toute la largeur, même quand le clavier du téléphone réduit la hauteur :
        // si elle est trop haute, elle défile, et la case en cours reste toujours visible.
        val cell: Dp = minOf(maxWidth / puzzle.width, 56.dp)
        val scroll = rememberScrollState()
        val density = LocalDensity.current
        val viewport = maxHeight
        LaunchedEffect(game.cursor.row, viewport) {
            with(density) {
                val target = (cell * game.cursor.row).toPx() - (viewport.toPx() - cell.toPx()) / 2f
                scroll.animateScrollTo(target.toInt().coerceIn(0, scroll.maxValue))
            }
        }
        if (scale > 1.01f) {
            Surface(
                shape = RoundedCornerShape(50),
                color = Palette.ink.copy(alpha = 0.85f),
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).zIndex(1f)
                    .clickable { scale = 1f; offset = Offset.Zero },
            ) { Text("↺ Taille normale", color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)) }
        }
        Box(
            Modifier.fillMaxWidth().verticalScroll(scroll, enabled = scale <= 1.01f).heightIn(min = viewport),
            contentAlignment = Alignment.Center,
        ) {
        Column(
            Modifier.graphicsLayer {
                scaleX = scale; scaleY = scale
                translationX = offset.x; translationY = offset.y
            }.border(2.dp, Palette.ink),
        ) {
            for (r in 0 until puzzle.height) Row {
                for (c in 0 until puzzle.width) {
                    val pos = Pos(r, c)
                    val m = Modifier.size(cell).border(0.5.dp, Palette.gridLine).clickable { onTap(pos) }
                    when (val data = puzzle[pos]) {
                        is Cell.ClueCell -> ClueCellView(data, m)
                        is Cell.LetterCell -> LetterCellView(
                            letter = game.entries[pos],
                            number = puzzle.mysteryNumber(pos),
                            background = when (pos) {
                                in flashing -> Palette.errorCell
                                game.cursor -> Palette.cursor
                                in word -> Palette.highlight
                                else -> Palette.cell
                            },
                            color = when (pos) {
                                in errors -> Palette.error
                                in game.revealed -> Palette.revealed
                                in game.pencil -> Palette.inkLight.copy(alpha = 0.7f)
                                game.cursor -> Palette.onCursor
                                else -> Palette.ink
                            },
                            size = cell,
                            modifier = m,
                        )
                        null -> Spacer(m)
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun LetterCellView(letter: Char?, number: Int?, background: Color, color: Color, size: Dp, modifier: Modifier) {
    Box(modifier.background(background)) {
        if (number != null) {
            // Numéro de la lettre du mot mystère : étiquette en relief dans le coin (style « F »).
            val tag = RoundedCornerShape(bottomEnd = size * 0.18f)
            Box(
                Modifier.align(Alignment.TopStart)
                    .defaultMinSize(minWidth = size * 0.34f, minHeight = size * 0.38f)
                    .shadow(2.dp, tag)
                    .background(Palette.mystery, tag)
                    .padding(horizontal = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "$number",
                    color = Color.White,
                    fontSize = (size.value * 0.29f).sp,
                    lineHeight = (size.value * 0.32f).sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
        }
        Text(
            text = letter?.toString() ?: "",
            modifier = Modifier.align(Alignment.Center),
            fontSize = (size.value * 0.55f).sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.SansSerif,
            color = color,
        )
    }
}

/** Case de définition : une ou deux définitions empilées, avec la flèche du sens du mot. */
@Composable
private fun ClueCellView(cell: Cell.ClueCell, modifier: Modifier) {
    Column(modifier.background(if (cell.clues.isEmpty()) Palette.blackCell else Palette.clueCell)) {
        cell.clues.forEachIndexed { i, clue ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(0.5.dp).background(Palette.ink.copy(alpha = 0.4f)))
            Box(Modifier.weight(1f).fillMaxWidth().padding(1.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = clue.text + " " + arrow(clue),
                    fontSize = 7.sp,
                    lineHeight = 8.sp,
                    textAlign = TextAlign.Center,
                    color = Palette.clueText,
                )
            }
        }
    }
}

private fun arrow(clue: Clue): String {
    val bent = clue.start != clue.clueCell.next(clue.direction)
    return when (clue.direction) {
        Direction.ACROSS -> if (bent) "↳" else "→"
        Direction.DOWN -> if (bent) "↴" else "↓"
    }
}

@Composable
private fun ClueBar(clue: Clue?, solved: Boolean) {
    Surface(
        color = if (solved) Palette.success else MaterialTheme.colorScheme.primaryContainer,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    ) {
        Text(
            text = when {
                solved -> "🎉 Bravo, grille terminée !"
                clue != null -> "${arrow(clue)}  ${clue.text}  (${clue.answer.length} lettres)"
                else -> ""
            },
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Medium,
            color = Palette.ink,
        )
    }
}

@Composable
private fun VictoryDialog(
    result: Scoring.Result,
    zen: Boolean,
    mystery: String?,
    newBadges: List<Badge>,
    onShare: (() -> Unit)?,
    onNewPuzzle: () -> Unit,
    onBackToList: () -> Unit,
    onClose: () -> Unit,
) {
    // Les boutons ne réagissent qu'après 1,5 s : un doigt encore en train de taper sur le
    // clavier ne doit pas lancer une nouvelle grille par accident.
    var armed by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(1_500)
        armed = true
    }
    AlertDialog(
        onDismissRequest = { if (armed) onClose() },
        title = { Text("Grille terminée !", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                if (zen) {
                    Text("🧘", fontSize = 40.sp)
                    Text("Mode zen", style = MaterialTheme.typography.headlineSmall, color = Palette.ink)
                } else {
                    Text(
                        "★".repeat(result.stars) + "☆".repeat(3 - result.stars),
                        fontSize = 40.sp,
                        color = Palette.gold,
                    )
                    Text("${result.score} points", style = MaterialTheme.typography.headlineSmall, color = Palette.ink)
                }
                Spacer(Modifier.height(8.dp))
                if (!zen) Text("Temps : ${formatTime(result.seconds)}")
                Text("Lettres révélées : ${result.revealed}")
                if (mystery != null) {
                    Spacer(Modifier.height(8.dp))
                    Text("Mot mystère : $mystery", fontWeight = FontWeight.Bold, color = Palette.mystery)
                }
                if (newBadges.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    Text(if (newBadges.size == 1) "Nouveau badge !" else "Nouveaux badges !", fontWeight = FontWeight.Bold, color = Palette.gold)
                    newBadges.forEach { b -> Text("${b.emoji} ${b.label}", fontSize = 18.sp, color = Palette.ink) }
                }
            }
        },
        // Le joueur choisit la suite : rien ne démarre tout seul.
        confirmButton = {
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = onClose, enabled = armed, modifier = Modifier.fillMaxWidth()) {
                    Text("Voir ma grille")
                }
                OutlinedButton(onClick = onBackToList, enabled = armed, modifier = Modifier.fillMaxWidth()) {
                    Text("Retour aux grilles")
                }
                TextButton(onClick = onNewPuzzle, enabled = armed, modifier = Modifier.fillMaxWidth()) {
                    Text("Nouvelle grille du même niveau")
                }
                if (onShare != null) {
                    TextButton(onClick = onShare, enabled = armed, modifier = Modifier.fillMaxWidth()) {
                        Text("📤 Défier un ami sur cette grille")
                    }
                }
            }
        },
    )
}

/**
 * Saisie avec le clavier du téléphone : un champ invisible qui garde toujours un espace.
 * Chaque lettre tapée est envoyée à la grille ; effacer l'espace = touche « effacer ».
 * Type « mot de passe » : ni correcteur ni suggestions.
 */
@Composable
private fun SystemKeyboardInput(focus: FocusRequester, onLetter: (Char) -> Unit, onBackspace: () -> Unit) {
    val empty = TextFieldValue(" ", TextRange(1))
    var value by remember { mutableStateOf(empty) }
    BasicTextField(
        value = value,
        onValueChange = { v ->
            if (v.text.isEmpty()) onBackspace()
            else v.text.filter { it != ' ' }.forEach { ch -> GameState.normalize(ch)?.let(onLetter) }
            value = empty
        },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            autoCorrectEnabled = false,
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
        modifier = Modifier.size(1.dp).alpha(0f).focusRequester(focus),
    )
}

@Composable
private fun AzertyKeyboard(onLetter: (Char) -> Unit, onBackspace: () -> Unit) {
    val rows = listOf("AZERTYUIOP", "QSDFGHJKLM", "WXCVBN")
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        rows.forEachIndexed { i, keys ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (i == rows.lastIndex) Spacer(Modifier.width(0.dp).weight(1f))
                keys.forEach { k -> Key(k.toString(), Modifier.weight(1f)) { onLetter(k) } }
                if (i == rows.lastIndex) Key("⌫", Modifier.weight(2f), onBackspace)
            }
        }
    }
}

@Composable
private fun Key(label: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.height(46.dp).clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = Palette.key,
        shadowElevation = 2.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontSize = 19.sp, fontWeight = FontWeight.SemiBold, color = Palette.ink)
        }
    }
}

/** Partage le code de la grille (SMS, WhatsApp, mail…) : l'ami le tape dans « Nouvelle grille ». */
fun shareCode(context: Context, code: PuzzleCode) {
    val text = "Je te défie aux mots fléchés ! Ouvre l'appli, touche « Nouvelle grille » puis « J'ai un code » " +
        "et tape : ${code.text}"
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, "Partager la grille"))
}

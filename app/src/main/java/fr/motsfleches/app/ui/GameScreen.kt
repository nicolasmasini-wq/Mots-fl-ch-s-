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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.motsfleches.core.Cell
import fr.motsfleches.core.Clue
import fr.motsfleches.core.Direction
import fr.motsfleches.core.GameState
import fr.motsfleches.core.Pos

private val ClueBg = Color(0xFFE3E7EF)
private val WordBg = Color(0xFFFFF4C2)
private val CursorBg = Color(0xFFFFD54F)
private val ErrorFg = Color(0xFFC62828)
private val RevealFg = Color(0xFF1565C0)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(onBack: () -> Unit, vm: GameViewModel = viewModel(factory = GameViewModel.Factory)) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(ui?.game?.puzzle?.title ?: "") },
                navigationIcon = { TextButton(onClick = onBack) { Text("‹ Grilles") } },
            )
        },
    ) { padding ->
        val current = ui
        if (current == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }
        val game = current.game
        val errors = if (current.showErrors) game.errors() else emptySet()
        Column(Modifier.fillMaxSize().padding(padding).padding(8.dp)) {
            PuzzleGrid(game, errors, onTap = vm::tap, modifier = Modifier.weight(1f))
            ClueBar(game.currentClue, solved = game.isSolved)
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = vm::check, modifier = Modifier.weight(1f)) { Text("Vérifier") }
                OutlinedButton(onClick = vm::reveal, modifier = Modifier.weight(1f)) { Text("Révéler la lettre") }
            }
            AzertyKeyboard(onLetter = vm::type, onBackspace = vm::backspace)
        }
    }
}

@Composable
private fun PuzzleGrid(game: GameState, errors: Set<Pos>, onTap: (Pos) -> Unit, modifier: Modifier = Modifier) {
    val puzzle = game.puzzle
    val word = game.currentClue?.cells.orEmpty().toSet()
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val cell: Dp = minOf(maxWidth / puzzle.width, maxHeight / puzzle.height)
        Column(Modifier.border(1.dp, Color.Black)) {
            for (r in 0 until puzzle.height) Row {
                for (c in 0 until puzzle.width) {
                    val pos = Pos(r, c)
                    val m = Modifier.size(cell).border(0.5.dp, Color.Gray).clickable { onTap(pos) }
                    when (val data = puzzle[pos]) {
                        is Cell.ClueCell -> ClueCellView(data, m)
                        is Cell.LetterCell -> {
                            val bg = when (pos) {
                                game.cursor -> CursorBg
                                in word -> WordBg
                                else -> Color.White
                            }
                            Box(m.background(bg), contentAlignment = Alignment.Center) {
                                Text(
                                    text = game.entries[pos]?.toString() ?: "",
                                    fontSize = (cell.value * 0.55f).sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = when (pos) {
                                        in errors -> ErrorFg
                                        in game.revealed -> RevealFg
                                        else -> Color.Black
                                    },
                                )
                            }
                        }
                        null -> Spacer(m)
                    }
                }
            }
        }
    }
}

/** Case de définition : une ou deux définitions empilées, avec la flèche du sens du mot. */
@Composable
private fun ClueCellView(cell: Cell.ClueCell, modifier: Modifier) {
    Column(modifier.background(if (cell.clues.isEmpty()) Color.DarkGray else ClueBg)) {
        cell.clues.forEachIndexed { i, clue ->
            if (i > 0) Box(Modifier.fillMaxWidth().height(0.5.dp).background(Color.Gray))
            Box(Modifier.weight(1f).fillMaxWidth().padding(1.dp), contentAlignment = Alignment.Center) {
                Text(
                    text = clue.text + " " + arrow(clue),
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    textAlign = TextAlign.Center,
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
        color = if (solved) Color(0xFFC8E6C9) else MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
    ) {
        Text(
            text = when {
                solved -> "Bravo, grille terminée !"
                clue != null -> "${arrow(clue)}  ${clue.text}  (${clue.answer.length} lettres)"
                else -> ""
            },
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
private fun AzertyKeyboard(onLetter: (Char) -> Unit, onBackspace: () -> Unit) {
    val rows = listOf("AZERTYUIOP", "QSDFGHJKLM", "WXCVBN")
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rows.forEachIndexed { i, keys ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                keys.forEach { k -> Key(k.toString(), Modifier.weight(1f)) { onLetter(k) } }
                if (i == rows.lastIndex) Key("⌫", Modifier.weight(2f), onBackspace)
            }
        }
    }
}

@Composable
private fun Key(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(44.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = 18.sp) }
}

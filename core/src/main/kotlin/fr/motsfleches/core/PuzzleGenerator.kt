package fr.motsfleches.core

import java.util.BitSet
import kotlin.random.Random

class GenerationException(message: String) : RuntimeException(message)

/**
 * Génère des grilles de mots fléchés aléatoires, entièrement hors ligne.
 *
 * 1. On tire un motif : la première ligne et la première colonne sont des cases de définitions,
 *    puis on place au hasard d'autres cases de définitions à l'intérieur, en veillant à ce que
 *    chaque lettre appartienne à au moins un mot et qu'aucun mot ne dépasse la longueur maximale.
 * 2. On remplit le motif avec des mots du dictionnaire par retour arrière (backtracking) :
 *    à chaque étape on remplit l'emplacement qui a le moins de mots possibles.
 * 3. Si le remplissage échoue, on recommence avec un nouveau motif.
 */
class PuzzleGenerator(private val dictionary: Dictionary, private val random: Random = Random.Default) {

    /** Réglages d'un niveau de difficulté. */
    data class LevelConfig(
        val width: Int,
        val height: Int,
        /** Longueur maximale d'un mot. */
        val maxWordLength: Int,
        /** Probabilité initiale qu'une case intérieure soit une case de définition. */
        val clueDensity: Double,
        /** Niveaux de mots autorisés (1 = très courants). */
        val wordLevels: IntRange,
        /** Part maximale de mots de 2 lettres (les grilles en contiennent forcément quelques-uns). */
        val maxShortShare: Double,
        /** Préférence pour les mots rares (0 = aucune). */
        val rareBonus: Double = 0.0,
        /** Définitions subtiles (difficile.tsv) quand le mot en a. */
        val hardClues: Boolean = false,
    )

    companion object {
        /**
         * Réglages pour un niveau et un thème. Espace Ados (niveaux 1 à 3) : pas de mots rares,
         * pas de définitions piégeuses, pour des grilles adaptées aux 13-16 ans.
         */
        fun configFor(level: Int, theme: Theme?): LevelConfig {
            val base = configFor(level)
            if (theme != Theme.ADOS) return base
            require(level in Theme.ADOS_LEVELS) { "Niveau Ados $level hors de 1 à 3" }
            val maxWordLevel = if (level == 3) 3 else 2
            return base.copy(wordLevels = 1..maxWordLevel, rareBonus = 0.0, hardClues = false)
        }

        fun configFor(level: Int): LevelConfig = when (level) {
            // Niveaux relevés d'un cran (retours des testeurs) : le niveau 1 est l'ancien niveau 2.
            1 -> LevelConfig(8, 10, maxWordLength = 6, clueDensity = 0.12, wordLevels = 1..2, maxShortShare = 0.25)
            2 -> LevelConfig(9, 11, maxWordLength = 7, clueDensity = 0.10, wordLevels = 1..3, maxShortShare = 0.22, rareBonus = 0.2)
            3 -> LevelConfig(
                10, 12, maxWordLength = 7, clueDensity = 0.10, wordLevels = 1..4, maxShortShare = 0.18,
                rareBonus = 0.7, hardClues = true,
            )
            4 -> LevelConfig(
                10, 12, maxWordLength = 8, clueDensity = 0.10, wordLevels = 1..4, maxShortShare = 0.16,
                rareBonus = 2.0, hardClues = true,
            )
            else -> throw IllegalArgumentException("Niveau $level hors de 1 à 4")
        }

        private const val MAX_ATTEMPTS = 2_000
        private const val NODE_LIMIT = 1_200
    }

    fun generate(
        level: Int,
        id: String = "gen-$level-${random.nextInt(1_000_000)}",
        title: String? = null,
        theme: Theme? = null,
    ): Puzzle = PuzzleParser.fromDto(generateDto(level, id, title, theme))

    /**
     * Comme [generate], mais renvoie la grille au format JSON-able (pour la stocker).
     * Avec un [theme], les mots du thème passent en priorité (avec leur définition « thème »),
     * et le mot mystère est pris dans le thème. Les autres mots servent à compléter la grille.
     */
    fun generateDto(
        level: Int,
        id: String = "gen-$level-${random.nextInt(1_000_000)}",
        title: String? = null,
        theme: Theme? = null,
    ): PuzzleDto = generate(configFor(level, theme), level, id, title ?: "Grille aléatoire · niveau $level", theme)

    private fun generate(config: LevelConfig, level: Int, id: String, title: String, theme: Theme?): PuzzleDto {
        // Les mots du thème sont admis un niveau au-dessus de celui de la grille, pour en avoir assez.
        val words = dictionary.entries.filter {
            val maxLevel = if (it.inTheme(theme)) config.wordLevels.last + 1 else config.wordLevels.last
            it.level in config.wordLevels.first..maxLevel &&
                it.word.length <= config.maxWordLength &&
                it.cluesFor(theme).isNotEmpty()
        }
        val index = WordIndex(words, theme)
        repeat(MAX_ATTEMPTS) { attempt ->
            // Avec un thème, on vise d'abord ~40 % de mots du thème, puis moins si la grille résiste.
            val themedShare = when {
                theme == null -> 0.0
                attempt < 200 -> 0.3
                attempt < 500 -> 0.15
                else -> 0.0
            }
            val pattern = randomPattern(config) ?: return@repeat
            val slots = slotsOf(pattern)
            if (slots.any { index.countOfLength(it.cells.size) == 0 }) return@repeat
            if (slots.count { it.cells.size == 2 } > slots.size * config.maxShortShare) return@repeat
            val filled = Filler(pattern, slots, index, config, theme, themedShare).fill()
                ?: return@repeat
            return build(pattern, slots, filled, level, id, title, theme)
        }
        throw GenerationException("Impossible de générer une grille de niveau $level avec ce dictionnaire")
    }

    // ---------------------------------------------------------------- motif

    private class Slot(val clueCell: Pos, val direction: Direction, val cells: List<Pos>)

    private fun randomPattern(cfg: LevelConfig): Array<BooleanArray>? {
        val w = cfg.width
        val h = cfg.height
        val clue = Array(h) { r -> BooleanArray(w) { c -> r == 0 || c == 0 || random.nextDouble() < cfg.clueDensity } }

        fun runs(horizontal: Boolean): List<List<Pos>> {
            val result = mutableListOf<List<Pos>>()
            val outer = if (horizontal) h else w
            val inner = if (horizontal) w else h
            for (a in 0 until outer) {
                var current = mutableListOf<Pos>()
                for (b in 0..inner) {
                    val p = if (horizontal) Pos(a, b) else Pos(b, a)
                    if (b < inner && !clue[p.row][p.col]) current.add(p)
                    else { if (current.isNotEmpty()) result.add(current); current = mutableListOf() }
                }
            }
            return result
        }

        repeat(60) {
            var changed = false
            // Coupe les mots trop longs.
            for (run in runs(true) + runs(false)) {
                if (run.size > cfg.maxWordLength) {
                    val cut = run[random.nextInt(2, run.size - 2)]
                    if (!clue[cut.row][cut.col]) { clue[cut.row][cut.col] = true; changed = true }
                }
            }
            // Une lettre isolée dans les deux sens devient une case de définition.
            val single = runs(true).filter { it.size == 1 }.flatten().toSet()
            for (run in runs(false)) if (run.size == 1 && run[0] in single) {
                clue[run[0].row][run[0].col] = true; changed = true
            }
            // Une case de définition intérieure inutile (aucun mot à droite ni en dessous)
            // redevient une lettre.
            for (r in 1 until h) for (c in 1 until w) {
                if (!clue[r][c]) continue
                val right = c + 2 < w && !clue[r][c + 1] && !clue[r][c + 2]
                val down = r + 2 < h && !clue[r + 1][c] && !clue[r + 2][c]
                if (!right && !down && random.nextDouble() < 0.7) { clue[r][c] = false; changed = true }
            }
            if (!changed) {
                val letters = (0 until h).sumOf { r -> (0 until w).count { c -> !clue[r][c] } }
                // Peu de cases de définitions vides (cases noires) : comme dans une vraie grille.
                val emptyClues = slotsOf(clue).map { it.clueCell }.toSet()
                    .let { used -> (0 until h).sumOf { r -> (0 until w).count { c -> clue[r][c] && Pos(r, c) !in used } } } - 1
                val ok = letters >= (w - 1) * (h - 1) * 0.6 && emptyClues <= (w + h) / 4
                return if (ok) clue else null
            }
        }
        return null
    }

    private fun slotsOf(clue: Array<BooleanArray>): List<Slot> {
        val h = clue.size
        val w = clue[0].size
        val slots = mutableListOf<Slot>()
        for (r in 0 until h) for (c in 0 until w) {
            if (!clue[r][c]) continue
            for (dir in Direction.entries) {
                val cells = mutableListOf<Pos>()
                var p = Pos(r, c).next(dir)
                while (p.row < h && p.col < w && !clue[p.row][p.col]) { cells.add(p); p = p.next(dir) }
                if (cells.size >= 2) slots.add(Slot(Pos(r, c), dir, cells))
            }
        }
        return slots
    }

    // ---------------------------------------------------------------- remplissage

    /** Index des mots par longueur et par (position, lettre), sous forme de BitSet. */
    private class WordIndex(words: List<WordEntry>, theme: Theme?) {
        val byLength: Map<Int, List<WordEntry>> = words.groupBy { it.word.length }
        private val masks: Map<Int, Array<Array<BitSet>>> = byLength.mapValues { (len, list) ->
            Array(len) { i ->
                Array(26) { letter ->
                    BitSet(list.size).also { bs -> list.forEachIndexed { k, e -> if (e.word[i] - 'A' == letter) bs.set(k) } }
                }
            }
        }

        /** Mots du thème, par longueur. */
        val themed: Map<Int, BitSet> = byLength.mapValues { (_, list) ->
            BitSet(list.size).also { bs -> list.forEachIndexed { k, e -> if (e.inTheme(theme)) bs.set(k) } }
        }

        fun countOfLength(len: Int) = byLength[len]?.size ?: 0

        /** Les indices des mots de longueur [pattern].size compatibles avec les lettres déjà posées. */
        fun candidates(pattern: CharArray): BitSet {
            val n = countOfLength(pattern.size)
            val bs = BitSet(n).apply { set(0, n) }
            val m = masks[pattern.size] ?: return BitSet()
            pattern.forEachIndexed { i, ch -> if (ch != ' ') bs.and(m[i][ch - 'A']) }
            return bs
        }
    }

    private inner class Filler(
        clue: Array<BooleanArray>,
        private val slots: List<Slot>,
        private val index: WordIndex,
        /** Réglages du niveau (mots préférés, définitions difficiles). */
        private val config: LevelConfig,
        /** Les mots de ce thème sont essayés en tout premier. */
        private val theme: Theme?,
        themedShare: Double,
    ) {
        private val letters = Array(clue.size) { CharArray(clue[0].size) { ' ' } }
        private val assigned = arrayOfNulls<WordEntry>(slots.size)
        private val used = HashSet<String>()
        private var nodes = 0
        /** Nombre de mots du thème que l'on cherche à placer en priorité. */
        private val themedTarget = (slots.size * themedShare).toInt()
        private var themedPlaced = 0
        /** Les mots de ce niveau (ou du niveau juste en dessous) sont essayés en priorité. */
        private val preferredLevel = config.wordLevels.last

        fun fill(): List<WordEntry>? = if (solve()) assigned.map { it!! } else null

        private fun patternOf(slot: Slot) = CharArray(slot.cells.size) { letters[slot.cells[it].row][slot.cells[it].col] }

        private fun solve(): Boolean {
            if (++nodes > NODE_LIMIT) return false
            // Emplacement le plus contraint d'abord.
            var best = -1
            var bestCandidates: BitSet? = null
            // Emplacement le plus contraint parmi ceux qui peuvent recevoir un mot du thème.
            var bestThemed = -1
            var bestThemedCandidates: BitSet? = null
            for (i in slots.indices) {
                if (assigned[i] != null) continue
                val cands = index.candidates(patternOf(slots[i]))
                val list = index.byLength.getValue(slots[i].cells.size)
                var k = cands.nextSetBit(0)
                while (k >= 0) { if (list[k].word in used) cands.clear(k); k = cands.nextSetBit(k + 1) }
                if (cands.isEmpty) return false
                val n = cands.cardinality()
                if (bestCandidates == null || n < bestCandidates.cardinality()) {
                    best = i; bestCandidates = cands
                }
                if (themedPlaced < themedTarget && cands.intersects(index.themed.getValue(slots[i].cells.size)) &&
                    (bestThemedCandidates == null || n < bestThemedCandidates.cardinality())
                ) {
                    bestThemed = i; bestThemedCandidates = cands
                }
            }
            if (best == -1) return true
            // Un emplacement à une seule possibilité passe d'abord ; sinon on place un mot du thème.
            if (bestThemed != -1 && bestCandidates!!.cardinality() > 1) {
                best = bestThemed; bestCandidates = bestThemedCandidates
            }

            val slot = slots[best]
            val list = index.byLength.getValue(slot.cells.size)
            val order = buildList { var k = bestCandidates!!.nextSetBit(0); while (k >= 0) { add(k); k = bestCandidates.nextSetBit(k + 1) } }
                .map {
                    val e = list[it]
                    it to random.nextDouble() -
                        (if (e.level >= preferredLevel - 1) 0.5 else 0.0) -
                        config.rareBonus * (e.level - 1) / 3.0 -
                        (if (config.hardClues && e.hardClues.isNotEmpty()) config.rareBonus * 0.6 else 0.0) -
                        (if (e.inTheme(theme)) 1.5 + config.rareBonus * 1.6 else 0.0)
                }
                .sortedBy { it.second }
                .map { it.first }
            for (k in order) {
                val entry = list[k]
                val previous = patternOf(slot)
                slot.cells.forEachIndexed { i, p -> letters[p.row][p.col] = entry.word[i] }
                assigned[best] = entry
                used.add(entry.word)
                val themedWord = entry.inTheme(theme)
                if (themedWord) themedPlaced++
                if (solve()) return true
                if (themedWord) themedPlaced--
                used.remove(entry.word)
                assigned[best] = null
                slot.cells.forEachIndexed { i, p -> letters[p.row][p.col] = previous[i] }
                if (nodes > NODE_LIMIT) return false
            }
            return false
        }
    }

    // ---------------------------------------------------------------- mot mystère

    /**
     * Choisit un mot mystère dont toutes les lettres se trouvent dans des cases différentes
     * de la grille (hors mots déjà placés), et tire au hasard une case pour chaque lettre.
     */
    private fun pickMystery(grid: List<StringBuilder>, placed: List<WordEntry>, level: Int, theme: Theme?): MysteryDto? {
        // TreeMap : ordre fixe, pour qu'une même graine donne la même grille sur tous les téléphones.
        val byLetter = java.util.TreeMap<Char, MutableList<Pos>>()
        grid.forEachIndexed { r, line -> line.forEachIndexed { c, ch -> if (ch != '#') byLetter.getOrPut(ch) { mutableListOf() }.add(Pos(r, c)) } }
        val inGrid = placed.map { it.word }.toSet()
        val maxLen = (4 + level).coerceAtMost(8)
        val candidates = dictionary.entries
            .filter { it.word.length in 5..maxLen && it.word !in inGrid && it.cluesFor(theme).isNotEmpty() }
            .filter { if (it.inTheme(theme)) it.level <= level + 1 else it.level <= level }
            .shuffled(random)
            // Mot mystère du thème en priorité.
            .sortedByDescending { it.inTheme(theme) }
        for (entry in candidates) {
            val needed = entry.word.groupingBy { it }.eachCount()
            if (needed.any { (ch, n) -> (byLetter[ch]?.size ?: 0) < n }) continue
            val pools = byLetter.mapValues { it.value.shuffled(random).toMutableList() }
            val cells = entry.word.map { ch -> pools.getValue(ch).removeAt(0) }
            return MysteryDto(entry.word, entry.cluesFor(theme, configFor(level, theme).hardClues).random(random), cells.map { listOf(it.row, it.col) })
        }
        return null
    }

    // ---------------------------------------------------------------- assemblage

    private fun build(
        clue: Array<BooleanArray>,
        slots: List<Slot>,
        words: List<WordEntry>,
        level: Int,
        id: String,
        title: String,
        theme: Theme?,
    ): PuzzleDto {
        val grid = clue.indices.map { r -> CharArray(clue[0].size) { '#' }.concatToString() }.map { StringBuilder(it) }
        val clues = slots.mapIndexed { i, slot ->
            val entry = words[i]
            slot.cells.forEachIndexed { k, p -> grid[p.row].setCharAt(p.col, entry.word[k]) }
            ClueDto(slot.clueCell.row, slot.clueCell.col, slot.direction, entry.cluesFor(theme, configFor(level, theme).hardClues).random(random))
        }
        val dto = PuzzleDto(
            id, title, level, grid.map { it.toString() }, clues, pickMystery(grid, words, level, theme), theme?.name,
        )
        PuzzleParser.fromDto(dto) // vérifie la grille produite
        return dto
    }
}

package fr.livrerecettes.data

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToLong

/** Lecture et recalcul des quantités selon le nombre de parts. */
object Qty {
    private val fractions = mapOf('½' to 0.5, '¼' to 0.25, '¾' to 0.75, '⅓' to 1.0 / 3, '⅔' to 2.0 / 3)
    private val lead = Regex("""^(\d+\s*/\s*\d+|\d+(?:[.,]\d+)?|[½¼¾⅓⅔])""")
    private val units = """kg|g|mg|cl|ml|dl|l|c\.?\s*à\s*(?:s|c|soupe|café)\.?|cuill[eè]res?\s*à\s*(?:soupe|café)|pinc[ée]es?|sachets?|tasses?|gousses?|tranches?|verres?|bottes?|brins?|feuilles?"""
    private val splitter = Regex(
        """^((?:\d+\s*/\s*\d+|\d+(?:[.,]\d+)?|[½¼¾⅓⅔])(?:\s*(?:$units)\b\.?)?)\s*(?:de\s+|d['’])?(.*)$""",
        RegexOption.IGNORE_CASE,
    )

    /** « 200 g de farine » devient Ingredient("200 g", "farine"). */
    fun split(line: String): Ingredient {
        val t = line.trim()
        val m = splitter.find(t) ?: return Ingredient("", t)
        return Ingredient(m.groupValues[1].trim(), m.groupValues[2].trim())
    }

    private fun num(s: String): Double {
        if (s.length == 1) fractions[s[0]]?.let { return it }
        if ('/' in s) {
            val parts = s.split('/').map { it.trim().toDouble() }
            return parts[0] / parts[1]
        }
        return s.replace(',', '.').toDouble()
    }

    fun format(n: Double): String {
        val whole = floor(n)
        val frac = n - whole
        if (n < 10) {
            for ((v, c) in listOf(0.25 to "¼", 0.5 to "½", 0.75 to "¾", 1.0 / 3 to "⅓", 2.0 / 3 to "⅔")) {
                if (abs(frac - v) < 0.04) return (if (whole > 0) whole.toLong().toString() else "") + c
            }
        }
        val r = if (n >= 10) n.roundToLong().toDouble() else (n * 10).roundToLong() / 10.0
        return if (r == floor(r)) r.toLong().toString() else r.toString().replace('.', ',')
    }

    /** Multiplie le nombre au début de la quantité ; le reste (« g », « pincée »…) ne bouge pas. */
    fun scale(q: String, factor: Double): String {
        if (factor == 1.0 || q.isBlank()) return q
        return try {
            lead.replace(q) { format(num(it.value.replace(" ", "")) * factor) }
        } catch (e: Exception) {
            q
        }
    }
}

fun duration(min: Int?): String {
    if (min == null || min <= 0) return ""
    val h = min / 60
    val m = min % 60
    return if (h > 0) "$h h" + (if (m > 0) " " + m.toString().padStart(2, '0') else "") else "$m min"
}

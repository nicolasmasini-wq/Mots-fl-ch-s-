package fr.livrerecettes.data

import android.text.Html
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Importe une recette depuis une page web.
 * La plupart des sites de cuisine (Marmiton, 750g, Cuisine AZ, Journal des Femmes…)
 * décrivent leurs recettes au format schema.org « Recipe », que l'on lit ici.
 */
object Importer {

    suspend fun fromUrl(url: String): Recipe = withContext(Dispatchers.IO) {
        val (html, finalUrl) = fetch(url)
        parse(html, finalUrl) ?: throw IOException("Aucune recette lisible sur cette page. Essayez un autre site.")
    }

    private fun fetch(start: String): Pair<String, String> {
        var url = URL(start)
        repeat(6) {
            val c = url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 15_000
            c.readTimeout = 20_000
            c.setRequestProperty(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 15) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Mobile Safari/537.36",
            )
            c.setRequestProperty("Accept-Language", "fr-FR,fr;q=0.9")
            try {
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location") ?: throw IOException("Redirection sans adresse")
                    url = URL(url, loc)
                    return@repeat
                }
                if (code !in 200..299) throw IOException("Le site a répondu avec l'erreur $code.")
                val body = c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                return body to url.toString()
            } finally {
                c.disconnect()
            }
        }
        throw IOException("Trop de redirections.")
    }

    private val ldJson = Regex(
        """<script[^>]*type\s*=\s*["']application/ld\+json["'][^>]*>(.*?)</script>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    fun parse(html: String, url: String): Recipe? {
        for (m in ldJson.findAll(html)) {
            val node = try {
                JSONTokener(m.groupValues[1].trim()).nextValue()
            } catch (e: Exception) {
                continue
            }
            val o = findRecipe(node) ?: continue
            return toRecipe(o, url)
        }
        return null
    }

    private fun isRecipe(o: JSONObject): Boolean = when (val t = o.opt("@type")) {
        is String -> t.equals("Recipe", ignoreCase = true)
        is JSONArray -> (0 until t.length()).any { t.optString(it).equals("Recipe", ignoreCase = true) }
        else -> false
    }

    private fun findRecipe(n: Any?): JSONObject? = when (n) {
        is JSONObject -> if (isRecipe(n)) n else findRecipe(n.opt("@graph")) ?: findRecipe(n.opt("mainEntity"))
        is JSONArray -> (0 until n.length()).firstNotNullOfOrNull { findRecipe(n.opt(it)) }
        else -> null
    }

    private fun clean(s: String): String =
        Html.fromHtml(s, Html.FROM_HTML_MODE_LEGACY).toString().replace(Regex("\\s+"), " ").trim()

    private fun strings(n: Any?): List<String> = when (n) {
        null, JSONObject.NULL -> emptyList()
        is String -> listOf(n)
        is JSONArray -> (0 until n.length()).flatMap { strings(n.opt(it)) }
        is JSONObject -> listOf(n.optString("name", n.optString("text")))
        else -> listOf(n.toString())
    }

    private fun instructions(n: Any?): List<String> = when (n) {
        null, JSONObject.NULL -> emptyList()
        is String -> n.split(Regex("\\n+|(?<=\\.)\\s{2,}"))
        is JSONArray -> (0 until n.length()).flatMap { instructions(n.opt(it)) }
        is JSONObject -> {
            val type = n.optString("@type")
            if (type.equals("HowToSection", ignoreCase = true)) instructions(n.opt("itemListElement"))
            else listOf(n.optString("text").ifBlank { n.optString("name") })
        }
        else -> emptyList()
    }

    private val isoDuration = Regex("""P(?:(\d+)D)?T?(?:(\d+)H)?(?:(\d+)M)?""", RegexOption.IGNORE_CASE)

    private fun minutes(s: String?): Int? {
        if (s.isNullOrBlank()) return null
        val m = isoDuration.find(s) ?: return null
        val (d, h, mi) = m.destructured
        val total = (d.toIntOrNull() ?: 0) * 1440 + (h.toIntOrNull() ?: 0) * 60 + (mi.toIntOrNull() ?: 0)
        return total.takeIf { it > 0 }
    }

    private fun servings(n: Any?): Int? = when (n) {
        is Number -> n.toInt()
        is String -> Regex("\\d+").find(n)?.value?.toIntOrNull()
        is JSONArray -> (0 until n.length()).firstNotNullOfOrNull { servings(n.opt(it)) }
        else -> null
    }?.takeIf { it in 1..99 }

    private val patisserieWords = listOf(
        "dessert", "gâteau", "gateau", "pâtisserie", "patisserie", "tarte sucrée", "biscuit", "cookie", "sablé",
        "cake", "brioche", "croissant", "viennoiserie", "entremet", "macaron", "muffin", "cupcake", "crème brûlée",
        "mousse au chocolat", "flan", "fondant", "brownie", "madeleine", "financier", "éclair", "choux", "meringue",
    )

    private fun guessBook(text: String): String =
        if (patisserieWords.any { it in text }) BOOK_PATISSERIE else BOOK_CUISINE

    private fun guessCat(book: String, t: String): String = if (book == BOOK_PATISSERIE) when {
        "tarte" in t -> "Tartes"
        listOf("biscuit", "cookie", "sablé", "macaron", "madeleine", "financier").any { it in t } -> "Biscuits"
        listOf("brioche", "croissant", "viennoiserie", "pain au").any { it in t } -> "Viennoiseries"
        "entremet" in t -> "Entremets"
        listOf("crème", "mousse", "flan").any { it in t } -> "Crèmes"
        listOf("gâteau", "gateau", "cake", "fondant", "brownie", "muffin").any { it in t } -> "Gâteaux"
        else -> "Autres"
    } else when {
        listOf("soupe", "velouté", "potage", "bouillon").any { it in t } -> "Soupes"
        listOf("entrée", "apéritif", "salade").any { it in t } -> "Entrées"
        "accompagnement" in t -> "Accompagnements"
        "sauce" in t -> "Sauces"
        else -> "Plats"
    }

    private fun toRecipe(o: JSONObject, url: String): Recipe {
        val title = clean(o.optString("name")).ifBlank { "Recette importée" }
        val ings = strings(o.opt("recipeIngredient")).ifEmpty { strings(o.opt("ingredients")) }
            .map { Qty.split(clean(it)) }
            .filter { it.n.isNotBlank() || it.q.isNotBlank() }
        val steps = instructions(o.opt("recipeInstructions")).map { clean(it) }.filter { it.isNotBlank() }
        val hint = (strings(o.opt("recipeCategory")) + strings(o.opt("keywords")) + title).joinToString(" ").lowercase()
        val book = guessBook(hint)
        val host = try {
            URL(url).host.removePrefix("www.")
        } catch (e: Exception) {
            ""
        }
        return Recipe(
            title = title,
            book = book,
            cat = guessCat(book, hint),
            prep = minutes(o.optString("prepTime")),
            cook = minutes(o.optString("cookTime")),
            serves = servings(o.opt("recipeYield")) ?: 4,
            ings = ings,
            steps = steps,
            sourceTitle = host,
            sourceUrl = url,
        )
    }
}

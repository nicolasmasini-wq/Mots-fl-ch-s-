package fr.livrerecettes.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import kotlin.random.Random

/** Un ingrédient : la quantité (« 200 g ») et le nom (« farine »). */
data class Ingredient(val q: String, val n: String)

data class Recipe(
    val id: String = newId(),
    val title: String = "",
    val book: String = BOOK_CUISINE,
    val cat: String = "Plats",
    val prep: Int? = null,
    val cook: Int? = null,
    val serves: Int = 4,
    val ings: List<Ingredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val notes: String = "",
    val fav: Boolean = false,
    val rating: Int = 0,
    val diff: Int = 0,
    val sourceTitle: String = "",
    val sourceUrl: String = "",
    val created: Long = System.currentTimeMillis(),
    val updated: Long = System.currentTimeMillis(),
) {
    val total: Int get() = (prep ?: 0) + (cook ?: 0)

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("title", title)
        put("book", book)
        put("cat", cat)
        put("prep", prep ?: JSONObject.NULL)
        put("cook", cook ?: JSONObject.NULL)
        put("serves", serves)
        put("ings", JSONArray().apply { ings.forEach { put(JSONObject().put("q", it.q).put("n", it.n)) } })
        put("steps", JSONArray().apply { steps.forEach { put(it) } })
        put("notes", notes)
        put("fav", fav)
        put("rating", rating)
        put("diff", diff)
        put("sourceTitle", sourceTitle)
        put("sourceUrl", sourceUrl)
        put("created", created)
        put("updated", updated)
    }

    companion object {
        fun fromJson(o: JSONObject): Recipe {
            val ingsArr = o.optJSONArray("ings") ?: JSONArray()
            val stepsArr = o.optJSONArray("steps") ?: JSONArray()
            return Recipe(
                id = o.optString("id").ifBlank { newId() },
                title = o.optString("title"),
                book = if (o.optString("book") == BOOK_PATISSERIE) BOOK_PATISSERIE else BOOK_CUISINE,
                cat = o.optString("cat", "Autres"),
                prep = if (o.isNull("prep")) null else o.optInt("prep"),
                cook = if (o.isNull("cook")) null else o.optInt("cook"),
                serves = o.optInt("serves", 4).coerceAtLeast(1),
                ings = (0 until ingsArr.length()).map { i ->
                    val x = ingsArr.opt(i)
                    if (x is JSONObject) Ingredient(x.optString("q"), x.optString("n")) else Qty.split(x.toString())
                },
                steps = (0 until stepsArr.length()).map { stepsArr.optString(it) },
                notes = o.optString("notes"),
                fav = o.optBoolean("fav"),
                rating = o.optInt("rating"),
                diff = o.optInt("diff"),
                sourceTitle = o.optString("sourceTitle"),
                sourceUrl = o.optString("sourceUrl"),
                created = o.optLong("created", System.currentTimeMillis()),
                updated = o.optLong("updated", System.currentTimeMillis()),
            )
        }
    }
}

const val BOOK_CUISINE = "cuisine"
const val BOOK_PATISSERIE = "patisserie"

object Books {
    val names = mapOf(BOOK_CUISINE to "Cuisine", BOOK_PATISSERIE to "Pâtisserie")
    val cats = mapOf(
        BOOK_CUISINE to listOf("Entrées", "Soupes", "Plats", "Accompagnements", "Sauces", "Autres"),
        BOOK_PATISSERIE to listOf("Gâteaux", "Tartes", "Biscuits", "Viennoiseries", "Entremets", "Crèmes", "Autres"),
    )
    fun catsOf(book: String): List<String> = cats[book] ?: cats.getValue(BOOK_CUISINE)
    fun defaultCat(book: String): String = if (book == BOOK_PATISSERIE) "Gâteaux" else "Plats"
}

fun newId(): String = "r" + System.currentTimeMillis().toString(36) + Random.nextInt(1000, 9999)

/** Les recettes sont gardées dans un fichier JSON privé de l'application. */
class RecipeRepo(private val file: File) {
    fun load(): List<Recipe> = try {
        if (!file.exists()) emptyList()
        else {
            val a = JSONArray(file.readText())
            (0 until a.length()).map { Recipe.fromJson(a.getJSONObject(it)) }
        }
    } catch (e: Exception) {
        emptyList()
    }

    fun save(list: List<Recipe>) {
        val a = JSONArray()
        list.forEach { a.put(it.toJson()) }
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(a.toString())
        if (!tmp.renameTo(file)) {
            file.writeText(a.toString())
            tmp.delete()
        }
    }
}

package fr.livrerecettes

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.livrerecettes.data.BOOK_CUISINE
import fr.livrerecettes.data.Importer
import fr.livrerecettes.data.Recipe
import fr.livrerecettes.data.RecipeRepo
import kotlinx.coroutines.launch
import java.io.File
import java.text.Normalizer

sealed interface Screen {
    data object Home : Screen
    data class Detail(val id: String) : Screen
    data class Edit(val id: String?, val draft: Recipe? = null) : Screen
    data class Cook(val id: String) : Screen
}

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = RecipeRepo(File(app.filesDir, "recettes.json"))

    var recipes by mutableStateOf(repo.load())
        private set
    var book by mutableStateOf(BOOK_CUISINE)
    var cat by mutableStateOf(ALL)
    var query by mutableStateOf("")

    val stack = mutableStateListOf<Screen>(Screen.Home)
    val screen: Screen get() = stack.last()

    var importing by mutableStateOf(false)
        private set
    var importError by mutableStateOf<String?>(null)

    fun go(s: Screen) {
        stack.add(s)
    }

    fun back(): Boolean {
        if (stack.size <= 1) return false
        stack.removeAt(stack.lastIndex)
        return true
    }

    fun get(id: String): Recipe? = recipes.find { it.id == id }

    fun upsert(r: Recipe) {
        recipes = recipes.filter { it.id != r.id } + r
        repo.save(recipes)
    }

    fun delete(id: String) {
        recipes = recipes.filter { it.id != id }
        repo.save(recipes)
        stack.removeAll { (it is Screen.Detail && it.id == id) || (it is Screen.Cook && it.id == id) }
        if (stack.isEmpty()) stack.add(Screen.Home)
    }

    /** Enregistre la page en cours d'écriture puis affiche la recette. */
    fun saveFromEditor(r: Recipe) {
        val isNew = get(r.id) == null
        upsert(r.copy(updated = System.currentTimeMillis()))
        back()
        book = r.book
        if (isNew) go(Screen.Detail(r.id))
    }

    fun toggleFav(r: Recipe) = upsert(r.copy(fav = !r.fav))

    fun filtered(): List<Recipe> {
        val words = norm(query).split(Regex("\\s+")).filter { it.isNotBlank() }
        return recipes.filter { r ->
            r.book == book &&
                (cat == ALL || (cat == FAVS && r.fav) || r.cat == cat) &&
                words.all { w -> norm(r.title + " " + r.ings.joinToString(" ") { it.q + " " + it.n }).contains(w) }
        }.sortedWith(compareByDescending<Recipe> { it.fav }.thenBy { norm(it.title) })
    }

    fun import(url: String) {
        if (importing) return
        viewModelScope.launch {
            importing = true
            importError = null
            try {
                val r = Importer.fromUrl(url)
                go(Screen.Edit(null, r))
            } catch (e: Exception) {
                importError = e.message ?: "Import impossible."
            } finally {
                importing = false
            }
        }
    }

    companion object {
        const val ALL = "Toutes"
        const val FAVS = "Favorites"
        fun norm(s: String): String =
            Normalizer.normalize(s, Normalizer.Form.NFD).replace(Regex("\\p{M}+"), "").lowercase()
    }
}

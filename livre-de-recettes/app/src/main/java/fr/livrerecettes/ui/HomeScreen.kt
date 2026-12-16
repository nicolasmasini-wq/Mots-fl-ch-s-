@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package fr.livrerecettes.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import fr.livrerecettes.MainViewModel
import fr.livrerecettes.Screen
import fr.livrerecettes.data.BOOK_CUISINE
import fr.livrerecettes.data.BOOK_PATISSERIE
import fr.livrerecettes.data.Books
import fr.livrerecettes.data.Recipe
import fr.livrerecettes.data.duration

@Composable
fun HomeScreen(vm: MainViewModel) {
    var showWeb by remember { mutableStateOf(false) }
    val mine = vm.recipes.filter { it.book == vm.book }
    val cats = listOf(MainViewModel.ALL, MainViewModel.FAVS) + Books.catsOf(vm.book).filter { c -> mine.any { it.cat == c } }
    if (vm.cat !in cats) SideEffect { vm.cat = MainViewModel.ALL }
    val shown = vm.filtered()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { vm.go(Screen.Edit(null)) },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("Nouvelle page") },
                containerColor = MaterialTheme.colorScheme.inverseSurface,
                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.navigationBarsPadding(),
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Row(
                    Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(top = 24.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text("Livre de recettes", style = MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            countText(mine),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedIconButton(
                        onClick = { showWeb = true },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) { Icon(Icons.Outlined.Public, "Trouver une recette sur internet") }
                }
            }
            item {
                BookTabs(vm.book) { b -> vm.book = b; vm.cat = MainViewModel.ALL }
            }
            item {
                OutlinedTextField(
                    value = vm.query, onValueChange = { vm.query = it },
                    placeholder = { Text("Rechercher un plat, un ingrédient") },
                    leadingIcon = { Icon(Icons.Outlined.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cats) { c ->
                        FilterChip(
                            selected = vm.cat == c,
                            onClick = { vm.cat = c },
                            label = { Text(c) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.inverseSurface,
                                selectedLabelColor = MaterialTheme.colorScheme.inverseOnSurface,
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true, selected = vm.cat == c,
                                borderColor = MaterialTheme.colorScheme.outlineVariant,
                            ),
                        )
                    }
                }
            }
            if (shown.isEmpty()) {
                item { EmptyState(hasAny = mine.isNotEmpty(), book = vm.book, onWeb = { showWeb = true }) }
            }
            items(shown, key = { it.id }) { r ->
                RecipeCard(r, onOpen = { vm.go(Screen.Detail(r.id)) }, onFav = { vm.toggleFav(r) })
            }
        }
    }
    if (showWeb) WebDialog(vm) { showWeb = false }
}

private fun countText(mine: List<Recipe>): String {
    val n = mine.size
    val f = mine.count { it.fav }
    return if (n == 0) "Aucune recette pour l'instant"
    else "$n recette${if (n > 1) "s" else ""} · $f favorite${if (f > 1) "s" else ""}"
}

/** Onglets Cuisine / Pâtisserie, soulignés d'un trait fin. */
@Composable
private fun BookTabs(book: String, onPick: (String) -> Unit) {
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
            for (b in listOf(BOOK_CUISINE, BOOK_PATISSERIE)) {
                val sel = b == book
                Column(
                    Modifier.clip(RoundedCornerShape(8.dp)).clickable { onPick(b) }.padding(top = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        Books.names.getValue(b),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (sel) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier.height(2.dp).width(if (sel) 40.dp else 0.dp)
                            .background(accentOf(b), RoundedCornerShape(1.dp)),
                    )
                }
            }
        }
        Hairline()
    }
}

@Composable
private fun RecipeCard(r: Recipe, onOpen: () -> Unit, onFav: () -> Unit) {
    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(58.dp).clip(CircleShape).background(tintOf(r.book)),
                contentAlignment = Alignment.Center,
            ) { Icon(bookIcon(r.book), null, Modifier.size(28.dp), tint = accentOf(r.book)) }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(r.cat, style = MaterialTheme.typography.labelMedium, color = accentOf(r.book))
                Text(r.title, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    r.prep?.let { MetaItem(Icons.Outlined.Schedule, duration(it)) }
                    r.cook?.let { MetaItem(Icons.Outlined.LocalFireDepartment, duration(it)) }
                    MetaItem(Icons.Outlined.People, "${r.serves}")
                    if (r.rating > 0) Stars(r.rating, 12.dp)
                }
            }
            IconButton(onClick = onFav) {
                Icon(
                    if (r.fav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    if (r.fav) "Retirer des favorites" else "Ajouter aux favorites",
                    tint = if (r.fav) accentOf(r.book) else MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

@Composable
private fun EmptyState(hasAny: Boolean, book: String, onWeb: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(top = 48.dp, start = 12.dp, end = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            Modifier.size(84.dp).clip(CircleShape).background(tintOf(book)),
            contentAlignment = Alignment.Center,
        ) { Icon(bookIcon(book), null, Modifier.size(40.dp), tint = accentOf(book)) }
        Text(
            if (hasAny) "Aucun résultat" else "Une page blanche",
            style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center,
        )
        Text(
            if (hasAny) "Essayez un autre mot ou une autre catégorie."
            else "Écrivez votre première recette avec « Nouvelle page », ou trouvez-en une sur internet.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (!hasAny) {
            androidx.compose.material3.TextButton(onClick = onWeb) { Text("Trouver une recette sur internet") }
        }
    }
}

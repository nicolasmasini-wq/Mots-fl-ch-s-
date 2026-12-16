package fr.livrerecettes.ui

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import fr.livrerecettes.MainViewModel
import fr.livrerecettes.Screen
import fr.livrerecettes.data.Books
import fr.livrerecettes.data.Qty
import fr.livrerecettes.data.Recipe
import fr.livrerecettes.data.duration

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(vm: MainViewModel, r: Recipe) {
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    var parts by rememberSaveable(r.id) { mutableIntStateOf(r.serves) }
    val checked = remember(r.id) { mutableStateMapOf<Int, Boolean>() }
    var confirmDelete by remember { mutableStateOf(false) }
    val factor = parts.toDouble() / r.serves.coerceAtLeast(1)
    val accent = accentOf(r.book)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = { vm.back() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour") }
                },
                actions = {
                    IconButton(onClick = { vm.toggleFav(r) }) {
                        Icon(
                            if (r.fav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            "Favorite", tint = if (r.fav) accent else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    IconButton(onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, r.title)
                            putExtra(Intent.EXTRA_TEXT, recipeText(r, parts))
                        }
                        context.startActivity(Intent.createChooser(send, "Partager la recette"))
                    }) { Icon(Icons.Outlined.Share, "Partager") }
                    IconButton(onClick = { vm.go(Screen.Edit(r.id)) }) { Icon(Icons.Outlined.Edit, "Modifier") }
                    IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Outlined.Delete, "Supprimer") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        LazyColumn(
            Modifier.fillMaxSize().padding(pad),
            contentPadding = PaddingValues(start = 22.dp, end = 22.dp, bottom = 48.dp),
        ) {
            // En-tête
            item { Column {
                Text(
                    "${Books.names[r.book]} · ${r.cat}",
                    style = MaterialTheme.typography.labelLarge, color = accent,
                )
                Spacer(Modifier.height(8.dp))
                Text(r.title, style = MaterialTheme.typography.headlineLarge)
                Spacer(Modifier.height(22.dp))
                Hairline()
                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(vertical = 14.dp)) {
                    InfoColumn("Préparation", duration(r.prep), Modifier.weight(1f))
                    VerticalDivider(Modifier.fillMaxHeight(), color = MaterialTheme.colorScheme.outlineVariant)
                    InfoColumn("Cuisson", duration(r.cook), Modifier.weight(1f))
                    VerticalDivider(Modifier.fillMaxHeight(), color = MaterialTheme.colorScheme.outlineVariant)
                    InfoColumn("Total", duration(r.total), Modifier.weight(1f))
                }
                Hairline()
                Spacer(Modifier.height(18.dp))
            } }

            // Évaluation, difficulté, parts
            item { Column {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(Modifier.padding(horizontal = 18.dp, vertical = 8.dp)) {
                        PanelRow("Évaluation") {
                            Stars(r.rating, 22.dp) { v -> vm.upsert(r.copy(rating = if (r.rating == v) 0 else v)) }
                        }
                        Hairline()
                        PanelRow("Difficulté", DIFFICULTY.getOrElse(r.diff) { "" }) {
                            Dots(r.diff, accent) { v -> vm.upsert(r.copy(diff = if (r.diff == v) 0 else v)) }
                        }
                        Hairline()
                        PanelRow("Parts", if (parts != r.serves) "recette prévue pour ${r.serves}" else null) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedIconButton(
                                    onClick = { if (parts > 1) parts-- },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.size(36.dp),
                                ) { Icon(Icons.Outlined.Remove, "Une part de moins", Modifier.size(18.dp)) }
                                Text(
                                    "$parts",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.widthIn(min = 44.dp).padding(horizontal = 8.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                )
                                OutlinedIconButton(
                                    onClick = { if (parts < 99) parts++ },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.size(36.dp),
                                ) { Icon(Icons.Outlined.Add, "Une part de plus", Modifier.size(18.dp)) }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(30.dp))
                SectionTitle("Ingrédients", "pour $parts part${if (parts > 1) "s" else ""}")
            } }

            // Ingrédients (cases à cocher, quantités recalculées)
            if (r.ings.isEmpty()) item { EmptyLine("Aucun ingrédient noté.") }
            itemsIndexed(r.ings) { i, ing ->
                val done = checked[i] == true
                Column { Row(
                    Modifier.fillMaxWidth().padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = done, onCheckedChange = { checked[i] = it },
                        colors = CheckboxDefaults.colors(checkedColor = accent),
                    )
                    val q = Qty.scale(ing.q, factor)
                    if (q.isNotBlank()) {
                        Text(
                            q,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            textDecoration = if (done) TextDecoration.LineThrough else null,
                            color = if (done) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(end = 8.dp),
                        )
                    }
                    Text(
                        ing.n,
                        style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (done) TextDecoration.LineThrough else null,
                        color = if (done) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
                Hairline(Modifier.padding(start = 48.dp))
            } }

            // Préparation
            item { Column {
                Spacer(Modifier.height(30.dp))
                SectionTitle("Préparation")
            } }
            if (r.steps.isEmpty()) item { EmptyLine("Aucune étape notée.") }
            itemsIndexed(r.steps) { i, step ->
                Column { Row(Modifier.padding(vertical = 14.dp)) {
                    Text(
                        "${i + 1}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = accent,
                        modifier = Modifier.width(36.dp),
                    )
                    Text(step, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                }
                Hairline(Modifier.padding(start = 36.dp))
            } }
            if (r.steps.isNotEmpty()) {
                item { Column {
                    Spacer(Modifier.height(22.dp))
                    Button(
                        onClick = { vm.go(Screen.Cook(r.id)) },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        ),
                    ) {
                        Icon(Icons.Outlined.PlayArrow, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Cuisiner pas à pas", style = MaterialTheme.typography.titleMedium)
                    }
                } }
            }

            // Notes et source
            if (r.notes.isNotBlank()) {
                item { Column {
                    Spacer(Modifier.height(30.dp))
                    SectionTitle("Notes")
                    Spacer(Modifier.height(12.dp))
                    Text(
                        r.notes, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } }
            }
            if (r.sourceUrl.startsWith("http")) {
                item { Column {
                    Spacer(Modifier.height(24.dp))
                    TextButton(onClick = { runCatching { uri.openUri(r.sourceUrl) } }, contentPadding = PaddingValues(0.dp)) {
                        Text("Source : ${r.sourceTitle.ifBlank { r.sourceUrl }}", color = accent)
                    }
                } }
            }
            item { Box(Modifier.navigationBarsPadding()) }
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Supprimer cette recette ?") },
            text = { Text("« ${r.title} » sera retirée du livre. Cette action est définitive.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; vm.delete(r.id) }) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Annuler") } },
        )
    }
}

@Composable
private fun PanelRow(label: String, sub: String? = null, content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            if (!sub.isNullOrBlank()) {
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        content()
    }
}

@Composable
private fun EmptyLine(text: String) {
    Text(
        text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 14.dp),
    )
}

fun recipeText(r: Recipe, parts: Int): String {
    val f = parts.toDouble() / r.serves.coerceAtLeast(1)
    return buildString {
        appendLine(r.title)
        append("$parts part${if (parts > 1) "s" else ""}")
        if (r.prep != null) append(" · préparation ${duration(r.prep)}")
        if (r.cook != null) append(" · cuisson ${duration(r.cook)}")
        appendLine()
        appendLine()
        appendLine("Ingrédients")
        r.ings.forEach { appendLine("- " + (Qty.scale(it.q, f) + " " + it.n).trim()) }
        appendLine()
        appendLine("Préparation")
        r.steps.forEachIndexed { i, s -> appendLine("${i + 1}. $s") }
        if (r.notes.isNotBlank()) {
            appendLine()
            appendLine("Notes")
            appendLine(r.notes)
        }
        if (r.sourceUrl.isNotBlank()) {
            appendLine()
            appendLine("Source : ${r.sourceUrl}")
        }
        appendLine()
        append("Partagé depuis Livre de recettes")
    }
}

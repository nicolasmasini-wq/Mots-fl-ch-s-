package fr.livrerecettes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.livrerecettes.MainViewModel
import fr.livrerecettes.data.BOOK_CUISINE
import fr.livrerecettes.data.BOOK_PATISSERIE
import fr.livrerecettes.data.Books
import fr.livrerecettes.data.Ingredient
import fr.livrerecettes.data.Recipe

/** Une ligne d'ingrédient en cours d'écriture : quantité + nom. */
private class IngRow(q: String, n: String) {
    var q by mutableStateOf(q)
    var n by mutableStateOf(n)
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditScreen(vm: MainViewModel, initial: Recipe?, isImport: Boolean) {
    val base = remember(initial?.id) { initial ?: Recipe(book = vm.book, cat = Books.defaultCat(vm.book)) }
    var title by remember(base.id) { mutableStateOf(base.title) }
    var book by remember(base.id) { mutableStateOf(base.book) }
    var cat by remember(base.id) { mutableStateOf(base.cat) }
    var prep by remember(base.id) { mutableStateOf(base.prep?.toString() ?: "") }
    var cook by remember(base.id) { mutableStateOf(base.cook?.toString() ?: "") }
    var serves by remember(base.id) { mutableStateOf(base.serves.toString()) }
    val ings = remember(base.id) {
        mutableStateListOf<IngRow>().apply {
            base.ings.forEach { add(IngRow(it.q, it.n)) }
            while (size < 5) add(IngRow("", ""))
        }
    }
    var steps by remember(base.id) { mutableStateOf(base.steps.joinToString("\n")) }
    var notes by remember(base.id) { mutableStateOf(base.notes) }
    var error by remember { mutableStateOf<String?>(null) }
    val isNew = vm.get(base.id) == null
    val accent = accentOf(book)

    fun save() {
        if (title.isBlank()) {
            error = "Donnez un nom à la recette."
            return
        }
        val cleanSteps = steps.lines()
            .map { it.trim().replace(Regex("""^([-•*]\s*|\d+[.)]\s+)"""), "") }
            .filter { it.isNotBlank() }
        vm.saveFromEditor(
            base.copy(
                title = title.trim(),
                book = book,
                cat = cat,
                prep = prep.toIntOrNull()?.takeIf { it > 0 },
                cook = cook.toIntOrNull()?.takeIf { it > 0 },
                serves = (serves.toIntOrNull() ?: 4).coerceIn(1, 99),
                ings = ings.map { Ingredient(it.q.trim(), it.n.trim()) }.filter { it.q.isNotBlank() || it.n.isNotBlank() },
                steps = cleanSteps,
                notes = notes.trim(),
            ),
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (isNew) "Nouvelle page" else "Modifier", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { IconButton(onClick = { vm.back() }) { Icon(Icons.Outlined.Close, "Fermer sans enregistrer") } },
                actions = {
                    Button(
                        onClick = { save() },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.inverseSurface,
                            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                        ),
                        modifier = Modifier.padding(end = 8.dp),
                    ) { Text("Enregistrer") }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).imePadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp).navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (isImport && base.sourceTitle.isNotBlank()) {
                Surface(shape = RoundedCornerShape(16.dp), color = tintOf(book)) {
                    Text(
                        "Recette importée de ${base.sourceTitle}. Relisez-la et ajustez-la, puis enregistrez.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp),
                    )
                }
            }

            OutlinedTextField(
                value = title, onValueChange = { title = it; error = null },
                placeholder = { Text("Nom de la recette", style = MaterialTheme.typography.headlineMedium) },
                textStyle = MaterialTheme.typography.headlineMedium,
                isError = error != null,
                supportingText = if (error != null) { { Text(error ?: "") } } else null,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp), colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            Label("Partie du livre")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (b in listOf(BOOK_CUISINE, BOOK_PATISSERIE)) {
                    Chip(Books.names.getValue(b), book == b) {
                        book = b
                        if (cat !in Books.catsOf(b)) cat = Books.defaultCat(b)
                    }
                }
            }
            Label("Catégorie")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Books.catsOf(book).forEach { c -> Chip(c, cat == c) { cat = c } }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField("Préparation", "min", prep, { prep = it }, Modifier.weight(1f))
                NumberField("Cuisson", "min", cook, { cook = it }, Modifier.weight(1f))
                NumberField("Parts", null, serves, { serves = it }, Modifier.weight(0.8f))
            }

            Spacer(Modifier.height(6.dp))
            SectionTitle("Ingrédients")
            Row(Modifier.padding(horizontal = 4.dp)) {
                Text("Quantité", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(0.38f))
                Text("Ingrédient", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            }
            ings.forEachIndexed { i, row ->
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = row.q, onValueChange = { row.q = it },
                        placeholder = { Text("200 g") }, singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                        shape = RoundedCornerShape(14.dp), colors = fieldColors(),
                        modifier = Modifier.weight(0.38f),
                    )
                    OutlinedTextField(
                        value = row.n, onValueChange = { row.n = it },
                        placeholder = { Text(if (i == 0) "farine" else "") }, singleLine = true,
                        shape = RoundedCornerShape(14.dp), colors = fieldColors(),
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { if (ings.size > 1) ings.removeAt(i) else { row.q = ""; row.n = "" } }) {
                        Icon(Icons.Outlined.Close, "Retirer la ligne", tint = MaterialTheme.colorScheme.outline)
                    }
                }
            }
            TextButton(onClick = { ings.add(IngRow("", "")) }) {
                Icon(Icons.Outlined.Add, null, tint = accent)
                Spacer(Modifier.padding(horizontal = 3.dp))
                Text("Ajouter un ingrédient", color = accent)
            }

            SectionTitle("Préparation")
            Text(
                "Une étape par ligne. Écrivez « 20 min » dans une étape pour avoir un minuteur en mode cuisine.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = steps, onValueChange = { steps = it },
                placeholder = { Text("Préchauffer le four à 180 °C.\nMélanger la farine et le sucre.") },
                minLines = 6,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp), colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )

            SectionTitle("Notes")
            OutlinedTextField(
                value = notes, onValueChange = { notes = it },
                placeholder = { Text("Astuces, variantes, accords…") },
                minLines = 3,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                shape = RoundedCornerShape(16.dp), colors = fieldColors(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun fieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
)

@Composable
private fun Label(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    FilterChip(
        selected = selected, onClick = onClick, label = { Text(text) },
        shape = RoundedCornerShape(50),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.inverseSurface,
            selectedLabelColor = MaterialTheme.colorScheme.inverseOnSurface,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true, selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
    )
}

@Composable
private fun NumberField(label: String, suffix: String?, value: String, onChange: (String) -> Unit, modifier: Modifier) {
    OutlinedTextField(
        value = value,
        onValueChange = { v -> onChange(v.filter { it.isDigit() }.take(4)) },
        label = { Text(label) },
        suffix = if (suffix != null) { { Text(suffix) } } else null,
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        shape = RoundedCornerShape(14.dp), colors = fieldColors(),
        modifier = modifier,
    )
}

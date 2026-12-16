@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package fr.livrerecettes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import fr.livrerecettes.MainViewModel
import fr.livrerecettes.Screen
import java.net.URLEncoder

@Composable
fun App(vm: MainViewModel) {
    BackHandler(enabled = vm.stack.size > 1) { vm.back() }

    when (val s = vm.screen) {
        is Screen.Home -> HomeScreen(vm)
        is Screen.Detail -> {
            val r = vm.get(s.id)
            if (r != null) DetailScreen(vm, r) else LaunchedEffect(s) { vm.back() }
        }
        is Screen.Edit -> EditScreen(vm, s.id?.let { vm.get(it) } ?: s.draft, isImport = s.id == null && s.draft != null)
        is Screen.Cook -> {
            val r = vm.get(s.id)
            if (r != null) CookScreen(r, onClose = { vm.back() }) else LaunchedEffect(s) { vm.back() }
        }
    }

    if (vm.importing) {
        AlertDialog(
            onDismissRequest = {},
            confirmButton = {},
            title = { Text("Import en cours") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 2.dp)
                    Text("Lecture de la recette sur la page…")
                }
            },
        )
    }
    vm.importError?.let { msg ->
        AlertDialog(
            onDismissRequest = { vm.importError = null },
            confirmButton = { TextButton(onClick = { vm.importError = null }) { Text("OK") } },
            title = { Text("Import impossible") },
            text = { Text(msg) },
        )
    }
}

/** Trouver une recette sur internet puis l'importer. */
@Composable
fun WebDialog(vm: MainViewModel, onDismiss: () -> Unit) {
    val uri = LocalUriHandler.current
    var q by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    val found = Regex("""https?://\S+""").find(link)?.value
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = { Text("Trouver une recette", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Cherchez un plat : les résultats s'ouvrent dans votre navigateur.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = q, onValueChange = { q = it },
                    placeholder = { Text("Ex. tarte au citron meringuée") },
                    singleLine = true, shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = { uri.openUri("https://www.google.com/search?q=" + URLEncoder.encode("recette " + q.trim(), "UTF-8")) },
                    enabled = q.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Chercher sur internet") }
                Spacer(Modifier.size(4.dp))
                Text(
                    "Sur la page de la recette, touchez « Partager » puis « Livre de recettes ». Ou collez son lien ici :",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = link, onValueChange = { link = it },
                    placeholder = { Text("https://…") },
                    singleLine = true, shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { found?.let { onDismiss(); vm.import(it) } }, enabled = found != null) { Text("Importer") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Fermer") } },
    )
}

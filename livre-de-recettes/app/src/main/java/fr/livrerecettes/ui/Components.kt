@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package fr.livrerecettes.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.RoomService
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import fr.livrerecettes.data.BOOK_PATISSERIE

val DIFFICULTY = listOf("", "Très facile", "Facile", "Moyen", "Difficile", "Expert")

fun bookIcon(book: String): ImageVector =
    if (book == BOOK_PATISSERIE) Icons.Outlined.Cake else Icons.Outlined.RoomService

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier, thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
}

/** Titre de section à empattements, suivi d'un filet fin. */
@Composable
fun SectionTitle(text: String, trailing: String? = null, modifier: Modifier = Modifier) {
    Column(modifier) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(text, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.weight(1f))
            if (trailing != null) {
                Text(trailing, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.size(10.dp))
        Hairline()
    }
}

@Composable
fun MetaItem(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, null, Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Étoiles d'évaluation ; cliquables si onPick est fourni. */
@Composable
fun Stars(value: Int, size: Dp = 16.dp, onPick: ((Int) -> Unit)? = null) {
    val gold = MaterialTheme.colorScheme.tertiary
    Row(horizontalArrangement = Arrangement.spacedBy(if (onPick == null) 1.dp else 0.dp)) {
        for (i in 1..5) {
            val icon = if (i <= value) Icons.Filled.Star else Icons.Outlined.StarOutline
            val tint = if (i <= value) gold else MaterialTheme.colorScheme.outline
            if (onPick == null) {
                Icon(icon, null, Modifier.size(size), tint = tint)
            } else {
                IconButton(onClick = { onPick(i) }, modifier = Modifier.size(size + 16.dp)) {
                    Icon(icon, "Évaluation $i sur 5", Modifier.size(size), tint = tint)
                }
            }
        }
    }
}

/** Difficulté sur 5 pastilles. */
@Composable
fun Dots(value: Int, color: Color, onPick: (Int) -> Unit) {
    Row {
        for (i in 1..5) {
            IconButton(onClick = { onPick(i) }, modifier = Modifier.size(34.dp)) {
                Icon(
                    if (i <= value) Icons.Filled.Circle else Icons.Outlined.Circle,
                    "Difficulté $i sur 5",
                    Modifier.size(14.dp),
                    tint = if (i <= value) color else MaterialTheme.colorScheme.outline,
                )
            }
        }
    }
}

@Composable
fun InfoColumn(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.padding(vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value.ifBlank { "—" }, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.width(2.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

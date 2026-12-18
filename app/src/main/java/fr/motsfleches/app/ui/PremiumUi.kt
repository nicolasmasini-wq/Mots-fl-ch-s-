package fr.motsfleches.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.motsfleches.app.MotsFlechesApp
import fr.motsfleches.app.billing.Access
import fr.motsfleches.app.billing.PremiumManager

@Composable
fun premiumManager(): PremiumManager = (LocalContext.current.applicationContext as MotsFlechesApp).premium

fun Context.findActivity(): Activity? {
    var c: Context? = this
    while (c is ContextWrapper) {
        if (c is Activity) return c
        c = c.baseContext
    }
    return null
}

/** Les avantages de Premium, affichés dans l'offre et dans les réglages. */
val PREMIUM_BENEFITS = listOf(
    "♾️ Grilles illimitées (${Access.FREE_PER_DAY} par jour en version gratuite)",
    "🧠 Niveaux 3 Difficile et 4 Expert",
    "🎬 Tous les thèmes : cinéma, sport, géographie, cuisine, animaux",
    "💳 Un seul paiement, pour toujours, sans publicité ni abonnement",
)

/** Offre Premium, montrée quand le joueur touche une limite de la version gratuite. */
@Composable
fun PremiumOfferDialog(reason: String, onDismiss: () -> Unit) {
    val premium = premiumManager()
    val state by premium.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("⭐ Mots Fléchés Infini Premium") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(reason, fontWeight = FontWeight.SemiBold)
                PREMIUM_BENEFITS.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                if (!state.storeReady || state.price == null) {
                    Text(
                        if (!state.storeReady) "Google Play n'est pas joignable pour l'instant. Vérifie ta connexion internet."
                        else "Premium n'est pas encore disponible à l'achat. Réessaie un peu plus tard.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = state.storeReady && state.price != null,
                onClick = { context.findActivity()?.let { premium.buy(it) } },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Débloquer pour ${state.price ?: "3,99 €"}") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Plus tard") } },
    )
}

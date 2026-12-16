@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package fr.livrerecettes.ui

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.livrerecettes.data.Recipe
import kotlinx.coroutines.delay

private val Night = Color(0xFF161314)
private val Ivory = Color(0xFFF4EEE7)
private val Muted = Color(0xFFA79E97)
private val Gold = Color(0xFFD8B67E)

/** Durée trouvée dans une étape (« 20 min », « 1 h »), en secondes. */
private fun secondsIn(step: String): Int {
    val m = Regex("""(\d+)\s*(?:min|minutes?)\b""", RegexOption.IGNORE_CASE).find(step)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    val h = Regex("""(\d+)\s*h(?:eures?)?\b""", RegexOption.IGNORE_CASE).find(step)?.groupValues?.get(1)?.toIntOrNull() ?: 0
    return m * 60 + h * 3600
}

private fun clock(s: Int): String {
    val h = s / 3600
    val m = (s % 3600) / 60
    val sec = s % 60
    return (if (h > 0) "$h:" else "") + m.toString().padStart(2, '0') + ":" + sec.toString().padStart(2, '0')
}

@Composable
fun CookScreen(r: Recipe, onClose: () -> Unit) {
    var i by rememberSaveable(r.id) { mutableIntStateOf(0) }
    val step = r.steps.getOrElse(i) { "" }
    val total = secondsIn(step)
    var left by remember(i) { mutableIntStateOf(total) }
    var running by remember(i) { mutableStateOf(false) }

    // L'écran reste allumé pendant qu'on cuisine.
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(running, i) {
        while (running && left > 0) {
            delay(1000)
            left--
        }
        if (running && left == 0) {
            running = false
            try {
                ToneGenerator(AudioManager.STREAM_ALARM, 90).startTone(ToneGenerator.TONE_PROP_BEEP2, 2000)
            } catch (e: Exception) {
            }
        }
    }

    Surface(color = Night, contentColor = Ivory, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, "Quitter le mode cuisine", tint = Ivory) }
                Text(r.title, style = MaterialTheme.typography.titleMedium, color = Muted, maxLines = 1, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(16.dp))
            LinearProgressIndicator(
                progress = { (i + 1f) / r.steps.size.coerceAtLeast(1) },
                color = Gold, trackColor = Color(0xFF332D2E),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(28.dp))
            Text("Étape ${i + 1} sur ${r.steps.size}", style = MaterialTheme.typography.titleLarge, color = Gold)
            Spacer(Modifier.height(16.dp))
            Text(
                step,
                fontFamily = FontFamily.Serif, fontSize = 28.sp, lineHeight = 38.sp,
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            )
            if (total > 0) {
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(clock(left), fontSize = 44.sp, fontFamily = FontFamily.Serif, modifier = Modifier.weight(1f))
                    OutlinedButton(onClick = {
                        if (running) running = false
                        else {
                            if (left == 0) left = total
                            running = true
                        }
                    }, shape = RoundedCornerShape(16.dp)) {
                        Text(if (running) "Pause" else if (left == 0) "Relancer" else if (left < total) "Reprendre" else "Minuteur", color = Ivory)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { if (i > 0) i-- },
                    enabled = i > 0,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.weight(1f).height(58.dp),
                ) { Text("Précédent", color = if (i > 0) Ivory else Muted) }
                Button(
                    onClick = { if (i < r.steps.lastIndex) i++ else onClose() },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Ivory, contentColor = Night),
                    modifier = Modifier.weight(1f).height(58.dp),
                ) { Text(if (i < r.steps.lastIndex) "Suivant" else "Terminé") }
            }
        }
    }
}

package fr.motsfleches.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.motsfleches.app.data.CellTheme
import fr.motsfleches.app.data.NightMode
import fr.motsfleches.app.data.Settings
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settings: Settings, onChange: ((Settings) -> Settings) -> Unit, onBack: () -> Unit) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("⚙ Réglages", style = MaterialTheme.typography.headlineSmall) },
                navigationIcon = { TextButton(onClick = onBack) { Text("‹ Retour", color = Color.White) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Palette.topBar, titleContentColor = Color.White),
            )
        },
    ) { padding ->
        Column(
            Modifier.padding(padding).padding(12.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Section("Couleur des cases") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CellTheme.entries.forEach { theme ->
                        val (highlight, cursor) = cellColors(theme)
                        val selected = theme == settings.cellTheme
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { onChange { it.copy(cellTheme = theme) } },
                        ) {
                            // Aperçu : la case sélectionnée sur le mot surligné.
                            Row(
                                Modifier.border(
                                    if (selected) 3.dp else 1.dp,
                                    if (selected) Palette.mystery else Palette.gridLine,
                                    RoundedCornerShape(6.dp),
                                ).padding(3.dp),
                            ) {
                                Box(Modifier.size(20.dp).background(cursor))
                                Box(Modifier.size(20.dp).background(highlight))
                            }
                            Text(theme.label, fontSize = 12.sp, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
            Section("Mode nuit") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    NightMode.entries.forEach { mode ->
                        FilterChip(
                            selected = mode == settings.nightMode,
                            onClick = { onChange { it.copy(nightMode = mode) } },
                            label = {
                                Text(
                                    when (mode) {
                                        NightMode.SYSTEME -> "📱 ${mode.label}"
                                        NightMode.CLAIR -> "☀️ ${mode.label}"
                                        NightMode.SOMBRE -> "🌙 ${mode.label}"
                                    },
                                )
                            },
                        )
                    }
                }
            }
            Section("Son") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (settings.sound) "🔊 Sons activés" else "🔇 Sons coupés",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Switch(checked = settings.sound, onCheckedChange = { on -> onChange { it.copy(sound = on) } })
                }
            }
            Section("Vibration") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (settings.vibration) "📳 Vibrations activées" else "📴 Vibrations coupées",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Switch(checked = settings.vibration, onCheckedChange = { on -> onChange { it.copy(vibration = on) } })
                }
            }
            Section("Clavier") {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (settings.systemKeyboard) "⌨️ Clavier du téléphone" else "🔤 Clavier AZERTY de l'appli",
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                    Switch(checked = settings.systemKeyboard, onCheckedChange = { on -> onChange { it.copy(systemKeyboard = on) } })
                }
            }
            Section("Premium") {
                val premium = premiumManager()
                val state by premium.state.collectAsStateWithLifecycle()
                val context = androidx.compose.ui.platform.LocalContext.current
                if (state.premium) {
                    Text("⭐ Premium activé. Merci !", style = MaterialTheme.typography.bodyLarge)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PREMIUM_BENEFITS.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                        androidx.compose.material3.Button(
                            enabled = state.storeReady && state.price != null,
                            onClick = { context.findActivity()?.let { premium.buy(it) } },
                        ) { Text("Débloquer pour ${state.price ?: "3,99 €"}") }
                        TextButton(onClick = premium::restore) { Text("Restaurer mon achat") }
                    }
                }
            }
            Section("Aide") {
                TextButton(onClick = { onChange { it.copy(tutorialSeen = false) }; onBack() }) {
                    Text("📖 Revoir le tutoriel")
                }
            }
            Text(
                "Mots Fléchés Infini · version ${fr.motsfleches.app.BuildConfig.VERSION_NAME}",
                style = MaterialTheme.typography.bodyMedium,
                color = Palette.inkLight,
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable () -> Unit) {
    Card(colors = CardDefaults.cardColors(containerColor = Palette.card), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Palette.ink)
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

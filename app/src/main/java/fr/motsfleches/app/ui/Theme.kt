package fr.motsfleches.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Palette « papier journal » : bleu encre, jaune surligneur, fond crème. */
object Palette {
    val Ink = Color(0xFF1F3A5F)
    val InkLight = Color(0xFF3D6A9E)
    val Paper = Color(0xFFFBF7EF)
    val Highlight = Color(0xFFFFE9A8)
    val Cursor = Color(0xFFFFC83D)
    val ClueCell = Color(0xFFDCE6F2)
    val ClueText = Color(0xFF1F3A5F)
    val Error = Color(0xFFC62828)
    val Revealed = Color(0xFF2E7D32)
    val Mystery = Color(0xFFE85D3A)
    val Gold = Color(0xFFF2B01E)

    /** Une couleur par niveau, du vert (facile) au violet (expert). */
    fun level(level: Int) = when (level) {
        1 -> Color(0xFF3FA46A)
        2 -> Color(0xFF2F80C8)
        3 -> Color(0xFFE07B28)
        else -> Color(0xFF8E44AD)
    }
}

val LEVEL_NAMES = mapOf(1 to "Facile", 2 to "Moyen", 3 to "Difficile", 4 to "Expert")

fun formatTime(seconds: Int) = "%d:%02d".format(seconds / 60, seconds % 60)

@Composable
fun MotsFlechesTheme(content: @Composable () -> Unit) {
    val colors = lightColorScheme(
        primary = Palette.Ink,
        onPrimary = Color.White,
        primaryContainer = Palette.ClueCell,
        onPrimaryContainer = Palette.Ink,
        secondary = Palette.Mystery,
        secondaryContainer = Palette.Highlight,
        onSecondaryContainer = Palette.Ink,
        background = Palette.Paper,
        surface = Palette.Paper,
        surfaceVariant = Color(0xFFEDE6D8),
    )
    val base = Typography()
    val typography = base.copy(
        headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        titleMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    )
    MaterialTheme(colorScheme = colors, typography = typography, content = content)
}

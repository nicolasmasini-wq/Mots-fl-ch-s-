package fr.motsfleches.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import fr.motsfleches.app.data.CellTheme
import fr.motsfleches.app.data.NightMode
import fr.motsfleches.app.data.Settings

/** Les couleurs de l'appli, qui dépendent des réglages (couleur des cases, mode nuit). */
data class AppColors(
    val isDark: Boolean,
    val ink: Color,
    val inkLight: Color,
    val paper: Color,
    val cell: Color,
    val card: Color,
    val key: Color,
    val gridLine: Color,
    val topBar: Color,
    val highlight: Color,
    val cursor: Color,
    val onCursor: Color,
    val clueCell: Color,
    val clueText: Color,
    val blackCell: Color,
    val error: Color,
    val errorCell: Color,
    val revealed: Color,
    val mystery: Color,
    val gold: Color,
    val success: Color,
) {
    /** Une couleur par niveau, du vert (facile) au violet (expert). */
    fun level(level: Int) = when (level) {
        1 -> Color(0xFF3FA46A)
        2 -> Color(0xFF2F80C8)
        3 -> Color(0xFFE07B28)
        else -> Color(0xFF8E44AD)
    }
}

/** Surlignage (mot en cours) et curseur (case sélectionnée) pour chaque couleur au choix. */
fun cellColors(theme: CellTheme): Pair<Color, Color> = when (theme) {
    CellTheme.JAUNE -> Color(0xFFFFE9A8) to Color(0xFFFFC83D)
    CellTheme.BLEU -> Color(0xFFD6E8FF) to Color(0xFF7FB2F0)
    CellTheme.VERT -> Color(0xFFD9F2DF) to Color(0xFF7FCB94)
    CellTheme.ROSE -> Color(0xFFFFE0EC) to Color(0xFFF59BC0)
    CellTheme.VIOLET -> Color(0xFFE9DDFB) to Color(0xFFB79AF0)
}

fun appColors(settings: Settings, dark: Boolean): AppColors {
    val (highlight, cursor) = cellColors(settings.cellTheme)
    return if (!dark) AppColors(
        isDark = false,
        ink = Color(0xFF1F3A5F), inkLight = Color(0xFF3D6A9E), paper = Color(0xFFFBF7EF),
        cell = Color.White, card = Color.White, key = Color.White,
        gridLine = Color(0x591F3A5F), topBar = Color(0xFF1F3A5F),
        highlight = highlight, cursor = cursor, onCursor = Color(0xFF1F3A5F),
        clueCell = Color(0xFFDCE6F2), clueText = Color(0xFF1F3A5F), blackCell = Color(0xFF1F3A5F),
        error = Color(0xFFC62828), errorCell = Color(0xFFFFCDD2), revealed = Color(0xFF2E7D32),
        mystery = Color(0xFFE85D3A), gold = Color(0xFFF2B01E), success = Color(0xFFC8E6C9),
    ) else AppColors(
        isDark = true,
        ink = Color(0xFFE6EAF0), inkLight = Color(0xFF9DB8DA), paper = Color(0xFF121418),
        cell = Color(0xFF1E2229), card = Color(0xFF1E2229), key = Color(0xFF2A2F38),
        gridLine = Color(0x40E6EAF0), topBar = Color(0xFF0B1A2E),
        // En mode nuit, le surlignage est assombri pour ne pas éblouir.
        highlight = highlight.copy(alpha = 0.28f), cursor = cursor, onCursor = Color(0xFF14171C),
        clueCell = Color(0xFF2A3442), clueText = Color(0xFFC9D6E8), blackCell = Color(0xFF05070A),
        error = Color(0xFFFF6B6B), errorCell = Color(0xFF5C1F24), revealed = Color(0xFF7BD88F),
        mystery = Color(0xFFFF7A52), gold = Color(0xFFFFC94A), success = Color(0xFF1F4A2B),
    )
}

private val LocalAppColors = staticCompositionLocalOf { appColors(Settings(), dark = false) }

/** Accès aux couleurs courantes depuis n'importe quel composable : `Palette.ink`, etc. */
val Palette: AppColors
    @Composable @ReadOnlyComposable get() = LocalAppColors.current

val LEVEL_NAMES = mapOf(1 to "Facile", 2 to "Moyen", 3 to "Difficile", 4 to "Expert")

fun formatTime(seconds: Int) = "%d:%02d".format(seconds / 60, seconds % 60)

@Composable
fun MotsFlechesTheme(settings: Settings, content: @Composable () -> Unit) {
    val dark = when (settings.nightMode) {
        NightMode.SYSTEME -> isSystemInDarkTheme()
        NightMode.CLAIR -> false
        NightMode.SOMBRE -> true
    }
    val c = appColors(settings, dark)
    val scheme = if (dark) darkColorScheme(
        primary = c.inkLight, onPrimary = Color.Black,
        primaryContainer = c.clueCell, onPrimaryContainer = c.ink,
        secondary = c.mystery, secondaryContainer = Color(0xFF3A2A1A), onSecondaryContainer = c.ink,
        background = c.paper, surface = c.paper, onBackground = c.ink, onSurface = c.ink,
        surfaceVariant = Color(0xFF2A2F38),
    ) else lightColorScheme(
        primary = c.ink, onPrimary = Color.White,
        primaryContainer = c.clueCell, onPrimaryContainer = c.ink,
        secondary = c.mystery, secondaryContainer = Color(0xFFFFE9A8), onSecondaryContainer = c.ink,
        background = c.paper, surface = c.paper,
        surfaceVariant = Color(0xFFEDE6D8),
    )
    val base = Typography()
    val typography = base.copy(
        headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        titleMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp),
    )
    CompositionLocalProvider(LocalAppColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}

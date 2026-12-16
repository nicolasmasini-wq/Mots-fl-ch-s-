package fr.livrerecettes.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import fr.livrerecettes.data.BOOK_PATISSERIE

/*
 * Palette « maison » : ivoire, encre, bordeaux pour la cuisine, vieux rose pour la pâtisserie,
 * une touche d'or pour les étoiles. Titres à empattements, texte courant sans empattements.
 */
private val Light = lightColorScheme(
    primary = Color(0xFF6B1D2A), onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF4E8E6), onPrimaryContainer = Color(0xFF3A0C14),
    secondary = Color(0xFF9A4762), onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFF7EAEF), onSecondaryContainer = Color(0xFF3B1020),
    tertiary = Color(0xFFA9844C),
    background = Color(0xFFFAF8F5), onBackground = Color(0xFF1E1B1A),
    surface = Color(0xFFFAF8F5), onSurface = Color(0xFF1E1B1A),
    surfaceVariant = Color(0xFFEFEAE4), onSurfaceVariant = Color(0xFF6F6862),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFF5F1EC), surfaceContainerHigh = Color(0xFFEFEAE4),
    surfaceContainerHighest = Color(0xFFE9E3DC),
    outline = Color(0xFFB9B0A7), outlineVariant = Color(0xFFE6E0D9),
    inverseSurface = Color(0xFF1E1B1A), inverseOnSurface = Color(0xFFFAF8F5),
)

private val Dark = darkColorScheme(
    primary = Color(0xFFE6A9B1), onPrimary = Color(0xFF4A0F1A),
    primaryContainer = Color(0xFF2E1D20), onPrimaryContainer = Color(0xFFFFD9DD),
    secondary = Color(0xFFEBAFC4), onSecondary = Color(0xFF4A1328),
    secondaryContainer = Color(0xFF2F1E26), onSecondaryContainer = Color(0xFFFFD8E5),
    tertiary = Color(0xFFD8B67E),
    background = Color(0xFF141213), onBackground = Color(0xFFF2EDE8),
    surface = Color(0xFF141213), onSurface = Color(0xFFF2EDE8),
    surfaceVariant = Color(0xFF2A2627), onSurfaceVariant = Color(0xFFB5ADA6),
    surfaceContainerLowest = Color(0xFF1A1718), surfaceContainerLow = Color(0xFF1D1A1B),
    surfaceContainer = Color(0xFF221F20), surfaceContainerHigh = Color(0xFF2A2627),
    surfaceContainerHighest = Color(0xFF332F30),
    outline = Color(0xFF6E6762), outlineVariant = Color(0xFF332F30),
    inverseSurface = Color(0xFFF2EDE8), inverseOnSurface = Color(0xFF141213),
)

private val Serif = FontFamily.Serif

private val AppTypography = Typography().let { t ->
    t.copy(
        displaySmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 36.sp, lineHeight = 40.sp),
        headlineLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 32.sp, lineHeight = 38.sp),
        headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 26.sp, lineHeight = 32.sp),
        headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 22.sp, lineHeight = 28.sp),
        titleLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Normal, fontSize = 20.sp, lineHeight = 26.sp),
        bodyLarge = t.bodyLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
    )
}

@Composable
fun LivreTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Dark else Light,
        typography = AppTypography,
        content = content,
    )
}

/** Couleur d'accent de chaque partie du livre. */
@Composable
@ReadOnlyComposable
fun accentOf(book: String): Color =
    if (book == BOOK_PATISSERIE) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

@Composable
@ReadOnlyComposable
fun tintOf(book: String): Color =
    if (book == BOOK_PATISSERIE) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.primaryContainer

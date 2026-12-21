package com.smartdiet.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object BrandColors {
    // Palette chiara editoriale stile WisprFood (nomi invariati per compatibilità totale)
    val Obsidian = Color(0xFFF7F7F5)        // Sfondo app avorio caldo
    val SurfaceDark = Color(0xFFFFFFFF)     // Card bianche pulite
    val SurfaceElevated = Color(0xFFF0F2EF) // Superfici secondarie / chip
    val Border = Color(0xFFE3E7E3)          // Bordo sottile delle card
    val TextPrimary = Color(0xFF1A201C)     // Testo principale scuro ad alto contrasto
    val TextMuted = Color(0xFF647069)       // Testo secondario
    val Emerald = Color(0xFF15803D)         // Verde naturale principale
    val EmeraldSoft = Color(0xFFDCFCE7)     // Sfondo pillole/bottoni verdi
    val Amber = Color(0xFFB45309)           // Ambra offerte / sconti
    val AmberSoft = Color(0xFFFEF3C7)       // Sfondo badge offerta
    val Sky = Color(0xFF0369A1)             // Azzurro sobrio per reparti / giorni
    val Rose = Color(0xFFBE123C)            // Rosso avviso budget / elimina
    val RoseSoft = Color(0xFFFFE4E6)        // Sfondo errori leggero
}

private val SmartDietColorScheme = lightColorScheme(
    primary = BrandColors.Emerald,
    onPrimary = Color.White,
    primaryContainer = BrandColors.EmeraldSoft,
    onPrimaryContainer = Color(0xFF052E16),
    secondary = BrandColors.Sky,
    onSecondary = Color.White,
    tertiary = BrandColors.Amber,
    onTertiary = Color.White,
    background = BrandColors.Obsidian,
    onBackground = BrandColors.TextPrimary,
    surface = BrandColors.SurfaceDark,
    onSurface = BrandColors.TextPrimary,
    surfaceVariant = BrandColors.SurfaceElevated,
    onSurfaceVariant = BrandColors.TextMuted,
    outline = BrandColors.Border,
    error = BrandColors.Rose,
    onError = Color.White
)

private val SmartDietTypography = Typography(
    headlineSmall = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold, color = BrandColors.TextPrimary),
    titleLarge = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BrandColors.TextPrimary),
    titleMedium = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = BrandColors.TextPrimary),
    bodyMedium = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Normal, color = BrandColors.TextPrimary),
    bodySmall = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Normal, color = BrandColors.TextMuted),
    labelMedium = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = BrandColors.TextPrimary),
    labelSmall = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = BrandColors.TextMuted)
)

@Composable
fun SmartDietTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SmartDietColorScheme,
        typography = SmartDietTypography,
        content = content
    )
}

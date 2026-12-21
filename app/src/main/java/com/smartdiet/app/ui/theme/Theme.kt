package com.smartdiet.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object BrandColors {
    val Obsidian = Color(0xFF0A0E12)
    val SurfaceDark = Color(0xFF131A22)
    val SurfaceElevated = Color(0xFF1B2430)
    val Border = Color(0xFF283444)
    val TextPrimary = Color(0xFFF3F6FA)
    val TextMuted = Color(0xFF93A3B8)
    val Emerald = Color(0xFF10B981)
    val EmeraldSoft = Color(0xFF064E3B)
    val Amber = Color(0xFFF59E0B)
    val AmberSoft = Color(0xFF451A03)
    val Sky = Color(0xFF38BDF8)
    val Rose = Color(0xFFFB7185)
    val RoseSoft = Color(0xFF4C0519)
}

private val SmartDietColorScheme = darkColorScheme(
    primary = BrandColors.Emerald,
    onPrimary = Color(0xFF042F2E),
    primaryContainer = BrandColors.EmeraldSoft,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = BrandColors.Sky,
    onSecondary = Color(0xFF082F49),
    tertiary = BrandColors.Amber,
    onTertiary = Color(0xFF451A03),
    background = BrandColors.Obsidian,
    onBackground = BrandColors.TextPrimary,
    surface = BrandColors.SurfaceDark,
    onSurface = BrandColors.TextPrimary,
    surfaceVariant = BrandColors.SurfaceElevated,
    onSurfaceVariant = BrandColors.TextMuted,
    outline = BrandColors.Border,
    error = BrandColors.Rose,
    onError = Color(0xFF4C0519)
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

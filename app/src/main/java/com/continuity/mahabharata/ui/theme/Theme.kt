package com.continuity.mahabharata.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.continuity.mahabharata.data.ThemeChoice

/**
 * Tokens carried over from the web reader's CSS (assets/style.css):
 * deep maroon + muted saffron-gold on warm parchment, and the adapted
 * "lamp" dark theme. The surround stays dark-emerald-brown in parchment
 * mode exactly as on the web; the reading leaf is the light surface.
 */
object Leaf {
    val BgDark = Color(0xFF241811)
    val BgLamp = Color(0xFF140C07)
    val Maroon = Color(0xFF71202A)
    val Gold = Color(0xFF9A7420)
    val GoldStrong = Color(0xFF7A5A12)
    val GoldSoft = Color(0xFFCDB277)
    val Rule = Color(0xFFB08D3E)
    val LeafLight = Color(0xFFF4EAD0)
    val LampLeaf = Color(0xFF2B1D12)
    val OnDarkSoft = Color(0xFFCDB488)
    val LampGold = Color(0xFFD9A441)
    val LampMaroonText = Color(0xFFE5A58D)
}

private val ParchmentScheme = lightColorScheme(
    primary = Leaf.Maroon,
    onPrimary = Color(0xFFFFF8E8),
    primaryContainer = Color(0xFFECDCBA),
    onPrimaryContainer = Color(0xFF4A151E),
    secondary = Leaf.GoldStrong,
    onSecondary = Color(0xFFFFF8E8),
    secondaryContainer = Color(0xFFEADFC2),
    onSecondaryContainer = Color(0xFF3A2812),
    background = Leaf.BgDark,
    onBackground = Color(0xFFE9DCC0),
    surface = Leaf.LeafLight,
    onSurface = Color(0xFF2C2015),
    surfaceVariant = Color(0xFFECDCBA),
    onSurfaceVariant = Color(0xFF55402A),
    outline = Leaf.Rule,
    outlineVariant = Leaf.GoldSoft,
    error = Color(0xFFB3261E),
    onError = Color.White,
)

private val LampScheme = darkColorScheme(
    primary = Leaf.LampGold,
    onPrimary = Color(0xFF2B1D12),
    primaryContainer = Color(0xFF3A2817),
    onPrimaryContainer = Color(0xFFF0DFBC),
    secondary = Leaf.LampMaroonText,
    onSecondary = Color(0xFF2B1D12),
    secondaryContainer = Color(0xFF3A2817),
    onSecondaryContainer = Color(0xFFF0DFBC),
    background = Leaf.BgLamp,
    onBackground = Color(0xFFE9DCC0),
    surface = Leaf.LampLeaf,
    onSurface = Color(0xFFEFDFC2),
    surfaceVariant = Color(0xFF3A2817),
    onSurfaceVariant = Color(0xFFDCC69E),
    outline = Color(0xFF8A6A33),
    outlineVariant = Color(0xFF6B5226),
    error = Color(0xFFFFB4A8),
    onError = Color(0xFF690005),
)

private val BookTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = 0.5.sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 36.sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 30.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 21.sp, lineHeight = 27.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 23.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Serif, fontSize = 18.sp, lineHeight = 28.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 16.sp, lineHeight = 25.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.Serif, fontSize = 14.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, letterSpacing = 0.4.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.Serif, fontSize = 13.sp, letterSpacing = 0.8.sp),
)

@Composable
fun MahabharataTheme(choice: ThemeChoice, content: @Composable () -> Unit) {
    val dark = when (choice) {
        ThemeChoice.PARCHMENT -> false
        ThemeChoice.LAMP -> true
        ThemeChoice.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (dark) LampScheme else ParchmentScheme,
        typography = BookTypography,
        content = content,
    )
}

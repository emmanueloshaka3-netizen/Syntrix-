package com.syntrix.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Graphite900 = Color(0xFF0E1114)
val Graphite800 = Color(0xFF161A1F)
val Graphite700 = Color(0xFF1E242B)
val Graphite600 = Color(0xFF2C343D)
val Teal = Color(0xFF2DD4BF)
val Cyan = Color(0xFF22D3EE)
val TextPrimary = Color(0xFFE6EDF3)
val TextSecondary = Color(0xFF9AA7B4)
val ErrorRed = Color(0xFFF87171)

private val SyntrixColors = darkColorScheme(
    primary = Teal,
    onPrimary = Color(0xFF062A25),
    secondary = Cyan,
    onSecondary = Color(0xFF042A31),
    tertiary = Cyan,
    background = Graphite900,
    onBackground = TextPrimary,
    surface = Graphite800,
    onSurface = TextPrimary,
    surfaceVariant = Graphite700,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = Graphite800,
    surfaceContainerHigh = Graphite700,
    outline = Graphite600,
    outlineVariant = Graphite600,
    error = ErrorRed,
    onError = Color(0xFF3B0A0A),
)

private val SyntrixTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 32.sp, letterSpacing = 6.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 22.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Medium,
        fontSize = 11.sp, letterSpacing = 1.2.sp,
    ),
)

@Composable
fun SyntrixTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = SyntrixColors, typography = SyntrixTypography, content = content)
}

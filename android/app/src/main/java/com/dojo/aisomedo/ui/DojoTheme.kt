package com.dojo.aisomedo.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.dojo.aisomedo.R

// Mirrors the design tokens in web/src/styles.css so both clients look the same; keep them in sync.
private val Light = lightColorScheme(
    primary = Color(0xFF2563EB), onPrimary = Color.White,
    primaryContainer = Color(0xFFEFF5FF), onPrimaryContainer = Color(0xFF1D4ED8),
    secondary = Color(0xFF61718B), onSecondary = Color.White,
    secondaryContainer = Color(0xFFEFF5FF), onSecondaryContainer = Color(0xFF2563EB),
    tertiary = Color(0xFF008568), onTertiary = Color.White,
    background = Color(0xFFF7F9FC), onBackground = Color(0xFF0D1B31),
    surface = Color(0xFFFFFFFF), onSurface = Color(0xFF0D1B31),
    surfaceVariant = Color(0xFFF0F4F9), onSurfaceVariant = Color(0xFF61718B),
    surfaceTint = Color(0xFFFFFFFF),
    surfaceContainerLowest = Color(0xFFFFFFFF), surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFFFFF), surfaceContainerHigh = Color(0xFFFFFFFF),
    surfaceContainerHighest = Color(0xFFF0F4F9),
    // Web draws borders with --line; inputs/buttons keep --muted so their outline stays above 3:1 contrast.
    outline = Color(0xFF61718B), outlineVariant = Color(0xFFDCE4EF),
    error = Color(0xFFC52D43), onError = Color.White,
    errorContainer = Color(0xFFFFF1F2), onErrorContainer = Color(0xFFC52D43),
)
private val Dark = darkColorScheme(
    primary = Color(0xFF5195FF), onPrimary = Color(0xFF080D15),
    primaryContainer = Color(0xFF172B4B), onPrimaryContainer = Color(0xFF78ADFF),
    secondary = Color(0xFF93A6C2), onSecondary = Color(0xFF080D15),
    secondaryContainer = Color(0xFF172B4B), onSecondaryContainer = Color(0xFF5195FF),
    tertiary = Color(0xFF00C997), onTertiary = Color(0xFF080D15),
    background = Color(0xFF080D15), onBackground = Color(0xFFF1F5FC),
    surface = Color(0xFF101827), onSurface = Color(0xFFF1F5FC),
    surfaceVariant = Color(0xFF172234), onSurfaceVariant = Color(0xFF93A6C2),
    surfaceTint = Color(0xFF101827),
    surfaceContainerLowest = Color(0xFF080D15), surfaceContainerLow = Color(0xFF101827),
    surfaceContainer = Color(0xFF101827), surfaceContainerHigh = Color(0xFF101827),
    surfaceContainerHighest = Color(0xFF172234),
    outline = Color(0xFF93A6C2), outlineVariant = Color(0xFF223047),
    error = Color(0xFFFF7788), onError = Color(0xFF080D15),
    errorContainer = Color(0xFF321E2A), onErrorContainer = Color(0xFFFF7788),
)

@OptIn(ExperimentalTextApi::class)
private fun manrope(weight: Int) = Font(R.font.manrope, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))
private val Manrope = FontFamily(listOf(400, 500, 600, 700, 800).map(::manrope))

private val Type = Typography().run {
    fun TextStyle.m(weight: Int? = null, spacing: Double? = null) = copy(fontFamily = Manrope,
        fontWeight = weight?.let(::FontWeight) ?: fontWeight, letterSpacing = spacing?.em ?: letterSpacing)
    Typography(
        displayLarge = displayLarge.m(800, -0.04), displayMedium = displayMedium.m(800, -0.04), displaySmall = displaySmall.m(800, -0.04),
        headlineLarge = headlineLarge.m(800, -0.04), headlineMedium = headlineMedium.m(800, -0.04), headlineSmall = headlineSmall.m(800, -0.04),
        titleLarge = titleLarge.m(700, -0.02), titleMedium = titleMedium.m(700), titleSmall = titleSmall.m(700),
        bodyLarge = bodyLarge.m(), bodyMedium = bodyMedium.m(), bodySmall = bodySmall.m(),
        labelLarge = labelLarge.m(600), labelMedium = labelMedium.m(600), labelSmall = labelSmall.m(600),
    )
}

private val DojoShapes = Shapes(extraSmall = RoundedCornerShape(4.dp), small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp), large = RoundedCornerShape(12.dp), extraLarge = RoundedCornerShape(16.dp))

@Composable fun DojoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) Dark else Light, typography = Type, shapes = DojoShapes, content = content)
}

package com.example.focus

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AppTypography

private val RitimColors = darkColorScheme(
    primary = Color(0xFF8DE6C1),
    onPrimary = Color(0xFF102A26),
    primaryContainer = Color(0xFF21473F),
    onPrimaryContainer = Color(0xFFD8FFF0),
    secondary = Color(0xFFFFC97A),
    onSecondary = Color(0xFF342411),
    secondaryContainer = Color(0xFF4B3820),
    onSecondaryContainer = Color(0xFFFFE7BE),
    tertiary = Color(0xFFB7B5FF),
    onTertiary = Color(0xFF211D46),
    background = Color(0xFF101827),
    onBackground = Color(0xFFF4F7FB),
    surface = Color(0xFF182437),
    onSurface = Color(0xFFF4F7FB),
    surfaceVariant = Color(0xFF223149),
    onSurfaceVariant = Color(0xFFB8C5D9),
    surfaceContainerHigh = Color(0xFF2A3A52),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF601410),
    outline = Color(0xFF71819A),
    outlineVariant = Color(0xFF3B4B63),
)

private val RitimShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun RitimTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = RitimColors,
        typography = AppTypography,
        shapes = RitimShapes,
        content = content,
    )
}

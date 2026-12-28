package com.example.study.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val StudyPurple = Color(0xFF6C5CE7)
val StudyPurpleDark = Color(0xFF4834B8)
val StudyLavender = Color(0xFFEEE9FF)
val StudyLavenderDeep = Color(0xFFDCD3FF)
val StudyBackground = Color(0xFFF8F7FF)
val StudySurface = Color(0xFFFFFFFF)
val StudyInk = Color(0xFF292844)
val StudyMuted = Color(0xFF77738E)
val StudyYellow = Color(0xFFFFC95C)
val StudyYellowLight = Color(0xFFFFF2C9)
val StudyMint = Color(0xFF55C9A5)
val StudyMintLight = Color(0xFFDDF8EE)
val StudyCoral = Color(0xFFFF8B80)
val StudyCoralLight = Color(0xFFFFE5E1)
val StudyBlue = Color(0xFF62A8FF)
val StudyBlueLight = Color(0xFFE1F0FF)

private val StudyColorScheme = lightColorScheme(
    primary = StudyPurple,
    onPrimary = Color.White,
    primaryContainer = StudyLavender,
    onPrimaryContainer = StudyPurpleDark,
    secondary = StudyMint,
    onSecondary = StudyInk,
    secondaryContainer = StudyMintLight,
    onSecondaryContainer = StudyInk,
    tertiary = StudyYellow,
    onTertiary = StudyInk,
    background = StudyBackground,
    onBackground = StudyInk,
    surface = StudySurface,
    onSurface = StudyInk,
    surfaceVariant = StudyLavender,
    onSurfaceVariant = StudyMuted,
    error = StudyCoral,
    onError = StudyInk,
)

private val StudyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun StudyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudyColorScheme,
        typography = Typography(),
        shapes = StudyShapes,
        content = content,
    )
}

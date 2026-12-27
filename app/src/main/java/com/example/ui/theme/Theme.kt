package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val KaymakDarkColorScheme = darkColorScheme(
    primary = KaymakGold,
    onPrimary = KaymakObsidian,
    primaryContainer = KaymakGoldContainer,
    onPrimaryContainer = KaymakGoldBright,
    secondary = AcidCyan,
    onSecondary = KaymakObsidian,
    secondaryContainer = AcidCobalt,
    onSecondaryContainer = KaymakIvory,
    tertiary = KaymakAmber,
    onTertiary = KaymakObsidian,
    background = KaymakObsidian,
    onBackground = KaymakIvory,
    surface = KaymakEspresso,
    onSurface = KaymakIvory,
    surfaceVariant = KaymakBronzeSurface,
    onSurfaceVariant = KaymakMutedText,
    surfaceContainerHigh = KaymakSurfaceHigh,
    error = AlertCrimson,
    onError = KaymakIvory,
    outline = KaymakAmber.copy(alpha = 0.45f),
    outlineVariant = KaymakIvory.copy(alpha = 0.14f),
)

private val KaymakShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(20.dp),
)

@Composable
fun KaymakTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KaymakDarkColorScheme,
        typography = AppTypography,
        shapes = KaymakShapes,
        content = content,
    )
}

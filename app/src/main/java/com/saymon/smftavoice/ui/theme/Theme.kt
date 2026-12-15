package com.saymon.smftavoice.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SmftaDarkColorScheme = darkColorScheme(
    primary = SmftaTerracotta,
    onPrimary = SmftaBgDark,
    primaryContainer = SmftaTerracottaDeep,
    onPrimaryContainer = SmftaCream,
    secondary = SmftaAmber,
    onSecondary = SmftaBgDark,
    secondaryContainer = SmftaSurfaceElevated,
    onSecondaryContainer = SmftaCream,
    tertiary = SmftaSuccess,
    onTertiary = SmftaBgDark,
    background = SmftaBgDark,
    onBackground = SmftaCream,
    surface = SmftaSurfaceDark,
    onSurface = SmftaCream,
    surfaceVariant = SmftaSurfaceElevated,
    onSurfaceVariant = SmftaMutedText,
    outline = SmftaBorderSubtle,
    error = SmftaDanger,
    onError = SmftaBgDark
)

private val SmftaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun SmftaVoiceTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SmftaDarkColorScheme,
        typography = SmftaTypography,
        shapes = SmftaShapes,
        content = content
    )
}

package com.example.yurag.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.yurag.core.Comfort

private val Colors = darkColorScheme(
    primary = Color(0xFF7CC5CA),
    onPrimary = Color(0xFF00363B),
    primaryContainer = Color(0xFF0F7C86),
    onPrimaryContainer = Color.White,
    secondaryContainer = Color(0xFF1F3236),
    onSecondaryContainer = Color(0xFFD5E9EB),
    background = Color(0xFF0B1214),
    onBackground = Color(0xFFE3EDEE),
    surface = Color(0xFF0B1214),
    onSurface = Color(0xFFE3EDEE),
    onSurfaceVariant = Color(0xFFA3B5B8),
    outline = Color(0xFF6F8386),
)

val Comfort.color: Color
    get() = when (this) {
        Comfort.SMOOTH -> Color(0xFF4CD07D)
        Comfort.CAUTION -> Color(0xFFFFCF33)
        Comfort.STRONG -> Color(0xFFFF5A52)
    }

@Composable
fun YuraGTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = Colors, content = content)

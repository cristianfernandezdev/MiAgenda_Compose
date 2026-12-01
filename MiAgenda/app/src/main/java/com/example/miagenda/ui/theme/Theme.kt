package com.example.miagenda.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Colores reutilizados de res/values/colors.xml para mantener coherencia visual en la migracion.
private val LightColors = lightColorScheme(
    primary = Color(0xFF245A4A),
    onPrimary = Color.White,
    secondary = Color(0xFF896600),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8EBE3),
    onSecondaryContainer = Color(0xFF182E27),
    background = Color(0xFFF4F6F2),
    onBackground = Color(0xFF182E27),
    surface = Color.White,
    onSurface = Color(0xFF182E27),
    surfaceVariant = Color(0xFFE7ECE6),
    onSurfaceVariant = Color(0xFF50635B),
    outline = Color(0xFFDCE4DD),
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF7FD4B8),
    onPrimary = Color(0xFF0A2E23),
    secondary = Color(0xFFE5C158),
    onSecondary = Color(0xFF2D2100),
    secondaryContainer = Color(0xFF244A3D),
    onSecondaryContainer = Color(0xFFE8EFEA),
    background = Color(0xFF101815),
    onBackground = Color(0xFFE8EFEA),
    surface = Color(0xFF16201C),
    onSurface = Color(0xFFE8EFEA),
    surfaceVariant = Color(0xFF24332D),
    onSurfaceVariant = Color(0xFFB5C4BC),
    outline = Color(0xFF364941),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410)
)

@Composable
fun MiAgendaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}

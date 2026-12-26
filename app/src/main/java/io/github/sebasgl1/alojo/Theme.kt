package io.github.sebasgl1.alojo

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

/** Colores de aviso de tienda pintado a mano: amarillo de fondo, tinta azul y rojo para lo importante. */
val Yellow = Color(0xFFFFCB1F)
val Ink = Color(0xFF141D57)
val InkSoft = Color(0xFF414873)
val Red = Color(0xFFD92B26)
val Paper = Color(0xFFFFFFFF)
val Shade = Color(0xFFF2B705)

/** Un color por jugador (hasta 10); todos se leen con letra blanca. */
val PlayerColors = listOf(
    Color(0xFF1F4FD8), Color(0xFFC2187A), Color(0xFF0B7A50), Color(0xFF8A2BC2), Color(0xFFB8500A),
    Color(0xFF0B7189), Color(0xFF5B4636), Color(0xFF55700A), Color(0xFF3E4A59), Color(0xFFA8324A),
)

private val Scheme = lightColorScheme(
    primary = Ink, onPrimary = Paper,
    secondaryContainer = Shade, onSecondaryContainer = Ink,
    background = Yellow, onBackground = Ink,
    surface = Paper, onSurface = Ink,
    surfaceVariant = Color(0xFFE9EAF3), onSurfaceVariant = InkSoft,
    surfaceContainerHigh = Paper, surfaceContainerHighest = Color(0xFFE9EAF3),
    error = Red, onError = Paper, outline = Ink,
)

@Composable
fun AlOjoTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = Yellow, contentColor = Ink, content = content)
    }
}

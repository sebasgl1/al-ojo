package io.github.sebasgl1.alojo

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily

/** De día, de noche o lo que diga el celular. */
enum class LookMode { AUTO, DIA, NOCHE }

object Look { var night by mutableStateOf(false) }

private fun c(day: Long, night: Long) = Color(if (Look.night) night else day)

// Aviso de tienda pintado a mano: amarillo de fondo, tinta azul y rojo para lo importante.
// De noche se invierte: fondo azul oscuro y letra amarilla.
val Yellow get() = c(0xFFFFCB1F, 0xFF0D1130)
val Ink get() = c(0xFF141D57, 0xFFFFD449)
val InkSoft get() = c(0xFF414873, 0xFFC5C8E0)
val Red get() = c(0xFFD92B26, 0xFFFF6659)
val Paper get() = c(0xFFFFFFFF, 0xFF1A2050)
val Shade get() = c(0xFFF2B705, 0xFF2A3270)
/** Lo que va encima de un fondo de tinta o de rojo. */
val OnInk get() = c(0xFFFFFFFF, 0xFF0D1130)

val White = Color(0xFFFFFFFF)
val DeepInk = Color(0xFF141D57)

/** Lilita One (licencia OFL, en la carpeta licencias): títulos, preguntas y números. */
val Display = FontFamily(Font(R.font.lilita_one))

/** Un color por jugador (hasta 10); todos se leen con letra blanca. */
val PlayerColors = listOf(
    Color(0xFF1F4FD8), Color(0xFFC2187A), Color(0xFF0B7A50), Color(0xFF8A2BC2), Color(0xFFB8500A),
    Color(0xFF0B7189), Color(0xFF5B4636), Color(0xFF55700A), Color(0xFF3E4A59), Color(0xFFA8324A),
)

@Composable
fun AlOjoTheme(mode: LookMode, content: @Composable () -> Unit) {
    val night = when (mode) { LookMode.AUTO -> isSystemInDarkTheme(); LookMode.DIA -> false; LookMode.NOCHE -> true }
    if (Look.night != night) Look.night = night
    val scheme = lightColorScheme(
        primary = Ink, onPrimary = OnInk,
        secondaryContainer = Shade, onSecondaryContainer = Ink,
        background = Yellow, onBackground = Ink,
        surface = Paper, onSurface = Ink,
        surfaceVariant = Shade, onSurfaceVariant = InkSoft,
        surfaceContainerHigh = Paper, surfaceContainerHighest = Shade,
        error = Red, onError = OnInk, outline = Ink,
    )
    MaterialTheme(colorScheme = scheme) {
        Surface(modifier = Modifier.fillMaxSize(), color = Yellow, contentColor = Ink, content = content)
    }
}

package io.github.sebasgl1.alojo

import android.app.Activity
import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : ComponentActivity() {
    private lateinit var game: Game
    private lateinit var fx: SoundFx

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.light(AColor.TRANSPARENT, AColor.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        game = Game(applicationContext)
        fx = SoundFx(applicationContext)
        setContent { AlOjoTheme(game.look) { App(game, fx) } }
    }

    override fun onStop() {
        super.onStop()
        game.saveState()
    }

    override fun onDestroy() {
        super.onDestroy()
        fx.release()
    }
}

val LocalFx = staticCompositionLocalOf<SoundFx?> { null }

@OptIn(ExperimentalLayoutApi::class)
private val stableInsets: WindowInsets
    @Composable get() = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout).union(WindowInsets.ime)

/** Durante la partida oculta los botones de Android y mantiene la pantalla encendida. */
@Composable
private fun GameMode(active: Boolean) {
    val view = LocalView.current
    LaunchedEffect(active) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val bars = WindowCompat.getInsetsController(window, view)
        if (active) {
            bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars.hide(WindowInsetsCompat.Type.systemBars())
        } else bars.show(WindowInsetsCompat.Type.systemBars())
        view.keepScreenOn = active
    }
    // Íconos de la barra de Android oscuros sobre el amarillo y claros en modo noche
    val night = Look.night
    LaunchedEffect(night) {
        val window = (view.context as? Activity)?.window ?: return@LaunchedEffect
        val bars = WindowCompat.getInsetsController(window, view)
        bars.isAppearanceLightStatusBars = !night
        bars.isAppearanceLightNavigationBars = !night
    }
}

@Composable
fun App(game: Game, fx: SoundFx) {
    var askQuit by remember { mutableStateOf(false) }
    val s = game.screen
    GameMode(active = s.playing)
    LaunchedEffect(game.sound) { fx.enabled = game.sound }

    BackHandler(enabled = s != Screen.HOME) {
        when {
            s == Screen.END -> game.quit()
            s.playing -> askQuit = true
            else -> { if (s == Screen.SETUP) game.saveConfig(); game.screen = Screen.HOME }
        }
    }

    CompositionLocalProvider(LocalFx provides fx) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(stableInsets)) {
            AnimatedContent(targetState = s, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "pantalla") { screen ->
                when (screen) {
                    Screen.HOME -> HomeScreen(game)
                    Screen.HOWTO -> HowToScreen(game)
                    Screen.SETUP -> SetupScreen(game)
                    Screen.QUESTION -> QuestionScreen(game)
                    Screen.PASS -> PassScreen(game)
                    Screen.ANSWER -> key(game.turn) { AnswerScreen(game) }
                    Screen.REVEAL -> RevealScreen(game)
                    Screen.END -> EndScreen(game)
                }
            }
        }
    }

    if (askQuit) AlertDialog(
        onDismissRequest = { askQuit = false },
        title = { Text("¿Salir de la partida?") },
        text = { Text("Pueden guardarla y seguir después desde el inicio, o abandonarla y perder los puntos.") },
        confirmButton = { TextButton(onClick = { askQuit = false }, modifier = Modifier.testTag("seguir")) { Text("Seguir jugando") } },
        dismissButton = {
            TextButton(onClick = { askQuit = false; game.quit() }, modifier = Modifier.testTag("salir")) { Text("Abandonar", color = Red) }
            TextButton(onClick = { askQuit = false; game.pause() }, modifier = Modifier.testTag("guardar-salir")) { Text("Guardar y salir") }
        },
    )
}

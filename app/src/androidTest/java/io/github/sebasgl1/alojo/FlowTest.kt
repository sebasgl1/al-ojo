package io.github.sebasgl1.alojo

import android.content.Context
import android.graphics.Bitmap
import android.util.Base64
import android.util.Log
import android.view.KeyEvent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream

/** Juega partidas completas pasando el celular. */
@RunWith(AndroidJUnit4::class)
class FlowTest {
    @get:Rule val rule = createEmptyComposeRule()

    @Before fun setUp() {
        InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences("alojo", Context.MODE_PRIVATE).edit().clear().putBoolean("sound", false).commit()
    }

    private fun wait(tag: String) = rule.waitUntil(8000) { rule.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isNotEmpty() }

    private fun tap(tag: String) {
        wait(tag)
        runCatching { rule.onNodeWithTag(tag).performScrollTo() }
        rule.onNodeWithTag(tag).performClick()
        rule.waitForIdle()
    }

    /** Deja una foto de la pantalla en el registro (etiqueta FOTO), para revisar el diseño sin guardar archivos. */
    private fun photo(name: String) {
        rule.waitForIdle()
        Thread.sleep(400)
        val full = InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot() ?: return
        val small = Bitmap.createScaledBitmap(full.copy(Bitmap.Config.ARGB_8888, false), 400, 400 * full.height / full.width, true)
        val out = ByteArrayOutputStream()
        small.compress(Bitmap.CompressFormat.JPEG, 70, out)
        Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP).chunked(3000).forEachIndexed { i, c -> Log.i("FOTO", "$name|$i|$c") }
    }

    private fun play(mode: Mode) {
        val parche = mode == Mode.PARCHE
        val m = mode.name.lowercase()
        ActivityScenario.launch(MainActivity::class.java).use {
            wait("play"); if (mode == Mode.DATOS) photo("01-inicio")
            tap("play")
            listOf("Ana", "Luis", "Andrés").forEach { n ->
                wait("nombre")
                rule.onNodeWithTag("nombre").performTextInput(n)
                if (n != "Andrés") tap("agregar")   // el último queda escrito sin agregar: "Empezar" lo incluye
            }
            tap("subir-1")
            if (parche) {
                tap("modo-PARCHE")
                photo("02-jugadores")
                runCatching { rule.onNodeWithTag("propia").performScrollTo() }
                rule.onNodeWithTag("propia").performTextInput("has llegado tarde a un paseo del grupo")
                tap("agregar-propia")
                wait("solo-propias")
            } else if (mode != Mode.DATOS) {
                tap("modo-$mode")
                photo("02-modos")
                tap(if (mode == Mode.GENERO) "picante-solo" else "picante"); tap("cats-amor")
            } else {
                tap("pantalla-NOCHE")
                photo("00-noche")
                Log.i("FOTO", "NOCHE tras el toque: ${Look.night}")
                tap("cats-ninguna"); tap("cat-Baño"); tap("cat-Comida")
                photo("02-categorias")
                tap("cats-todas")
            }
            tap("preguntas-5")
            photo("02-ajustes-$m")
            tap("start")
            repeat(5) { round ->
                wait("listos")
                if (round == 0) { photo("03-pregunta-$m"); tap("cambiar") }
                if (round == 1) {   // guardar, salir y volver
                    InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
                    wait("guardar-salir"); photo("03-salir-$m")
                    tap("guardar-salir"); tap("resume"); wait("listos")
                }
                tap("listos")
                repeat(3) { i ->
                    wait("soy"); if (round == 0 && i == 0) photo("03-pasar-$m")
                    tap("soy")
                    if (mode.asksYes) tap(if (i == 0) "no" else "si")
                    if (mode == Mode.MASMENOS) {
                        tap(if (i == 0) "menos-de" else "mas-de")
                        if (i == 2) tap("riesgo")
                    } else {
                    wait("regla")
                    runCatching { rule.onNodeWithTag("regla").performScrollTo() }
                    rule.onNodeWithTag("regla").performTouchInput { down(Offset(width * (0.3f + 0.2f * i), centerY)); up() }
                    tap("mas")
                    }
                    if (round == 0 && i == 0) photo("04-respuesta-$m")
                    tap("guardar")
                }
                wait("real")
                rule.waitUntil(15000) { rule.onAllNodes(hasTestTag("siguiente") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
                if (round == 0 || round == 4) photo("05-resultado-$m-$round")
                tap("siguiente")
            }
            wait("ganador"); photo("06-final-$m")
            runCatching { rule.onAllNodes(hasTestTag("premio")).onLast().performScrollTo(); photo("07-premios-$m") }
            tap("otra-vez")
            wait("listos")
        }
    }

    @Test fun datosHastaElFinal() = play(Mode.DATOS)
    @Test fun parcheHastaElFinal() = play(Mode.PARCHE)
    @Test fun comboHastaElFinal() = play(Mode.COMBO)
    @Test fun generoHastaElFinal() = play(Mode.GENERO)
    @Test fun masMenosHastaElFinal() = play(Mode.MASMENOS)
}

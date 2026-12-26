package io.github.sebasgl1.alojo

import android.content.Context
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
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

    private fun play(parche: Boolean) {
        ActivityScenario.launch(MainActivity::class.java).use {
            tap("play")
            listOf("Ana", "Luis", "Inés").forEach { n ->
                wait("nombre")
                rule.onNodeWithTag("nombre").performTextInput(n)
                tap("agregar")
            }
            if (parche) tap("modo-parche") else tap("pantalla-NOCHE")
            tap("preguntas-5")
            tap("start")
            repeat(5) {
                repeat(3) { i ->
                    tap("soy")
                    if (parche) tap(if (i == 0) "no" else "si")
                    wait("regla")
                    runCatching { rule.onNodeWithTag("regla").performScrollTo() }
                    rule.onNodeWithTag("regla").performTouchInput { down(center); up() }
                    tap("mas")
                    tap("guardar")
                }
                wait("real")
                rule.waitUntil(15000) { rule.onAllNodes(hasTestTag("siguiente") and isEnabled()).fetchSemanticsNodes().isNotEmpty() }
                tap("siguiente")
            }
            wait("ganador")
            tap("otra-vez")
            wait("soy")
        }
    }

    @Test fun datosHastaElFinal() = play(false)
    @Test fun parcheHastaElFinal() = play(true)
}

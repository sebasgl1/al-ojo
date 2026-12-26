package io.github.sebasgl1.alojo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.roundToInt
import kotlin.random.Random

class RulesTest {
    private fun asset(n: String) = File("src/main/assets/$n").readText()
    private val datos = Bank.datos(asset("preguntas.json"))
    private val parche = Bank.parche(asset("parche.json"))
    private val three = listOf("Ana", "Luis", "Inés")

    @Test fun puntaje() {
        assertEquals(listOf(100 - 15 * 3 + 25, 0), Scoring.points(listOf(40, 100), 55, 3, false))
        assertEquals(listOf(150, 55), Scoring.points(listOf(55, 40), 55, 3, false))
        assertEquals(listOf(190, 190), Scoring.points(listOf(45, 65), 55, 3, true))   // empatan y vale doble
        assertEquals(listOf(75, 50, 150), Scoring.points(listOf(1, 0, 2), 2, 25, false))   // nuestro parche
        val siempre50 = datos.map { Scoring.points(listOf(50, 0), it.percent.roundToInt(), 3, false)[0] }
        assertTrue(siempre50.average() < 70)
    }

    @Test fun fichas() {
        assertEquals(listOf("A", "L", "I"), badgeLabels(listOf("Ana", "Luis", "Inés")))
        assertEquals(listOf("An", "Ad", "Aa", "L"), badgeLabels(listOf("Ana", "Andrés", "Ana Lu", "Luis")))
        val muchos = List(10) { "Aa" + "a".repeat(it) }
        assertEquals(10, badgeLabels(muchos).toSet().size)
    }

    @Test fun mezclaPareja() {
        repeat(30) { seed ->
            val o = Options(three, 10)
            val a = Match.pick(datos, o, emptyMap(), Random(seed))
            assertEquals(5, a.count { it.scope == Bank.CO })
            assertTrue(a.groupingBy { it.cat }.eachCount().values.max() <= 2)
            assertTrue(a.zipWithNext().none { (x, y) -> x.cat == y.cat })
        }
    }

    @Test fun partidaDeDatos() {
        val o = Options(three, 5)
        val m = Match(o, Match.pick(datos, o, emptyMap(), Random(1)))
        val starts = mutableListOf<Int>()
        while (!m.over) {
            starts += m.player
            assertNull(m.submit(10)); assertNull(m.submit(50))
            val r = m.submit(90)!!
            assertEquals(m.over, r.double)
        }
        assertEquals(listOf(0, 1, 2, 0, 1), starts)
        assertEquals(5, m.history.size)
        assertEquals(m.history.sumOf { it.points.sum() }, m.standings().sumOf { it.points })
        assertEquals(1, m.standings().first().rank)
    }

    @Test fun partidaDelParche() {
        val o = Options(three, 5, Mode.PARCHE)
        val m = Match(o, Match.pick(parche, o, emptyMap()))
        m.submit(2, true); m.submit(1, false)
        val r = m.submit(3, true)!!
        assertEquals(2, r.real)
        assertEquals(3, r.max)
        assertTrue(r.exact(0))
        assertTrue(!Round(r.question, 2, 3, listOf(3, 3, 3), listOf(75, 75, 75), false).allFar)   // fallar por uno no es "ni cerca"
        assertTrue(m.questions.none { it.spicy })
    }

    @Test fun escogeSinRepetir() {
        val o = Options(three, 10)
        val a = Match.pick(datos, o, emptyMap())
        assertEquals(10, a.map { it.id }.toSet().size)
        val seen = a.associate { it.id to 1L }
        assertTrue(Match.pick(datos, o, seen).none { it.id in seen })
        val soloCo = o.copy(scopesOff = setOf(Bank.MUNDO), catsOff = setOf("Tecnología"))
        assertTrue(Match.pick(datos, soloCo, emptyMap()).all { it.scope == Bank.CO && it.cat != "Tecnología" })
        // Si todas ya salieron, vuelven primero las más viejas
        val amor = o.copy(catsOff = datos.map { it.cat }.toSet() - "Mentiras")
        assertEquals(datos.count { it.cat == "Mentiras" }, Match.pick(datos, amor, datos.associate { it.id to 5L }).size)
    }

    @Test fun bancosCompletos() {
        assertTrue(datos.size >= 170 && parche.size >= 60)
        assertEquals(datos.size + parche.size, (datos + parche).map { it.id }.toSet().size)
        assertEquals(datos.size, datos.map { it.text }.toSet().size)
        datos.forEach { assertTrue(it.id, it.percent in 1.0..99.0 && it.source!!.url.startsWith("https://") && it.text.endsWith("?") && it.cat in Bank.cats) }
    }
}

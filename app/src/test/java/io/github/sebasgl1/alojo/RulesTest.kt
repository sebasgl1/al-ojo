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
    private val genero = Bank.genero(asset("preguntas.json"))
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

    @Test fun parecidasNoSalenJuntas() {
        repeat(200) { seed ->
            val a = Match.pick(datos, Options(three, 10), emptyMap(), Random(seed)).map { it.group }.filter { it.isNotEmpty() }
            assertEquals(a.size, a.toSet().size)
        }
    }

    @Test fun cambiarPregunta() {
        val o = Options(three, 5)
        repeat(50) { seed ->
            val m = Match(o, Match.pick(datos, o, emptyMap(), Random(seed)))
            val q = Match.replacement(datos, m, emptyMap(), Random(seed))!!
            assertTrue(q.scope == m.question.scope && m.questions.none { it.id == q.id })
            assertTrue(m.skip(q))
            assertEquals(q, m.question)
            assertEquals(5, m.questions.size)
            assertTrue(!m.skip(q))   // solo una vez
        }
        val m = Match(o, Match.pick(datos, o, emptyMap()))
        m.submit(10)
        assertTrue(!m.skip(datos.first()))   // ya respondieron
    }

    @Test fun preguntasPropias() {
        val q = Question.own("  has   llegado tarde? ")
        assertEquals("¿Has llegado tarde?", q.text)
        assertEquals(q, Question.ownFromId(q.id))
        assertNull(Question.ownFromId("co01"))
        val o = Options(three, 5, Mode.PARCHE, onlyOwn = true)
        assertEquals(listOf(q), Match.pick(listOf(q) + parche, o, emptyMap()))
        assertTrue(q in Match.pick(listOf(q) + parche, o.copy(onlyOwn = false), emptyMap()))   // las propias entran a la mezcla
    }

    @Test fun premios() {
        val o = Options(three, 5)
        val m = Match(o, Match.pick(datos, o, emptyMap(), Random(3)))
        while (!m.over) {
            val real = m.question.percent.roundToInt()
            repeat(3) { m.submit(when (m.player) { 0 -> real; 1 -> minOf(100, real + 20); else -> maxOf(0, real - 20) }) }
        }
        assertEquals(listOf(listOf(0), listOf(1), listOf(2)), m.awards().map { it.players })
        val igual = Match(o, m.questions)
        while (!igual.over) igual.submit(40)
        assertTrue(igual.awards().isEmpty())   // si todos empatan no hay premio
    }

    @Test fun ellosOEllas() {
        assertEquals(listOf(100 - 5 * 5 + 25, 0, 150), Scoring.gapPoints(listOf(60, 40, 65), 65, false).let { listOf(it[0] + 25, it[1], it[2]) })
        assertEquals(listOf(0, 0), Scoring.gapPoints(listOf(50, 30), 65, false))   // nadie le atinó a quiénes
        assertEquals("Ellas, +12 puntos", Gap.text(62)); assertEquals("Ellos, +1 punto", Gap.text(49))
        assertEquals("Ellas, +12 puntos", Gap.text(Gap.of(genero.first { "misa" in it.text }))); assertEquals("Igual", Gap.text(50))
        genero.forEach { assertTrue(it.id, it.men in 1.0..99.0 && it.women in 1.0..99.0 && Gap.of(it) != Gap.EVEN && it.cat in Bank.cats) }
        // El real es "Ellos, +8": Ana dijo "Ellas, +1" y quedó más cerca en número, pero el bono y el título son de Luis
        val g = listOf(28, 51, 74)
        val r = Round(genero[0], 42, 100, g, Scoring.gapPoints(g, 42, false), false, Mode.GENERO)
        assertEquals(listOf(55, 0, 0), r.points); assertEquals(listOf(0), g.indices.filter { r.closest(it) }); assertEquals(0, r.byDistance[0])
        val none = Round(genero[0], 42, 100, listOf(51, 60), listOf(0, 0), false, Mode.GENERO)
        assertTrue(!none.closest(0) && !none.closest(1))
        val o = Options(three, 10, Mode.GENERO)
        val m = Match(o, Match.pick(genero, o, emptyMap()))
        while (!m.over) m.submit(70)
        assertEquals(10, m.history.size)
        assertTrue(m.awards().isEmpty())
    }

    @Test fun masOMenos() {
        assertEquals(listOf(0, 100, -150, 200), Scoring.betPoints(listOf(0, 1, 2, 3), Bet.MAS, false))
        assertEquals(listOf(200, 0, 400, -300), Scoring.betPoints(listOf(0, 1, 2, 3), Bet.MENOS, true))
        for (real in 1..99) repeat(40) { val h = Bet.hint(real, Random(it)); assertTrue("$real $h", h in 2..98 && kotlin.math.abs(h - real) in 8..28) }
        val o = Options(three, 5, Mode.MASMENOS)
        val m = Match(o, Match.pick(datos, o, emptyMap()))
        while (!m.over) {
            val h = m.hint
            val mas = m.question.percent.roundToInt() > h
            var r: Round? = null
            repeat(3) { r = m.submit(if (m.player == 0) (if (mas) 3 else 2) else if (mas) 0 else 1) }
            assertEquals(h, r!!.hint)
            assertTrue(r!!.exact(0) && !r!!.exact(1) && r!!.byDistance.first() == 0)
        }
        assertEquals(1200, m.score(0))   // 4 × 200 + 400
        assertEquals(listOf(listOf(0), listOf(0)), m.awards().map { it.players })
    }

    @Test fun elMundoYNosotros() {
        val o = Options(three, 5, Mode.COMBO)
        assertEquals(3, o.minPlayers)
        val bank = datos.filter { it.personal.isNotEmpty() }
        val m = Match(o, Match.pick(bank, o, emptyMap()))
        m.submit(30, true); m.submit(40, false)
        val r = m.submit(50, true)!!
        assertEquals(2, r.yes)
        assertEquals(m.questions[0].percent.roundToInt(), r.real)
        assertTrue(bank.size > 100 && bank.all { it.personal.startsWith("¿") || it.personal.contains("¿") })
    }

    @Test fun filtros() {
        assertTrue(datos.none { it.spicy && Options(three).allows(it) })   // picantes apagadas por defecto
        assertTrue(datos.none { it.gossip && Options(three, gossip = false).allows(it) })
        assertTrue(datos.any { it.gossip && Options(three).allows(it) })
        val amor = Options(three, 10, spicy = true, catsOff = Bank.cats - Bank.love)
        assertTrue(datos.count { amor.allows(it) } >= 90)
        assertTrue(datos.filter { it.gossip }.all { it.text.startsWith("Según") })   // la pregunta dice quién preguntó
    }

    @Test fun soloPicantes() {
        val o = Options(three, 10, spicy = true, onlySpicy = true)
        for (bank in listOf(datos, genero, datos.filter { it.personal.isNotEmpty() })) {
            val a = Match.pick(bank, o, emptyMap())
            assertEquals(10, a.size); assertTrue(a.all { it.spicy })
        }
        val p = o.copy(mode = Mode.PARCHE)
        assertTrue(Match.pick(parche, p, emptyMap()).let { a -> a.size == 10 && a.all { it.spicy } })
        assertTrue(p.allows(Question.own("has llegado tarde")))   // las que escribe el grupo siempre entran
        assertTrue(datos.any { !it.spicy && o.copy(onlySpicy = false).allows(it) })
        assertTrue(datos.none { it.spicy && o.copy(spicy = false).allows(it) })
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
        assertTrue(datos.size >= 250 && parche.size >= 60)
        assertEquals(datos.size + parche.size, (datos + parche).map { it.id }.toSet().size)
        assertEquals(datos.size, datos.map { it.text }.toSet().size)
        datos.forEach { assertTrue(it.id, it.percent in 1.0..99.0 && it.source!!.url.startsWith("https://") && it.text.endsWith("?") && it.cat in Bank.cats) }
    }
}

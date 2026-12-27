package io.github.sebasgl1.alojo

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/** DATOS: porcentajes de encuestas reales. PARCHE: cuántos del grupo dijeron que sí. */
enum class Mode(val title: String) {
    DATOS("Datos reales"),
    /** Adivinan el dato real y además responden la misma pregunta en secreto, para compararse. */
    COMBO("El mundo y nosotros"),
    /** Quiénes dijeron más que sí, hombres o mujeres, y por cuántos puntos. */
    GENERO("¿Ellos o ellas?"),
    /** Sale un porcentaje falso: el real, ¿es mayor o menor? */
    MASMENOS("¿Más o menos?"),
    PARCHE("Nuestro parche");

    /** Los jugadores responden sí o no en secreto. */
    val asksYes get() = this == PARCHE || this == COMBO
}

/** [gossip]: encuesta de una app o en redes, poco confiable. Sale con el sello "Dato chismoso". */
data class Source(val name: String, val country: String, val year: Int, val url: String, val gossip: Boolean = false)

data class Question(
    val id: String,
    val text: String,
    val cat: String,
    /** "co" = Colombia, "mundo" = genérica. Solo en el modo de datos. */
    val scope: String = "",
    /** Porcentaje real tal como lo publica la fuente. */
    val percent: Double = 0.0,
    val source: Source? = null,
    val spicy: Boolean = false,
    /** Preguntas con el mismo grupo se dan pistas entre ellas y no salen en la misma partida. */
    val group: String = "",
    /** La misma pregunta en versión personal, para "El mundo y nosotros". */
    val personal: String = "",
    /** Porcentajes de hombres y mujeres, para "¿Ellos o ellas?". */
    val men: Double = 0.0,
    val women: Double = 0.0,
) {
    val gossip get() = source?.gossip == true
    val own get() = id.startsWith(OWN)

    companion object {
        private const val OWN = "propia:"
        const val MAX_OWN = 140

        /** Pregunta escrita por el grupo. El texto va en el id, así una partida guardada no depende de la lista. */
        fun own(text: String): Question {
            var t = text.trim().replace(Regex("\\s+"), " ").trim('¿', '?', ' ').take(MAX_OWN)
            t = t.replaceFirstChar { it.uppercase() }
            return Question("$OWN¿$t?", "¿$t?", "Propia")
        }

        fun ownFromId(id: String) = if (id.startsWith(OWN)) Question(id, id.removePrefix(OWN), "Propia") else null
    }
}

data class Options(
    val players: List<String> = emptyList(),
    val count: Int = 7,
    val mode: Mode = Mode.DATOS,
    /** Lo que el grupo apagó (así una categoría nueva sale encendida). */
    val catsOff: Set<String> = emptySet(),
    val scopesOff: Set<String> = emptySet(),
    val spicy: Boolean = false,
    /** Jugar solo con picantes (con [spicy] encendido). En "Nuestro parche" también entran las que escribió el grupo. */
    val onlySpicy: Boolean = false,
    /** En "Nuestro parche", jugar solo con las preguntas que escribió el grupo. */
    val onlyOwn: Boolean = false,
    /** Incluir los datos chismosos (encuestas de apps y de redes). */
    val gossip: Boolean = true,
) {
    fun allows(q: Question) = when (mode) {
        Mode.PARCHE -> q.own || (!onlyOwn && heat(q))
        else -> inTone(q) && q.cat !in catsOff
    }

    private fun heat(q: Question) = if (q.spicy) spicy else !(spicy && onlySpicy)

    /** Pasa los filtros de origen, picantes y chismes (sin mirar la categoría). */
    fun inTone(q: Question) = q.scope !in scopesOff && heat(q) && (gossip || !q.gossip)

    /** Donde se responde en secreto hacen falta 3, o se sabría qué dijo el otro. */
    val minPlayers get() = if (mode.asksYes) 3 else 2
    companion object {
        const val MAX_PLAYERS = 10
        val COUNTS = listOf(5, 7, 10)
    }
}

object Scoring {
    const val EXACT = 50
    const val CLOSEST = 25
    /** Lo que resta cada 1 % de diferencia. */
    const val PER_PERCENT = 3
    /** Lo que resta cada persona de diferencia en "Nuestro parche". */
    const val PER_PERSON = 25

    /** Lo que resta cada punto de error en "¿Ellos o ellas?". */
    const val PER_GAP = 5

    /** "¿Ellos o ellas?": igual que con porcentajes, pero quien falla a quiénes son más se queda en 0. */
    fun gapPoints(guesses: List<Int>, real: Int, double: Boolean): List<Int> {
        fun side(v: Int) = v.compareTo(Gap.EVEN)
        val right = guesses.filter { side(it) == side(real) }
        val best = right.minOfOrNull { abs(it - real) }
        return guesses.map { g ->
            val d = abs(g - real)
            if (side(g) != side(real)) 0
            else (maxOf(0, 100 - PER_GAP * d) + if (d == 0) EXACT else if (d == best) CLOSEST else 0) * if (double) 2 else 1
        }
    }

    fun betPoints(guesses: List<Int>, real: Int, double: Boolean): List<Int> = guesses.map { g ->
        val ok = Bet.saysMore(g) == (real == Bet.MAS)
        (if (Bet.risky(g)) (if (ok) Bet.RISK_WIN else Bet.RISK_LOSE) else if (ok) Bet.WIN else 0) * if (double) 2 else 1
    }

    /**
     * Puntos de cada jugador: 100 menos [penalty] por cada unidad de diferencia (nunca menos de 0), más 50 si dio
     * exacto, o más 25 si fue el más cercano sin dar exacto. Los empatados ganan lo mismo. [double] duplica todo.
     * Con 3 puntos por cada 1 % no sirve el truco de responder siempre 50.
     */
    fun points(guesses: List<Int>, real: Int, penalty: Int, double: Boolean): List<Int> {
        val best = guesses.minOf { abs(it - real) }
        return guesses.map { g ->
            val d = abs(g - real)
            val base = maxOf(0, 100 - penalty * d)
            val bonus = if (d == 0) EXACT else if (d == best) CLOSEST else 0
            (base + bonus) * if (double) 2 else 1
        }
    }
}

/** Respuestas de "¿Más o menos?": la jugada vale doble de lado y lado. */
object Bet {
    const val MENOS = 0
    const val MAS = 1
    /** Se suma a la respuesta cuando el jugador se la juega. */
    const val RISK = 2
    const val WIN = 100
    const val RISK_WIN = 200
    const val RISK_LOSE = -150

    fun saysMore(guess: Int) = guess % 2 == 1
    fun risky(guess: Int) = guess >= RISK

    /** Porcentaje falso: a entre 8 y 28 puntos del real, por encima o por debajo. */
    fun hint(real: Int, rnd: Random): Int {
        val d = rnd.nextInt(8, 29)
        val up = rnd.nextBoolean()
        return listOf(if (up) real + d else real - d, if (up) real - d else real + d).firstOrNull { it in 2..98 } ?: 50
    }
}

/** En "¿Ellos o ellas?" la respuesta va de 0 (ellos, 50 puntos más) a 100 (ellas, 50 más); 50 es igual. */
object Gap {
    const val EVEN = 50
    /** Con los porcentajes ya redondeados, para que la resta cuadre con lo que se ve en pantalla. */
    fun of(q: Question) = (q.women.roundToInt() - q.men.roundToInt() + EVEN).coerceIn(0, 100)
    /** "Ellas, +12 puntos": es la resta de los dos porcentajes, no cuántas veces más. */
    fun text(v: Int): String {
        val d = abs(v - EVEN)
        return if (d == 0) "Igual" else (if (v > EVEN) "Ellas" else "Ellos") + ", +$d " + if (d == 1) "punto" else "puntos"
    }
}

data class Round(
    val question: Question, val real: Int, val max: Int, val guesses: List<Int>, val points: List<Int>, val double: Boolean,
    val mode: Mode = Mode.DATOS,
    /** Cuántos del grupo dijeron que sí en "El mundo y nosotros". */
    val yes: Int = 0,
    /** El porcentaje falso de "¿Más o menos?". */
    val hint: Int = 0,
) {
    /** Qué tan lejos quedó: en "¿Más o menos?" es 0 si acertó y 1 si no. */
    fun miss(player: Int) = if (mode == Mode.MASMENOS) (if (Bet.saysMore(guesses[player]) == (real == Bet.MAS)) 0 else 1) else abs(guesses[player] - real)
    val best = guesses.indices.minOf { miss(it) }
    /** Todos quedaron lejos: más de 25 puntos, o de la cuarta parte del grupo (y nunca por una sola persona). */
    val allFar get() = if (mode == Mode.MASMENOS) best > 0 else best > 1 && best * 4 > max
    /** Jugadores del más cercano al más lejano. */
    val byDistance get() = guesses.indices.sortedWith(compareBy({ !sideOk(it) }, { miss(it) }, { -points[it] }))
    fun exact(player: Int) = miss(player) == 0
    /** En "¿Ellos o ellas?", si acertó quiénes son más. En los demás modos siempre es verdad. */
    fun sideOk(player: Int) = mode != Mode.GENERO || guesses[player].compareTo(Gap.EVEN) == real.compareTo(Gap.EVEN)
    /** Los más cercanos, que son los mismos que ganan el bono: quien falló a quiénes son más no cuenta. */
    fun closest(player: Int) = sideOk(player) && miss(player) == guesses.indices.filter { sideOk(it) }.minOf { miss(it) }

    /** Lo que respondió un jugador, y cómo le fue. */
    fun said(p: Int): String = when (mode) {
        Mode.MASMENOS -> (if (Bet.saysMore(guesses[p])) "Más" else "Menos") + if (Bet.risky(guesses[p])) ", se la jugó" else ""
        Mode.GENERO -> if (exact(p)) "${Gap.text(guesses[p])}, exacto" else Gap.text(guesses[p])
        else -> "${guesses[p]}" + (if (mode == Mode.PARCHE) "" else " %") + if (exact(p)) ", exacto" else ", por ${miss(p)}"
    }

    /** El dato real, en texto. */
    val truth: String get() = when (mode) {
        Mode.PARCHE -> "$real de $max"
        Mode.GENERO -> Gap.text(real)
        else -> "${question.percent.roundToInt()} %"
    }
}

/** Un premio del final, para que haya de qué reírse aunque no se gane. */
data class Award(val title: String, val players: List<Int>, val detail: String)

data class Standing(val player: Int, val rank: Int, val points: Int)

/**
 * Lo que va en la ficha de cada jugador: la inicial, o dos letras distintas si varios comparten inicial
 * (Ana y Andrés quedan "An" y "Ad").
 */
fun badgeLabels(names: List<String>): List<String> {
    val first = names.map { it.trim().take(1).uppercase() }
    val used = mutableSetOf<String>()
    return names.mapIndexed { i, n ->
        val label = if (first.count { it == first[i] } == 1) first[i]
            else n.trim().drop(1).filter { it.isLetterOrDigit() }.map { first[i] + it.lowercase() }.firstOrNull { it !in used } ?: "${first[i]}${i + 1}"
        used += label
        label
    }
}

/** Una partida. No depende de Android. */
class Match(val options: Options, questions: List<Question>, skipped: Boolean = false, hints: List<Int>? = null, private val rnd: Random = Random.Default) {
    private val list = questions.toMutableList()
    private val hintList = (hints ?: questions.map { newHint(it) }).toMutableList()
    /** Los porcentajes falsos de "¿Más o menos?", uno por pregunta. */
    val hints: List<Int> get() = hintList
    val hint get() = hints[minOf(index, hints.size - 1)]
    private fun newHint(q: Question) = if (options.mode == Mode.MASMENOS) Bet.hint(q.percent.roundToInt(), rnd) else 0
    val questions: List<Question> get() = list
    /** Ya gastaron el cambio de pregunta (uno por partida). */
    var skipped = skipped
        private set
    val players = options.players
    val badges = badgeLabels(players)
    val history = mutableListOf<Round>()
    val index get() = history.size
    val over get() = history.size >= questions.size
    val question get() = questions[minOf(index, questions.size - 1)]
    val last get() = index == questions.size - 1
    /** Tope de la respuesta: 100, el número de jugadores o las cuatro opciones de "¿Más o menos?". */
    val max = when (options.mode) { Mode.PARCHE -> players.size; Mode.MASMENOS -> Bet.MAS + Bet.RISK; else -> 100 }

    private val guesses = mutableMapOf<Int, Int>()
    private val yes = mutableMapOf<Int, Boolean>()

    /** Cuántos ya respondieron esta pregunta. */
    val answered get() = guesses.size
    /** A quién le toca. Cada pregunta empieza una persona distinta. */
    val player get() = (index + answered) % players.size

    /** Cambia la pregunta actual por [q]. Solo una vez por partida y antes de que alguien responda. */
    fun skip(q: Question): Boolean {
        if (skipped || over || answered > 0) return false
        list[index] = q
        hintList[index] = newHint(q)
        skipped = true
        return true
    }

    /** Guarda la respuesta del jugador en turno. Devuelve el resultado cuando responde el último. */
    fun submit(guess: Int, saidYes: Boolean? = null): Round? {
        check(!over) { "la partida ya terminó" }
        require(guess in 0..max) { "respuesta fuera de rango" }
        val p = player
        if (options.mode.asksYes) yes[p] = requireNotNull(saidYes) { "falta sí o no" }
        guesses[p] = guess
        if (guesses.size < players.size) return null
        val said = yes.values.count { it }
        val real = when (options.mode) {
            Mode.PARCHE -> said
            Mode.GENERO -> Gap.of(question)
            Mode.MASMENOS -> if (question.percent.roundToInt() > hint) Bet.MAS else Bet.MENOS
            else -> question.percent.roundToInt()
        }
        val all = players.indices.map { guesses.getValue(it) }
        val dbl = last
        val points = when (options.mode) {
            Mode.GENERO -> Scoring.gapPoints(all, real, dbl)
            Mode.MASMENOS -> Scoring.betPoints(all, real, dbl)
            Mode.PARCHE -> Scoring.points(all, real, Scoring.PER_PERSON, dbl)
            else -> Scoring.points(all, real, Scoring.PER_PERCENT, dbl)
        }
        val r = Round(question, real, max, all, points, dbl, options.mode, if (options.mode == Mode.COMBO) said else 0, hint)
        history += r
        guesses.clear()
        yes.clear()   // en "Nuestro parche" solo queda el total, nunca quién dijo qué
        return r
    }

    fun score(p: Int) = history.sumOf { it.points[p] }

    fun standings(): List<Standing> {
        val s = players.indices.map { score(it) }
        return players.indices.sortedByDescending { s[it] }.map { p -> Standing(p, 1 + s.count { it > s[p] }, s[p]) }
    }

    val winners get() = standings().filter { it.rank == 1 }.map { it.player }

    private fun betAwards(): List<Award> {
        val hits = players.indices.map { p -> history.count { it.miss(p) == 0 } }
        val risks = players.indices.map { p -> history.count { Bet.risky(it.guesses[p]) } }
        fun top(v: List<Int>) = players.indices.filter { v[it] == v.max() }
        return listOf(
            Award("Mejor puntería", top(hits), "Acertó ${hits.max()} de ${history.size}"),
            Award("Premio al riesgo", top(risks), if (risks.max() == 1) "Se la jugó 1 vez" else "Se la jugó ${risks.max()} veces"),
        ).filterIndexed { i, a -> (if (i == 0) hits else risks).max() > 0 && a.players.size <= 2 && a.players.size < players.size }
    }

    /** Premios del final. Uno solo se da si queda en una persona, o en dos empatadas. */
    fun awards(): List<Award> {
        if (history.isEmpty()) return emptyList()
        if (options.mode == Mode.MASMENOS) return betAwards()
        val parche = options.mode == Mode.PARCHE
        val miss = players.indices.map { p -> history.map { it.miss(p) }.average() }
        val lean = players.indices.map { p -> history.map { it.guesses[p] - it.real }.average() }
        fun who(v: Double, of: List<Double>) = players.indices.filter { abs(of[it] - v) < 1e-9 }
        fun num(v: Double) = if (parche) String.format(java.util.Locale.forLanguageTag("es-CO"), "%.1f", v) + "\u00A0personas" else "${v.roundToInt()}\u00A0%"
        val floor = if (parche) 0.2 else 1.0
        val out = mutableListOf<Award>()
        out += Award("Mejor puntería", who(miss.min(), miss), if (miss.min() < 1e-9) "No falló ni una" else "En promedio, a ${num(miss.min())} del dato")
        if (options.mode == Mode.GENERO) return out.filter { it.players.size <= 2 && it.players.size < players.size }
        if (lean.max() >= floor) out += Award(if (parche) "Piensa mal y acertarás" else "Premio a la exageración", who(lean.max(), lean), "En promedio se pasó en ${num(lean.max())}")
        if (lean.min() <= -floor) out += Award(if (parche) "Premio a la inocencia" else "Premio a la desconfianza", who(lean.min(), lean), "En promedio le faltó ${num(-lean.min())}")
        return out.filter { it.players.size <= 2 && it.players.size < players.size }
    }

    companion object {
        /**
         * Escoge las preguntas: primero las que nunca han salido, repartidas parejo entre Colombia y otros países
         * y entre categorías, y sin juntar las que se dan pistas entre ellas (mismo grupo); si ya salieron todas, vuelven las que salieron hace más tiempo. Luego las ordena para
         * que no queden dos seguidas de la misma categoría, si se puede.
         */
        fun pick(bank: List<Question>, o: Options, seen: Map<String, Long>, rnd: Random = Random.Default): List<Question> {
            val rest = bank.filter { o.allows(it) }.shuffled(rnd).toMutableList()
            val chosen = mutableListOf<Question>()
            while (chosen.size < o.count && rest.isNotEmpty()) {
                val next = rest.minWith(compareBy(
                    { q -> q.group.isNotEmpty() && chosen.any { it.group == q.group } },
                    { it.id in seen },
                    { q -> chosen.count { it.scope == q.scope } },
                    { seen[it.id] ?: 0L },
                    { q -> chosen.count { it.cat == q.cat } },
                ))
                chosen += next
                rest -= next
            }
            val pool = chosen.shuffled(rnd).toMutableList()
            val out = mutableListOf<Question>()
            while (pool.isNotEmpty()) {
                val left = pool.groupingBy { it.cat }.eachCount()
                val options = pool.filter { it.cat != out.lastOrNull()?.cat }.ifEmpty { pool }
                val next = options.maxBy { left.getValue(it.cat) }
                out += next
                pool -= next
            }
            return out
        }

        /** Reemplazo para la pregunta actual de [m]: del mismo origen si se puede, sin repetir ni juntar parecidas. */
        fun replacement(bank: List<Question>, m: Match, seen: Map<String, Long>, rnd: Random = Random.Default): Question? {
            val others = m.questions.filterIndexed { i, _ -> i != m.index }
            val ids = m.questions.map { it.id }.toSet()
            return bank.filter { m.options.allows(it) && it.id !in ids }.shuffled(rnd).minWithOrNull(compareBy(
                { q -> q.group.isNotEmpty() && others.any { it.group == q.group } },
                { it.id in seen },
                { it.scope != m.question.scope },
                { seen[it.id] ?: 0L },
            ))
        }
    }
}

package io.github.sebasgl1.alojo

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

/** DATOS: porcentajes de encuestas reales. PARCHE: cuántos del grupo dijeron que sí. */
enum class Mode { DATOS, PARCHE }

data class Source(val name: String, val country: String, val year: Int, val url: String)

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
) {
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
    /** En "Nuestro parche", jugar solo con las preguntas que escribió el grupo. */
    val onlyOwn: Boolean = false,
) {
    fun allows(q: Question) = when (mode) {
        Mode.DATOS -> q.cat !in catsOff && q.scope !in scopesOff
        Mode.PARCHE -> q.own || (!onlyOwn && (spicy || !q.spicy))
    }
    val minPlayers get() = if (mode == Mode.PARCHE) 3 else 2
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

data class Round(val question: Question, val real: Int, val max: Int, val guesses: List<Int>, val points: List<Int>, val double: Boolean) {
    val best = guesses.minOf { abs(it - real) }
    /** Todos quedaron lejos: más de 25 puntos, o de la cuarta parte del grupo (y nunca por una sola persona). */
    val allFar get() = best > 1 && best * 4 > max
    /** Jugadores del más cercano al más lejano. */
    val byDistance get() = guesses.indices.sortedBy { abs(guesses[it] - real) }
    fun exact(player: Int) = guesses[player] == real
    fun closest(player: Int) = abs(guesses[player] - real) == best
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
class Match(val options: Options, questions: List<Question>, skipped: Boolean = false) {
    private val list = questions.toMutableList()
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
    /** Tope de la respuesta: 100 (porcentaje) o el número de jugadores. */
    val max = if (options.mode == Mode.PARCHE) players.size else 100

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
        skipped = true
        return true
    }

    /** Guarda la respuesta del jugador en turno. Devuelve el resultado cuando responde el último. */
    fun submit(guess: Int, saidYes: Boolean? = null): Round? {
        check(!over) { "la partida ya terminó" }
        require(guess in 0..max) { "respuesta fuera de rango" }
        val p = player
        if (options.mode == Mode.PARCHE) yes[p] = requireNotNull(saidYes) { "falta sí o no" }
        guesses[p] = guess
        if (guesses.size < players.size) return null
        val real = if (options.mode == Mode.PARCHE) yes.values.count { it } else question.percent.roundToInt()
        val all = players.indices.map { guesses.getValue(it) }
        val dbl = last
        val r = Round(question, real, max, all, Scoring.points(all, real, if (options.mode == Mode.PARCHE) Scoring.PER_PERSON else Scoring.PER_PERCENT, dbl), dbl)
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

    /** Premios del final. Uno solo se da si queda en una persona, o en dos empatadas. */
    fun awards(): List<Award> {
        if (history.isEmpty()) return emptyList()
        val parche = options.mode == Mode.PARCHE
        val miss = players.indices.map { p -> history.map { abs(it.guesses[p] - it.real) }.average() }
        val lean = players.indices.map { p -> history.map { it.guesses[p] - it.real }.average() }
        fun who(v: Double, of: List<Double>) = players.indices.filter { abs(of[it] - v) < 1e-9 }
        fun num(v: Double) = if (parche) String.format(java.util.Locale.forLanguageTag("es-CO"), "%.1f", v) + "\u00A0personas" else "${v.roundToInt()}\u00A0%"
        val floor = if (parche) 0.2 else 1.0
        val out = mutableListOf<Award>()
        out += Award("Mejor puntería", who(miss.min(), miss), if (miss.min() < 1e-9) "No falló ni una" else "En promedio, a ${num(miss.min())} del dato")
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

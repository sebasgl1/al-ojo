package io.github.sebasgl1.alojo

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

enum class Screen {
    HOME, HOWTO, SETUP,
    /** La pregunta en grande, para que la lean todos antes de empezar a pasar el celular. */
    QUESTION,
    /** A quién pasarle el celular. */
    PASS,
    /** El jugador responde en secreto. */
    ANSWER,
    REVEAL, END;

    val playing get() = this == QUESTION || this == PASS || this == ANSWER || this == REVEAL || this == END
}

/** Estado de la app: pantalla, ajustes y partida. */
class Game(ctx: Context) {
    private val prefs = ctx.getSharedPreferences("alojo", Context.MODE_PRIVATE)
    private fun asset(ctx: Context, name: String) = ctx.assets.open(name).bufferedReader().use { it.readText() }
    private val json = asset(ctx, "preguntas.json")
    val datos = Bank.datos(json)
    private val genero = Bank.genero(json)
    private val combo = datos.filter { it.personal.isNotEmpty() }
    val parche = Bank.parche(asset(ctx, "parche.json"))
    private val byId = (datos + genero + parche).associateBy { it.id }

    var screen by mutableStateOf(Screen.HOME)
    var options by mutableStateOf(Options())
    var sound by mutableStateOf(true)
    var look by mutableStateOf(LookMode.AUTO)
    /** Preguntas que escribió el grupo para "Nuestro parche". */
    var own by mutableStateOf(emptyList<Question>())
        private set
    var match by mutableStateOf<Match?>(null)
        private set
    /** Sube con cada cambio de la partida, para que Compose repinte. */
    var tick by mutableIntStateOf(0)
        private set

    init {
        prefs.getString("options", null)?.let { raw -> runCatching { options = optionsOf(JSONObject(raw)) } }
        sound = prefs.getBoolean("sound", true)
        look = runCatching { LookMode.valueOf(prefs.getString("look", "")!!) }.getOrDefault(LookMode.AUTO)
        own = runCatching { strings(JSONArray(prefs.getString("own", "[]"))).map { Question.own(it) } }.getOrDefault(emptyList())
        loadState()
    }

    fun bank(o: Options = options) = when (o.mode) {
        Mode.PARCHE -> own + parche
        Mode.GENERO -> genero
        Mode.COMBO -> combo
        else -> datos
    }
    fun available(o: Options = options) = bank(o).count { o.allows(it) }

    fun isTaken(name: String) = options.players.any { it.equals(name.trim(), ignoreCase = true) }

    /** ¿Lo que está escrito se puede agregar como jugador? */
    fun canAdd(name: String) = name.isNotBlank() && options.players.size < Options.MAX_PLAYERS && !isTaken(name)

    fun addPlayer(name: String): Boolean {
        if (!canAdd(name)) return false
        val n = name.trim().take(14)
        options = options.copy(players = options.players + n)
        return true
    }

    /** Sube al jugador un puesto, para que el celular pase en el orden en que están sentados. */
    fun moveUp(i: Int) {
        if (i !in 1 until options.players.size) return
        val l = options.players.toMutableList()
        l.add(i - 1, l.removeAt(i))
        options = options.copy(players = l)
    }

    fun addOwn(text: String): Boolean {
        val q = Question.own(text)
        if (text.none { it.isLetter() } || own.any { it.text.equals(q.text, ignoreCase = true) }) return false
        saveOwn(own + q)
        return true
    }

    fun removeOwn(q: Question) {
        saveOwn(own - q)
        if (own.isEmpty()) options = options.copy(onlyOwn = false)
    }

    private fun saveOwn(l: List<Question>) {
        own = l
        prefs.edit().putString("own", JSONArray(l.map { it.text }).toString()).apply()
    }

    fun removePlayer(name: String) { options = options.copy(players = options.players - name) }

    val canStart get() = options.players.size >= options.minPlayers && available() > 0

    fun start() {
        if (!canStart) return
        saveConfig()
        match = Match(options, Match.pick(bank(), options, seen()))
        go(Screen.QUESTION)
    }

    /** Repite con el mismo grupo y los mismos ajustes de la partida que terminó. */
    fun again() { match?.let { options = it.options }; start() }

    /** Cambia cada vez que alguien abre su respuesta: así la pantalla siempre empieza en blanco y no deja ver la anterior. */
    var turn by mutableIntStateOf(0)
        private set

    fun open() { turn++; screen = Screen.ANSWER }

    fun answer(guess: Int, yes: Boolean?) {
        val m = match ?: return
        val r = m.submit(guess, yes)
        if (r != null) markSeen(r.question.id)
        go(if (r != null) Screen.REVEAL else Screen.PASS)
    }

    fun next() { go(if (match?.over == true) Screen.END else Screen.QUESTION) }

    private fun replacement(m: Match) = Match.replacement(bank(m.options), m, seen())

    fun canSkip() = match?.let { !it.skipped && !it.over && it.answered == 0 && replacement(it) != null } == true

    /** Cambia la pregunta que está en pantalla. La que quitaron cuenta como vista, para que no vuelva pronto. */
    fun skip() {
        val m = match ?: return
        val old = m.question.id
        val q = replacement(m) ?: return
        if (m.skip(q)) { markSeen(old); saveState() }
    }

    /** Sale al inicio sin perder la partida. */
    fun pause() { saveState(); screen = Screen.HOME }

    fun quit() {
        match = null
        screen = Screen.HOME
        prefs.edit().remove("state").apply()
    }

    private fun go(s: Screen) { screen = s; tick++; saveState() }

    // ---------- partida guardada ----------

    val canResume get() = match != null

    fun resume() { screen = if (match?.over == true) Screen.END else Screen.QUESTION; tick++ }

    /** Guarda las rondas terminadas. Una pregunta a medias vuelve a empezar, para no guardar respuestas secretas. */
    fun saveState() {
        val m = match ?: return
        val h = JSONArray()
        m.history.forEach { r ->
            h.put(JSONObject().put("real", r.real).put("g", JSONArray(r.guesses)).put("p", JSONArray(r.points)).put("x2", r.double)
                .put("yes", r.yes).put("hint", r.hint))
        }
        prefs.edit().putString("state", JSONObject().put("opts", optionsJson(m.options))
            .put("qs", JSONArray(m.questions.map { it.id })).put("skipped", m.skipped).put("hints", JSONArray(m.hints)).put("history", h).toString()).apply()
    }

    private fun loadState() {
        val raw = prefs.getString("state", null) ?: return
        runCatching {
            val o = JSONObject(raw)
            val m = Match(optionsOf(o.getJSONObject("opts")), strings(o.getJSONArray("qs")).map { Question.ownFromId(it) ?: byId.getValue(it) }, o.optBoolean("skipped"),
                o.optJSONArray("hints")?.let { ints(it) })
            val h = o.getJSONArray("history")
            for (i in 0 until h.length()) h.getJSONObject(i).let { r ->
                m.history += Round(m.questions[i], r.getInt("real"), m.max, ints(r.getJSONArray("g")), ints(r.getJSONArray("p")), r.getBoolean("x2"),
                    m.options.mode, r.optInt("yes"), r.optInt("hint"))
            }
            match = m   // también si ya terminó: así no se pierde el resultado si se cerró la app antes de verlo
        }.onFailure { prefs.edit().remove("state").apply() }
    }

    // ---------- preguntas que ya salieron ----------

    private fun seen(): Map<String, Long> = runCatching {
        val o = JSONObject(prefs.getString("seen", "{}")!!)
        o.keys().asSequence().associateWith { o.getLong(it) }
    }.getOrDefault(emptyMap())

    private fun markSeen(id: String) {
        val o = JSONObject()
        (seen() + (id to System.currentTimeMillis())).forEach { (k, v) -> o.put(k, v) }
        prefs.edit().putString("seen", o.toString()).apply()
    }

    // ---------- ajustes ----------

    fun saveConfig() {
        prefs.edit().putString("options", optionsJson(options).toString()).putBoolean("sound", sound).putString("look", look.name).apply()
    }

    private fun optionsJson(o: Options) = JSONObject().put("players", JSONArray(o.players)).put("count", o.count)
        .put("mode", o.mode.name).put("catsOff", JSONArray(o.catsOff.toList())).put("scopesOff", JSONArray(o.scopesOff.toList()))
        .put("spicy", o.spicy).put("onlySpicy", o.onlySpicy).put("onlyOwn", o.onlyOwn).put("gossip", o.gossip)

    private fun optionsOf(j: JSONObject) = Options(
        players = strings(j.getJSONArray("players")), count = j.getInt("count"), mode = Mode.valueOf(j.getString("mode")),
        catsOff = strings(j.getJSONArray("catsOff")).toSet(), scopesOff = strings(j.getJSONArray("scopesOff")).toSet(),
        spicy = j.getBoolean("spicy"), onlySpicy = j.optBoolean("onlySpicy"), onlyOwn = j.optBoolean("onlyOwn"), gossip = j.optBoolean("gossip", true),
    )

    private fun strings(a: JSONArray) = (0 until a.length()).map { a.getString(it) }
    private fun ints(a: JSONArray) = (0 until a.length()).map { a.getInt(it) }
}

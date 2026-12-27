package io.github.sebasgl1.alojo

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun HomeScreen(game: Game) {
    Page(bottom = {
        if (game.canResume) { BigButton(if (game.match?.over == true) "Ver el resultado" else "Seguir la partida", "resume", color = Red) { game.resume() }; Spacer(Modifier.height(10.dp)) }
        BigButton(if (game.canResume) "Partida nueva" else "Jugar", "play") { game.screen = Screen.SETUP }
        Spacer(Modifier.height(10.dp))
        GhostButton("Cómo se juega", "howto") { game.screen = Screen.HOWTO }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { UpdateButton() }
    }) {
        Spacer(Modifier.height(24.dp))
        Eyes(look = 0.7f, modifier = Modifier.fillMaxWidth().height(190.dp))
        Spacer(Modifier.height(22.dp))
        Text("Al ojo", fontSize = 64.sp, lineHeight = 66.sp, fontFamily = Display, color = Ink)
        Text("¿Qué porcentaje de la gente hace eso? Adivinen, y gana el que mejor calcule.", fontSize = 19.sp, lineHeight = 26.sp)
    }
}

@Composable
fun HowToScreen(game: Game) {
    Page(bottom = { BigButton("Entendido", "entendido") { game.screen = Screen.HOME } }) {
        Title("Cómo se juega")
        Spacer(Modifier.height(14.dp))
        listOf(
            "La pregunta" to "Sale una pregunta como \"¿Qué porcentaje de los hogares todavía tiene teléfono fijo?\". La leen entre todos antes de empezar a pasar el celular.",
            "Cada uno responde en secreto" to "Pásenlo de mano en mano. Cada quien mueve la regla hasta el porcentaje que cree y lo guarda sin mostrarlo.",
            "Se ve el dato real" to "La app muestra la cifra de la encuesta, con su fuente y su año, y dónde quedó cada uno.",
            "Los puntos" to "Empiezas con 100 y pierdes 3 por cada 1 % de error. El más cercano suma 25 más; si da exacto, suma 50 en vez de 25. La última pregunta vale doble.",
            "El mundo y nosotros" to "Además de adivinar el dato, cada uno responde la misma pregunta en secreto. Al final se ve cómo salió el grupo frente a la encuesta.",
            "¿Ellos o ellas?" to "¿Quiénes son más, y por cuántos puntos? Los puntos son la resta: si es 31 % de ellas y 19 % de ellos, son 12 puntos. Cada punto de error resta 5. Si fallas a quiénes son más, te quedas en 0.",
            "¿Más o menos?" to "Sale un porcentaje falso y dices si el real es mayor o menor. Acertar da 100. Si te la juegas, ganas 200 o pierdes 150.",
            "Datos chismosos" to "Las encuestas de apps de citas o de redes llevan ese sello: son divertidas, pero poco confiables. Se pueden apagar.",
            "Nuestro parche" to "Sin encuestas: cada uno dice en secreto si ha hecho algo y adivina cuántos del grupo dijeron que sí. La app muestra el total y nunca quién dijo qué, y cada persona de diferencia te resta 25 puntos. En grupos pequeños puede ser fácil deducirlo. También pueden escribir sus propias preguntas.",
        ).forEach { (t, d) ->
            Card(Modifier.padding(bottom = 10.dp)) {
                Text(t, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Soft(d, Modifier.padding(top = 4.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(game: Game) {
    val o = game.options
    val parche = o.mode == Mode.PARCHE
    val available = game.available(o)
    var name by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    fun add() { if (game.addPlayer(name)) name = "" }

    Page(bottom = {
        // Un nombre escrito cuenta aunque no hayan tocado "Agregar"
        val pending = game.canAdd(name)
        val missing = o.minPlayers - o.players.size - if (pending) 1 else 0
        val hint = when {
            missing > 0 -> if (missing == 1) "Falta 1 jugador para empezar." else "Faltan $missing jugadores para empezar."
            available == 0 -> "Con esos filtros no hay preguntas."
            available < o.count -> (if (parche) "Solo hay" else "Con esos filtros solo hay") + if (available == 1) " 1 pregunta." else " $available preguntas."
            else -> null
        }
        if (hint != null) Text(hint, Modifier.fillMaxWidth().padding(bottom = 8.dp), textAlign = TextAlign.Center)
        BigButton("Empezar", "start", enabled = missing <= 0 && available > 0) { if (pending) add(); game.start() }
    }) {
        Title("Nueva partida")
        SectionTitle("Jugadores (${o.players.size} de ${Options.MAX_PLAYERS})")
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = name, onValueChange = { name = it.take(14) }, singleLine = true, placeholder = { Text("Nombre") },
                enabled = o.players.size < Options.MAX_PLAYERS,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { add() }),
                colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Paper, unfocusedContainerColor = Paper, disabledContainerColor = Shade),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("nombre"),
            )
            TextButton(onClick = { add() }, enabled = game.canAdd(name), modifier = Modifier.testTag("agregar")) {
                Text("Agregar", fontSize = 16.sp, fontWeight = FontWeight.Bold)
            }
        }
        if (name.isNotBlank() && game.isTaken(name)) Text("Ya hay alguien con ese nombre.", Modifier.padding(top = 6.dp), color = Red, fontWeight = FontWeight.Bold)
        val badges = badgeLabels(o.players)
        if (o.players.isNotEmpty()) Column(Modifier.padding(top = 10.dp).fillMaxWidth().background(Paper, RoundedCornerShape(16.dp)).padding(vertical = 4.dp)) {
            o.players.forEachIndexed { i, p ->
                Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Badge(badges[i], i)
                    Text(p, Modifier.weight(1f).padding(horizontal = 12.dp), fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    IconAction(R.drawable.i_subir, "Subir a $p", "subir-$i", enabled = i > 0) { game.moveUp(i) }
                    IconAction(R.drawable.i_quitar, "Quitar a $p", "quitar-$i") { game.removePlayer(p) }
                }
            }
        }
        if (o.players.size > 2) Soft("Con la flecha, pónganlos en el orden en que están sentados.", Modifier.padding(top = 6.dp))

        SectionTitle("Modo")
        listOf(
            Mode.DATOS to "Adivinen el porcentaje real de una encuesta.",
            Mode.COMBO to "Adivinan el dato, responden lo mismo en secreto y se comparan. Mínimo 3.",
            Mode.GENERO to "¿Quiénes son más, y por cuántos puntos?",
            Mode.MASMENOS to "Sale un porcentaje falso. El real, ¿es mayor o menor?",
            Mode.PARCHE to "Adivinen cuántos del grupo dijeron que sí. Mínimo 3.",
        ).forEach { (mode, desc) -> ModeRow(mode, desc, o.mode == mode) { focus.clearFocus(); game.options = o.copy(mode = mode) } }

        SectionTitle("Preguntas")
        FlowRow { Options.COUNTS.forEach { n -> Chip("$n", o.count == n, "preguntas-$n") { focus.clearFocus(); game.options = o.copy(count = n) } } }

        SectionTitle("Picantes")
        Soft("Sexo, infidelidades y secretos. Para adultos.", Modifier.padding(bottom = 8.dp))
        FlowRow {
            Chip("Sin picantes", !o.spicy, "picante-no") { focus.clearFocus(); game.options = o.copy(spicy = false, onlySpicy = false) }
            Chip("Mezcladas", o.spicy && !o.onlySpicy, "picante") { focus.clearFocus(); game.options = o.copy(spicy = true, onlySpicy = false) }
            Chip("Solo picantes", o.spicy && o.onlySpicy, "picante-solo", icon = R.drawable.i_fuego) { focus.clearFocus(); game.options = o.copy(spicy = true, onlySpicy = true) }
        }
        Spacer(Modifier.height(10.dp))
        if (parche) OwnQuestions(game)
        else {
            SwitchRow("Datos chismosos", "Encuestas de apps y redes: divertidas, pero poco confiables.", o.gossip, "chismes", R.drawable.i_chisme) { game.options = o.copy(gossip = it) }
            SectionTitle("De dónde")
            FlowRow {
                listOf(Triple(Bank.CO, "Colombia", R.drawable.i_pin), Triple(Bank.MUNDO, "Otros países", R.drawable.i_mundo)).forEach { (id, label, icon) ->
                    val on = id !in o.scopesOff
                    Chip(label, on, "ambito-$id", icon = icon) { game.options = o.copy(scopesOff = if (on) o.scopesOff + id else o.scopesOff - id) }
                }
            }
            SectionTitle("Categorías")
            val cats = game.bank(o).filter { o.inTone(it) }.groupingBy { it.cat }.eachCount()
            Row {
                GhostChip("Todas", "cats-todas") { game.options = o.copy(catsOff = emptySet()) }
                GhostChip("Ninguna", "cats-ninguna") { game.options = o.copy(catsOff = Bank.cats) }
                GhostChip("Solo amor", "cats-amor") { game.options = o.copy(catsOff = Bank.cats - Bank.love) }
            }
            FlowRow {
                cats.forEach { (cat, n) ->
                    val on = cat !in o.catsOff
                    Chip("$cat ($n)", on, "cat-$cat", icon = categoryIcon(cat)) {
                        game.options = o.copy(catsOff = if (on) o.catsOff + cat else o.catsOff - cat)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        SectionTitle("Pantalla")
        FlowRow {
            listOf(LookMode.AUTO to "Como el celular", LookMode.DIA to "Día", LookMode.NOCHE to "Noche").forEach { (l, label) ->
                Chip(label, game.look == l, "pantalla-$l") { game.look = l; game.saveConfig() }
            }
        }
        SwitchRow("Sonidos", "", game.sound, "sonido", R.drawable.i_sonido) { game.sound = it; game.saveConfig() }
    }
}

@Composable
private fun GhostChip(text: String, tag: String, onClick: () -> Unit) {
    Text(text, fontWeight = FontWeight.Bold, modifier = Modifier.padding(end = 8.dp, bottom = 8.dp).clip(RoundedCornerShape(12.dp))
        .border(2.dp, Ink, RoundedCornerShape(12.dp)).clickable(onClick = onClick).testTag(tag).padding(horizontal = 16.dp, vertical = 12.dp))
}

/** Las preguntas que escribe el grupo para "Nuestro parche". */
@Composable
private fun OwnQuestions(game: Game) {
    val o = game.options
    var text by remember { mutableStateOf("") }
    fun add() { if (game.addOwn(text)) text = "" }
    SectionTitle("Preguntas propias")
    Soft("Que se respondan con sí o no. Por ejemplo: ¿Has llegado tarde a un paseo de este grupo?", Modifier.padding(bottom = 8.dp))
    OutlinedTextField(
        value = text, onValueChange = { text = it.take(Question.MAX_OWN) }, placeholder = { Text("Escriban su pregunta") }, maxLines = 4,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { add() }),
        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Paper, unfocusedContainerColor = Paper, disabledContainerColor = Shade),
        shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth().testTag("propia"),
    )
    Spacer(Modifier.height(8.dp))
    GhostButton("Agregar pregunta", "agregar-propia") { add() }
    if (game.own.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        Card {
            game.own.forEachIndexed { i, q ->
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(q.text, Modifier.weight(1f).padding(vertical = 6.dp), fontSize = 16.sp, lineHeight = 21.sp)
                    IconAction(R.drawable.i_quitar, "Borrar esta pregunta", "borrar-propia-$i") { game.removeOwn(q) }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        SwitchRow("Jugar solo con las nuestras", "", o.onlyOwn, "solo-propias", R.drawable.i_lapiz) { game.options = game.options.copy(onlyOwn = it) }
    }
}

/** Encabezado: en qué pregunta van. */
@Composable
private fun Progress(m: Match, number: Int, cat: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Icono(categoryIcon(cat), size = 26)
        Text("Pregunta $number de ${m.questions.size}", Modifier.weight(1f).padding(start = 10.dp), fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        if (number == m.questions.size) Text(
            "Vale doble", color = OnInk, fontWeight = FontWeight.Bold,
            modifier = Modifier.background(Red, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 4.dp),
        )
    }
}

/** La pregunta para todo el grupo, con el celular en la mitad. */
@Composable
fun QuestionScreen(game: Game) {
    game.tick
    val m = remember { game.match } ?: return
    var q by remember { mutableStateOf(m.question) }
    var canSkip by remember { mutableStateOf(game.canSkip()) }
    val number = remember { m.index + 1 }
    Page(bottom = {
        BigButton("Ya la leímos todos", "listos") { game.screen = Screen.PASS }
        if (canSkip) TextButton(onClick = { game.skip(); q = m.question; canSkip = false }, modifier = Modifier.fillMaxWidth().testTag("cambiar")) {
            Text("Cambiar la pregunta (solo una vez)", color = InkSoft, textAlign = TextAlign.Center)
        }
    }) {
        Progress(m, number, q.cat)
        Spacer(Modifier.height(24.dp))
        if (q.gossip) GossipSeal(Modifier.padding(bottom = 14.dp))
        // Las preguntas largas van más pequeñas, para que quepan completas
        val big = when { q.text.length > 115 -> 26; q.text.length > 85 -> 30; else -> 36 }
        Text(q.text, fontSize = big.sp, lineHeight = (big * 1.2f).sp, fontFamily = Display, modifier = Modifier.testTag("pregunta"))
        if (m.options.mode == Mode.MASMENOS) Text("¿Más o menos de ${m.hint}\u00A0%?", Modifier.padding(top = 18.dp), fontSize = 30.sp, lineHeight = 36.sp, fontFamily = Display, color = Red)
        Soft("Muéstrenla o léanla en voz alta. Nadie diga su respuesta todavía.", Modifier.padding(top = 16.dp))
    }
}

@Composable
fun PassScreen(game: Game) {
    game.tick
    val m = game.match ?: return
    if (m.over) return   // mientras se desvanece al cambiar de pantalla
    val p = m.player
    val who = m.players[p]
    Page(bottom = { BigButton("Soy $who", "soy") { game.open() } }) {
        Progress(m, m.index + 1, m.question.cat)
        Spacer(Modifier.height(36.dp))
        Badge(m.badges[p], p, 96)
        Text("Pásenle el celular a $who", Modifier.padding(top = 18.dp), fontSize = 34.sp, lineHeight = 40.sp, fontFamily = Display)
        Soft("Los demás, no miren.", Modifier.padding(top = 8.dp))
        if (m.answered > 0) Soft(
            if (m.players.size - m.answered == 1) "Es la última respuesta que falta." else "Ya respondieron ${m.answered} de ${m.players.size}.",
            Modifier.padding(top = 4.dp),
        )
    }
}

@Composable
fun AnswerScreen(game: Game) {
    val m = game.match ?: return
    // Se fija al entrar: al guardar, el turno ya es de otro mientras esta pantalla se desvanece
    val who = remember { m.players[m.player] }
    val q = remember { m.question }
    val mode = m.options.mode
    val parche = mode == Mode.PARCHE
    val hint = remember { m.hint }
    val view = LocalView.current
    val fx = LocalFx.current
    var value by remember { mutableStateOf<Int?>(null) }
    var yes by remember { mutableStateOf<Boolean?>(null) }
    var risk by remember { mutableStateOf(false) }
    var sent by remember { mutableStateOf(false) }
    fun set(v: Int) {
        val n = v.coerceIn(0, m.max)
        if (n != value) { value = n; if (m.max < 100 || n % 5 == 0) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK) }
    }
    val ready = value != null && (!mode.asksYes || yes != null) && (mode != Mode.GENERO || value != Gap.EVEN)
    Page(bottom = {
        BigButton("Guardar mi respuesta", "guardar", enabled = !sent && ready) {
            sent = true
            fx?.play(Fx.BLOQUEAR)
            game.answer(value!! + if (risk) Bet.RISK else 0, yes)
        }
        TextButton(onClick = { game.screen = Screen.PASS }, enabled = !sent, modifier = Modifier.fillMaxWidth().testTag("no-soy")) {
            Text("No soy $who, volver", color = InkSoft)
        }
    }) {
        Text(q.text, fontSize = 21.sp, lineHeight = 27.sp, fontWeight = FontWeight.Bold)
        if (parche) {
            Spacer(Modifier.height(14.dp))
            YesNo(yes) { yes = it }
            Soft("Nadie va a ver tu respuesta, solo el total.")
            SectionTitle("¿Cuántos de los ${m.players.size} dijeron que sí?")
            Soft("Cuéntate a ti.")
        }
        if (mode == Mode.MASMENOS) {
            Text("¿Más o menos de $hint\u00A0%?", Modifier.padding(top = 18.dp, bottom = 14.dp), fontSize = 34.sp, lineHeight = 40.sp, fontFamily = Display, color = Red)
            Row(Modifier.fillMaxWidth()) {
                Chip("Menos", value == Bet.MENOS, "menos-de", Modifier.weight(1f)) { set(Bet.MENOS) }
                Chip("Más", value == Bet.MAS, "mas-de", Modifier.weight(1f)) { set(Bet.MAS) }
            }
            Spacer(Modifier.height(10.dp))
            SwitchRow("Me la juego", "Ganas ${Bet.RISK_WIN} si aciertas y pierdes ${-Bet.RISK_LOSE} si no.", risk, "riesgo", R.drawable.i_golpe) { risk = it }
        } else {
            if (mode == Mode.DATOS || mode == Mode.GENERO) Eyes(look = (value ?: 50) / 100f, modifier = Modifier.fillMaxWidth().padding(top = 18.dp).height(if (mode == Mode.DATOS) 110.dp else 80.dp))
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                val v = value
                Step("−", "menos", "Bajar uno", v != null && v > 0) { set(value!! - 1) }
                Text(
                    if (v == null) "?" else when (mode) { Mode.PARCHE -> "$v"; Mode.GENERO -> Gap.text(v).replace(", ", "\n"); else -> "$v %" },
                    Modifier.weight(1f).testTag("valor"), fontSize = if (mode == Mode.GENERO) 29.sp else 76.sp, lineHeight = if (mode == Mode.GENERO) 35.sp else 84.sp,
                    fontFamily = Display, textAlign = TextAlign.Center,
                )
                Step("+", "mas", "Subir uno", v != null && v < m.max) { set(value!! + 1) }
            }
            Ruler(m.max, value, gap = mode == Mode.GENERO) { set(it) }
            if (value == null) Soft(
                if (mode == Mode.GENERO) "Arrastra hacia quienes creas que son más. Los puntos son la resta de los dos porcentajes: 30 % y 20 % son 10 puntos." else "Toca o arrastra la regla.",
                Modifier.fillMaxWidth(), TextAlign.Center,
            )
        }
        if (mode == Mode.COMBO) {
            SectionTitle("¿Y tú?")
            Text(q.personal, fontSize = 18.sp, lineHeight = 24.sp)
            Spacer(Modifier.height(10.dp))
            YesNo(yes) { yes = it }
            Soft("Nadie va a ver tu respuesta, solo el total.")
        }
    }
}

@Composable
private fun YesNo(yes: Boolean?, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        Chip("Sí", yes == true, "si", Modifier.weight(1f)) { onChange(true) }
        Chip("No", yes == false, "no", Modifier.weight(1f)) { onChange(false) }
    }
}

@Composable
private fun Step(text: String, tag: String, desc: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.size(56.dp).clip(CircleShape).background(Shade).clickable(enabled = enabled, onClickLabel = desc, onClick = onClick).testTag(tag),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 32.sp, fontFamily = Display, color = if (enabled) Ink else InkSoft.copy(alpha = 0.45f)) }
}

/**
 * El resultado, con suspenso: aparece la ficha de cada jugador, luego sube el dato real y al final salen los puntos.
 * Un toque en la pantalla lo adelanta.
 */
@Composable
fun RevealScreen(game: Game) {
    game.tick
    val m = game.match ?: return
    val r = remember { m.history.last() }
    val number = remember { m.index }
    val final = remember { m.over }
    val mode = r.mode
    // Hasta dónde sube el número: en "¿Más o menos?" es el porcentaje real
    val target = remember { if (mode == Mode.MASMENOS) r.question.percent.roundToInt() else r.real }
    val scale = if (mode == Mode.PARCHE) r.max else 100
    val fx = LocalFx.current
    val uri = LocalUriHandler.current
    val view = LocalView.current
    val anim = remember { Animatable(if (mode == Mode.GENERO) Gap.EVEN.toFloat() else 0f) }
    // Las fichas salen en el orden en que respondieron
    val order = remember { m.players.indices.map { (it + number - 1) % m.players.size } }
    var shown by remember { mutableIntStateOf(0) }
    var counting by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf(false) }
    var skip by remember { mutableStateOf(false) }
    LaunchedEffect(skip) {
        if (done) return@LaunchedEffect
        if (!skip) {
            delay(450)
            while (mode != Mode.MASMENOS && shown < order.size) {
                shown++
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                delay(if (order.size > 5) 260 else 420)
            }
            delay(350)
            counting = true
            fx?.play(Fx.REVELAR)
            anim.animateTo(target.toFloat(), tween(1600, easing = FastOutSlowInEasing))
            delay(250)
        } else {
            shown = order.size
            counting = true
            anim.snapTo(target.toFloat())
        }
        done = true
        fx?.play(if (r.best == 0 && mode != Mode.MASMENOS) Fx.DIANA else if (r.allFar) Fx.CERO else Fx.BIEN)
    }
    Box(if (done) Modifier else Modifier.clickable(onClickLabel = "Adelantar") { skip = true }.testTag("adelantar")) {
        Page(bottom = {
            BigButton(if (final) "Ver quién ganó" else "Siguiente pregunta", "siguiente", enabled = done) { game.next() }
        }) {
            Progress(m, number, r.question.cat)
            Text(r.question.text, fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Eyes(
                    look = if (counting) anim.value / scale else 0.5f, modifier = Modifier.width(92.dp).height(74.dp),
                    mood = if (!done) Mood.NORMAL else if (r.best == 0) Mood.WOW else if (r.allFar) Mood.HMM else Mood.NORMAL,
                )
                val now = anim.value.roundToInt()
                Text(
                    if (!counting) "?" else when (mode) { Mode.PARCHE -> "$now de ${r.max}"; Mode.GENERO -> Gap.text(now).replace(", ", "\n"); else -> "$now %" },
                    Modifier.weight(1f).padding(start = 12.dp).testTag("real"),
                    fontSize = when (mode) { Mode.PARCHE -> 56.sp; Mode.GENERO -> 30.sp; else -> 72.sp }, lineHeight = if (mode == Mode.GENERO) 36.sp else 80.sp,
                    fontFamily = Display, color = Red, textAlign = TextAlign.Center,
                )
            }
            // En "¿Más o menos?" la regla muestra el porcentaje falso y el real
            if (mode == Mode.MASMENOS) {
                Soft("Decíamos ${r.hint} %.", Modifier.fillMaxWidth(), TextAlign.Center)
                Ruler(100, r.hint, real = if (counting) anim.value else null)
            } else Ruler(r.max, marks = r.guesses.mapIndexed { i, g -> Mark(g, m.players[i], m.badges[i], i) }, visible = order.take(shown).toSet(),
                real = if (counting) anim.value else null, gap = mode == Mode.GENERO)
            if (done) {
                val closest = joinNames(r.guesses.indices.filter { r.closest(it) }.map { m.players[it] })
                Text(
                    when {
                        mode == Mode.MASMENOS -> if (r.best > 0) "Nadie acertó" else if (r.guesses.indices.all { r.exact(it) }) "¡Todos acertaron!" else (if (r.guesses.indices.count { r.exact(it) } > 1) "Acertaron: " else "Acertó: ") + closest
                        mode == Mode.GENERO && r.points.all { it == 0 } -> "Nadie acertó quiénes son más"
                        r.best == 0 -> "¡Exacto!"
                        r.allFar -> "Nadie estuvo ni cerca"
                        else -> "Más cerca: $closest"
                    },
                    fontSize = 22.sp, lineHeight = 27.sp, fontFamily = Display, modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
                )
                if (mode == Mode.GENERO) Text("${r.question.women.roundToInt()} % de ellas y ${r.question.men.roundToInt()} % de ellos", Modifier.padding(bottom = 10.dp), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                if (mode == Mode.COMBO) {
                    val here = (100f * r.yes / m.players.size).roundToInt()
                    Card(Modifier.padding(bottom = 10.dp).testTag("nosotros")) {
                        Text("Y en este grupo: ${r.yes} de ${m.players.size}", fontSize = 20.sp, fontFamily = Display)
                        Soft("${r.question.personal} Dijo que sí el $here %, y en la encuesta fue el ${r.question.percent.roundToInt()} %.", Modifier.padding(top = 4.dp))
                    }
                }
                RoundTable(m, r, final)
                if (r.question.gossip) GossipSeal(Modifier.padding(top = 12.dp))
                r.question.source?.let { s ->
                    Soft("Fuente: ${s.name}. ${s.country}, ${s.year}.", Modifier.padding(top = 12.dp).testTag("fuente"))
                    TextButton(onClick = { runCatching { uri.openUri(s.url) } }) { Text("Ver la encuesta", fontWeight = FontWeight.Bold) }
                }
            }
        }
        if (done && r.best == 0 && mode != Mode.MASMENOS) Confetti()
    }
}

/**
 * Una sola lista con lo de la ronda y el total, en el orden de la tabla general.
 * En la última pregunta va por cercanía y sin totales, para no dañar la sorpresa del final.
 */
@Composable
private fun RoundTable(m: Match, r: Round, final: Boolean) {
    val rows = remember { if (final) r.byDistance.map { Standing(it, 0, 0) } else m.standings() }
    Card {
        rows.forEach { s ->
            val p = s.player
            Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                if (!final) Text("${s.rank}", Modifier.width(24.dp), fontSize = 18.sp, fontFamily = Display)
                Badge(m.badges[p], p)
                Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                    Text(m.players[p], fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        fontWeight = if (r.closest(p)) FontWeight.Bold else FontWeight.Normal)
                    Soft(r.said(p))
                }
                // El total y, debajo, lo que sumó en esta pregunta
                Column(horizontalAlignment = Alignment.End) {
                    if (!final) Text("${s.points}", fontSize = 21.sp, fontFamily = Display)
                    Text(if (r.points[p] < 0) "−${-r.points[p]}" else "+${r.points[p]}", fontSize = if (final) 20.sp else 15.sp, fontFamily = Display, color = if (r.points[p] > 0) Red else InkSoft)
                }
            }
        }
    }
}

@Composable
private fun Standings(m: Match) {
    Card {
        m.standings().forEach { s ->
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${s.rank}", Modifier.width(26.dp), fontSize = 18.sp, fontFamily = Display)
                Badge(m.badges[s.player], s.player)
                Text(m.players[s.player], Modifier.weight(1f).padding(horizontal = 12.dp), fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${s.points}", fontSize = 19.sp, fontFamily = Display)
            }
        }
    }
}

@Composable
fun EndScreen(game: Game) {
    val m = remember { game.match } ?: return   // fija la partida terminada aunque ya haya empezado otra
    val ctx = LocalContext.current
    val fx = LocalFx.current
    LaunchedEffect(Unit) { fx?.play(Fx.VICTORIA) }
    Box {
        Page(bottom = {
            BigButton("Otra partida", "otra-vez") { game.again() }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) { GhostButton("Compartir", "compartir") { runCatching { ShareCard.share(ctx, m) } } }
                Box(Modifier.weight(1f)) { GhostButton("Inicio", "inicio") { game.quit() } }
            }
        }) {
            val w = m.winners
            Eyes(look = 0.5f, modifier = Modifier.fillMaxWidth().height(120.dp))
            Spacer(Modifier.height(12.dp))
            Text(if (w.size == 1) "El mejor ojo es de" else "Empate entre", fontSize = 19.sp)
            Text(joinNames(w.map { m.players[it] }), fontSize = 44.sp, lineHeight = 48.sp, fontFamily = Display, color = Red, modifier = Modifier.testTag("ganador"))
            Spacer(Modifier.height(14.dp))
            Standings(m)
            val awards = remember { m.awards() }
            if (awards.isNotEmpty()) {
                SectionTitle("Premios")
                Card {
                    awards.forEach { a ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("premio"), verticalAlignment = Alignment.CenterVertically) {
                            Icono(R.drawable.i_premio, Red, 30)
                            Column(Modifier.padding(start = 12.dp)) {
                                Text(a.title, fontSize = 18.sp, fontFamily = Display)
                                Text(joinNames(a.players.map { m.players[it] }), fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                Soft(a.detail)
                            }
                        }
                    }
                }
            }
            SectionTitle("Las respuestas")
            Card {
                m.history.forEachIndexed { i, r ->
                    if (i > 0) Spacer(Modifier.height(12.dp))
                    Text(r.question.text, fontSize = 15.sp, lineHeight = 20.sp)
                    val best = joinNames(r.guesses.indices.filter { r.closest(it) }.map { m.players[it] })
                    Text(
                        r.truth + when {
                            best.isEmpty() -> ". Nadie acertó"
                            r.mode != Mode.MASMENOS -> ". Más cerca: $best"
                            r.best > 0 -> ". Nadie acertó"
                            else -> (if (r.guesses.indices.count { r.exact(it) } > 1) ". Acertaron: " else ". Acertó: ") + best
                        },
                        fontSize = 15.sp, fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
        Confetti()
    }
}

/** "Ana", "Ana y Luis", "Ana, Luis e Inés". */
fun joinNames(n: List<String>): String {
    if (n.size < 2) return n.firstOrNull() ?: ""
    val y = if (Regex("^(i|í|hi|hí)(?![aeo])", RegexOption.IGNORE_CASE).containsMatchIn(n.last())) "e" else "y"
    return n.dropLast(1).joinToString(", ") + " $y " + n.last()
}

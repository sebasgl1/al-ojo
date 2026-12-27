package io.github.sebasgl1.alojo

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

/** Página con contenido que se desliza y botones fijos abajo. */
@Composable
fun Page(bottom: (@Composable ColumnScope.() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp),
            content = content,
        )
        if (bottom != null) Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 14.dp), content = bottom)
    }
}

@Composable
fun BigButton(text: String, tag: String, enabled: Boolean = true, color: Color = Ink, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp).testTag(tag),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = OnInk, disabledContainerColor = Shade, disabledContentColor = InkSoft),
    ) { Text(text, fontSize = 21.sp, fontFamily = Display, textAlign = TextAlign.Center) }
}

@Composable
fun GhostButton(text: String, tag: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(tag),
        shape = RoundedCornerShape(14.dp), border = BorderStroke(2.dp, Ink),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink, textAlign = TextAlign.Center) }
}

@Composable
fun Title(text: String) = Text(text, fontSize = 30.sp, lineHeight = 36.sp, fontFamily = Display, color = Ink)

@Composable
fun SectionTitle(text: String) =
    Text(text, fontSize = 20.sp, fontFamily = Display, color = Ink, modifier = Modifier.padding(top = 22.dp, bottom = 8.dp))

@Composable
fun Soft(text: String, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) =
    Text(text, color = InkSoft, fontSize = 15.sp, lineHeight = 20.sp, textAlign = align, modifier = modifier)

/** Tarjeta blanca. */
@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(Paper, RoundedCornerShape(16.dp)).padding(16.dp), content = content)
}

/** Ícono dibujado para la app, del color que se pida (los emojis cambian según el celular). */
@Composable
fun Icono(@DrawableRes res: Int, color: Color = Ink, size: Int = 20, modifier: Modifier = Modifier) {
    Image(painterResource(res), contentDescription = null, modifier = modifier.size(size.dp), colorFilter = ColorFilter.tint(color))
}

fun categoryIcon(cat: String): Int = when (cat) {
    "Hogar" -> R.drawable.i_casa
    "Tecnología" -> R.drawable.i_celular
    "Cultura" -> R.drawable.i_libro
    "Vida diaria" -> R.drawable.i_taza
    "Comida" -> R.drawable.i_cubiertos
    "Amor" -> R.drawable.i_corazon
    "Exes" -> R.drawable.i_roto
    "Infidelidad" -> R.drawable.i_antifaz
    "Citas" -> R.drawable.i_brindis
    "En pareja" -> R.drawable.i_anillos
    "Plata y pareja" -> R.drawable.i_plata
    "Mentiras" -> R.drawable.i_nariz
    "Baño" -> R.drawable.i_bano
    "Sueño" -> R.drawable.i_luna
    "Miedos" -> R.drawable.i_arana
    "Supersticiones" -> R.drawable.i_herradura
    "Paranormal" -> R.drawable.i_fantasma
    "Extraterrestres" -> R.drawable.i_ovni
    "Peleas" -> R.drawable.i_golpe
    "Picante", "En la cama" -> R.drawable.i_fuego
    "Propia" -> R.drawable.i_lapiz
    "Suave" -> R.drawable.i_parche
    else -> R.drawable.i_datos
}

@Composable
fun Chip(text: String, selected: Boolean, tag: String, modifier: Modifier = Modifier, @DrawableRes icon: Int? = null, onClick: () -> Unit) {
    val tint = if (selected) OnInk else Ink
    Row(
        modifier.padding(end = 8.dp, bottom = 8.dp).clip(RoundedCornerShape(12.dp)).background(if (selected) Ink else Shade)
            .clickable(onClick = onClick).semantics { this.selected = selected }.testTag(tag).padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icono(icon, tint)
        Text(text, Modifier.padding(start = if (icon != null) 8.dp else 0.dp), color = tint, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
    }
}

fun modeIcon(m: Mode): Int = when (m) {
    Mode.DATOS -> R.drawable.i_datos
    Mode.COMBO -> R.drawable.i_combo
    Mode.GENERO -> R.drawable.i_genero
    Mode.MASMENOS -> R.drawable.i_masmenos
    Mode.PARCHE -> R.drawable.i_parche
}

/** Opción grande con ícono, título y explicación corta. */
@Composable
fun ModeRow(m: Mode, desc: String, selected: Boolean, onClick: () -> Unit) {
    val fg = if (selected) OnInk else Ink
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(if (selected) Ink else Shade)
            .clickable(onClick = onClick).semantics { this.selected = selected }.testTag("modo-$m").padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icono(modeIcon(m), fg, 28)
        Column(Modifier.padding(start = 14.dp)) {
            Text(m.title, fontSize = 18.sp, fontFamily = Display, color = fg)
            Text(desc, fontSize = 14.sp, lineHeight = 18.sp, color = fg)
        }
    }
}

/** Sello de las encuestas poco confiables. */
@Composable
fun GossipSeal(modifier: Modifier = Modifier) {
    Row(modifier.background(Red, RoundedCornerShape(8.dp)).padding(horizontal = 10.dp, vertical = 5.dp).testTag("chismoso"), verticalAlignment = Alignment.CenterVertically) {
        Icono(R.drawable.i_chisme, OnInk, 18)
        Text("Dato chismoso", Modifier.padding(start = 6.dp), color = OnInk, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

/** Botón pequeño con solo un ícono. */
@Composable
fun IconAction(@DrawableRes icon: Int, desc: String, tag: String, enabled: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).clickable(enabled = enabled, onClick = onClick).semantics { contentDescription = desc }.testTag(tag),
        contentAlignment = Alignment.Center,
    ) { Icono(icon, if (enabled) Ink else InkSoft.copy(alpha = 0.3f)) }
}

@Composable
fun SwitchRow(title: String, desc: String, checked: Boolean, tag: String, @DrawableRes icon: Int, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).background(Paper, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icono(icon, size = 24)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, fontSize = 16.sp)
            if (desc.isNotEmpty()) Soft(desc, Modifier.padding(top = 2.dp, end = 8.dp))
        }
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.semantics { contentDescription = title }.testTag(tag))
    }
}

/** Ficha redonda del jugador; [label] sale de [badgeLabels]. */
@Composable
fun Badge(label: String, player: Int, size: Int = 34) {
    Box(Modifier.size(size.dp).background(PlayerColors[player % PlayerColors.size], CircleShape), contentAlignment = Alignment.Center) {
        Text(label, color = White, fontWeight = FontWeight.Bold, fontSize = (size * if (label.length > 1) 0.38f else 0.45f).sp, maxLines = 1)
    }
}

/** Cómo están los ojos: normales, muy abiertos (acierto exacto) o entrecerrados (nadie estuvo cerca). */
enum class Mood(val open: Float) { NORMAL(1f), WOW(1.2f), HMM(0.45f) }

/**
 * El signo % de Al ojo: los dos círculos son ojos que parpadean. [look] va de 0 (miran a la izquierda) a 1
 * (a la derecha), así siguen el porcentaje que se está escogiendo.
 */
@Composable
fun Eyes(look: Float, modifier: Modifier = Modifier, mood: Mood = Mood.NORMAL) {
    val lid = remember { Animatable(1f) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(kotlin.random.Random.nextLong(2200, 5200))
            lid.animateTo(0.06f, tween(90))
            lid.animateTo(1f, tween(130))
        }
    }
    val open by animateFloatAsState(mood.open, tween(260), label = "ojos")
    val gaze by animateFloatAsState(look.coerceIn(0f, 1f), tween(120), label = "mirada")
    Canvas(modifier) {
        val h = size.height
        val cx = size.width / 2f
        val r = h * 0.23f
        val o = open * lid.value
        drawLine(Red, Offset(cx + h * 0.27f, h * 0.06f), Offset(cx - h * 0.27f, h * 0.94f), h * 0.12f, StrokeCap.Round)
        for (c in listOf(Offset(cx - h * 0.36f, h * 0.32f), Offset(cx + h * 0.36f, h * 0.68f))) {
            fun oval(color: Color, rx: Float, ry: Float, dx: Float = 0f, dy: Float = 0f) =
                drawOval(color, Offset(c.x + dx - rx, c.y + dy - ry), Size(rx * 2, ry * 2))
            val wide = maxOf(1f, open)
            val border = h * 0.055f
            oval(Ink, r * wide + border / 2, r * o + border / 2)
            oval(White, r * wide - border / 2, maxOf(0f, r * o - border / 2))
            val pupil = r * 0.42f
            val dx = (gaze - 0.5f) * 2f * r * 0.40f
            oval(DeepInk, pupil, minOf(pupil, maxOf(0f, r * o - border / 2)), dx)
        }
    }
}

data class Mark(val value: Int, val name: String, val label: String, val player: Int)

/**
 * Regla de 0 a [max]. Con [onChange] se puede arrastrar para escoger [value].
 * En el resultado muestra las fichas de los jugadores ([marks], solo las que estén en [visible]) y el dato real ([real], puede ir animado).
 */
@Composable
fun Ruler(
    max: Int, value: Int? = null, marks: List<Mark> = emptyList(), visible: Set<Int> = emptySet(), real: Float? = null,
    /** Regla de "¿Ellos o ellas?": el cero queda en la mitad. */
    gap: Boolean = false,
    modifier: Modifier = Modifier, onChange: ((Int) -> Unit)? = null,
) {
    val change by rememberUpdatedState(onChange)
    // Las fichas que quedarían encima de otra suben un piso
    val placed = remember(marks, max) {
        val floors = mutableListOf<Float>()
        marks.sortedBy { it.value }.map { m ->
            val x = m.value.toFloat() / max
            var f = floors.indexOfFirst { x - it >= 0.095f }
            if (f < 0) { floors += x; f = floors.size - 1 } else floors[f] = x
            m to f
        }
    }
    val spoken = if (marks.isEmpty()) "Regla de 0 a $max" else marks.filter { it.player in visible }.joinToString { "${it.name}: ${if (gap) Gap.text(it.value) else it.value}" }
    val floors = (placed.maxOfOrNull { it.second } ?: -1) + 1
    val above = if (marks.isEmpty()) 40 else floors * 32 + 14
    Canvas(
        modifier.fillMaxWidth().height((above + 46).dp).testTag("regla").semantics {
            contentDescription = spoken
            if (onChange != null) {
                // Lector de pantalla: se ajusta como cualquier control deslizante
                stateDescription = value?.let { if (gap) Gap.text(it) else "$it" } ?: "Sin escoger"
                progressBarRangeInfo = ProgressBarRangeInfo((value ?: (max / 2)).toFloat(), 0f..max.toFloat(), max - 1)
                setProgress { v -> change?.invoke(v.roundToInt()); true }
            }
        }.pointerInput(onChange != null, max) {
            if (onChange == null) return@pointerInput
            val side = 18.dp.toPx()
            fun at(x: Float) = (((x - side) / (size.width - 2 * side)).coerceIn(0f, 1f) * max).roundToInt()
            awaitEachGesture {
                val down = awaitFirstDown()
                change?.invoke(at(down.position.x)); down.consume()
                while (true) {
                    val ch = awaitPointerEvent().changes.firstOrNull() ?: break
                    if (!ch.pressed) break
                    change?.invoke(at(ch.position.x)); ch.consume()
                }
            }
        },
    ) {
        val side = 18.dp.toPx()
        val w = size.width - 2 * side
        val y = above.dp.toPx()
        fun x(v: Float) = side + w * v / max
        val thick = 10.dp.toPx()
        drawLine(Shade, Offset(side, y), Offset(size.width - side, y), thick, StrokeCap.Round)
        val upTo = real ?: value?.toFloat()
        if (upTo != null) drawLine(if (real != null) Red else Ink, Offset(if (gap) x(Gap.EVEN.toFloat()) else side, y), Offset(x(upTo), y), thick, StrokeCap.Round)
        // Marcas y números
        val step = if (max == 100) 10 else 1
        for (v in 0..max step step) {
            val strong = max != 100 || v % 50 == 0
            drawLine(Ink, Offset(x(v.toFloat()), y + thick), Offset(x(v.toFloat()), y + thick + (if (strong) 9 else 5).dp.toPx()), 2.dp.toPx())
            if (strong) label(if (gap) (if (v == 0) "Ellos" else if (v == 100) "Ellas" else "Igual") else "$v", x(v.toFloat()), y + thick + 24.dp.toPx(), 13.sp.toPx(), Ink)
        }
        if (real != null) drawLine(Red, Offset(x(real), 0f), Offset(x(real), y), 3.dp.toPx())
        val r = 14.dp.toPx()
        placed.forEach { (m, floor) ->
            if (m.player !in visible) return@forEach
            val c = Offset(x(m.value.toFloat()), y - (20 + floor * 32).dp.toPx())
            drawCircle(Yellow, r + 2.dp.toPx(), c)
            drawCircle(PlayerColors[m.player % PlayerColors.size], r, c)
            label(m.label, c.x, c.y + 5.dp.toPx(), (if (m.label.length > 1) 12 else 14).sp.toPx(), White)
        }
        if (value != null) {
            drawCircle(Ink, 17.dp.toPx(), Offset(x(value.toFloat()), y))
            drawCircle(OnInk, 7.dp.toPx(), Offset(x(value.toFloat()), y))
        }
    }
}

private fun DrawScope.label(t: String, x: Float, y: Float, px: Float, color: Color) {
    val p = android.graphics.Paint().apply {
        isAntiAlias = true; isFakeBoldText = true; textAlign = android.graphics.Paint.Align.CENTER; textSize = px
        this.color = android.graphics.Color.rgb((color.red * 255).roundToInt(), (color.green * 255).roundToInt(), (color.blue * 255).roundToInt())
    }
    drawContext.canvas.nativeCanvas.drawText(t, x, y, p)
}

/** Confeti para un acierto exacto y para el final. */
@Composable
fun Confetti() {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) { t.animateTo(1f, tween(2200)) }
    val pieces = remember {
        val rnd = kotlin.random.Random(System.nanoTime())
        List(70) { floatArrayOf(rnd.nextFloat(), rnd.nextFloat() * 0.4f, 0.6f + rnd.nextFloat(), rnd.nextFloat() * 360f, rnd.nextInt(3).toFloat()) }
    }
    val colors = listOf(Ink, Red, White)
    Canvas(Modifier.fillMaxSize()) {
        val p = t.value
        if (p >= 1f) return@Canvas
        pieces.forEach { a ->
            val y = (a[1] - 0.4f + p * a[2] * 1.6f) * size.height
            val x = a[0] * size.width + sin((p * 6 + a[3]).toDouble()).toFloat() * 18f
            rotate(a[3] + p * 540f, Offset(x, y)) {
                drawRect(colors[a[4].toInt()].copy(alpha = 1f - p * 0.6f), Offset(x - 6f, y - 10f), Size(12f, 20f))
            }
        }
    }
}

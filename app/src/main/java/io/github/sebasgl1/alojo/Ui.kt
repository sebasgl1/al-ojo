package io.github.sebasgl1.alojo

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import kotlin.math.sin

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
        colors = ButtonDefaults.buttonColors(containerColor = color, contentColor = Paper, disabledContainerColor = Shade, disabledContentColor = InkSoft),
    ) { Text(text, fontSize = 19.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
}

@Composable
fun GhostButton(text: String, tag: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(tag),
        shape = RoundedCornerShape(14.dp), border = BorderStroke(2.dp, Ink),
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Ink, textAlign = TextAlign.Center) }
}

@Composable
fun Title(text: String) = Text(text, fontSize = 30.sp, lineHeight = 34.sp, fontWeight = FontWeight.Black, color = Ink)

@Composable
fun SectionTitle(text: String) =
    Text(text, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Ink, modifier = Modifier.padding(top = 22.dp, bottom = 8.dp))

@Composable
fun Soft(text: String, modifier: Modifier = Modifier, align: TextAlign = TextAlign.Start) =
    Text(text, color = InkSoft, fontSize = 15.sp, lineHeight = 20.sp, textAlign = align, modifier = modifier)

/** Tarjeta blanca. */
@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth().background(Paper, RoundedCornerShape(16.dp)).padding(16.dp), content = content)
}

@Composable
fun Chip(text: String, selected: Boolean, tag: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier.padding(end = 8.dp, bottom = 8.dp).clip(RoundedCornerShape(12.dp)).background(if (selected) Ink else Shade)
            .clickable(onClick = onClick).testTag(tag).padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (selected) Paper else Ink, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal) }
}

@Composable
fun SwitchRow(title: String, desc: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).background(Paper, RoundedCornerShape(14.dp)).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 16.sp)
            if (desc.isNotEmpty()) Soft(desc, Modifier.padding(top = 2.dp, end = 8.dp))
        }
        Switch(checked = checked, onCheckedChange = onChange, modifier = Modifier.testTag(tag))
    }
}

/** Ficha redonda con la inicial del jugador. */
@Composable
fun Badge(name: String, player: Int, size: Int = 34) {
    Box(Modifier.size(size.dp).background(PlayerColors[player % PlayerColors.size], CircleShape), contentAlignment = Alignment.Center) {
        Text(initial(name), color = Paper, fontWeight = FontWeight.Bold, fontSize = (size * 0.45f).sp)
    }
}

fun initial(name: String) = name.trim().take(1).uppercase()

/**
 * El signo % de Al ojo: los dos círculos son ojos. [look] va de 0 (miran a la izquierda) a 1 (a la derecha),
 * así siguen el porcentaje que se está escogiendo.
 */
@Composable
fun Eyes(look: Float, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val h = size.height
        val cx = size.width / 2f
        val r = h * 0.25f
        val stroke = h * 0.055f
        drawLine(Red, Offset(cx + h * 0.27f, h * 0.06f), Offset(cx - h * 0.27f, h * 0.94f), h * 0.12f, StrokeCap.Round)
        for (c in listOf(Offset(cx - h * 0.36f, h * 0.30f), Offset(cx + h * 0.36f, h * 0.70f))) {
            drawCircle(Paper, r, c)
            drawCircle(Ink, r, c, style = Stroke(stroke))
            val dx = (look.coerceIn(0f, 1f) - 0.5f) * 2f * r * 0.42f
            drawCircle(Ink, r * 0.42f, Offset(c.x + dx, c.y + r * 0.12f))
        }
    }
}

data class Mark(val value: Int, val name: String, val player: Int)

/**
 * Regla de 0 a [max]. Con [onChange] se puede arrastrar para escoger [value].
 * En el resultado muestra las fichas de los jugadores ([marks]) y el dato real ([real], puede ir animado).
 */
@Composable
fun Ruler(
    max: Int, value: Int? = null, marks: List<Mark> = emptyList(), real: Float? = null,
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
    val floors = (placed.maxOfOrNull { it.second } ?: -1) + 1
    val above = if (marks.isEmpty()) 40 else floors * 32 + 14
    Canvas(
        modifier.fillMaxWidth().height((above + 46).dp).testTag("regla").pointerInput(onChange != null, max) {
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
        if (upTo != null) drawLine(if (real != null) Red else Ink, Offset(side, y), Offset(x(upTo), y), thick, StrokeCap.Round)
        // Marcas y números
        val step = if (max == 100) 10 else 1
        for (v in 0..max step step) {
            val strong = max != 100 || v % 50 == 0
            drawLine(Ink, Offset(x(v.toFloat()), y + thick), Offset(x(v.toFloat()), y + thick + (if (strong) 9 else 5).dp.toPx()), 2.dp.toPx())
            if (strong) label("$v", x(v.toFloat()), y + thick + 24.dp.toPx(), 13.sp.toPx(), Ink)
        }
        if (real != null) drawLine(Red, Offset(x(real), 0f), Offset(x(real), y), 3.dp.toPx())
        val r = 14.dp.toPx()
        placed.forEach { (m, floor) ->
            val c = Offset(x(m.value.toFloat()), y - (20 + floor * 32).dp.toPx())
            drawCircle(Yellow, r + 2.dp.toPx(), c)
            drawCircle(PlayerColors[m.player % PlayerColors.size], r, c)
            label(initial(m.name), c.x, c.y + 5.dp.toPx(), 14.sp.toPx(), Paper)
        }
        if (value != null) {
            drawCircle(Ink, 17.dp.toPx(), Offset(x(value.toFloat()), y))
            drawCircle(Paper, 7.dp.toPx(), Offset(x(value.toFloat()), y))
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
    val colors = listOf(Ink, Red, Paper)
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

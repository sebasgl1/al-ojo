package io.github.sebasgl1.alojo

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import java.io.File

/** Imagen con el resultado, para mandarla al grupo. */
object ShareCard {
    private const val W = 1080
    private const val PAD = 80f
    private val INK = Color.parseColor("#141D57")
    private val RED = Color.parseColor("#D92B26")

    fun render(ctx: Context, m: Match): Bitmap {
        val display = ctx.resources.getFont(R.font.lilita_one)
        val rows = m.standings()
        val names = joinNames(m.winners.map { m.players[it] })
        fun paint(size: Float, c: Int, bold: Boolean = true) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size; color = c; typeface = if (bold) display else Typeface.DEFAULT
        }
        val title = StaticLayout.Builder.obtain(names, 0, names.length, paint(110f, RED), (W - 2 * PAD).toInt()).setMaxLines(3)
            .setEllipsize(TextUtils.TruncateAt.END).build()
        val top = 330f + title.height
        val h = (top + 60 + rows.size * 96 + 170).toInt()
        val bmp = Bitmap.createBitmap(W, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#FFCB1F"))
        c.drawText("Al ojo", PAD, 170f, paint(110f, INK))
        c.drawText(if (m.winners.size == 1) "El mejor ojo es de" else "Empate entre", PAD, 280f, paint(46f, INK, false))
        c.save(); c.translate(PAD, 300f); title.draw(c); c.restore()
        c.drawRoundRect(PAD - 20, top, W - PAD + 20, top + 40 + rows.size * 96, 36f, 36f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        rows.forEachIndexed { i, s ->
            val y = top + 85 + i * 96
            val p = paint(48f, INK, s.rank == 1)
            c.drawText("${s.rank}", PAD + 20, y, paint(48f, INK))
            c.drawText(m.players[s.player], PAD + 100, y, p)
            val pts = paint(48f, INK).apply { textAlign = Paint.Align.RIGHT }
            c.drawText("${s.points}", W - PAD - 20, y, pts)
        }
        val what = if (m.options.mode == Mode.PARCHE) "Nuestro parche" else "Datos reales"
        c.drawText("$what, ${m.questions.size} preguntas", PAD, h - 60f, paint(38f, INK, false))
        return bmp
    }

    fun share(ctx: Context, m: Match) {
        val dir = File(ctx.cacheDir, "shares").apply { mkdirs() }
        val file = File(dir, "al-ojo-resultado.png")
        val bmp = render(ctx, m)
        file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.updates", file)
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(send, "Compartir resultado").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}

package io.github.sebasgl1.alojo

import org.json.JSONObject

/** Lee los bancos de preguntas (app/src/main/assets). */
object Bank {
    const val CO = "co"
    const val MUNDO = "mundo"

    val emojis = mapOf(
        "Hogar" to "🏠", "Tecnología" to "📱", "Cultura" to "🎭", "Vida diaria" to "☕", "Amor" to "❤️",
        "Mentiras" to "🤥", "Baño" to "🚽", "Paranormal" to "👻", "Extraterrestres" to "👽", "Peleas" to "🥊",
    )

    fun datos(json: String): List<Question> {
        val o = JSONObject(json)
        val f = o.getJSONObject("fuentes")
        val sources = f.keys().asSequence().associateWith { k ->
            f.getJSONObject(k).let { Source(it.getString("nombre"), it.getString("pais"), it.getInt("anio"), it.getString("url")) }
        }
        val a = o.getJSONArray("preguntas")
        return (0 until a.length()).map { a.getJSONObject(it) }.map { q ->
            Question(q.getString("id"), q.getString("q"), q.getString("cat"), q.getString("ambito"), q.getDouble("p"),
                sources.getValue(q.getString("f")))
        }
    }

    fun parche(json: String): List<Question> {
        val a = JSONObject(json).getJSONArray("preguntas")
        return (0 until a.length()).map { a.getJSONObject(it) }.map { q ->
            val spicy = q.optBoolean("picante", false)
            Question(q.getString("id"), q.getString("q"), if (spicy) "Picante" else "Suave", spicy = spicy)
        }
    }
}

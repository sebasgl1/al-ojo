package io.github.sebasgl1.alojo

import org.json.JSONObject

/** Lee los bancos de preguntas (app/src/main/assets). */
object Bank {
    const val CO = "co"
    const val MUNDO = "mundo"

    /** Categorías que tienen ícono dibujado (ver categoryIcon en Ui.kt). */
    val cats = setOf(
        "Amor", "Exes", "Infidelidad", "Citas", "En pareja", "Plata y pareja", "En la cama",
        "Hogar", "Tecnología", "Cultura", "Vida diaria", "Comida", "Mentiras", "Baño", "Sueño", "Miedos",
        "Supersticiones", "Paranormal", "Extraterrestres", "Peleas",
    )

    /** El paquete "Amor y desamor". */
    val love = setOf("Amor", "Exes", "Infidelidad", "Citas", "En pareja", "Plata y pareja", "En la cama")

    fun datos(json: String) = read(json, "preguntas")

    /** Las de "¿Ellos o ellas?", con el porcentaje de hombres y el de mujeres. */
    fun genero(json: String) = read(json, "genero")

    private fun read(json: String, list: String): List<Question> {
        val o = JSONObject(json)
        val f = o.getJSONObject("fuentes")
        val sources = f.keys().asSequence().associateWith { k ->
            f.getJSONObject(k).let { Source(it.getString("nombre"), it.getString("pais"), it.getInt("anio"), it.getString("url"), it.optBoolean("chisme", false)) }
        }
        val a = o.getJSONArray(list)
        return (0 until a.length()).map { a.getJSONObject(it) }.map { q ->
            Question(q.getString("id"), q.getString("q"), q.getString("cat"), q.getString("ambito"), q.optDouble("p", 0.0),
                sources.getValue(q.getString("f")), q.optBoolean("picante", false), q.optString("tema", ""), q.optString("yo", ""),
                q.optDouble("h", 0.0), q.optDouble("m", 0.0))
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

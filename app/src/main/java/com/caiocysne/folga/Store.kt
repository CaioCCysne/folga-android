package com.caiocysne.folga

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Guarda as matérias no próprio celular (SharedPreferences, em JSON).
 * O formato é o mesmo do backup da versão web: {id, nome, apd, ppa, lim, f, a}.
 */
class Store(context: Context) {
    private val prefs = context.getSharedPreferences("folga", Context.MODE_PRIVATE)

    fun load(): List<Materia> {
        val raw = prefs.getString(KEY, null) ?: return exemplos
        return runCatching { fromJson(raw) }.getOrDefault(exemplos)
    }

    fun save(list: List<Materia>) {
        prefs.edit().putString(KEY, toJson(list)).apply()
    }

    companion object {
        private const val KEY = "materias"

        fun toJson(list: List<Materia>): String {
            val arr = JSONArray()
            list.forEach { m ->
                arr.put(
                    JSONObject()
                        .put("id", m.id)
                        .put("nome", m.nome)
                        .put("apd", m.aulasPorDia)
                        .put("ppa", m.pctPorAula)
                        .put("lim", m.limitePct)
                        .put("f", m.faltas)
                        .put("a", m.atestados)
                )
            }
            return arr.toString()
        }

        /** Lança exceção se o texto não for um backup válido. */
        fun fromJson(raw: String): List<Materia> {
            val arr = JSONArray(raw.trim())
            val out = ArrayList<Materia>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(
                    Materia(
                        id = o.optLong("id", System.currentTimeMillis() + i),
                        nome = o.optString("nome", "Matéria").ifBlank { "Matéria" },
                        aulasPorDia = o.optInt("apd", 2).coerceIn(1, 10),
                        pctPorAula = o.optDouble("ppa", 2.5).let { if (it.isNaN() || it <= 0) 2.5 else it },
                        limitePct = o.optDouble("lim", 25.0).let { if (it.isNaN() || it <= 0) 25.0 else it },
                        faltas = o.optInt("f", 0).coerceAtLeast(0),
                        atestados = o.optInt("a", 0).coerceAtLeast(0),
                    )
                )
            }
            return out
        }
    }
}

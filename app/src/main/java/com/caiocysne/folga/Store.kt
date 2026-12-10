package com.caiocysne.folga

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Guarda as matérias no próprio celular (SharedPreferences, em JSON).
 * O formato é o mesmo do backup da versão web: {id, nome, apd, ppa, lim, f, a}.
 * As notas vão no campo extra "n": {a1, a2, t: [4 TDEs]}; a versão web ignora esse campo.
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

    /** Média mínima para passar (padrão 7,0). */
    fun loadMeta(): Double = prefs.getFloat(KEY_META, 7f).toDouble()

    fun saveMeta(meta: Double) {
        prefs.edit().putFloat(KEY_META, meta.toFloat()).apply()
    }

    companion object {
        private const val KEY = "materias"
        private const val KEY_META = "meta"

        private fun nota(v: Double?): Any = v ?: JSONObject.NULL

        private fun lerNota(o: JSONObject, k: String): Double? =
            if (o.isNull(k)) null else o.optDouble(k).takeUnless { it.isNaN() }?.coerceIn(0.0, 10.0)

        fun toJson(list: List<Materia>): String {
            val arr = JSONArray()
            list.forEach { m ->
                val o = JSONObject()
                    .put("id", m.id)
                    .put("nome", m.nome)
                    .put("apd", m.aulasPorDia)
                    .put("ppa", m.pctPorAula)
                    .put("lim", m.limitePct)
                    .put("f", m.faltas)
                    .put("a", m.atestados)
                if (!m.notas.vazia) {
                    val t = JSONArray()
                    m.notas.tdes.forEach { t.put(nota(it)) }
                    o.put("n", JSONObject().put("a1", nota(m.notas.avp1)).put("a2", nota(m.notas.avp2)).put("t", t))
                }
                arr.put(o)
            }
            return arr.toString()
        }

        /** Lança exceção se o texto não for um backup válido. */
        fun fromJson(raw: String): List<Materia> {
            val arr = JSONArray(raw.trim())
            val out = ArrayList<Materia>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val n = o.optJSONObject("n")
                val notas = if (n == null) Notas() else {
                    val t = n.optJSONArray("t")
                    Notas(
                        avp1 = lerNota(n, "a1"),
                        avp2 = lerNota(n, "a2"),
                        tdes = List(QTD_TDES) { j ->
                            if (t == null || j >= t.length() || t.isNull(j)) null
                            else t.optDouble(j).takeUnless { it.isNaN() }?.coerceIn(0.0, 10.0)
                        },
                    )
                }
                out.add(
                    Materia(
                        id = o.optLong("id", System.currentTimeMillis() + i),
                        nome = o.optString("nome", "Matéria").ifBlank { "Matéria" },
                        aulasPorDia = o.optInt("apd", 2).coerceIn(1, 10),
                        pctPorAula = o.optDouble("ppa", 2.5).let { if (it.isNaN() || it <= 0) 2.5 else it },
                        limitePct = o.optDouble("lim", 25.0).let { if (it.isNaN() || it <= 0) 25.0 else it },
                        faltas = o.optInt("f", 0).coerceAtLeast(0),
                        atestados = o.optInt("a", 0).coerceAtLeast(0),
                        notas = notas,
                    )
                )
            }
            return out
        }
    }
}

package com.caiocysne.folga

import java.util.Locale
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * Uma matéria. Faltas e atestados são guardados em AULAS;
 * os botões da tela somam e tiram um dia inteiro (aulasPorDia).
 */
data class Materia(
    val id: Long,
    val nome: String,
    val aulasPorDia: Int = 2,
    val pctPorAula: Double = 2.5,
    val limitePct: Double = 25.0,
    val faltas: Int = 0,
    val atestados: Int = 0,
) {
    /** Quantas aulas pode faltar (ex.: 25% / 2,5% = 10 aulas). */
    val limiteAulas: Int get() = floor(limitePct / pctPorAula + 1e-9).toInt()

    /** Faltas que contam: cada atestado anula uma falta. */
    val faltasValidas: Int get() = max(0, faltas - atestados)

    /** Faltas que foram anuladas por atestado. */
    val abonadas: Int get() = min(atestados, faltas)

    val restantes: Int get() = limiteAulas - faltasValidas

    fun dias(aulas: Int): Double = aulas.toDouble() / aulasPorDia
    fun pct(aulas: Int): Double = aulas * pctPorAula

    val situacao: Situacao
        get() {
            val l = limiteAulas
            val n = faltasValidas
            return when {
                n > l -> Situacao.REPROVADO
                n == l -> Situacao.NO_LIMITE
                n >= l * 0.75 -> Situacao.ATENCAO
                else -> Situacao.TRANQUILO
            }
        }
}

enum class Situacao(val rotulo: String) {
    TRANQUILO("Tranquilo"),
    ATENCAO("Atenção"),
    NO_LIMITE("No limite"),
    REPROVADO("Reprovado"),
}

private val ptBR: Locale = Locale.forLanguageTag("pt-BR")

/** Número com no máximo 1 casa decimal, em português (2,5). */
fun nf(x: Double): String {
    val r = (x * 10).roundToLong() / 10.0
    return if (r % 1.0 == 0.0) r.toLong().toString() else String.format(ptBR, "%.1f", r)
}

fun textoDias(d: Double): String = nf(d) + if (d == 1.0) " dia" else " dias"

fun textoPct(p: Double): String = nf(p) + "%"

val exemplos = listOf(
    Materia(1, "Cálculo II", faltas = 6, atestados = 2),
    Materia(2, "Estrutura de Dados", faltas = 8),
    Materia(3, "Eletrônica Digital", faltas = 2, atestados = 2),
    Materia(4, "Física Experimental", faltas = 4),
)

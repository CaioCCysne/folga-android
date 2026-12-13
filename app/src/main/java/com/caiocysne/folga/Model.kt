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
    val notas: Notas = Notas(),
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

/** Média com duas casas, como no boletim (7,25). */
fun nf2(x: Double): String = String.format(ptBR, "%.2f", x)

/** Nota digitada: até duas casas, sem zeros sobrando (7,5 · 8,25 · 6,0). */
fun nfNota(x: Double): String {
    val s = String.format(ptBR, "%.2f", x).trimEnd('0')
    return if (s.endsWith(',')) s + "0" else s
}

const val QTD_TDES = 4

/**
 * AVF: Média Final = Média Parcial × 0,5 + AVF × 0,5.
 * Para passar, a média final precisa ser pelo menos 5,0 e a AVF pelo menos 4,0.
 */
const val MEDIA_FINAL_AVF = 5.0
const val NOTA_MINIMA_AVF = 4.0

/** Nota mínima na AVF para passar, dada a média parcial (sempre entre 4 e 10). */
fun notaNecessariaAvf(mediaParcial: Double): Double =
    max(NOTA_MINIMA_AVF, (MEDIA_FINAL_AVF - mediaParcial * 0.5) / 0.5)

/**
 * Notas do semestre de uma matéria. Nota vazia = ainda não saiu.
 * Média Parcial = AVP1 × 0,4 + AVP2 × 0,4 + Média dos TDEs × 0,2
 */
data class Notas(
    val avp1: Double? = null,
    val avp2: Double? = null,
    val tdes: List<Double?> = List(QTD_TDES) { null },
) {
    val vazia: Boolean get() = avp1 == null && avp2 == null && tdes.all { it == null }

    /** Média dos 4 TDEs; os que estão vazios contam como 0. */
    val mediaTdes: Double? get() = if (tdes.all { it == null }) null else tdes.sumOf { it ?: 0.0 } / QTD_TDES

    fun resultado(meta: Double): ResultadoNotas {
        val a1 = avp1
        val mt = mediaTdes
        if (a1 == null || mt == null) return ResultadoNotas.Incompleto
        val a2 = avp2
        if (a2 != null) {
            val m = a1 * 0.4 + a2 * 0.4 + mt * 0.2
            return ResultadoNotas.Media(m, if (m >= meta - 1e-9) SituacaoNota.APROVADO else SituacaoNota.ABAIXO)
        }
        val precisa = (meta - a1 * 0.4 - mt * 0.2) / 0.4
        val s = when {
            precisa <= 0 -> SituacaoNota.GARANTIDO
            precisa <= 6 -> SituacaoNota.TRANQUILO
            precisa <= 10 -> SituacaoNota.ATENCAO
            else -> SituacaoNota.INALCANCAVEL
        }
        return ResultadoNotas.PrecisaAvp2(max(0.0, precisa), s)
    }
}

sealed interface ResultadoNotas {
    val situacao: SituacaoNota

    data object Incompleto : ResultadoNotas {
        override val situacao = SituacaoNota.SEM_NOTAS
    }

    data class Media(val valor: Double, override val situacao: SituacaoNota) : ResultadoNotas {
        /** Nota mínima na AVF quando a média parcial não atinge a meta; null se já passou. */
        val precisaAvf: Double? get() = if (situacao == SituacaoNota.ABAIXO) notaNecessariaAvf(valor) else null
    }
    data class PrecisaAvp2(val nota: Double, override val situacao: SituacaoNota) : ResultadoNotas
}

enum class SituacaoNota(val rotulo: String) {
    SEM_NOTAS("Sem notas"),
    APROVADO("Aprovado"),
    ABAIXO("Abaixo da média"),
    GARANTIDO("Garantido"),
    TRANQUILO("Tranquilo"),
    ATENCAO("Atenção"),
    INALCANCAVEL("Não alcança"),
}

val exemplos = listOf(
    Materia(1, "Cálculo II", faltas = 6, atestados = 2),
    Materia(2, "Estrutura de Dados", faltas = 8),
    Materia(3, "Eletrônica Digital", faltas = 2, atestados = 2),
    Materia(4, "Física Experimental", faltas = 4),
)

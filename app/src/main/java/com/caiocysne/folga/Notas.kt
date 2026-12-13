package com.caiocysne.folga

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Mesmo código de cores das faltas: lima = bem, tangerina = atenção, coral = problema. */
private fun coresNota(s: SituacaoNota, p: Paleta): Pair<Color, Color> = when (s) {
    SituacaoNota.SEM_NOTAS -> p.superficie2 to p.suave
    SituacaoNota.APROVADO, SituacaoNota.GARANTIDO, SituacaoNota.TRANQUILO -> Lima to LimaTinta
    SituacaoNota.ATENCAO -> Tangerina to TangerinaTinta
    SituacaoNota.ABAIXO, SituacaoNota.INALCANCAVEL -> Coral to Branco
}

/** Pontos que a AVP1 e os TDEs já garantiram (de 10). */
private fun Notas.garantidos(): Double = (avp1 ?: 0.0) * 0.4 + (mediaTdes ?: 0.0) * 0.2

@Composable
internal fun ListaNotas(
    lista: List<Materia>,
    meta: Double,
    contentPadding: PaddingValues,
    onMeta: (Double) -> Unit,
    onEditar: (Materia) -> Unit,
) {
    val p = LocalPaleta.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { CartaoMeta(meta, onMeta) }
        item {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 4.dp)) {
                Text("Notas do semestre", color = p.suave, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text(
                    if (lista.size == 1) "1 matéria" else "${lista.size} matérias",
                    color = p.suave, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                )
            }
        }
        items(lista, key = { it.id }) { m ->
            CartaoNotas(m, meta, onEditar = { onEditar(m) })
        }
        item {
            Text(
                "Média parcial = AVP1 × 0,4 + AVP2 × 0,4 + média dos 4 TDEs × 0,2. " +
                    "TDE vazio conta como 0. Sem a AVP2, o app mostra quanto você precisa tirar nela. " +
                    "Se a média parcial ficar abaixo da meta, mostra quanto tirar na AVF: " +
                    "média final = (parcial + AVF) ÷ 2, precisa de 5,0, com AVF de pelo menos 4,0.",
                color = p.suave, fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun CartaoMeta(meta: Double, onMeta: (Double) -> Unit) {
    val p = LocalPaleta.current
    val forma = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(p.superficie)
            .border(1.dp, p.linha, forma)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Média para aprovação", color = p.suave, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(nfNota(meta), color = p.tinta, fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold)
        }
        BotaoContador("−", "Baixar a média para aprovação", p.superficie2, p.tinta, meta > 5.0, { onMeta(meta - 0.5) }, Modifier.width(52.dp))
        Spacer(Modifier.width(6.dp))
        BotaoContador("+", "Subir a média para aprovação", Cobalto, Branco, meta < 10.0, { onMeta(meta + 0.5) }, Modifier.width(52.dp))
    }
}

@Composable
private fun CartaoNotas(m: Materia, meta: Double, onEditar: () -> Unit) {
    val p = LocalPaleta.current
    val forma = RoundedCornerShape(22.dp)
    val n = m.notas
    val r = n.resultado(meta)
    val (cor, corTinta) = coresNota(r.situacao, p)
    val ruim = r.situacao == SituacaoNota.ABAIXO || r.situacao == SituacaoNota.INALCANCAVEL

    val (titulo, valor) = when (r) {
        is ResultadoNotas.Media -> "Média parcial" to nf2(r.valor)
        is ResultadoNotas.PrecisaAvp2 -> "Precisa na AVP2" to nf2(r.nota)
        ResultadoNotas.Incompleto -> "Média parcial" to "–"
    }
    val corValor = when {
        r is ResultadoNotas.Incompleto -> p.suave
        ruim -> p.vermelhoTexto
        r.situacao == SituacaoNota.ATENCAO -> p.tinta
        else -> p.azulTexto
    }
    val fracao = when (r) {
        is ResultadoNotas.Media -> r.valor / 10
        is ResultadoNotas.PrecisaAvp2 -> n.garantidos() / 10
        ResultadoNotas.Incompleto -> 0.0
    }
    val mensagem = when (r) {
        is ResultadoNotas.Media ->
            if (r.situacao == SituacaoNota.APROVADO) "Acima da média de aprovação."
            else "Faltam ${nf2(meta - r.valor)} pontos para a média ${nfNota(meta)}. Você vai para a AVF."
        is ResultadoNotas.PrecisaAvp2 -> when (r.situacao) {
            SituacaoNota.GARANTIDO -> "Você já tem ${nf2(n.garantidos())} pontos: passa mesmo zerando a AVP2."
            SituacaoNota.INALCANCAVEL -> "Passa de 10: não dá para chegar à média só com a AVP2."
            else -> "Você já tem ${nf2(n.garantidos())} pontos. Tire ${nf2(r.nota)} na AVP2 para fechar com ${nfNota(meta)}."
        }
        ResultadoNotas.Incompleto ->
            if (n.vazia) "Toque para lançar as notas." else "Lance a AVP1 e pelo menos um TDE para calcular."
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(p.superficie)
            .border(1.dp, p.linha, forma)
            .clickable(role = Role.Button, onClick = onEditar)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(m.nome, color = p.tinta, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    r.situacao.rotulo,
                    color = corTinta, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(cor)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
            IconButton(onClick = onEditar) {
                Icon(Icons.Filled.Edit, contentDescription = "Lançar notas de ${m.nome}", tint = p.suave)
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(titulo, color = p.suave, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(valor, color = corValor, fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.ExtraBold)
            }
            Text(
                "de 10 · meta ${nfNota(meta)}",
                color = p.suave, fontSize = 13.sp,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        Spacer(Modifier.height(10.dp))
        BarraNota(fracao, meta / 10, cor)
        Spacer(Modifier.height(8.dp))
        Text(mensagem, color = p.suave, fontSize = 13.sp)

        if (r is ResultadoNotas.Media) {
            r.precisaAvf?.let { avf ->
                Spacer(Modifier.height(12.dp))
                CartaoAvf(avf)
            }
        }

        Spacer(Modifier.height(14.dp))
        val lancados = n.tdes.count { it != null }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CaixaNota("AVP1", n.avp1, "peso 40%", Modifier.weight(1f))
            CaixaNota("AVP2", n.avp2, "peso 40%", Modifier.weight(1f))
            CaixaNota("TDEs", n.mediaTdes, "$lancados de $QTD_TDES · 20%", Modifier.weight(1f))
        }
    }
}

/** Quanto tirar na AVF para passar (média final ≥ 5,0 e AVF ≥ 4,0). */
@Composable
private fun CartaoAvf(avf: Double) {
    val p = LocalPaleta.current
    val pisoAvf = avf <= NOTA_MINIMA_AVF + 1e-9
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Tangerina.copy(alpha = 0.16f))
            .border(1.dp, Tangerina.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Precisa na AVF", color = p.suave, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(nf2(avf), color = p.tinta, fontSize = 28.sp, lineHeight = 32.sp, fontWeight = FontWeight.ExtraBold)
        }
        Text(
            if (pisoAvf) "Nota mínima da AVF.\nCom ela, a média final\nfica em ${nfNota(MEDIA_FINAL_AVF)} ou mais."
            else "Média final = (parcial\n+ AVF) ÷ 2 ≥ ${nfNota(MEDIA_FINAL_AVF)}\ne AVF ≥ ${nfNota(NOTA_MINIMA_AVF)}.",
            color = p.suave, fontSize = 12.sp, lineHeight = 15.sp,
        )
    }
}

/** Barra de 0 a 10 com um traço marcando a média de aprovação. */
@Composable
private fun BarraNota(fracao: Double, marca: Double, cor: Color) {
    val p = LocalPaleta.current
    val f = fracao.coerceIn(0.0, 1.0).toFloat()
    val mk = marca.coerceIn(0.0, 1.0).toFloat()
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(16.dp)
            .semantics { contentDescription = "${nf2(fracao * 10)} de 10; média para aprovação ${nfNota(marca * 10)}" },
    ) {
        val h = 10.dp.toPx()
        val y = (size.height - h) / 2
        val raio = CornerRadius(h / 2, h / 2)
        drawRoundRect(p.superficie2, Offset(0f, y), Size(size.width, h), raio)
        if (f > 0f) drawRoundRect(cor, Offset(0f, y), Size(size.width * f, h), raio)
        val w = 3.dp.toPx()
        drawRoundRect(p.tinta, Offset(size.width * mk - w / 2, 0f), Size(w, size.height), CornerRadius(w / 2, w / 2))
    }
}

@Composable
private fun CaixaNota(titulo: String, valor: Double?, detalhe: String, modifier: Modifier) {
    val p = LocalPaleta.current
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(p.superficie2)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(titulo, color = p.suave, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Text(
            valor?.let { nfNota(it) } ?: "–",
            color = if (valor == null) p.suave else p.tinta,
            fontSize = 22.sp, lineHeight = 26.sp, fontWeight = FontWeight.ExtraBold,
        )
        Text(detalhe, color = p.suave, fontSize = 12.sp, lineHeight = 15.sp)
    }
}

private fun lerNota(s: String): Double? = s.replace(',', '.').trim().toDoubleOrNull()?.takeIf { it in 0.0..10.0 }
private fun notaInvalida(s: String): Boolean = s.isNotBlank() && lerNota(s) == null

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EditorNotas(
    m: Materia,
    meta: Double,
    onFechar: () -> Unit,
    onSalvar: (Notas) -> Unit,
) {
    val p = LocalPaleta.current
    var a1 by remember { mutableStateOf(m.notas.avp1?.let(::nfNota) ?: "") }
    var a2 by remember { mutableStateOf(m.notas.avp2?.let(::nfNota) ?: "") }
    val tdes = remember { mutableStateListOf(*Array(QTD_TDES) { i -> m.notas.tdes.getOrNull(i)?.let(::nfNota) ?: "" }) }

    val previa = Notas(lerNota(a1), lerNota(a2), tdes.map(::lerNota))
    val r = previa.resultado(meta)
    val algumInvalido = notaInvalida(a1) || notaInvalida(a2) || tdes.any(::notaInvalida)
    val decimal = KeyboardOptions(keyboardType = KeyboardType.Decimal)

    ModalBottomSheet(
        onDismissRequest = onFechar,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = p.superficie,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 16.dp),
        ) {
            Text(m.nome, color = p.tinta, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Notas de 0 a 10. Deixe vazio o que ainda não saiu.", color = p.suave, fontSize = 13.sp)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(a1, { a1 = it }, label = { Text("AVP1 · 40%") }, singleLine = true, isError = notaInvalida(a1), keyboardOptions = decimal, modifier = Modifier.weight(1f))
                OutlinedTextField(a2, { a2 = it }, label = { Text("AVP2 · 40%") }, singleLine = true, isError = notaInvalida(a2), keyboardOptions = decimal, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(14.dp))
            Text("TDEs · a média dos 4 vale 20%", color = p.suave, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            for (linha in 0 until QTD_TDES / 2) {
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (c in 0 until 2) {
                        val i = linha * 2 + c
                        OutlinedTextField(
                            tdes[i], { tdes[i] = it },
                            label = { Text("TDE ${i + 1}") },
                            singleLine = true, isError = notaInvalida(tdes[i]), keyboardOptions = decimal,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(p.superficie2)
                    .padding(12.dp),
            ) {
                Text("Prévia", color = p.suave, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    when {
                        algumInvalido -> "Use notas de 0 a 10."
                        r is ResultadoNotas.Media && r.precisaAvf != null ->
                            "Média parcial ${nf2(r.valor)} · precisa de ${nf2(r.precisaAvf!!)} na AVF"
                        r is ResultadoNotas.Media -> "Média parcial ${nf2(r.valor)} · ${r.situacao.rotulo.lowercase()}"
                        r is ResultadoNotas.PrecisaAvp2 && r.situacao == SituacaoNota.GARANTIDO -> "Já passou, mesmo zerando a AVP2"
                        r is ResultadoNotas.PrecisaAvp2 -> "Precisa de ${nf2(r.nota)} na AVP2"
                        else -> "Lance a AVP1 e pelo menos um TDE"
                    },
                    color = if (algumInvalido) p.vermelhoTexto else p.tinta,
                    fontSize = 16.sp, fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { a1 = ""; a2 = ""; for (i in tdes.indices) tdes[i] = "" }) {
                    Text("Limpar", color = p.vermelhoTexto, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onFechar) { Text("Cancelar", color = p.tinta) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = { onSalvar(previa) },
                    enabled = !algumInvalido,
                    colors = ButtonDefaults.buttonColors(containerColor = Cobalto, contentColor = Branco),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Salvar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

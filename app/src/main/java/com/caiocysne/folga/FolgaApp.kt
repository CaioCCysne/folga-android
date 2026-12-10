package com.caiocysne.folga

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.util.Calendar
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private enum class Aba { FALTAS, NOTAS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolgaApp(store: Store) {
    val p = LocalPaleta.current
    var lista by remember { mutableStateOf(store.load()) }
    var meta by remember { mutableStateOf(store.loadMeta()) }
    var aba by rememberSaveable { mutableStateOf(Aba.FALTAS) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    var editorAberto by remember { mutableStateOf(false) }
    var editando by remember { mutableStateOf<Materia?>(null) }
    var backupAberto by remember { mutableStateOf(false) }
    var notasDe by remember { mutableStateOf<Materia?>(null) }

    fun atualizar(nova: List<Materia>) {
        lista = nova
        store.save(nova)
    }

    fun avisar(msg: String) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            snackbar.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    fun avisarComDesfazer(msg: String, anterior: List<Materia>) {
        scope.launch {
            snackbar.currentSnackbarData?.dismiss()
            val r = snackbar.showSnackbar(msg, actionLabel = "Desfazer", duration = SnackbarDuration.Short)
            if (r == SnackbarResult.ActionPerformed) atualizar(anterior)
        }
    }

    fun mudar(m: Materia, falta: Boolean, direcao: Int) {
        val d = m.aulasPorDia * direcao
        val nova = if (falta) m.copy(faltas = max(0, m.faltas + d)) else m.copy(atestados = max(0, m.atestados + d))
        atualizar(lista.map { if (it.id == m.id) nova else it })
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        val estourou = nova.situacao == Situacao.NO_LIMITE || nova.situacao == Situacao.REPROVADO
        if (falta && direcao > 0 && estourou && nova.situacao != m.situacao) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            avisar("${m.nome}: limite de faltas atingido")
        }
    }

    // Resumo do topo, conforme a aba
    val resumos: List<Pair<String, String>>
    val rodape: String
    if (aba == Aba.FALTAS) {
        val folgaMinima = lista.minOfOrNull { it.dias(max(0, it.restantes)) } ?: 0.0
        val aulasFaltadas = lista.sumOf { it.faltasValidas }
        val emRisco = lista.count { it.faltasValidas >= it.limiteAulas * 0.75 }
        resumos = listOf(
            nf(folgaMinima) to (if (folgaMinima == 1.0) "dia de folga*" else "dias de folga*"),
            "$aulasFaltadas" to "aulas faltadas",
            "$emRisco" to "em risco",
        )
        rodape = "* na matéria mais apertada"
    } else {
        val resultados = lista.map { it.notas.resultado(meta) }
        val medias = resultados.filterIsInstance<ResultadoNotas.Media>().map { it.valor }
        val aprovadas = resultados.count { it.situacao == SituacaoNota.APROVADO || it.situacao == SituacaoNota.GARANTIDO }
        val emRisco = resultados.count {
            it.situacao == SituacaoNota.ABAIXO || it.situacao == SituacaoNota.ATENCAO || it.situacao == SituacaoNota.INALCANCAVEL
        }
        resumos = listOf(
            (if (medias.isEmpty()) "–" else nf2(medias.average())) to "média geral*",
            "$aprovadas" to if (aprovadas == 1) "aprovada" else "aprovadas",
            "$emRisco" to "em risco",
        )
        rodape = "* das matérias com a AVP2 lançada"
    }

    Scaffold(
        containerColor = p.fundo,
        topBar = {
            Cabecalho(resumos = resumos, rodape = rodape, onMenu = { backupAberto = true })
        },
        bottomBar = {
            Column {
                HorizontalDivider(color = p.linha)
                NavigationBar(containerColor = p.superficie, tonalElevation = 0.dp) {
                    val cores = NavigationBarItemDefaults.colors(
                        selectedIconColor = LimaTinta,
                        selectedTextColor = p.tinta,
                        indicatorColor = Lima,
                        unselectedIconColor = p.suave,
                        unselectedTextColor = p.suave,
                    )
                    NavigationBarItem(
                        selected = aba == Aba.FALTAS,
                        onClick = { aba = Aba.FALTAS },
                        icon = { Icon(Icons.Filled.DateRange, contentDescription = null) },
                        label = { Text("Faltas", fontWeight = FontWeight.SemiBold) },
                        colors = cores,
                    )
                    NavigationBarItem(
                        selected = aba == Aba.NOTAS,
                        onClick = { aba = Aba.NOTAS },
                        icon = { Icon(Icons.Filled.Star, contentDescription = null) },
                        label = { Text("Notas", fontWeight = FontWeight.SemiBold) },
                        colors = cores,
                    )
                }
            }
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                text = { Text("Matéria", fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                onClick = { editando = null; editorAberto = true },
                containerColor = Lima,
                contentColor = LimaTinta,
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        val pad = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = inner.calculateTopPadding() + 16.dp,
            bottom = inner.calculateBottomPadding() + 100.dp,
        )
        if (lista.isEmpty()) {
            Column(
                Modifier.fillMaxSize().padding(inner).padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Logo(Modifier.size(64.dp))
                Spacer(Modifier.height(16.dp))
                Text("Nenhuma matéria ainda", color = p.tinta, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Spacer(Modifier.height(4.dp))
                Text("Toque em “Matéria” para adicionar a primeira.", color = p.suave, fontSize = 15.sp)
            }
        } else if (aba == Aba.NOTAS) {
            ListaNotas(
                lista = lista,
                meta = meta,
                contentPadding = pad,
                onMeta = { nova ->
                    meta = nova.coerceIn(5.0, 10.0)
                    store.saveMeta(meta)
                },
                onEditar = { notasDe = it },
            )
        } else {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = pad,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                        Text("Matérias", color = p.suave, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                        Text(
                            if (lista.size == 1) "1 matéria" else "${lista.size} matérias",
                            color = p.suave, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                        )
                    }
                }
                items(lista, key = { it.id }) { m ->
                    CartaoMateria(
                        m = m,
                        onEditar = { editando = m; editorAberto = true },
                        onMudar = { falta, dir -> mudar(m, falta, dir) },
                    )
                }
                item {
                    Text(
                        "Os botões + e − contam 1 dia inteiro de aula. Cada dia de atestado anula 1 dia de falta. Os dados ficam salvos neste celular.",
                        color = p.suave, fontSize = 13.sp,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }

    notasDe?.let { alvo ->
        EditorNotas(
            m = alvo,
            meta = meta,
            onFechar = { notasDe = null },
            onSalvar = { n ->
                atualizar(lista.map { if (it.id == alvo.id) it.copy(notas = n) else it })
                notasDe = null
                avisar("Notas de ${alvo.nome} salvas")
            },
        )
    }

    if (editorAberto) {
        val atual = editando
        EditorMateria(
            inicial = atual,
            modelo = atual ?: lista.lastOrNull(),
            onFechar = { editorAberto = false },
            onSalvar = { m ->
                // O editor de matéria não mexe nas notas: mantém as que já estavam lançadas.
                atualizar(if (atual == null) lista + m else lista.map { if (it.id == m.id) m.copy(notas = it.notas) else it })
                editorAberto = false
                avisar(if (atual == null) "Matéria adicionada" else "Matéria atualizada")
            },
            onExcluir = {
                if (atual != null) {
                    val anterior = lista
                    atualizar(lista.filter { it.id != atual.id })
                    editorAberto = false
                    avisarComDesfazer("“${atual.nome}” excluída", anterior)
                }
            },
        )
    }

    if (backupAberto) {
        DialogoBackup(
            atual = Store.toJson(lista),
            onFechar = { backupAberto = false },
            onImportar = { texto ->
                val importada = runCatching { Store.fromJson(texto) }.getOrNull()
                if (importada == null) {
                    avisar("Código inválido")
                } else {
                    val anterior = lista
                    atualizar(importada)
                    backupAberto = false
                    avisarComDesfazer("Dados importados", anterior)
                }
            },
            onZerar = {
                val anterior = lista
                atualizar(lista.map { it.copy(faltas = 0, atestados = 0) })
                backupAberto = false
                avisarComDesfazer("Faltas zeradas", anterior)
            },
            onCopiado = { avisar("Código copiado") },
        )
    }
}

@Composable
internal fun Logo(modifier: Modifier = Modifier) {
    Box(
        modifier.clip(RoundedCornerShape(30)).background(Lima),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize(0.6f)) {
            val u = size.width / 38f
            drawRoundRect(Grafite, Offset(5 * u, 9 * u), Size(28 * u, 7 * u), CornerRadius(3.5f * u))
            drawRoundRect(Grafite, Offset(5 * u, 22 * u), Size(16 * u, 7 * u), CornerRadius(3.5f * u))
            drawCircle(Cobalto, radius = 4.5f * u, center = Offset(29 * u, 25.5f * u))
        }
    }
}

private fun semestre(): String {
    val c = Calendar.getInstance()
    val s = if (c.get(Calendar.MONTH) < 6) 1 else 2
    return "Semestre ${c.get(Calendar.YEAR)}.$s"
}

@Composable
private fun Cabecalho(resumos: List<Pair<String, String>>, rodape: String, onMenu: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(Cobalto)
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 22.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Logo(Modifier.size(44.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "Fap-organizer", color = Branco, fontSize = 26.sp, lineHeight = 30.sp,
                    fontWeight = FontWeight.ExtraBold, letterSpacing = (-0.8).sp,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                )
                Text(semestre(), color = Color(0xFFDCE1FF), fontSize = 14.sp)
            }
            IconButton(
                onClick = onMenu,
                modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.13f)),
            ) {
                Icon(Icons.Filled.Menu, contentDescription = "Backup e configurações", tint = Branco)
            }
        }
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            resumos.forEachIndexed { i, (valor, rotulo) ->
                Resumo(valor, rotulo, i == 0, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(rodape, color = Color(0xFFDCE1FF), fontSize = 12.sp)
    }
}

@Composable
private fun Resumo(valor: String, rotulo: String, destaque: Boolean, modifier: Modifier) {
    val fg = if (destaque) LimaTinta else Branco
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (destaque) Lima else Color.White.copy(alpha = 0.12f))
            .padding(12.dp),
    ) {
        Text(valor, color = fg, fontSize = 26.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold)
        Text(rotulo, color = fg, fontSize = 13.sp, lineHeight = 16.sp)
    }
}

private fun coresSituacao(s: Situacao): Pair<Color, Color> = when (s) {
    Situacao.TRANQUILO -> Lima to LimaTinta
    Situacao.ATENCAO -> Tangerina to TangerinaTinta
    Situacao.NO_LIMITE, Situacao.REPROVADO -> Coral to Branco
}

@Composable
private fun CartaoMateria(m: Materia, onEditar: () -> Unit, onMudar: (falta: Boolean, direcao: Int) -> Unit) {
    val p = LocalPaleta.current
    val forma = RoundedCornerShape(22.dp)
    val (cor, corTinta) = coresSituacao(m.situacao)
    val l = m.limiteAulas
    val n = m.faltasValidas

    Column(
        Modifier
            .fillMaxWidth()
            .clip(forma)
            .background(p.superficie)
            .border(1.dp, p.linha, forma)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f)) {
                Text(m.nome, color = p.tinta, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    m.situacao.rotulo,
                    color = corTinta, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(cor)
                        .padding(horizontal = 10.dp, vertical = 3.dp),
                )
            }
            IconButton(onClick = onEditar) {
                Icon(Icons.Filled.Edit, contentDescription = "Editar ${m.nome}", tint = p.suave)
            }
        }

        Spacer(Modifier.height(14.dp))
        Barra(m, cor)
        Spacer(Modifier.height(8.dp))

        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = p.tinta)) { append(textoPct(m.pct(n))) }
                append(" de ${nf(m.limitePct)}% · ${textoDias(m.dias(n))} de ${textoDias(m.dias(l))}")
            },
            color = p.suave, fontSize = 13.sp,
        )
        Text(
            when (m.situacao) {
                Situacao.REPROVADO -> "Passou ${textoPct(m.pct(-m.restantes))} do limite"
                Situacao.NO_LIMITE -> "Não pode faltar mais nenhuma aula"
                else -> "Pode faltar mais ${textoDias(m.dias(m.restantes))} (${m.restantes} aulas)"
            },
            color = p.suave, fontSize = 13.sp,
        )

        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Contador(
                titulo = "Faltas",
                dias = m.dias(m.faltas),
                detalhe = "${m.faltas} aulas · ${textoPct(m.pct(m.faltas))}",
                corNumero = p.vermelhoTexto,
                corMais = Coral,
                podeTirar = m.faltas > 0,
                onMenos = { onMudar(true, -1) },
                onMais = { onMudar(true, 1) },
                modifier = Modifier.weight(1f),
            )
            Contador(
                titulo = "Atestados",
                dias = m.dias(m.atestados),
                detalhe = "anula ${textoPct(m.pct(m.abonadas))}",
                corNumero = p.azulTexto,
                corMais = Cobalto,
                podeTirar = m.atestados > 0,
                onMenos = { onMudar(false, -1) },
                onMais = { onMudar(false, 1) },
                modifier = Modifier.weight(1f),
            )
        }
        if (m.atestados > m.faltas) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Há ${textoDias(m.dias(m.atestados - m.faltas))} de atestado a mais que faltas; eles não contam.",
                color = p.suave, fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun Barra(m: Materia, cor: Color) {
    val p = LocalPaleta.current
    val n = m.faltasValidas
    val den = max(max(m.limiteAulas, n), 1).toFloat()
    val wn = n / den
    val wa = min(m.abonadas, max(0, den.toInt() - n)) / den
    val resto = 1f - wn - wa
    Row(
        Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(50))
            .background(p.superficie2)
            .semantics { contentDescription = "${textoPct(m.pct(n))} de ${nf(m.limitePct)}% usados" },
    ) {
        if (wn > 0f) Box(Modifier.weight(wn).fillMaxHeight().background(cor))
        if (wa > 0f) Box(Modifier.weight(wa).fillMaxHeight().background(p.azulClaro))
        if (resto > 0.0001f) Spacer(Modifier.weight(resto))
    }
}

@Composable
private fun Contador(
    titulo: String,
    dias: Double,
    detalhe: String,
    corNumero: Color,
    corMais: Color,
    podeTirar: Boolean,
    onMenos: () -> Unit,
    onMais: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val p = LocalPaleta.current
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(p.superficie2)
            .padding(12.dp),
    ) {
        Text(titulo, color = p.suave, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Row(verticalAlignment = Alignment.Bottom) {
            Text(nf(dias), color = corNumero, fontSize = 24.sp, lineHeight = 28.sp, fontWeight = FontWeight.ExtraBold)
            Spacer(Modifier.width(4.dp))
            Text(
                if (dias == 1.0) "dia" else "dias",
                color = p.suave, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
        Text(detalhe, color = p.suave, fontSize = 13.sp)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            BotaoContador("−", "Tirar 1 dia de ${titulo.lowercase()}", p.superficie, p.tinta, podeTirar, onMenos, Modifier.weight(1f))
            BotaoContador("+", "Somar 1 dia de ${titulo.lowercase()}", corMais, Branco, true, onMais, Modifier.weight(1f))
        }
    }
}

@Composable
internal fun BotaoContador(
    simbolo: String,
    descricao: String,
    fundo: Color,
    tinta: Color,
    ativo: Boolean,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Box(
        modifier
            .height(44.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (ativo) fundo else fundo.copy(alpha = 0.4f))
            .clickable(enabled = ativo, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = descricao },
        contentAlignment = Alignment.Center,
    ) {
        Text(simbolo, color = if (ativo) tinta else tinta.copy(alpha = 0.4f), fontSize = 22.sp, fontWeight = FontWeight.Bold)
    }
}

private fun String.numero(): Double? = replace(',', '.').trim().toDoubleOrNull()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditorMateria(
    inicial: Materia?,
    modelo: Materia?,
    onFechar: () -> Unit,
    onSalvar: (Materia) -> Unit,
    onExcluir: () -> Unit,
) {
    val p = LocalPaleta.current
    val base = modelo ?: Materia(0, "")
    var nome by remember { mutableStateOf(inicial?.nome ?: "") }
    var apd by remember { mutableStateOf(base.aulasPorDia.toString()) }
    var ppa by remember { mutableStateOf(nf(base.pctPorAula)) }
    var lim by remember { mutableStateOf(nf(base.limitePct)) }
    var faltas by remember { mutableStateOf(if (inicial != null) nf(inicial.dias(inicial.faltas)) else "0") }
    var atestados by remember { mutableStateOf(if (inicial != null) nf(inicial.dias(inicial.atestados)) else "0") }
    var erroNome by remember { mutableStateOf(false) }

    val aulasDia = (apd.numero() ?: 1.0).coerceAtLeast(1.0)
    val pctAula = (ppa.numero() ?: 1.0).coerceAtLeast(0.1)
    val limiteAulas = kotlin.math.floor((lim.numero() ?: 0.0) / pctAula + 1e-9).toInt()

    val decimal = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    val inteiro = KeyboardOptions(keyboardType = KeyboardType.Number)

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
            Text(
                if (inicial == null) "Nova matéria" else "Editar matéria",
                color = p.tinta, fontSize = 20.sp, fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = nome,
                onValueChange = { nome = it.take(60); erroNome = false },
                label = { Text("Nome da matéria") },
                placeholder = { Text("Cálculo II") },
                singleLine = true,
                isError = erroNome,
                supportingText = { if (erroNome) Text("Digite o nome da matéria") },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(apd, { apd = it }, label = { Text("Aulas/dia") }, singleLine = true, keyboardOptions = inteiro, modifier = Modifier.weight(1f))
                OutlinedTextField(ppa, { ppa = it }, label = { Text("% aula") }, singleLine = true, keyboardOptions = decimal, modifier = Modifier.weight(1f))
                OutlinedTextField(lim, { lim = it }, label = { Text("Limite %") }, singleLine = true, keyboardOptions = decimal, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "Cada dia de falta = ${nf(aulasDia * pctAula)}%. Você pode faltar até $limiteAulas aulas " +
                    "(${textoDias(limiteAulas / aulasDia)}). Meio dia (0,5) = 1 aula.",
                color = p.suave, fontSize = 13.sp,
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(faltas, { faltas = it }, label = { Text("Faltas (dias)") }, singleLine = true, keyboardOptions = decimal, modifier = Modifier.weight(1f))
                OutlinedTextField(atestados, { atestados = it }, label = { Text("Atestados (dias)") }, singleLine = true, keyboardOptions = decimal, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (inicial != null) {
                    TextButton(onClick = onExcluir) {
                        Text("Excluir", color = p.vermelhoTexto, fontWeight = FontWeight.Bold)
                    }
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onFechar) { Text("Cancelar", color = p.tinta) }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {
                        val n = nome.trim()
                        if (n.isEmpty()) {
                            erroNome = true
                        } else {
                            val a = (apd.numero() ?: 2.0).roundToInt().coerceIn(1, 10)
                            onSalvar(
                                Materia(
                                    id = inicial?.id ?: System.currentTimeMillis(),
                                    nome = n,
                                    aulasPorDia = a,
                                    pctPorAula = (ppa.numero() ?: 2.5).coerceIn(0.1, 100.0),
                                    limitePct = (lim.numero() ?: 25.0).coerceIn(1.0, 100.0),
                                    faltas = ((faltas.numero() ?: 0.0).coerceAtLeast(0.0) * a).roundToInt(),
                                    atestados = ((atestados.numero() ?: 0.0).coerceAtLeast(0.0) * a).roundToInt(),
                                )
                            )
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Cobalto, contentColor = Branco),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Salvar", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun DialogoBackup(
    atual: String,
    onFechar: () -> Unit,
    onImportar: (String) -> Unit,
    onZerar: () -> Unit,
    onCopiado: () -> Unit,
) {
    val p = LocalPaleta.current
    val clipboard = LocalClipboardManager.current
    var texto by remember { mutableStateOf(atual) }

    AlertDialog(
        onDismissRequest = onFechar,
        containerColor = p.superficie,
        title = { Text("Backup", color = p.tinta, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                Text(
                    "Copie este código para guardar seus dados ou levar para outro celular. " +
                        "Para restaurar, cole um código e toque em Importar. Também aceita o backup da versão web.",
                    color = p.suave, fontSize = 14.sp,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = texto,
                    onValueChange = { texto = it },
                    minLines = 4,
                    maxLines = 8,
                    textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 12.sp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    TextButton(onClick = { clipboard.setText(AnnotatedString(texto)); onCopiado() }) { Text("Copiar") }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onZerar) { Text("Zerar faltas", color = p.vermelhoTexto) }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onImportar(texto) },
                colors = ButtonDefaults.buttonColors(containerColor = Cobalto, contentColor = Branco),
            ) { Text("Importar") }
        },
        dismissButton = {
            TextButton(onClick = onFechar) { Text("Fechar", color = p.tinta) }
        },
    )
}

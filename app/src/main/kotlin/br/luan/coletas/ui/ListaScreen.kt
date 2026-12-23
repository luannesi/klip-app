package br.luan.coletas.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.luan.coletas.Coleta
import br.luan.coletas.Envio
import br.luan.coletas.Modelo
import br.luan.coletas.NotaVoz
import br.luan.coletas.Periodo
import br.luan.coletas.Ui
import br.luan.familia.AppFilterChip
import br.luan.familia.AppIcons
import br.luan.familia.AppTopBar
import br.luan.familia.BottomActions
import br.luan.familia.EmptyState
import br.luan.familia.Familia
import br.luan.familia.FilterRow
import br.luan.familia.IconAction
import br.luan.familia.InlineNotice
import br.luan.familia.LineIcon
import br.luan.familia.NoticeKind
import br.luan.familia.PrimaryButton
import br.luan.familia.QuietButton
import br.luan.familia.SearchField
import br.luan.familia.SectionLabel
import br.luan.familia.Space
import br.luan.familia.ZenFocus
import br.luan.familia.ZenHome
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaScreen(modelo: Modelo, onAjustes: () -> Unit) {
    val ui by modelo.ui.collectAsStateWithLifecycle()
    val envio by Envio.estado.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    val escopo = rememberCoroutineScope()
    val aviso = remember { SnackbarHostState() }
    var selecao by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var aberta by remember { mutableStateOf<Janela?>(null) }
    val marcadas = ui.coletas.filter { it.id in selecao }

    // No Zen, a lista é uma segunda tela, aberta pelo link.
    var todas by rememberSaveable { mutableStateOf(false) }
    val zen = ui.modo.isUltra
    BackHandler(zen && todas) { todas = false }
    BackHandler(marcadas.isNotEmpty()) { selecao = emptyList() }

    fun excluir(coletas: List<Coleta>) {
        modelo.excluir(coletas)
        selecao = emptyList()
        escopo.launch {
            val r = aviso.showSnackbar(excluidas(coletas), "Desfazer", duration = SnackbarDuration.Long)
            if (r == SnackbarResult.ActionPerformed) modelo.restaurar(coletas) else modelo.sincronizar()
        }
    }

    fun tocar(c: Coleta) =
        when {
            marcadas.isNotEmpty() -> selecao = if (c.id in selecao) selecao - c.id else selecao + c.id
            ui.modo.isFull -> aberta = Janela.Opcoes(c)
            else -> aberta = abrir(contexto, c)
        }

    val falar = { contexto.startActivity(Intent(contexto, NotaVoz::class.java)) }

    if (zen && !todas) {
        ZenInicio(ui, envio, modelo, onAjustes, { todas = true }, falar) { aberta = abrir(contexto, it) }
    } else {
        Scaffold(
            snackbarHost = { SnackbarHost(aviso) },
            topBar = {
                if (marcadas.isEmpty()) {
                    AppTopBar(if (zen) "Coletas" else "Klip", onBack = if (zen) ({ todas = false }) else null) {
                        if (!zen) IconAction(AppIcons.Settings, "Ajustes", onAjustes)
                    }
                } else {
                    AppTopBar(
                        if (marcadas.size == 1) "1 selecionada" else "${marcadas.size} selecionadas",
                        navigation = { IconAction(AppIcons.X, "Cancelar seleção", { selecao = emptyList() }) },
                    ) {
                        IconAction(AppIcons.Check, "Selecionar todas", { selecao = ui.coletas.map { it.id } })
                        IconAction(AppIcons.Trash2, "Excluir selecionadas", { excluir(marcadas) })
                    }
                }
            },
            bottomBar = {
                if (!zen && marcadas.isEmpty()) {
                    BottomActions { PrimaryButton("Nota de voz", falar, Modifier.weight(1f), AppIcons.Mic) }
                }
            },
        ) { margem ->
            Column(Modifier.fillMaxSize().padding(margem)) {
                Situacao(ui, envio, modelo::sincronizar, onAjustes)
                if (!zen) SearchField(ui.termo, modelo::buscar)
                if (ui.modo.isFull) Filtros(ui, modelo)
                PullToRefreshBox(isRefreshing = envio.ocupado, onRefresh = modelo::sincronizar, modifier = Modifier.weight(1f)) {
                    Lista(ui, selecao, ::tocar, { c -> if (ui.modo.isFull) selecao = selecao + c.id else aberta = Janela.Opcoes(c) }) {
                        excluir(listOf(it))
                    }
                }
            }
        }
    }

    Janelas(aberta, modelo, onExcluir = { excluir(listOf(it)) }) { aberta = it }
}

/** Zen: a última coleta e um botão para abri-la. */
@Composable
private fun ZenInicio(
    ui: Ui,
    envio: Envio.Estado,
    modelo: Modelo,
    onAjustes: () -> Unit,
    onTodas: () -> Unit,
    onFalar: () -> Unit,
    onAbrir: (Coleta) -> Unit,
) {
    val c = ui.coletas.firstOrNull()
    ZenHome(
        onSettings = onAjustes,
        notice = { Situacao(ui, envio, modelo::sincronizar, onAjustes, margem = Modifier) },
        link = if (ui.coletas.size > 1) "Ver as ${ui.coletas.size} coletas" else null,
        onLink = onTodas,
        action = {
            if (c != null) {
                PrimaryButton("Abrir", { onAbrir(c) }, Modifier.fillMaxWidth())
            } else {
                PrimaryButton("Nota de voz", onFalar, Modifier.fillMaxWidth(), AppIcons.Mic)
            }
        },
    ) {
        if (c != null) {
            val hora = SimpleDateFormat("HH:mm", Locale.US).format(Date(c.ts))
            ZenFocus(
                c.resumo,
                label = "Última coleta",
                support = "${c.plataforma}, ${dia(c.ts).lowercase()} às $hora",
                onClick = { onAbrir(c) },
            )
        } else if (ui.carregado) {
            ZenFocus("Nada guardado ainda", support = "Em outro app, toque em Compartilhar e escolha Klip.")
        }
    }
}

private fun excluidas(l: List<Coleta>): String =
    when {
        l.size > 1 -> "${l.size} coletas excluídas"
        l[0].url != null -> "Link excluído"
        l[0].imagem != null -> "Print excluído"
        else -> "Coleta excluída"
    }

/** Sincronização em uma linha discreta. No Zen, só aparece quando precisa de atenção. */
@Composable
private fun Situacao(
    ui: Ui,
    envio: Envio.Estado,
    onSincronizar: () -> Unit,
    onAjustes: () -> Unit,
    margem: Modifier = Modifier.padding(horizontal = Space.screen).padding(bottom = Space.s),
) {
    if (!ui.sincroniza) {
        if (!ui.modo.isUltra) {
            InlineNotice("As coletas ficam só neste celular.", margem) { QuietButton("Configurar repositório", onAjustes) }
        }
        return
    }
    if (envio.erro.isNotEmpty() && ui.pendentes > 0) {
        InlineNotice(envio.erro, margem, title = "Sem sincronizar", kind = NoticeKind.WARNING) {
            QuietButton("Tentar de novo", onSincronizar)
            QuietButton("Ajustes", onAjustes)
        }
        return
    }
    if (ui.modo.isUltra) return
    val texto =
        when {
            envio.ocupado -> "Sincronizando…"
            ui.pendentes > 0 -> "${ui.pendentes} ${if (ui.pendentes == 1) "pendente" else "pendentes"}"
            envio.ultima > 0 -> "Sincronizado às " + SimpleDateFormat("HH:mm", Locale.US).format(Date(envio.ultima))
            else -> "Tudo enviado"
        }
    Text(texto, margem, style = MaterialTheme.typography.bodyMedium, color = Familia.tokens.text2)
}

@Composable
private fun Filtros(ui: Ui, modelo: Modelo) {
    var menu by remember { mutableStateOf(false) }
    FilterRow {
        Box {
            AppFilterChip(ui.periodo != Periodo.TUDO, ui.periodo.nome, { menu = true }, leading = { LineIcon(AppIcons.Calendar, null) })
            DropdownMenu(menu, { menu = false }) {
                Periodo.entries.forEach { p ->
                    DropdownMenuItem({ Text(p.nome) }, {
                        menu = false
                        modelo.periodo(p)
                    })
                }
            }
        }
        AppFilterChip(ui.plataforma == null, "Todas", { modelo.plataforma(null) })
        ui.plataformas.forEach { p -> AppFilterChip(ui.plataforma == p, p, { modelo.plataforma(p) }) }
    }
}

@Composable
private fun Lista(ui: Ui, selecao: List<String>, onTocar: (Coleta) -> Unit, onSegurar: (Coleta) -> Unit, onExcluir: (Coleta) -> Unit) {
    val dias = remember(ui.coletas) { ui.coletas.groupBy { dia(it.ts) } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Space.xxl)) {
        if (ui.coletas.isEmpty() && ui.carregado) {
            item {
                if (ui.filtrando) {
                    EmptyState("Nada encontrado", "Tente outra palavra ou tire os filtros.")
                } else {
                    EmptyState("Nenhuma coleta ainda", "Em outro app, toque em Compartilhar e escolha Klip.")
                }
            }
        }
        dias.forEach { (dia, coletas) ->
            item(dia) { SectionLabel(dia) }
            items(coletas, key = { it.id }) { c ->
                Deslizavel(ativo = selecao.isEmpty(), onExcluir = { onExcluir(c) }) {
                    Linha(c, if (selecao.isEmpty()) null else c.id in selecao, { onTocar(c) }, { onSegurar(c) })
                }
            }
        }
    }
}

private fun dia(ts: Long): String {
    val f = SimpleDateFormat("d 'de' MMMM 'de' yyyy", Locale.forLanguageTag("pt-BR"))
    val agora = System.currentTimeMillis()
    return when (val d = f.format(Date(ts))) {
        f.format(Date(agora)) -> "Hoje"
        f.format(Date(agora - 86_400_000)) -> "Ontem"
        else -> d
    }
}

/** Arrastar para a esquerda exclui, sempre com Desfazer. */
@Composable
private fun Deslizavel(ativo: Boolean, onExcluir: () -> Unit, conteudo: @Composable () -> Unit) {
    val escopo = rememberCoroutineScope()
    val estado = rememberSwipeToDismissBoxState()
    SwipeToDismissBox(
        state = estado,
        enableDismissFromStartToEnd = false,
        gesturesEnabled = ativo,
        onDismiss = {
            onExcluir()
            escopo.launch { estado.reset() }
        },
        backgroundContent = {
            Row(
                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.errorContainer).padding(horizontal = Space.screen),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) { LineIcon(AppIcons.Trash2, null, tint = Familia.tokens.danger) }
        },
    ) { conteudo() }
}

package br.luan.coletas.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.luan.coletas.Coleta
import br.luan.coletas.Imagens
import br.luan.coletas.Modelo
import br.luan.coletas.nucleo.Etiquetas
import br.luan.familia.ActionRow
import br.luan.familia.AppDialog
import br.luan.familia.AppFilterChip
import br.luan.familia.AppIcons
import br.luan.familia.AppTopBar
import br.luan.familia.Familia
import br.luan.familia.SendTo
import br.luan.familia.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** O que está aberto por cima da lista. */
sealed interface Janela {
    val coleta: Coleta

    data class Opcoes(override val coleta: Coleta) : Janela

    data class Texto(override val coleta: Coleta) : Janela

    data class Nota(override val coleta: Coleta) : Janela

    data class Print(override val coleta: Coleta) : Janela

    data class Lido(override val coleta: Coleta) : Janela

    data class Etiquetar(override val coleta: Coleta) : Janela

    data class Enviar(override val coleta: Coleta) : Janela
}

/** Abre o link no navegador ou devolve a janela que mostra o print ou o texto. */
fun abrir(contexto: Context, c: Coleta): Janela? {
    if (c.url == null) return if (c.imagem != null) Janela.Print(c) else Janela.Texto(c)
    runCatching { contexto.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(c.url))) }
        .onFailure { Toast.makeText(contexto, "Nenhum app abre este link", Toast.LENGTH_SHORT).show() }
    return null
}

/** Um print vai como imagem, e o texto lido nele serve aos apps que só aceitam texto. Um link leva o título para as listas e notas. */
@Composable
private fun Enviar(c: Coleta, fechar: () -> Unit) {
    val contexto = LocalContext.current
    if (c.imagem != null && c.url == null) {
        val uri = remember(c.id) { Imagens.uri(contexto, c.imagem) }
        SendTo(c.lido, files = listOf(uri), type = "image/jpeg", onDismiss = fechar)
    } else {
        val texto = c.url ?: c.texto
        val comTitulo = listOfNotNull(c.titulo?.takeIf { it.isNotBlank() }, texto).joinToString("\n")
        SendTo(texto, subject = c.titulo, textFor = { comTitulo }, onDismiss = fechar)
    }
}

@Composable
fun Janelas(aberta: Janela?, modelo: Modelo, onExcluir: (Coleta) -> Unit, mudar: (Janela?) -> Unit) {
    val fechar = { mudar(null) }
    when (aberta) {
        null -> Unit
        is Janela.Opcoes -> Opcoes(aberta.coleta, onExcluir, mudar)
        is Janela.Print -> Print(aberta.coleta, fechar)
        is Janela.Texto ->
            AppDialog(aberta.coleta.plataforma, fechar, "Fechar", fechar, dismiss = null) {
                SelectionContainer(Modifier.verticalScroll(rememberScrollState())) {
                    Text(aberta.coleta.texto.orEmpty(), style = MaterialTheme.typography.bodyLarge, color = Familia.tokens.text)
                }
            }
        is Janela.Lido -> {
            val contexto = LocalContext.current
            AppDialog("Texto do print", fechar, "Copiar", {
                val area = contexto.getSystemService(ClipboardManager::class.java)
                area.setPrimaryClip(ClipData.newPlainText("Texto do print", aberta.coleta.lido))
                fechar()
            }, dismiss = "Fechar") {
                SelectionContainer(Modifier.verticalScroll(rememberScrollState())) {
                    Text(aberta.coleta.lido.orEmpty(), style = MaterialTheme.typography.bodyLarge, color = Familia.tokens.text)
                }
            }
        }
        is Janela.Etiquetar -> {
            val ui by modelo.ui.collectAsStateWithLifecycle()
            JanelaEtiquetas(
                "Etiquetas",
                Etiquetas.ler(aberta.coleta.etiquetas),
                ui.etiquetas,
                fechar,
            ) { modelo.etiquetar(aberta.coleta, it) }
        }
        is Janela.Enviar -> Enviar(aberta.coleta, fechar)
        is Janela.Nota -> {
            var nota by rememberSaveable(aberta.coleta.id) { mutableStateOf(aberta.coleta.nota.orEmpty()) }
            AppDialog("Nota", fechar, "Salvar", {
                modelo.nota(aberta.coleta, nota)
                fechar()
            }) {
                OutlinedTextField(
                    value = nota,
                    onValueChange = { nota = it },
                    placeholder = { Text("Por que salvei isto?") },
                    minLines = 2,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Opcoes(c: Coleta, onExcluir: (Coleta) -> Unit, mudar: (Janela?) -> Unit) {
    val contexto = LocalContext.current
    ModalBottomSheet({ mudar(null) }, containerColor = Familia.tokens.surface) {
        Column(Modifier.navigationBarsPadding().padding(bottom = Space.l)) {
            Text(
                c.resumo,
                Modifier.padding(horizontal = Space.screen, vertical = Space.s),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (c.url != null) ActionRow("Abrir link", { mudar(abrir(contexto, c)) }, icon = AppIcons.ExternalLink)
            if (c.imagem != null) ActionRow("Ver print", { mudar(Janela.Print(c)) }, icon = AppIcons.Image)
            if (c.texto != null) ActionRow("Ver texto", { mudar(Janela.Texto(c)) }, icon = AppIcons.Text)
            if (!c.lido.isNullOrBlank()) ActionRow("Texto do print", { mudar(Janela.Lido(c)) }, icon = AppIcons.ScanText)
            ActionRow("Etiquetas", { mudar(Janela.Etiquetar(c)) }, icon = AppIcons.Tag, summary = c.etiquetas)
            ActionRow(if (c.nota.isNullOrBlank()) "Adicionar nota" else "Editar nota", { mudar(Janela.Nota(c)) }, icon = AppIcons.Pencil)
            ActionRow("Compartilhar", { mudar(Janela.Enviar(c)) }, icon = AppIcons.Share2)
            ActionRow("Excluir", {
                onExcluir(c)
                mudar(null)
            }, icon = AppIcons.Trash2, danger = true)
        }
    }
}

/** Escolhe entre as etiquetas em uso ou digita novas, separadas por vírgula. */
@Composable
internal fun JanelaEtiquetas(
    titulo: String,
    atuais: List<String>,
    emUso: List<String>,
    fechar: () -> Unit,
    salvar: (List<String>) -> Unit,
) {
    var escolhidas by rememberSaveable { mutableStateOf(atuais) }
    var novas by rememberSaveable { mutableStateOf("") }
    AppDialog(titulo, fechar, "Salvar", {
        salvar(escolhidas + Etiquetas.ler(novas))
        fechar()
    }) { CamposEtiquetas(atuais, emUso, escolhidas, { escolhidas = it }, novas, { novas = it }) }
}

/** Fora da janela para ter teste: o simulador trava com um campo de texto dentro de uma janela. */
@Composable
internal fun CamposEtiquetas(
    atuais: List<String>,
    emUso: List<String>,
    escolhidas: List<String>,
    escolher: (List<String>) -> Unit,
    novas: String,
    digitar: (String) -> Unit,
) {
    Column(Modifier.verticalScroll(rememberScrollState())) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
            (atuais + emUso).distinctBy(Etiquetas::simples).forEach { e ->
                AppFilterChip(e in escolhidas, e, { escolher(if (e in escolhidas) escolhidas - e else escolhidas + e) })
            }
        }
        OutlinedTextField(
            value = novas,
            onValueChange = digitar,
            label = { Text("Nova etiqueta") },
            placeholder = { Text("tese, para ler") },
            singleLine = true,
            shape = MaterialTheme.shapes.small,
            modifier = Modifier.fillMaxWidth().padding(top = Space.s),
        )
    }
}

@Composable
private fun Print(c: Coleta, fechar: () -> Unit) {
    Dialog(fechar, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize(), color = Familia.tokens.bg) {
            Column {
                AppTopBar("Print", onBack = fechar)
                val imagem by produceState<ImageBitmap?>(null, c.imagem) {
                    value = withContext(Dispatchers.IO) { c.imagem?.let { Imagens.miniatura(it, 1080)?.asImageBitmap() } }
                }
                imagem?.let {
                    Image(
                        it,
                        "Print salvo de ${c.plataforma}",
                        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                        contentScale = ContentScale.FillWidth,
                    )
                }
            }
        }
    }
}

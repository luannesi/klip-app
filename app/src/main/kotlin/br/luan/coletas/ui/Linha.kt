package br.luan.coletas.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.luan.coletas.Coleta
import br.luan.coletas.Imagens
import br.luan.coletas.nucleo.Etiquetas
import br.luan.familia.AppIcons
import br.luan.familia.Familia
import br.luan.familia.LineIcon
import br.luan.familia.Space
import br.luan.familia.ThinDivider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Ícone do tipo da coleta. */
val Coleta.icone: ImageVector
    get() =
        when {
            url != null -> AppIcons.Link
            imagem != null -> AppIcons.Image
            plataforma == "Nota de voz" -> AppIcons.Mic
            else -> AppIcons.Text
        }

/** O que identifica a coleta em até três linhas. */
val Coleta.resumo: String
    get() {
        val curto = texto?.replace(Regex("\\s+"), " ")?.let { if (it.length > 160) it.take(160) + "…" else it }
        return when {
            url != null && !titulo.isNullOrEmpty() -> titulo
            url != null -> if (curto == null) url else "$curto"
            imagem != null -> "Print de tela"
            else -> curto.orEmpty()
        }
    }

/** O começo do texto do print ou, na busca, o pedaço em que a palavra aparece. */
internal fun trecho(lido: String?, termo: String): String? {
    val texto = lido?.replace(Regex("\\s+"), " ")?.trim().orEmpty()
    if (texto.isEmpty()) return null
    val palavra = Etiquetas.simples(termo.trim()).substringBefore(' ')
    // Letra acentuada precomposta vira uma só: as posições nos dois textos são as mesmas.
    val em = if (palavra.isEmpty()) 0 else Etiquetas.simples(texto).indexOf(palavra).coerceAtLeast(0)
    val inicio = if (em < 40) 0 else texto.lastIndexOf(' ', em - 20).coerceAtLeast(0)
    return (if (inicio > 0) "…" else "") + texto.substring(inicio).trim().take(160)
}

/** Uma coleta na lista. [marcada] é nulo fora da seleção. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun Linha(c: Coleta, marcada: Boolean?, termo: String, onTocar: () -> Unit, onSegurar: () -> Unit) {
    val t = Familia.tokens
    Column(
        Modifier
            .background(t.bg)
            .background(if (marcada == true) t.accentTint else Color.Transparent)
            .semantics { if (marcada != null) selected = marcada }
            .combinedClickable(onClick = onTocar, onLongClick = onSegurar, onLongClickLabel = "Mais opções"),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = Space.screen, vertical = Space.m)) {
            LineIcon(if (marcada == true) AppIcons.Check else c.icone, null, tint = if (marcada == true) t.accent else t.text2)
            Column(Modifier.weight(1f).padding(horizontal = Space.l)) {
                Text(c.resumo, style = MaterialTheme.typography.bodyLarge, maxLines = 3, overflow = TextOverflow.Ellipsis)
                if (c.url != null) {
                    Text(
                        c.url,
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.text2,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val trecho = trecho(c.lido, termo)
                if (trecho != null) {
                    Text(
                        trecho,
                        style = MaterialTheme.typography.bodyMedium,
                        color = t.text2,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!c.nota.isNullOrBlank()) {
                    Text(
                        c.nota,
                        Modifier.padding(top = Space.xs),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                val hora = SimpleDateFormat("HH:mm", Locale.US).format(Date(c.ts))
                Text(
                    listOfNotNull(hora, c.plataforma, c.etiquetas, "pendente".takeUnless { c.enviado }).joinToString(" · "),
                    Modifier.padding(top = Space.xs),
                    style = MaterialTheme.typography.bodySmall,
                    color = t.text2,
                )
            }
            if (c.imagem != null) Miniatura(c.imagem)
        }
        ThinDivider(Modifier.padding(horizontal = Space.screen))
    }
}

@Composable
private fun Miniatura(caminho: String) {
    val imagem by produceState<ImageBitmap?>(null, caminho) {
        value = withContext(Dispatchers.IO) { Imagens.miniatura(caminho, 160)?.asImageBitmap() }
    }
    Box(
        Modifier
            .size(52.dp)
            .clip(MaterialTheme.shapes.small)
            .background(Familia.tokens.surface2)
            .border(1.dp, Familia.tokens.border, MaterialTheme.shapes.small),
    ) {
        imagem?.let { Image(it, "Print", Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
    }
}

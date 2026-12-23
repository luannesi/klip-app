package br.luan.coletas.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.luan.coletas.Coleta
import br.luan.coletas.Modelo
import br.luan.familia.AppDialog
import br.luan.familia.AppIcons
import br.luan.familia.AppRow
import br.luan.familia.AppTopBar
import br.luan.familia.EmptyState
import br.luan.familia.IconAction
import br.luan.familia.Space
import br.luan.familia.ThinDivider

@Composable
fun LixeiraScreen(modelo: Modelo, onVoltar: () -> Unit) {
    val ui by modelo.ui.collectAsStateWithLifecycle()
    var apagar by remember { mutableStateOf<List<Coleta>?>(null) }
    Column(Modifier.fillMaxSize()) {
        AppTopBar("Lixeira", onBack = onVoltar) {
            if (ui.lixeira.isNotEmpty()) IconAction(AppIcons.Eraser, "Esvaziar lixeira", { apagar = ui.lixeira })
        }
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = Space.xxl)) {
            if (ui.lixeira.isEmpty()) item { EmptyState("Lixeira vazia", "O que você excluir fica aqui por 30 dias.") }
            items(ui.lixeira, key = { it.id }) { c ->
                AppRow(c.resumo.take(80), summary = c.plataforma, icon = c.icone) {
                    IconAction(AppIcons.Undo2, "Restaurar", { modelo.restaurar(listOf(c)) })
                    IconAction(AppIcons.Trash2, "Excluir de vez", { apagar = listOf(c) })
                }
                ThinDivider(Modifier.padding(horizontal = Space.screen))
            }
        }
    }
    apagar?.let { coletas ->
        AppDialog(if (coletas.size == 1) "Excluir de vez?" else "Esvaziar a lixeira?", { apagar = null }, "Excluir", {
            modelo.apagar(coletas)
            apagar = null
        }, danger = true) { Text("Não dá para desfazer. O histórico do repositório ainda guarda o que já tinha sido enviado.") }
    }
}

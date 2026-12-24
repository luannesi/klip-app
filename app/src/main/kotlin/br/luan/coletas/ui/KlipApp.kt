package br.luan.coletas.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import br.luan.coletas.Modelo

private enum class Tela { LISTA, AJUSTES, LIXEIRA }

@Composable
fun KlipApp(modelo: Modelo) {
    var tela by rememberSaveable { mutableStateOf(Tela.LISTA) }
    BackHandler(tela != Tela.LISTA) { tela = if (tela == Tela.LIXEIRA) Tela.AJUSTES else Tela.LISTA }
    when (tela) {
        Tela.LISTA -> ListaScreen(modelo, onAjustes = { tela = Tela.AJUSTES })
        Tela.AJUSTES -> AjustesScreen(modelo, onVoltar = { tela = Tela.LISTA }, onLixeira = { tela = Tela.LIXEIRA })
        Tela.LIXEIRA -> LixeiraScreen(modelo, onVoltar = { tela = Tela.AJUSTES })
    }
}

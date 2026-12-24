package br.luan.coletas

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.luan.coletas.nucleo.Etiquetas
import br.luan.coletas.nucleo.Git
import br.luan.familia.AppMode
import br.luan.familia.ThemeMode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Periodo(val nome: String, val dias: Int?) {
    TUDO("Qualquer data", null),
    HOJE("Hoje", 0),
    SEMANA("Últimos 7 dias", 6),
    MES("Últimos 30 dias", 29),
}

data class Ui(
    val modo: AppMode,
    val tema: ThemeMode,
    val trava: Boolean,
    val titulos: Boolean,
    val repositorio: Git.Config,
    val sincroniza: Boolean,
    val coletas: List<Coleta> = emptyList(),
    val lixeira: List<Coleta> = emptyList(),
    val plataformas: List<String> = emptyList(),
    val etiquetas: List<String> = emptyList(),
    val pendentes: Int = 0,
    val termo: String = "",
    val plataforma: String? = null,
    val etiqueta: String? = null,
    val periodo: Periodo = Periodo.TUDO,
    val carregado: Boolean = false,
) {
    val filtrando get() = termo.isNotBlank() || plataforma != null || etiqueta != null || periodo != Periodo.TUDO
}

class Modelo(app: Application) : AndroidViewModel(app) {
    private val db = Db.de(app)
    private val ajustes = Ajustes(app)

    private val estado =
        MutableStateFlow(
            Ui(ajustes.modo, ajustes.tema, ajustes.trava, ajustes.titulos, ajustes.repositorio, ajustes.sincronizacao != null),
        )
    val ui: StateFlow<Ui> = estado.asStateFlow()

    init {
        // Cada rodada de sincronização pode ter trazido ou mudado coletas.
        viewModelScope.launch { Envio.estado.collect { if (!it.ocupado) carregar() } }
    }

    fun aoAbrir() =
        viewModelScope.launch {
            withContext(Dispatchers.IO) { db.purgar(System.currentTimeMillis() - PRAZO_LIXEIRA) }
            carregar()
            sincronizar()
        }

    private suspend fun carregar() {
        val u = estado.value
        val lidas =
            withContext(Dispatchers.IO) {
                val desde = u.periodo.dias?.let(Db::inicioDoDia) ?: 0
                u.copy(
                    coletas = db.listar(u.termo, u.plataforma, desde, u.etiqueta),
                    lixeira = db.lixeira(),
                    plataformas = db.plataformas(),
                    etiquetas = db.todasEtiquetas(),
                    pendentes = db.pendentes(),
                )
            }
        // Os filtros podem ter mudado enquanto lia: quem mudou já pediu outra leitura.
        estado.update {
            if (it.termo != u.termo || it.plataforma != u.plataforma || it.etiqueta != u.etiqueta || it.periodo != u.periodo) {
                it
            } else {
                it.copy(
                    coletas = lidas.coletas,
                    lixeira = lidas.lixeira,
                    plataformas = lidas.plataformas,
                    etiquetas = lidas.etiquetas,
                    pendentes = lidas.pendentes,
                    carregado = true,
                )
            }
        }
    }

    fun sincronizar() = Envio.sincronizar(getApplication())

    // Filtros
    private fun filtrar(muda: (Ui) -> Ui) {
        estado.update(muda)
        viewModelScope.launch { carregar() }
    }

    /** Guarda o que foi copiado, como se viesse do menu Compartilhar. */
    suspend fun colar(texto: String): String {
        val frase =
            withContext(Dispatchers.IO) {
                Compartilhar.guardar(getApplication(), Compartilhar.texto(texto.trim(), "Colado", ehSelecao = false))
            }
        carregar()
        return frase
    }

    fun buscar(termo: String) = filtrar { it.copy(termo = termo) }

    fun plataforma(nome: String?) = filtrar { it.copy(plataforma = nome) }

    fun etiqueta(nome: String?) = filtrar { it.copy(etiqueta = nome) }

    fun periodo(p: Periodo) = filtrar { it.copy(periodo = p) }

    // Coletas
    private fun gravar(depois: () -> Unit = {}, acao: () -> Unit) =
        viewModelScope.launch {
            withContext(Dispatchers.IO) { acao() }
            carregar()
            depois()
        }

    /** Só vai para a lixeira. A tela sincroniza depois que passa o tempo de desfazer. */
    fun excluir(coletas: List<Coleta>) = gravar { coletas.forEach { db.paraLixeira(it.id) } }

    fun restaurar(coletas: List<Coleta>) = gravar(::sincronizar) { coletas.forEach { db.restaurar(it.id) } }

    fun apagar(coletas: List<Coleta>) = gravar(::sincronizar) { coletas.forEach(db::apagar) }

    fun nota(c: Coleta, nota: String) = gravar(::sincronizar) { db.nota(c.id, nota.trim()) }

    fun etiquetar(c: Coleta, etiquetas: List<String>) = gravar(::sincronizar) { db.etiquetas(c.id, Etiquetas.gravar(etiquetas)) }

    /** Soma [novas] às etiquetas que cada coleta já tem. */
    fun etiquetar(coletas: List<Coleta>, novas: List<String>) =
        gravar(::sincronizar) {
            coletas.forEach { db.etiquetas(it.id, Etiquetas.gravar(Etiquetas.ler(it.etiquetas) + novas)) }
        }

    // Ajustes
    fun modo(m: AppMode) {
        ajustes.modo = m
        // Um filtro que não aparece na tela não pode continuar escondendo coletas.
        filtrar {
            it.copy(
                modo = m,
                termo = if (m.isUltra) "" else it.termo,
                plataforma = if (m.isFull) it.plataforma else null,
                etiqueta = if (m.isFull) it.etiqueta else null,
                periodo = if (m.isFull) it.periodo else Periodo.TUDO,
            )
        }
    }

    fun tema(t: ThemeMode) {
        ajustes.tema = t
        estado.update { it.copy(tema = t) }
    }

    fun trava(ligada: Boolean) {
        ajustes.trava = ligada
        estado.update { it.copy(trava = ligada) }
    }

    fun titulos(ligado: Boolean) {
        ajustes.titulos = ligado
        estado.update { it.copy(titulos = ligado) }
    }

    /** Confere, grava e testa o repositório. Devolve a frase para mostrar e se deu certo. */
    suspend fun salvarRepositorio(config: Git.Config): Pair<String, Boolean> {
        val vazio = config.repo.isEmpty() && config.token.isEmpty()
        if (!vazio) config.problema()?.let { return it to false }
        withContext(Dispatchers.IO) { ajustes.salvarRepositorio(config) }
        estado.update { it.copy(repositorio = config, sincroniza = !vazio) }
        if (vazio) return "Sincronização desligada. As coletas ficam só neste celular." to true
        val erro = withContext(Dispatchers.IO) { runCatching { Git(config).testar() }.exceptionOrNull() }
        if (erro != null) return (erro.message ?: "Não foi possível conectar") to false
        sincronizar()
        return "Conexão certa. As coletas vão para ${config.repo}." to true
    }

    private companion object {
        const val PRAZO_LIXEIRA = 30L * 24 * 60 * 60 * 1000
    }
}

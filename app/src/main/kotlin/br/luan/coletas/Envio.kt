package br.luan.coletas

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import androidx.compose.foundation.layout.size
import br.luan.coletas.nucleo.ErroPermanente
import br.luan.coletas.nucleo.Git
import br.luan.coletas.nucleo.Md
import br.luan.coletas.nucleo.Nomes
import br.luan.coletas.nucleo.Sync
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import java.util.concurrent.Executors

/** Sincronização nos dois sentidos com o repositório, uma rodada por vez. */
object Envio {
    data class Estado(
        val ocupado: Boolean = false,
        val erro: String = "",
        val resumo: String = "",
        val ultima: Long = 0,
        val completadas: Int = 0,
    )

    private const val LIMITE_IMPORTAR = 60
    private const val ID_TAREFA = 1
    private val fila = Executors.newSingleThreadExecutor()
    private val atual = MutableStateFlow(Estado())
    val estado: StateFlow<Estado> = atual.asStateFlow()

    /** [fim] recebe se vale tentar de novo. [emTarefa]: chamada pelo próprio agendador, que cuida da nova tentativa. */
    fun sincronizar(contexto: Context, emTarefa: Boolean = false, fim: (repetir: Boolean) -> Unit = {}) {
        val c = contexto.applicationContext
        fila.execute {
            if (Completar.novas(c)) atual.update { it.copy(completadas = it.completadas + 1) }
            val repetir = Ajustes(c).sincronizacao?.let { rodada(c, it) } ?: false
            if (!emTarefa) {
                if (repetir) {
                    agendar(c)
                } else {
                    cancelar(c)
                }
            }
            fim(repetir)
            if (Completar.antigas(c)) atual.update { it.copy(completadas = it.completadas + 1) }
        }
    }

    private fun rodada(c: Context, config: Git.Config): Boolean {
        atual.update { it.copy(ocupado = true) }
        return try {
            config.problema()?.let { throw ErroPermanente(it) }
            val git = Git(config)
            git.testar()
            val resumo = Rodada(c, git).executar()
            atual.update { it.copy(ocupado = false, erro = "", resumo = resumo, ultima = System.currentTimeMillis()) }
            false
        } catch (e: ErroPermanente) {
            atual.update { it.copy(ocupado = false, erro = e.message.orEmpty()) }
            false
        } catch (e: Exception) {
            atual.update { it.copy(ocupado = false, erro = e.message ?: "Falha na conexão") }
            true
        }
    }

    /** Tenta de novo quando houver rede, com espera crescente entre as tentativas. */
    private fun agendar(c: Context) {
        val tarefa =
            JobInfo
                .Builder(ID_TAREFA, ComponentName(c, SyncJob::class.java))
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setBackoffCriteria(60_000, JobInfo.BACKOFF_POLICY_EXPONENTIAL)
                .build()
        c.getSystemService(JobScheduler::class.java).schedule(tarefa)
    }

    private fun cancelar(c: Context) = c.getSystemService(JobScheduler::class.java).cancel(ID_TAREFA)

    /** Pasta e nome do arquivo no repositório, sem extensão. O formato não muda: é como as coletas antigas são achadas. */
    internal fun caminhoBase(c: Coleta, remoto: Map<String, String> = emptyMap()): String {
        val quando = Date(c.ts)
        val dia = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(quando)
        val hora = SimpleDateFormat("HH-mm-ss", Locale.US).format(quando)
        val id8 = c.id.take(8)
        val antiga = Nomes.baseAntiga(dia, hora, c.plataforma, id8)
        // O que já está no repositório com o nome antigo continua nele: renomear quebraria links e histórico.
        return if ("$antiga.md" in remoto) antiga else Nomes.base(dia, hora, c.plataforma, id8)
    }

    internal fun gerarMd(c: Coleta, base: String): ByteArray {
        val quando = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(Date(c.ts))
        val imagem = c.imagem?.let { base.substringAfterLast('/') + ".jpg" }
        return Md.gerar(Md.Coleta(c.plataforma, c.titulo, c.url, imagem, c.nota, c.texto, c.etiquetas, c.lido), quando).toByteArray()
    }

    /** Uma rodada completa: compara o app com o repositório e aplica o que mudou, nos dois sentidos. */
    private class Rodada(private val contexto: Context, private val git: Git) {
        private val db = Db.de(contexto)
        private val arvore = git.arvore()
        private val remoto = arvore.blobs
        private val n = Contagem()

        fun executar(): String {
            val conhecidos =
                db
                    .todas()
                    .onEach(::tratar)
                    .map { it.id.take(8) }
                    .toSet()
            importarNovas(conhecidos)
            db.limparResiduos()
            return n.texto()
        }

        private fun tratar(c: Coleta) {
            val base = caminhoBase(c, remoto)
            val md = "$base.md"
            val sha = remoto[md]
            val naLixeira = c.excluido > 0
            val local = if (naLixeira) null else Sync.blobSha(gerarMd(c, base))
            var acao = Sync.decidir(naLixeira, !c.enviado, sha, c.sha, local)
            // Lista parcial do GitHub: não dá para concluir que o arquivo foi apagado.
            if (arvore.incompleta && sha == null && c.sha != null) acao = Sync.Acao.NADA
            when (acao) {
                Sync.Acao.NADA -> Unit
                Sync.Acao.ENVIAR -> {
                    val novo = enviar(c, base)
                    db.enviada(c.id, novo)
                    remoto[md] = novo
                    n.enviadas++
                }
                Sync.Acao.MARCAR_SINCRONIZADO -> db.enviada(c.id, sha)
                Sync.Acao.BAIXAR_EDICAO ->
                    Md.ler(git.baixar(md).decodeToString())?.let {
                        db.aplicarRemoto(
                            // Título apagado no GitHub fica vazio, e não é buscado de novo.
                            c.copy(titulo = it.titulo.orEmpty(), url = it.url, texto = it.texto, nota = it.nota, etiquetas = it.etiquetas),
                            sha!!,
                        )
                        n.editadas++
                    }
                Sync.Acao.REMOVER_LOCAL -> {
                    db.removidaRemotamente(c.id)
                    n.removidas++
                }
                Sync.Acao.APAGAR_REMOTO -> {
                    git.apagar(md, sha!!, "Remove coleta")
                    remoto["$base.jpg"]?.let { git.apagar("$base.jpg", it, "Remove print") }
                    remoto.remove(md)
                    remoto.remove("$base.jpg")
                    db.sha(c.id, null)
                    n.apagadasNoGit++
                }
                Sync.Acao.LIMPAR_BASE -> db.sha(c.id, null)
            }
        }

        /** Devolve o sha do .md gravado no repositório. */
        private fun enviar(c: Coleta, base: String): String {
            val mensagem = "Coleta " + base.substring(8, 18)
            c.imagem?.let {
                val f = File(it)
                if (!f.exists()) throw ErroPermanente("Arquivo do print não encontrado")
                git.enviar("$base.jpg", f.readBytes(), mensagem, atualizar = false)
            }
            val md = gerarMd(c, base)
            git.enviar("$base.md", md, mensagem, atualizar = true)
            return Sync.blobSha(md)
        }

        /** Coletas que só existem no repositório (outro aparelho, reinstalação), das mais novas para as mais antigas. */
        private fun importarNovas(conhecidos: Set<String>) {
            val novas =
                remoto.keys
                    .filter { p ->
                        Nomes.ler(p)?.let { it.id8 !in conhecidos } ?: false
                    }.sortedByDescending { Nomes.ler(it)?.quando }
            for (caminho in novas) {
                if (n.baixadas >= LIMITE_IMPORTAR) {
                    n.faltam = novas.size - n.baixadas
                    break
                }
                if (importar(caminho)) n.baixadas++
            }
        }

        private fun importar(caminho: String): Boolean {
            val lida = Md.ler(git.baixar(caminho).decodeToString()) ?: return false
            val nome = Nomes.ler(caminho) ?: return false
            val ts =
                runCatching { SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.US).parse(nome.quando)!!.time }.getOrNull() ?: return false
            val foto = caminho.removeSuffix(".md") + ".jpg"
            val imagem = if (lida.imagem != null && foto in remoto) Imagens.gravar(contexto, git.baixar(foto)) else null
            db.inserir(
                Coleta(
                    id = nome.id8 + UUID.randomUUID().toString().substring(8),
                    ts = ts,
                    plataforma = lida.plataforma,
                    url = lida.url,
                    imagem = imagem,
                    texto = lida.texto,
                    nota = lida.nota,
                    titulo = lida.titulo,
                    sha = remoto[caminho],
                    enviado = true,
                    etiquetas = lida.etiquetas,
                    lido = lida.lido,
                ),
            )
            return true
        }
    }

    private class Contagem {
        var enviadas = 0
        var baixadas = 0
        var editadas = 0
        var apagadasNoGit = 0
        var removidas = 0
        var faltam = 0

        private fun plural(n: Int, um: String, varios: String) = if (n == 0) null else "$n ${if (n == 1) um else varios}"

        fun texto(): String =
            listOfNotNull(
                plural(enviadas, "enviada", "enviadas"),
                plural(baixadas, "baixada", "baixadas"),
                plural(editadas, "editada no GitHub", "editadas no GitHub"),
                plural(apagadasNoGit, "apagada no GitHub", "apagadas no GitHub"),
                plural(removidas, "removida daqui, pois foi apagada no GitHub", "removidas daqui, pois foram apagadas no GitHub"),
                if (faltam > 0) "faltam $faltam a baixar: sincronize de novo" else null,
            ).joinToString("; ")
    }
}

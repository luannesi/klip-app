package br.luan.coletas

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.widget.Toast
import androidx.core.content.IntentCompat
import br.luan.coletas.nucleo.Titulo
import br.luan.coletas.nucleo.Url
import kotlin.concurrent.thread

/** Entrada principal: recebe link, imagem ou texto do menu Compartilhar, salva e sai da frente. */
open class Compartilhar : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = applicationContext
        val origem = origem()
        thread {
            val mensagem = runCatching { salvar(app, intent, origem) }.getOrElse { "Não foi possível salvar. Tente de novo." }
            Handler(Looper.getMainLooper()).post { Toast.makeText(app, mensagem, Toast.LENGTH_SHORT).show() }
        }
        finish()
    }

    /** Nome do app de onde veio, quando o Android informa. */
    private fun origem(): String =
        runCatching {
            val r = referrer?.takeIf { it.scheme == "android-app" }
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(r!!.host!!, 0)).toString()
        }.getOrDefault("Compartilhado")

    companion object {
        private const val MAX_TEXTO = 20_000

        private fun salvar(c: Context, pedido: Intent, origem: String): String {
            val coleta =
                if (pedido.type.orEmpty().startsWith("image/")) {
                    val uri =
                        IntentCompat.getParcelableExtra(pedido, Intent.EXTRA_STREAM, Uri::class.java) ?: return "Nenhuma imagem recebida"
                    Coleta(plataforma = origem, imagem = Imagens.importar(c, uri))
                } else {
                    val selecao = pedido.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString()
                    val bruto = (selecao ?: pedido.getStringExtra(Intent.EXTRA_TEXT)).orEmpty().trim()
                    if (bruto.isEmpty()) return "Nada para salvar"
                    val coleta = texto(bruto, origem, ehSelecao = selecao != null)
                    // O navegador e vários apps já mandam o título junto com o link.
                    val assunto = pedido.getStringExtra(Intent.EXTRA_SUBJECT) ?: pedido.getStringExtra(Intent.EXTRA_TITLE)
                    if (coleta.url == null) coleta else coleta.copy(titulo = Titulo.limpar(assunto))
                }
            return guardar(c, coleta)
        }

        /** Guarda a coleta e devolve a frase que diz o que aconteceu. */
        internal fun guardar(c: Context, coleta: Coleta): String {
            val db = Db.de(c)
            if (coleta.url != null && coleta.texto == null && db.existeHoje(coleta.url)) return "Link já salvo hoje: ${coleta.plataforma}"
            db.inserir(coleta)
            vibrar(c)
            Envio.sincronizar(c)
            val tipo =
                if (coleta.url != null) {
                    "Link salvo"
                } else if (coleta.imagem != null) {
                    "Imagem salva"
                } else {
                    "Texto salvo"
                }
            return "$tipo: ${coleta.plataforma}"
        }

        internal fun texto(bruto: String, origem: String, ehSelecao: Boolean): Coleta {
            val resto = Url.semLink(bruto)
            // Um link citado no meio de um trecho selecionado não é a origem dele.
            val url = if (ehSelecao && resto.isNotEmpty()) null else Url.extrair(bruto)
            return Coleta(
                plataforma = url?.let(Url::plataforma) ?: origem,
                url = url,
                texto = bruto.take(MAX_TEXTO).takeIf { url == null || resto.isNotEmpty() },
            )
        }

        fun vibrar(c: Context) =
            c.getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createOneShot(120, VibrationEffect.DEFAULT_AMPLITUDE))
    }
}

/** "Salvar no Klip", no menu que aparece ao selecionar um texto. */
class Selecao : Compartilhar()

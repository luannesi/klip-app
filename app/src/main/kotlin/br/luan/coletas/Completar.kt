package br.luan.coletas

import android.content.Context
import android.util.Log
import br.luan.coletas.nucleo.Titulo
import java.io.IOException
import java.net.UnknownHostException

/** Completa as coletas depois de salvas: o título dos links e o texto dos prints. Funciona com ou sem repositório. */
internal object Completar {
    private const val TITULOS = 15
    private const val PRINTS = 10
    private const val DESISTIR = 3L * 24 * 60 * 60 * 1000

    /** Só para testes. */
    internal var titulo: (String) -> String? = Titulo::buscar

    /** Antes de enviar: o que é novo já vai completo. Devolve se algo mudou. */
    fun novas(c: Context): Boolean {
        val db = Db.de(c)
        val achou = Ajustes(c).titulos && titulos(db)
        return prints(db, novos = true) || achou
    }

    /** Prints guardados antes desta função existir, aos poucos. */
    fun antigas(c: Context): Boolean = prints(Db.de(c), novos = false)

    private fun titulos(db: Db): Boolean {
        var mudou = false
        for (c in db.semTitulo(TITULOS)) {
            try {
                val achado = titulo(c.url!!).orEmpty()
                db.titulo(c.id, achado)
                mudou = mudou || achado.isNotEmpty()
            } catch (e: UnknownHostException) {
                // Sem internet, ou um site que não existe mais.
                if (velha(c)) db.titulo(c.id, "") else return mudou
            } catch (e: IOException) {
                Log.w("Klip", "título", e)
                if (velha(c)) db.titulo(c.id, "")
            }
        }
        return mudou
    }

    /** Tenta por três dias; depois, o link fica só com o endereço. */
    private fun velha(c: Coleta) = System.currentTimeMillis() - c.ts > DESISTIR

    private fun prints(db: Db, novos: Boolean): Boolean {
        var mudou = false
        while (true) {
            val lote = db.semLeitura(PRINTS, novos)
            if (lote.isEmpty()) return mudou
            for (c in lote) {
                try {
                    db.lido(c.id, Leitor.ler(c.imagem!!))
                } catch (e: Exception) {
                    // Falha do reconhecedor, e não da imagem: tenta na próxima vez.
                    Log.w("Klip", "texto do print", e)
                    return mudou
                }
                mudou = true
            }
        }
    }
}

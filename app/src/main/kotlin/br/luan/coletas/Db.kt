package br.luan.coletas

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.compose.foundation.layout.size
import java.io.File
import java.util.Calendar
import java.util.UUID

/** Uma coleta. [excluido]: quando foi para a lixeira; 0 = visível; 1 = apagada, à espera da sincronização. */
data class Coleta(
    val id: String = UUID.randomUUID().toString(),
    val ts: Long = System.currentTimeMillis(),
    val plataforma: String,
    val url: String? = null,
    val imagem: String? = null,
    val texto: String? = null,
    val nota: String? = null,
    val titulo: String? = null,
    val sha: String? = null,
    val excluido: Long = 0,
    val enviado: Boolean = false,
)

/** Banco local. O nome, a tabela e a versão são os mesmos das versões em Java: nada muda para quem atualiza. */
class Db internal constructor(contexto: Context) : SQLiteOpenHelper(contexto, "coletas.db", null, 5) {
    override fun onCreate(db: SQLiteDatabase) =
        db.execSQL(
            "create table c(id text primary key, ts integer, plataforma text, url text, imagem text, enviado integer default 0, " +
                "texto text, nota text, titulo text, excluido integer default 0, sha text)",
        )

    override fun onUpgrade(db: SQLiteDatabase, antiga: Int, nova: Int) {
        if (antiga < 2) db.execSQL("alter table c add column texto text")
        if (antiga < 3) db.execSQL("alter table c add column nota text")
        if (antiga < 4) {
            db.execSQL("alter table c add column titulo text")
            db.execSQL("alter table c add column excluido integer default 0")
        }
        if (antiga < 5) db.execSQL("alter table c add column sha text")
    }

    fun inserir(c: Coleta) {
        val v = ContentValues()
        v.put("id", c.id)
        v.put("ts", c.ts)
        v.put("plataforma", c.plataforma)
        v.put("url", c.url)
        v.put("imagem", c.imagem)
        v.put("texto", c.texto)
        v.put("nota", c.nota)
        v.put("titulo", c.titulo)
        v.put("sha", c.sha)
        v.put("enviado", c.enviado)
        writableDatabase.insertOrThrow("c", null, v)
    }

    private fun consulta(onde: String? = null, args: List<String> = emptyList(), ordem: String? = null): List<Coleta> =
        readableDatabase.query("c", COLUNAS, onde, args.toTypedArray(), null, null, ordem).use { c ->
            buildList { while (c.moveToNext()) add(c.coleta()) }
        }

    private fun Cursor.coleta() =
        Coleta(
            id = getString(0),
            ts = getLong(1),
            plataforma = getString(2).orEmpty(),
            url = getString(3),
            imagem = getString(4),
            enviado = getInt(5) == 1,
            texto = getString(6),
            nota = getString(7),
            titulo = getString(8),
            excluido = getLong(9),
            sha = getString(10),
        )

    /** Coletas visíveis, das mais novas para as mais antigas. */
    fun listar(termo: String = "", plataforma: String? = null, desde: Long = 0): List<Coleta> {
        val onde = mutableListOf("excluido=0")
        val args = mutableListOf<String>()
        if (plataforma != null) {
            onde += "plataforma=?"
            args += plataforma
        }
        if (desde > 0) {
            onde += "ts>=?"
            args += desde.toString()
        }
        if (termo.isNotBlank()) {
            val q =
                "%" +
                    termo
                        .trim()
                        .replace("\\", "\\\\")
                        .replace("%", "\\%")
                        .replace("_", "\\_") + "%"
            onde += BUSCAVEIS.joinToString(" or ", "(", ")") { "$it like ? escape '\\'" }
            repeat(BUSCAVEIS.size) { args += q }
        }
        return consulta(onde.joinToString(" and "), args, "ts desc")
    }

    fun lixeira(): List<Coleta> = consulta("excluido>1", ordem = "excluido desc")

    fun todas(): List<Coleta> = consulta(ordem = "ts asc")

    fun plataformas(): List<String> =
        readableDatabase.rawQuery("select distinct plataforma from c where excluido=0 order by 1", null).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0)) }
        }

    fun pendentes(): Int =
        readableDatabase.rawQuery("select count(*) from c where enviado=0 and excluido=0", null).use { c ->
            c.moveToFirst()
            c.getInt(0)
        }

    fun existeHoje(url: String): Boolean =
        readableDatabase
            .rawQuery("select 1 from c where url=? and ts>=? and excluido=0 limit 1", arrayOf(url, inicioDoDia().toString()))
            .use { it.moveToFirst() }

    private fun mudar(id: String, vararg campos: Pair<String, Any?>) {
        val v = ContentValues()
        campos.forEach { (k, x) ->
            when (x) {
                null -> v.putNull(k)
                is Long -> v.put(k, x)
                is Int -> v.put(k, x)
                else -> v.put(k, x.toString())
            }
        }
        writableDatabase.update("c", v, "id=?", arrayOf(id))
    }

    /** Marca como sincronizada e guarda o sha do arquivo no repositório (nulo = não está lá). */
    fun enviada(id: String, sha: String?) = mudar(id, "enviado" to 1, "sha" to sha)

    fun sha(id: String, sha: String?) = mudar(id, "sha" to sha)

    fun titulo(id: String, titulo: String) = mudar(id, "titulo" to titulo)

    /** A nota deixa a coleta pendente: o arquivo no repositório é atualizado no próximo envio. */
    fun nota(id: String, nota: String) = mudar(id, "nota" to nota, "enviado" to 0)

    /** Aplica uma edição feita no GitHub. */
    fun aplicarRemoto(c: Coleta, sha: String) =
        mudar(c.id, "titulo" to c.titulo, "url" to c.url, "texto" to c.texto, "nota" to c.nota, "enviado" to 1, "sha" to sha)

    /** Apagada no GitHub: vai para a lixeira daqui, sem sha, para não tentar apagar de novo lá. */
    fun removidaRemotamente(id: String) = mudar(id, "excluido" to System.currentTimeMillis(), "sha" to null, "enviado" to 1)

    fun paraLixeira(id: String) = mudar(id, "excluido" to System.currentTimeMillis())

    fun restaurar(id: String) = mudar(id, "excluido" to 0, "enviado" to 0)

    /** Troca de repositório ou branch: o histórico de sincronização deixa de valer. */
    fun limparBases() {
        writableDatabase.update("c", ContentValues().apply { putNull("sha") }, null, null)
    }

    /**
     * Exclusão definitiva. Se o arquivo ainda está no repositório, fica um registro oculto (excluido=1) até a
     * sincronização apagá-lo lá; sem isso, a próxima traria a coleta de volta.
     */
    fun apagar(c: Coleta) {
        if (c.sha != null) {
            mudar(c.id, "excluido" to 1)
            return
        }
        c.imagem?.let { File(it).delete() }
        writableDatabase.delete("c", "id=?", arrayOf(c.id))
    }

    /** Esvazia da lixeira o que passou do prazo. */
    fun purgar(limite: Long) = consulta("excluido>0 and excluido<?", listOf(limite.toString())).forEach(::apagar)

    /** Remove os registros ocultos cujo arquivo já foi apagado no repositório. */
    fun limparResiduos() = consulta("excluido=1 and sha is null").forEach(::apagar)

    companion object {
        private val COLUNAS =
            arrayOf("id", "ts", "plataforma", "url", "imagem", "enviado", "texto", "nota", "titulo", "excluido", "sha")
        private val BUSCAVEIS = listOf("plataforma", "url", "texto", "nota", "titulo")
        private var unico: Db? = null

        fun de(contexto: Context): Db = synchronized(this) { unico ?: Db(contexto.applicationContext).also { unico = it } }

        /** Meia-noite de hoje, ou de [diasAtras] dias atrás. */
        fun inicioDoDia(diasAtras: Int = 0): Long =
            Calendar.getInstance().run {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, -diasAtras)
                timeInMillis
            }
    }
}

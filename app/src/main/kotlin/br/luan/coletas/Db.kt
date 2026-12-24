package br.luan.coletas

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import br.luan.coletas.nucleo.Etiquetas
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
    val etiquetas: String? = null,
    /** Texto reconhecido no print. Nulo: ainda não foi lido; vazio: não há texto. */
    val lido: String? = null,
)

/** Banco local. O nome e a tabela são os mesmos das versões em Java: quem atualiza não perde nada. */
class Db internal constructor(contexto: Context) : SQLiteOpenHelper(contexto, "coletas.db", null, 6) {
    override fun onCreate(db: SQLiteDatabase) =
        db.execSQL(
            "create table c(id text primary key, ts integer, plataforma text, url text, imagem text, enviado integer default 0, " +
                "texto text, nota text, titulo text, excluido integer default 0, sha text, etiquetas text, lido text)",
        )

    override fun onUpgrade(db: SQLiteDatabase, antiga: Int, nova: Int) {
        if (antiga < 2) db.execSQL("alter table c add column texto text")
        if (antiga < 3) db.execSQL("alter table c add column nota text")
        if (antiga < 4) {
            db.execSQL("alter table c add column titulo text")
            db.execSQL("alter table c add column excluido integer default 0")
        }
        if (antiga < 5) db.execSQL("alter table c add column sha text")
        if (antiga < 6) {
            db.execSQL("alter table c add column etiquetas text")
            db.execSQL("alter table c add column lido text")
        }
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
        v.put("etiquetas", c.etiquetas)
        v.put("lido", c.lido)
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
            etiquetas = getString(11),
            lido = getString(12),
        )

    /** Coletas visíveis, das mais novas para as mais antigas. */
    fun listar(termo: String = "", plataforma: String? = null, desde: Long = 0, etiqueta: String? = null): List<Coleta> {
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
        val palavras = Etiquetas.simples(termo).split(' ').filter { it.isNotEmpty() }
        // Acentos e maiúsculas não fazem diferença, o que o SQLite não sabe comparar: o texto é conferido aqui.
        return consulta(onde.joinToString(" and "), args, "ts desc").filter { c ->
            (etiqueta == null || Etiquetas.tem(c.etiquetas, etiqueta)) &&
                (palavras.isEmpty() || c.buscavel().let { texto -> palavras.all { it in texto } })
        }
    }

    private fun Coleta.buscavel() =
        Etiquetas.simples(listOfNotNull(plataforma, url, texto, nota, titulo, etiquetas, lido).joinToString("\n"))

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

    /** O título achado também vai para o arquivo no repositório. Vazio: a página não tem um que sirva, e não tenta de novo. */
    fun titulo(id: String, titulo: String) =
        if (titulo.isEmpty()) mudar(id, "titulo" to "") else mudar(id, "titulo" to titulo, "enviado" to 0)

    /** Só para a busca: não reenvia o que já está no repositório. */
    fun lido(id: String, texto: String) = mudar(id, "lido" to texto)

    fun etiquetas(id: String, etiquetas: String?) = mudar(id, "etiquetas" to etiquetas, "enviado" to 0)

    /** Etiquetas em uso, em ordem alfabética. */
    fun todasEtiquetas(): List<String> =
        readableDatabase.rawQuery("select etiquetas from c where excluido=0 and etiquetas is not null", null).use { c ->
            Etiquetas
                .ler(buildList { while (c.moveToNext()) add(c.getString(0)) }.joinToString(","))
                .sortedBy(Etiquetas::simples)
        }

    fun semTitulo(limite: Int): List<Coleta> =
        consulta("excluido=0 and url is not null and titulo is null", ordem = "ts desc limit $limite")

    /** Prints ainda não lidos. [novos]: só os que ainda não foram para o repositório. */
    fun semLeitura(limite: Int, novos: Boolean): List<Coleta> =
        consulta(
            "excluido=0 and imagem is not null and lido is null" + if (novos) " and enviado=0" else "",
            ordem = "ts desc limit $limite",
        )

    /** A nota deixa a coleta pendente: o arquivo no repositório é atualizado no próximo envio. */
    fun nota(id: String, nota: String) = mudar(id, "nota" to nota, "enviado" to 0)

    /** Aplica uma edição feita no GitHub. */
    fun aplicarRemoto(c: Coleta, sha: String) =
        mudar(
            c.id,
            "titulo" to c.titulo,
            "url" to c.url,
            "texto" to c.texto,
            "nota" to c.nota,
            "etiquetas" to c.etiquetas,
            "enviado" to 1,
            "sha" to sha,
        )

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
            arrayOf("id", "ts", "plataforma", "url", "imagem", "enviado", "texto", "nota", "titulo", "excluido", "sha", "etiquetas", "lido")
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

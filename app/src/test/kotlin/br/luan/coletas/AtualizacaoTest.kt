package br.luan.coletas

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.foundation.layout.size
import br.luan.familia.AppMode
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Quem atualiza das versões em Java não perde coletas, modo nem o vínculo com o repositório. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AtualizacaoTest {
    private val app get() = RuntimeEnvironment.getApplication()

    private fun bancoAntigo(versao: Int, vararg sql: String) {
        val arquivo = app.getDatabasePath("coletas.db").apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(arquivo, null).use { b ->
            sql.forEach(b::execSQL)
            b.version = versao
        }
    }

    @Test fun abreOBancoDaUltimaVersaoEmJava() {
        bancoAntigo(
            5,
            "create table c(id text primary key, ts integer, plataforma text, url text, imagem text, enviado integer default 0, " +
                "texto text, nota text, titulo text, excluido integer default 0, sha text)",
            "insert into c values('ab12cd34-1', 1766149200000, 'YouTube', 'https://youtu.be/x', null, 1, null, 'ver', 'Aula', 0, 'abc')",
        )
        Db(app).use { db ->
            val c = db.listar().single()
            assertEquals("Aula", c.titulo)
            assertEquals("ver", c.nota)
            assertEquals("abc", c.sha)
            assertTrue(c.enviado)
            assertEquals(listOf("YouTube"), db.plataformas())
        }
    }

    @Test fun atualizaDesdeAPrimeiraVersao() {
        bancoAntigo(
            1,
            "create table c(id text primary key, ts integer, plataforma text, url text, imagem text, enviado integer default 0)",
            "insert into c values('1', 1, 'X', 'https://x.com/a', null, 0)",
        )
        Db(app).use { assertEquals("https://x.com/a", it.listar().single().url) }
    }

    @Test fun excluirRestaurarEApagar() =
        Db(app).use { db ->
            db.inserir(Coleta(id = "1", plataforma = "X", url = "https://x.com/100%_a", sha = "s", enviado = true))
            db.inserir(Coleta(id = "2", plataforma = "Web", texto = "outra"))
            assertEquals(1, db.listar(termo = "100%_").size)
            db.paraLixeira("1")
            assertEquals(listOf("2"), db.listar().map { it.id })
            db.restaurar("1")
            assertEquals(2, db.pendentes())
            db.paraLixeira("1")
            db.apagar(db.lixeira().single())
            assertEquals("some da lixeira, mas espera a sincronização", 0, db.lixeira().size)
            assertEquals(2, db.todas().size)
            db.sha("1", null)
            db.limparResiduos()
            assertEquals(1, db.todas().size)
        }

    @Test fun oModoCompletoViraAvancado() {
        val p = app.getSharedPreferences("cfg", Context.MODE_PRIVATE)
        p.edit().putBoolean("completo", true).commit()
        assertEquals(AppMode.FULL, Ajustes(app).modo)
        p
            .edit()
            .clear()
            .putBoolean("completo", false)
            .commit()
        assertEquals(AppMode.MINIMAL, Ajustes(app).modo)
    }

    /** Se este caminho ou este texto mudar, as coletas já enviadas parecem apagadas ou editadas. */
    @Test fun oArquivoNoRepositorioContinuaIgual() {
        val c =
            Coleta(
                id = "ab12cd34-0000",
                ts = 1766149200000,
                plataforma = "Nota de voz",
                imagem = "/x/print_1.jpg",
                texto = "olá",
                nota = "n",
            )
        val nova = Envio.caminhoBase(c)
        assertTrue(nova, Regex("coletas/2025-12-19/2025-12-19_KLIP_nota-de-voz-\\d{2}0000-ab12cd34").matches(nova))
        val hora2 = nova.substringAfter("nota-de-voz-").take(2)
        val antiga = "coletas/2025-12-19/$hora2-00-00_Nota-de-voz_ab12cd34"
        val base = Envio.caminhoBase(c, mapOf("$antiga.md" to "sha"))
        assertEquals("o que já foi enviado fica onde está", antiga, base)
        val nome = base.substringAfterLast('/')
        val hora = nome.take(8).replace('-', ':')
        val esperado = "# Nota de voz\n\n- Data: 19/12/2025 $hora\n- Print: ![print]($nome.jpg)\n- Nota: n\n\n> olá\n"
        assertArrayEquals(esperado.toByteArray(), Envio.gerarMd(c, base))
    }
}

package br.luan.coletas.nucleo

import br.luan.coletas.nucleo.Sync.Acao
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SyncTest {
    @Test fun blobShaIgualAoDoGit() {
        assertEquals("ce013625030ba8dba906f756967f9e9ca394464a", Sync.blobSha("hello\n".toByteArray()))
        assertEquals("e69de29bb2d1d6434b8b29ae775ad8c2e48c5391", Sync.blobSha(ByteArray(0)))
    }

    @Test fun reconheceOCaminhoDeUmaColeta() {
        assertEquals("ab12cd34", Sync.id8("coletas/2026-12-19/09-10-11_YouTube_ab12cd34.md"))
        assertEquals("ab12cd34", Sync.id8("coletas/2026-12-19/09-10-11_Nota-de-voz_ab12cd34.md"))
        listOf("coletas/2026-12-19/09-10-11_YouTube_ab12cd34.jpg", "coletas/README.md", "INDICE.md", "coletas/x/09-10-11_Y_ab12cd34.md")
            .forEach { assertNull(Sync.id8(it)) }
    }

    private fun caso(
        nome: String,
        esperado: Acao,
        pendente: Boolean,
        remoto: String?,
        base: String?,
        local: String? = "L",
        lixeira: Boolean = false,
    ) = assertEquals(nome, esperado, Sync.decidir(lixeira, pendente, remoto, base, local))

    @Test fun itemVisivel() {
        caso("em dia", Acao.NADA, false, "A", "A", "A")
        caso("novo no app", Acao.ENVIAR, true, null, null)
        caso("nota editada no app", Acao.ENVIAR, true, "A", "A")
        caso("editado nos dois: o app vence", Acao.ENVIAR, true, "B", "A")
        caso("pendente mas igual ao remoto", Acao.MARCAR_SINCRONIZADO, true, "L", "A")
        caso("editado no GitHub", Acao.BAIXAR_EDICAO, false, "B", "A")
        caso("apagado no GitHub", Acao.REMOVER_LOCAL, false, null, "A")
        caso("apagado no GitHub mas editado aqui", Acao.ENVIAR, true, null, "A")
        caso("sem base, igual ao remoto", Acao.MARCAR_SINCRONIZADO, false, "L", null)
        caso("sem base, remoto diferente: não sobrescreve", Acao.MARCAR_SINCRONIZADO, false, "B", null)
        caso("sem base e ausente no remoto: envia", Acao.ENVIAR, false, null, null)
        caso("remoto igual ao local, base velha", Acao.MARCAR_SINCRONIZADO, false, "L", "A")
        caso("local difere sem edição", Acao.NADA, false, "A", "A")
    }

    @Test fun itemNaLixeira() {
        caso("arquivo ainda no GitHub", Acao.APAGAR_REMOTO, false, "A", "A", null, true)
        caso("sem base, arquivo no GitHub", Acao.APAGAR_REMOTO, false, "A", null, null, true)
        caso("pendente, arquivo no GitHub", Acao.APAGAR_REMOTO, true, "A", "A", null, true)
        caso("já apagado no GitHub", Acao.LIMPAR_BASE, false, null, "A", null, true)
        caso("nunca foi ao GitHub", Acao.NADA, true, null, null, null, true)
    }
}

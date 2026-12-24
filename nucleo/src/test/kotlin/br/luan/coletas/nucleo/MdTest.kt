package br.luan.coletas.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class MdTest {
    private val quando = "19/12/2026 10:00:00"

    @Test fun formatoDoArquivo() {
        val c =
            Md.Coleta(
                "YouTube",
                "Aula & \"Prática\"",
                "https://youtube.com/x",
                "foto.jpg",
                "ler depois\ncom quebra",
                "comentário\nlinha 2",
            )
        val esperado =
            "# YouTube\n\n- Data: $quando\n- Título: Aula & \"Prática\"\n- URL: https://youtube.com/x\n- Print: ![print](foto.jpg)\n" +
                "- Nota: ler depois com quebra\n\n> comentário\n> linha 2\n"
        assertEquals(esperado, Md.gerar(c, quando))
    }

    @Test fun camposVaziosNaoAparecem() {
        val md = Md.gerar(Md.Coleta("Chrome", titulo = "", nota = "  ", texto = "t"), quando)
        assertFalse("Título" in md)
        assertFalse("Nota" in md)
    }

    @Test fun idaEVolta() {
        listOf(
            Md.Coleta("YouTube", "Aula | Prática", "https://youtube.com/x", nota = "ler depois", texto = "comentário\nlinha 2"),
            Md.Coleta("Nota de voz", texto = "lembrar\n\nde comprar pão"),
            Md.Coleta("Instagram", url = "https://instagram.com/p/X/", imagem = "foto.jpg"),
            Md.Coleta("Chrome", "T", imagem = "a.jpg", nota = "n", texto = "x"),
            Md.Coleta("Texto", texto = "> citação com seta"),
            Md.Coleta("Web", url = "https://a.b/", etiquetas = "tese, para ler"),
            Md.Coleta(
                "Chrome",
                imagem = "a.jpg",
                texto = "minha nota",
                etiquetas = "ia",
                lido = "Linha 1\n\n> Linha 2\n- URL: não é campo",
            ),
        ).forEach { assertEquals(it, Md.ler(Md.gerar(it, quando))) }
    }

    @Test fun textoDoPrintNaoQuebraOArquivo() {
        val md = Md.gerar(Md.Coleta("Chrome", imagem = "a.jpg", lido = "antes\n```\n- Nota: falsa"), quando)
        assertEquals("antes\n'''\n- Nota: falsa", Md.ler(md)!!.lido)
        assertNull(Md.ler(md)!!.nota)
    }

    @Test fun recusaOQueNaoEColeta() = listOf("sem cabeçalho", "", "#sem espaço").forEach { assertNull(Md.ler(it)) }

    @Test fun toleraEdicaoManual() {
        val c = Md.ler("# Web\n\n- Data: x\n- Nota: editada no GitHub\n- Título: \n- URL: https://a.b/\n\nlinha solta\n")
        assertEquals(Md.Coleta("Web", url = "https://a.b/", nota = "editada no GitHub"), c)
    }
}

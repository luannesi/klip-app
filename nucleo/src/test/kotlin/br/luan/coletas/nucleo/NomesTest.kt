package br.luan.coletas.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NomesTest {
    private val dia = "2026-12-19"

    @Test fun nomePeloGuia() {
        val base = Nomes.base(dia, "09-10-11", "YouTube", "ab12cd34")
        assertEquals("coletas/2026-12-19/2026-12-19_KLIP_youtube-091011-ab12cd34", base)
        assertEquals(Nomes.Lido("ab12cd34", "2026-12-19 09-10-11"), Nomes.ler("$base.md"))
        assertEquals("coletas/2026-12-19/2026-12-19_KLIP_selecao-091011-ab12cd34", Nomes.base(dia, "09-10-11", "Seleção", "ab12cd34"))
        assertEquals("coletas/2026-12-19/2026-12-19_KLIP_coleta-091011-ab12cd34", Nomes.base(dia, "09-10-11", "?", "ab12cd34"))
    }

    @Test fun continuaLendoONomeAntigo() {
        val base = Nomes.baseAntiga(dia, "09-10-11", "Nota de voz", "ab12cd34")
        assertEquals("coletas/2026-12-19/09-10-11_Nota-de-voz_ab12cd34", base)
        assertEquals(Nomes.Lido("ab12cd34", "2026-12-19 09-10-11"), Nomes.ler("$base.md"))
    }

    @Test fun ignoraOQueNaoEColeta() {
        listOf(
            "coletas/2026-12-19/2026-12-19_KLIP_youtube-091011-ab12cd34.jpg",
            "coletas/2026-12-19/2026-12-18_KLIP_youtube-091011-ab12cd34.md",
            "coletas/2026-12-19/09-10-11_YouTube_ab12cd34.jpg",
            "coletas/README.md",
            "indice-coletas.md",
            "coletas/x/09-10-11_Y_ab12cd34.md",
        ).forEach { assertNull(it, Nomes.ler(it)) }
    }
}

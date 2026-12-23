package br.luan.coletas.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlTest {
    @Test fun removeRastreadores() {
        assertEquals("https://www.instagram.com/p/DEF/", Url.extrair("https://www.instagram.com/p/DEF/?igsh=MW&utm_source=ig"))
        assertEquals("https://a.com/x?id=3#topo", Url.extrair("Veja: https://a.com/x?id=3&utm_medium=x&fbclid=y#topo"))
    }

    @Test fun achaOLinkNoMeioDoTexto() {
        assertEquals("https://exemplo.com/artigo", Url.extrair("Trecho lido (https://exemplo.com/artigo)."))
        assertEquals("Trecho lido", Url.semLink("Trecho lido https://exemplo.com/artigo"))
    }

    /** O Chrome compartilha um trecho junto com um link que abre a página naquele ponto. */
    @Test fun mantemOLinkParaOTrecho() {
        val texto = "\"Trecho lido\"\n https://exemplo.com/a?id=3#:~:text=Trecho%20lido"
        assertEquals("https://exemplo.com/a?id=3#:~:text=Trecho%20lido", Url.extrair(texto))
        assertEquals("\"Trecho lido\"", Url.semLink(texto))
    }

    @Test fun recusaOQueNaoEEndereco() {
        assertNull(Url.extrair("só um texto"))
        assertNull(Url.extrair(null))
        assertEquals("https://exemplo.com", Url.extrair("exemplo.com"))
    }

    @Test fun reconheceAPlataforma() {
        assertEquals("YouTube", Url.plataforma("https://m.youtube.com/watch?v=x"))
        assertEquals("X", Url.plataforma("https://x.com/a"))
        assertEquals("netflix.com", Url.plataforma("https://www.netflix.com/a"))
    }
}

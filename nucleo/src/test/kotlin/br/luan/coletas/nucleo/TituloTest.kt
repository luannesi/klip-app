package br.luan.coletas.nucleo

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.InetSocketAddress

class TituloTest {
    @Test fun extraiOTitulo() {
        assertEquals("Olá & mundo", Titulo.extrair("<html><head><TITLE>\n  Olá &amp; mundo \n</TITLE>"))
        val og = "<title>Outro</title><meta property=\"og:title\" content=\"V&#237;deo &quot;legal&quot; &#x2014; ok\">"
        assertEquals("Vídeo \"legal\" — ok", Titulo.extrair(og))
        assertEquals("Invertido", Titulo.extrair("<meta content=\"Invertido\" property='og:title'/>"))
        assertNull(Titulo.extrair("<html>sem titulo</html>"))
        assertEquals(200, Titulo.extrair("<title>${"x".repeat(500)}</title>")!!.length)
    }

    @Test fun ignoraTituloQueNaoDizNada() {
        listOf(
            "Instagram",
            "Just a moment...",
            "  ",
            "https://a.b/c",
            "LinkedIn: Log In or Sign Up",
        ).forEach { assertNull(it, Titulo.limpar(it)) }
        assertEquals("Um post no Instagram", Titulo.limpar(" Um  post\nno Instagram "))
    }

    @Test fun leORespostaDoYouTube() {
        val json = """{"title":"Introdu\u00e7\u00e3o \"r\u00e1pida\" \/ parte 1","author_name":"Canal"}"""
        assertEquals("Introdução \"rápida\" / parte 1", Titulo.extrairJson(json))
        assertNull(Titulo.extrairJson("Unauthorized"))
    }

    @Test fun recusaRedeLocal() {
        listOf("127.0.0.1", "192.168.0.10", "10.0.0.1", "172.16.5.5", "169.254.1.1", "100.64.0.1", "[::1]", "[fd00::1]", "0.0.0.0")
            .forEach { assertFalse(it, Titulo.permitido(it)) }
        assertTrue(Titulo.permitido("8.8.8.8"))
        listOf("http://127.0.0.1:1/", "file:///etc/passwd", "ftp://x/").forEach { assertNull(Titulo.buscar(it)) }
    }

    @Test fun buscaEmUmServidor() {
        fun HttpExchange.responder(
            codigo: Int,
            corpo: String,
            vararg cabecalhos: Pair<String, String>,
        ) {
            cabecalhos.forEach { (k, v) -> responseHeaders.add(k, v) }
            val b = corpo.toByteArray()
            sendResponseHeaders(codigo, if (b.isEmpty()) -1 else b.size.toLong())
            responseBody.write(b)
            close()
        }
        val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        s.createContext("/ok") { it.responder(200, "<title>Página OK</title>", "Content-Type" to "text/html; charset=utf-8") }
        s.createContext("/redir") { it.responder(302, "", "Location" to "/ok") }
        s.createContext("/loop") { it.responder(302, "", "Location" to "/loop") }
        s.createContext("/img") { it.responder(200, "<title>não</title>", "Content-Type" to "image/png") }
        s.createContext("/longe") {
            it.responder(200, "<head><script>${"x".repeat(200_000)}</script><title>Longe</title></head>", "Content-Type" to "text/html")
        }
        s.createContext("/fora") { it.responder(503, "", "Content-Type" to "text/html") }
        s.createContext("/sumiu") { it.responder(404, "<title>404</title>", "Content-Type" to "text/html") }
        s.start()
        Titulo.permitirLocal = true
        try {
            val base = "http://127.0.0.1:${s.address.port}"
            assertEquals("Página OK", Titulo.buscar("$base/ok"))
            assertEquals("Página OK", Titulo.buscar("$base/redir"))
            assertEquals("título longe do começo", "Longe", Titulo.buscar("$base/longe"))
            assertNull("página que não existe", Titulo.buscar("$base/sumiu"))
            assertThrows("servidor fora do ar: tenta depois", IOException::class.java) { Titulo.buscar("$base/fora") }
            assertNull("laço de redirecionamentos", Titulo.buscar("$base/loop"))
            assertNull("não é HTML", Titulo.buscar("$base/img"))
        } finally {
            Titulo.permitirLocal = false
            s.stop(0)
        }
    }
}

package br.luan.coletas.nucleo

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.util.Base64

/** Um GitHub simulado, com o mesmo comportamento da API de conteúdo. */
class GitTest {
    private class Arquivo(
        val dados: ByteArray,
        val sha: String,
    )

    private val token = "github_pat_TOKENVALIDO123456"
    private val prefixo = "/repos/eu/privado/contents/"
    private val arquivos = sortedMapOf<String, Arquivo>()
    private var envios = 0
    private var truncada = false
    private lateinit var servidor: HttpServer
    private lateinit var base: String

    private val nota = "coletas/2026-12-19/09-00-00_YouTube_aaaa1111.md"
    private val foto = "coletas/2026-12-19/foto.jpg"

    private fun git(
        repo: String = "eu/privado",
        token: String = this.token,
    ) = Git(Git.Config(repo, "main", token), base)

    @Before fun ligar() {
        servidor = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        servidor.createContext("/") { atender(it) }
        servidor.start()
        base = "http://127.0.0.1:${servidor.address.port}"
    }

    @After fun desligar() = servidor.stop(0)

    private fun atender(x: HttpExchange) {
        val corpo = x.requestBody.readBytes().decodeToString()
        val (codigo, resposta) = responder(x, corpo)
        x.sendResponseHeaders(codigo, resposta.size.toLong())
        x.responseBody.write(resposta)
        x.close()
    }

    private fun campo(
        json: String,
        nome: String,
    ) = Regex("\"$nome\":\"([^\"]*)\"").find(json)?.groupValues?.get(1)

    private fun responder(
        x: HttpExchange,
        corpo: String,
    ): Pair<Int, ByteArray> {
        val p = x.requestURI.path

        fun r(
            codigo: Int,
            texto: String = "{}",
        ) = codigo to texto.toByteArray()
        if (x.requestHeaders.getFirst("Authorization") != "Bearer $token") return r(401)
        if (p == "/repos/eu/privado") return r(200, "{\"private\":true}")
        if (p == "/repos/eu/publico") return r(200, "{\"private\": false}")
        if (p == "/repos/eu/vazio/git/trees/main") return r(409)
        if (p == "/repos/eu/privado/git/trees/main") return r(200, arvore())
        if (!p.startsWith(prefixo)) return r(404)
        val nome = p.removePrefix(prefixo)
        val f = arquivos[nome]
        return when (x.requestMethod) {
            "DELETE" ->
                when {
                    f == null -> r(404)
                    f.sha != campo(corpo, "sha") -> r(409)
                    else -> r(200).also { arquivos.remove(nome) }
                }
            "PUT" -> {
                envios++
                val sha = campo(corpo, "sha")
                when {
                    f != null && sha == null -> r(422, "{\"message\":\"Invalid request.\\n\\n\\\"sha\\\" wasn't supplied.\"}")
                    f != null && sha != f.sha -> r(409)
                    else -> {
                        arquivos[nome] = Arquivo(Base64.getDecoder().decode(campo(corpo, "content")), "%040x".format(envios))
                        r(if (f == null) 201 else 200)
                    }
                }
            }
            else ->
                when {
                    f == null -> r(404)
                    "raw" in x.requestHeaders.getFirst("Accept") -> 200 to f.dados
                    else -> {
                        val b64 =
                            Base64
                                .getEncoder()
                                .encodeToString(f.dados)
                                .chunked(20)
                                .joinToString("\\n")
                        r(200, "{\"name\":\"x\",\"sha\":\"${f.sha}\",\"content\":\"$b64\\n\"}")
                    }
                }
        }
    }

    private fun arvore(): String {
        fun no(
            caminho: String,
            modo: String,
            tipo: String,
            sha: String,
        ) = "{\"path\":\"$caminho\",\"mode\":\"$modo\",\"type\":\"$tipo\",\"sha\":\"$sha\",\"size\":1}"
        val nos = listOf(no("coletas", "040000", "tree", "1".repeat(40)), no("INDICE.md", "100644", "blob", "2".repeat(40)))
        val blobs = arquivos.map { (k, v) -> no(k, "100644", "blob", v.sha) }
        return "{\"sha\":\"${"0".repeat(40)}\",\"tree\":[${(nos + blobs).joinToString(",")}],\"truncated\":$truncada}"
    }

    private fun texto(caminho: String) = arquivos.getValue(caminho).dados.decodeToString()

    @Test fun sóAceitaRepositorioPrivadoComTokenValido() {
        git().testar()
        assertThrows(ErroPermanente::class.java) { git("eu/publico").testar() }
        assertThrows(ErroPermanente::class.java) { git(token = "github_pat_ERRADO000000000000").testar() }
        assertThrows(ErroPermanente::class.java) { git("eu/naoexiste").testar() }
    }

    @Test fun criaEAtualiza() {
        val g = git()
        g.enviar(nota, "v1".toByteArray(), "Coleta", atualizar = true)
        val sha = arquivos.getValue(nota).sha
        g.enviar(nota, "v1".toByteArray(), "Coleta", atualizar = true)
        assertEquals("igual: não reescreve", sha, arquivos.getValue(nota).sha)
        g.enviar(nota, "v2 com nota".toByteArray(), "Coleta", atualizar = true)
        assertEquals("v2 com nota", texto(nota))
        g.enviar(foto, byteArrayOf(1), "Coleta", atualizar = false)
        g.enviar(foto, byteArrayOf(2), "Coleta", atualizar = false)
        assertArrayEquals("imagem existente não é sobrescrita", byteArrayOf(1), arquivos.getValue(foto).dados)
    }

    @Test fun listaEBaixa() {
        val g = git()
        val binario = ByteArray(20_000) { (it * 7).toByte() }
        g.enviar(nota, "olá".toByteArray(), "Coleta", atualizar = true)
        g.enviar(foto, binario, "Coleta", atualizar = false)
        val a = g.arvore()
        assertEquals("só arquivos de coletas/", setOf(nota, foto), a.blobs.keys)
        assertEquals(arquivos.getValue(nota).sha, a.blobs[nota])
        assertFalse(a.incompleta)
        assertEquals("olá", g.baixar(nota).decodeToString())
        assertArrayEquals(binario, g.baixar(foto))
        assertThrows(ErroPermanente::class.java) { g.baixar("coletas/nao/existe.md") }
        truncada = true
        assertTrue(g.arvore().incompleta)
        assertTrue("repositório vazio não é erro", git("eu/vazio").arvore().blobs.isEmpty())
    }

    @Test fun apaga() {
        val g = git()
        g.enviar(nota, "v1".toByteArray(), "Coleta", atualizar = true)
        val sha = arquivos.getValue(nota).sha
        val e = assertThrows(IOException::class.java) { g.apagar(nota, "f".repeat(40), "Remove") }
        assertFalse("sha velho é erro passageiro", e is ErroPermanente)
        assertTrue(nota in arquivos)
        g.apagar(nota, sha, "Remove coleta")
        assertFalse(nota in arquivos)
        g.apagar(nota, sha, "Remove coleta") // de novo: já inexistente não é erro
    }

    @Test fun validaAConfiguracao() {
        assertNull(Git.Config("eu/privado", "main", token).problema())
        assertNotNull(Git.Config("../x", "main", token).problema())
        assertNotNull(Git.Config("eu/privado", "m\"ain", token).problema())
        assertNotNull(Git.Config("eu/privado", "main", "curto").problema())
    }

    @Test fun semRedeEErroPassageiro() {
        val porta = ServerSocket(0).use { it.localPort }
        val e = assertThrows(IOException::class.java) { Git(Git.Config("eu/privado", "main", token), "http://127.0.0.1:$porta").testar() }
        assertFalse(e is ErroPermanente)
    }
}

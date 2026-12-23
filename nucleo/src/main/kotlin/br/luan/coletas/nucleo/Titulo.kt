package br.luan.coletas.nucleo

import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL

/** Busca o título de uma página. Recusa endereços locais e privados, para não consultar a rede interna. */
object Titulo {
    private const val MAX_SALTOS = 4
    private const val MAX_BYTES = 65_536
    private const val MAX_LETRAS = 200
    private val OG =
        Regex(
            "<meta[^>]+property=[\"']og:title[\"'][^>]*content=[\"']([^\"']*)[\"']|" +
                "<meta[^>]+content=[\"']([^\"']*)[\"'][^>]*property=[\"']og:title[\"']",
            RegexOption.IGNORE_CASE,
        )
    private val TITLE = Regex("<title[^>]*>(.*?)</title>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val CHARSET = Regex("charset=([\\w-]+)", RegexOption.IGNORE_CASE)
    private val ENTIDADE = Regex("&(#x?[0-9a-fA-F]+|amp|lt|gt|quot|apos|nbsp);")
    private val NOMES = mapOf("amp" to "&", "lt" to "<", "gt" to ">", "quot" to "\"", "apos" to "'", "nbsp" to " ")

    /** Só para testes. */
    internal var permitirLocal = false

    internal fun permitido(host: String): Boolean =
        permitirLocal || runCatching { InetAddress.getAllByName(host).none { privado(it) } }.getOrDefault(false)

    private fun privado(a: InetAddress): Boolean {
        val b = a.address
        return a.isAnyLocalAddress ||
            a.isLoopbackAddress ||
            a.isSiteLocalAddress ||
            a.isLinkLocalAddress ||
            a.isMulticastAddress ||
            (b.size == 16 && b[0].toInt() and 0xfe == 0xfc) ||
            (b.size == 4 && b[0].toInt() and 0xff == 100 && b[1].toInt() and 0xc0 == 64)
    }

    fun buscar(url: String): String? = runCatching { seguir(url) }.getOrNull()

    private fun seguir(inicio: String): String? {
        var atual = URL(inicio)
        repeat(MAX_SALTOS) {
            if (atual.protocol != "https" && atual.protocol != "http") return null
            if (!permitido(atual.host)) return null
            val h = atual.openConnection() as HttpURLConnection
            h.instanceFollowRedirects = false
            h.connectTimeout = 6000
            h.readTimeout = 6000
            h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) Klip")
            h.setRequestProperty("Accept", "text/html")
            h.setRequestProperty("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.5")
            val codigo = h.responseCode
            if (codigo in 300..399) {
                atual = URL(atual, h.getHeaderField("Location") ?: return null)
                return@repeat
            }
            val tipo = h.contentType
            if (codigo != 200 || (tipo != null && "html" !in tipo.lowercase())) return null
            val letras = tipo?.let { CHARSET.find(it)?.groupValues?.get(1) } ?: "UTF-8"
            return extrair(String(inicioDaPagina(h), charset(letras)))
        }
        return null
    }

    private fun inicioDaPagina(h: HttpURLConnection): ByteArray =
        h.inputStream.use { entrada ->
            val saida = ByteArrayOutputStream()
            val parte = ByteArray(8192)
            while (saida.size() < MAX_BYTES) {
                val n = entrada.read(parte)
                if (n <= 0) break
                saida.write(parte, 0, n)
            }
            saida.toByteArray()
        }

    internal fun extrair(html: String): String? {
        val og = OG.find(html)?.let { m -> m.groupValues.drop(1).firstOrNull { it.isNotEmpty() } }
        val bruto = og?.takeIf { it.isNotBlank() } ?: TITLE.find(html)?.groupValues?.get(1) ?: return null
        return decodificar(bruto)
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(MAX_LETRAS)
            .ifEmpty { null }
    }

    private fun decodificar(texto: String): String =
        ENTIDADE.replace(texto) { m ->
            val e = m.groupValues[1]
            NOMES[e] ?: runCatching {
                val codigo = if (e[1] == 'x') e.substring(2).toInt(16) else e.substring(1).toInt()
                String(Character.toChars(codigo))
            }.getOrDefault(m.value)
        }
}

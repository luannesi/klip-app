package br.luan.coletas.nucleo

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL
import java.net.URLEncoder

/** Busca o título de uma página. Recusa endereços locais e privados, para não consultar a rede interna. */
object Titulo {
    private const val MAX_SALTOS = 4
    private const val MAX_BYTES = 1_048_576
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

    private val JSON = Regex("\"title\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"")

    /** Páginas de entrada, de erro ou de verificação: o endereço diz mais que estes títulos. */
    private val GENERICOS =
        setOf(
            "instagram",
            "facebook",
            "linkedin",
            "login • instagram",
            "log in or sign up",
            "sign up | linkedin",
            "linkedin: log in or sign up",
            "x",
            "x. it’s what’s happening",
            "tiktok - make your day",
            "youtube",
            "reddit - the heart of the internet",
            "just a moment",
            "attention required! | cloudflare",
            "access denied",
            "403 forbidden",
            "404 not found",
            "redirecting",
            "sem título",
            "untitled",
        )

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

    /** O título da página, ou nulo se ela não tem um que sirva. Lança [IOException] quando vale tentar de novo. */
    fun buscar(url: String): String? =
        try {
            // A página do YouTube guarda o título longe do começo; o serviço de incorporação responde só com ele.
            if (Url.plataforma(url) == "YouTube") doYouTube(url) else ler(url, "html")?.let(::extrair)
        } catch (e: IOException) {
            throw e
        } catch (_: Exception) {
            null
        }

    private fun doYouTube(url: String): String? =
        ler("https://www.youtube.com/oembed?format=json&url=" + URLEncoder.encode(url, "UTF-8"), "json")?.let(::extrairJson)

    /** Segue os redirecionamentos e devolve o conteúdo, se for do [formato] pedido. */
    private fun ler(inicio: String, formato: String): String? {
        var atual = URL(inicio)
        repeat(MAX_SALTOS) {
            if (atual.protocol != "https" && atual.protocol != "http") return null
            // Sem rede, falha aqui com IOException, e não como endereço recusado.
            InetAddress.getAllByName(atual.host)
            if (!permitido(atual.host)) return null
            val h = atual.openConnection() as HttpURLConnection
            h.instanceFollowRedirects = false
            h.connectTimeout = 6000
            h.readTimeout = 6000
            h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) Klip")
            h.setRequestProperty("Accept", if (formato == "json") "application/json" else "text/html")
            h.setRequestProperty("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.5")
            val codigo = h.responseCode
            if (codigo in 300..399) {
                atual = URL(atual, h.getHeaderField("Location") ?: return null)
                return@repeat
            }
            if (codigo == 429 || codigo >= 500) throw IOException("HTTP $codigo")
            val tipo = h.contentType
            if (codigo != 200 || (tipo != null && formato !in tipo.lowercase())) return null
            val letras = tipo?.let { CHARSET.find(it)?.groupValues?.get(1) } ?: "UTF-8"
            return String(inicioDaPagina(h), charset(letras))
        }
        return null
    }

    /** Lê até o fim do cabeçalho da página: o título está nele, e o resto só gasta internet. */
    private fun inicioDaPagina(h: HttpURLConnection): ByteArray =
        h.inputStream.use { entrada ->
            val saida = ByteArrayOutputStream()
            val parte = ByteArray(16_384)
            while (saida.size() < MAX_BYTES) {
                val n = entrada.read(parte)
                if (n <= 0) break
                saida.write(parte, 0, n)
                if ("</head>" in String(parte, 0, n, Charsets.ISO_8859_1).lowercase()) break
            }
            saida.toByteArray()
        }

    /** Limpa um título recebido de outro lugar, como o assunto que o navegador manda ao compartilhar. */
    fun limpar(bruto: String?): String? =
        bruto
            ?.replace(Regex("\\s+"), " ")
            ?.trim()
            ?.take(MAX_LETRAS)
            ?.takeUnless { it.isEmpty() || it.lowercase().trimEnd('.', '…', '!') in GENERICOS || it.startsWith("http") }

    internal fun extrairJson(json: String): String? =
        JSON.find(json)?.groupValues?.get(1)?.let { s ->
            limpar(
                Regex("\\\\(u[0-9a-fA-F]{4}|.)").replace(s) { m ->
                    val e = m.groupValues[1]
                    when {
                        e.length == 5 ->
                            e
                                .substring(1)
                                .toInt(16)
                                .toChar()
                                .toString()
                        e in "nrtbf" -> " "
                        else -> e
                    }
                },
            )
        }

    internal fun extrair(html: String): String? {
        val og = OG.find(html)?.let { m -> m.groupValues.drop(1).firstOrNull { it.isNotEmpty() } }
        val bruto = og?.takeIf { it.isNotBlank() } ?: TITLE.find(html)?.groupValues?.get(1) ?: return null
        return limpar(decodificar(bruto))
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

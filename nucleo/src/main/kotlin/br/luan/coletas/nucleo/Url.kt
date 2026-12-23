package br.luan.coletas.nucleo

/** Limpeza e leitura de endereços compartilhados. */
object Url {
    private val ENDERECO =
        Regex("(?i)^(https?://)?(([\\p{L}\\p{N}-]+\\.)+\\p{L}{2,}|(\\d{1,3}\\.){3}\\d{1,3})(:\\d+)?([/?#]\\S*)?$")
    private val LINK = Regex("https?://[^\\s<>\"]+", RegexOption.IGNORE_CASE)
    private val RASTREADORES = setOf("igsh", "igshid", "fbclid")
    private val SITES =
        listOf(
            "youtube.com" to "YouTube",
            "youtu.be" to "YouTube",
            "linkedin.com" to "LinkedIn",
            "instagram.com" to "Instagram",
            "github.com" to "GitHub",
            "x.com" to "X",
            "twitter.com" to "X",
            "facebook.com" to "Facebook",
            "reddit.com" to "Reddit",
            "arxiv.org" to "arXiv",
            "medium.com" to "Medium",
            "tiktok.com" to "TikTok",
        )

    fun normalizar(texto: String?): String? {
        val t = texto?.replace("\u200e", "")?.replace("\u200f", "")?.trim() ?: return null
        if (!ENDERECO.matches(t)) return null
        return if (t.startsWith("http", ignoreCase = true) && "://" in t) t else "https://$t"
    }

    /** Primeiro link de um texto compartilhado, sem rastreadores (igsh, utm_*, fbclid). */
    fun extrair(texto: String?): String? {
        if (texto == null) return null
        val achado = LINK.find(texto)?.value?.replace(Regex("[.,;:!?)\\]'\"]+$"), "") ?: texto.trim()
        val url = normalizar(achado) ?: return null
        val inicio = url.indexOf('?')
        if (inicio < 0) return url
        val ancora = url.indexOf('#').takeIf { it > inicio } ?: url.length
        val mantidos = url.substring(inicio + 1, ancora).split("&").filter { it.isNotEmpty() && !rastreador(it) }
        val consulta = if (mantidos.isEmpty()) "" else mantidos.joinToString("&", prefix = "?")
        return url.substring(0, inicio) + consulta + url.substring(ancora)
    }

    private fun rastreador(parametro: String): Boolean {
        val nome = parametro.substringBefore("=").lowercase()
        return nome in RASTREADORES || nome.startsWith("utm_")
    }

    /** Texto que acompanha o link, sem o link. */
    fun semLink(texto: String): String = texto.replaceFirst(Regex("(?i)https?://\\S+"), "").trim()

    fun plataforma(url: String): String {
        val host =
            url
                .substringAfter("://")
                .split(Regex("[/?#:]"))[0]
                .lowercase()
                .replaceFirst(Regex("^(www|m|mobile)\\."), "")
        return SITES.firstOrNull { (site, _) -> host == site || host.endsWith(".$site") }?.second ?: host
    }
}

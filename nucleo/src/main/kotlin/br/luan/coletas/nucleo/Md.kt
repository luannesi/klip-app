package br.luan.coletas.nucleo

/** O arquivo Markdown de cada coleta no repositório. O formato não muda: há arquivos antigos gravados assim. */
object Md {
    data class Coleta(
        val plataforma: String,
        val titulo: String? = null,
        val url: String? = null,
        val imagem: String? = null,
        val nota: String? = null,
        val texto: String? = null,
    )

    fun gerar(
        c: Coleta,
        quando: String,
    ): String =
        buildString {
            append("# ${c.plataforma}\n\n- Data: $quando\n")
            if (!c.titulo.isNullOrBlank()) append("- Título: ${c.titulo.trim().replace("\n", " ")}\n")
            if (c.url != null) append("- URL: ${c.url}\n")
            if (c.imagem != null) append("- Print: ![print](${c.imagem})\n")
            if (!c.nota.isNullOrBlank()) append("- Nota: ${c.nota.trim().replace("\r", "").replace("\n", " ")}\n")
            if (c.texto != null) {
                append("\n")
                c.texto
                    .replace("\r", "")
                    .split("\n")
                    .forEach { append("> $it\n") }
            }
        }

    /** O caminho inverso de [gerar]; nulo se não parecer uma coleta. */
    fun ler(md: String): Coleta? {
        val linhas = md.replace("\r", "").split("\n")
        if (!linhas[0].startsWith("# ") || linhas[0].trim().length < 3) return null
        var c = Coleta(linhas[0].substring(2).trim())
        val texto = mutableListOf<String>()
        for (l in linhas.drop(1)) {
            when {
                l.startsWith("> ") || l == ">" -> texto += l.drop(2)
                l.startsWith("- Título: ") -> c = c.copy(titulo = l.substring(10).campo())
                l.startsWith("- URL: ") -> c = c.copy(url = l.substring(7).campo())
                l.startsWith("- Nota: ") -> c = c.copy(nota = l.substring(8).campo())
                l.startsWith("- Print: ![print](") && l.endsWith(")") -> c = c.copy(imagem = l.substring(18, l.length - 1))
            }
        }
        return c.copy(texto = if (texto.isEmpty()) null else texto.joinToString("\n"))
    }

    private fun String.campo(): String? = trim().ifEmpty { null }
}

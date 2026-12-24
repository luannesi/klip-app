package br.luan.coletas.nucleo

import java.text.Normalizer

/** Etiquetas de uma coleta, guardadas como "tese, ideias". */
object Etiquetas {
    private const val MAX_LETRAS = 40

    /** Separa por vírgula, tira o # e as repetidas. Maiúsculas e acentos não criam uma etiqueta nova. */
    fun ler(texto: String?): List<String> =
        texto
            .orEmpty()
            .split(',', ';', '\n')
            .map {
                it
                    .trim()
                    .trimStart('#')
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .take(MAX_LETRAS)
            }.filter { it.isNotEmpty() }
            .distinctBy(::simples)

    fun gravar(etiquetas: List<String>): String? = ler(etiquetas.joinToString(",")).joinToString(", ").ifEmpty { null }

    fun tem(texto: String?, etiqueta: String): Boolean = ler(texto).any { simples(it) == simples(etiqueta) }

    private val ACENTOS = Regex("\\p{M}")

    /** Sem acento e em minúsculas, para comparar e buscar. */
    fun simples(s: String): String = Normalizer.normalize(s, Normalizer.Form.NFD).replace(ACENTOS, "").lowercase()
}

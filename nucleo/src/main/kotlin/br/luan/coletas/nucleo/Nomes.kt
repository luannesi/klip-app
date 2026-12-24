package br.luan.coletas.nucleo

import java.text.Normalizer
import java.util.Locale

/**
 * Caminhos das coletas no repositório, pelo guia de nomenclatura (docs/adr/familia/0012):
 * `coletas/2026-12-23/2026-12-23_KLIP_youtube-091011-ab12cd34.md`. O nome não leva versão: o histórico fica no Git.
 * O número final identifica a coleta entre aparelhos.
 */
object Nomes {
    /** O que o caminho diz: identificador e momento, em `yyyy-MM-dd HH-mm-ss`. */
    data class Lido(val id8: String, val quando: String)

    private const val DIA = "(\\d{4}-\\d{2}-\\d{2})"
    private val ATUAL = Regex("^coletas/$DIA/\\1_KLIP_[a-z0-9-]+-(\\d{2})(\\d{2})(\\d{2})-([0-9a-f]{8})\\.md$")

    /** Até a versão 3.0: `coletas/2026-12-19/09-10-11_YouTube_ab12cd34.md`. Continua lido e atualizado no mesmo lugar. */
    private val ANTIGO = Regex("^coletas/$DIA/(\\d{2}-\\d{2}-\\d{2})_[^/]+_([0-9a-f]{8})\\.md$")
    private val ACENTOS = Regex("\\p{M}")

    private fun semAcento(t: String) = Normalizer.normalize(t, Normalizer.Form.NFD).replace(ACENTOS, "")

    /** Caminho sem extensão. [dia] em `yyyy-MM-dd` e [hora] em `HH-mm-ss`. */
    fun base(dia: String, hora: String, plataforma: String, id8: String): String {
        val palavras = semAcento(plataforma).lowercase(Locale.ROOT).split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        val origem = palavras.take(3).joinToString("-").ifEmpty { "coleta" }
        return "coletas/$dia/${dia}_KLIP_$origem-${hora.replace("-", "")}-$id8"
    }

    fun baseAntiga(dia: String, hora: String, plataforma: String, id8: String): String =
        "coletas/$dia/${hora}_${semAcento(plataforma).replace(Regex("[^A-Za-z0-9._-]+"), "-")}_$id8"

    /** Nulo se o caminho não for de uma coleta. */
    fun ler(caminho: String): Lido? {
        ATUAL.find(caminho)?.destructured?.let { (dia, h, m, s, id) -> return Lido(id, "$dia $h-$m-$s") }
        return ANTIGO.find(caminho)?.destructured?.let { (dia, hora, id) -> Lido(id, "$dia $hora") }
    }
}

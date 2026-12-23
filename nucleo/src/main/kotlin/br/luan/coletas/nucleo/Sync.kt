package br.luan.coletas.nucleo

import java.security.MessageDigest

/** Regras da sincronização nos dois sentidos com o repositório. */
object Sync {
    enum class Acao { NADA, ENVIAR, MARCAR_SINCRONIZADO, BAIXAR_EDICAO, REMOVER_LOCAL, APAGAR_REMOTO, LIMPAR_BASE }

    private val CAMINHO = Regex("^coletas/\\d{4}-\\d{2}-\\d{2}/\\d{2}-\\d{2}-\\d{2}_[^/]+_([0-9a-f]{8})\\.md$")

    /** SHA-1 de blob do Git: é o identificador que o GitHub guarda, então dá para comparar sem baixar o arquivo. */
    fun blobSha(dados: ByteArray): String {
        val m = MessageDigest.getInstance("SHA-1")
        m.update("blob ${dados.size}\u0000".toByteArray())
        return m.digest(dados).joinToString("") { "%02x".format(it) }
    }

    /**
     * [remoto]: sha do .md no repositório (nulo = não existe). [base]: sha da última sincronização (nulo = nunca).
     * [local]: sha do .md que o app geraria hoje para o item.
     */
    fun decidir(
        naLixeira: Boolean,
        pendente: Boolean,
        remoto: String?,
        base: String?,
        local: String?,
    ): Acao =
        when {
            naLixeira && remoto != null -> Acao.APAGAR_REMOTO
            naLixeira -> if (base != null) Acao.LIMPAR_BASE else Acao.NADA
            // Apagado no GitHub, ou nunca enviado.
            remoto == null -> if (base != null && !pendente) Acao.REMOVER_LOCAL else Acao.ENVIAR
            // A edição local vence o conflito.
            pendente -> if (remoto == local) Acao.MARCAR_SINCRONIZADO else Acao.ENVIAR
            remoto == base -> Acao.NADA
            // Item antigo sem histórico: não sobrescreve nada.
            remoto == local || base == null -> Acao.MARCAR_SINCRONIZADO
            else -> Acao.BAIXAR_EDICAO
        }

    /** "coletas/2026-12-19/09-10-11_YouTube_ab12cd34.md" -> "ab12cd34"; nulo se não for uma coleta. */
    fun id8(caminho: String): String? = CAMINHO.find(caminho)?.groupValues?.get(1)
}

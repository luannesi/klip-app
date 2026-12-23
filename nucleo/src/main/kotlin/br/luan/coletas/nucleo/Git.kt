package br.luan.coletas.nucleo

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64

/** Erro que não se resolve sozinho (token, repositório, permissão): não vale tentar de novo automaticamente. */
class ErroPermanente(
    mensagem: String,
) : IOException(mensagem)

/** Acesso a um repositório privado pela API do GitHub. */
class Git(
    val config: Config,
    private val base: String = "https://api.github.com",
) {
    data class Config(
        val repo: String,
        val branch: String,
        val token: String,
    ) {
        /** O que está errado, em uma frase; nulo se estiver tudo certo. */
        fun problema(): String? =
            when {
                !REPO.matches(repo) -> "Repositório deve ser no formato dono/nome"
                !BRANCH.matches(branch) -> "Branch inválida"
                token.length < 20 || token.any { it.isWhitespace() } -> "Token ausente ou inválido"
                else -> null
            }
    }

    /** Arquivos de coletas/ com o sha de cada um. [incompleta]: o GitHub cortou a lista. */
    class Arvore(
        val blobs: MutableMap<String, String> = mutableMapOf(),
        val incompleta: Boolean = false,
    )

    private class Resposta(
        val codigo: Int,
        val dados: ByteArray,
    ) {
        val texto get() = dados.decodeToString()
    }

    private fun conteudo(caminho: String) = "/repos/${config.repo}/contents/$caminho"

    private fun pedir(
        caminho: String,
        metodo: String = "GET",
        json: String? = null,
        aceita: String = "application/vnd.github+json",
    ): Resposta {
        val h = URL(base + caminho).openConnection() as HttpURLConnection
        h.requestMethod = metodo
        h.connectTimeout = 20_000
        h.readTimeout = 60_000
        h.instanceFollowRedirects = false
        h.setRequestProperty("Authorization", "Bearer ${config.token}")
        h.setRequestProperty("Accept", aceita)
        h.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        h.setRequestProperty("User-Agent", "Klip-Android")
        if (json != null) {
            h.doOutput = true
            h.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            h.outputStream.use { it.write(json.toByteArray()) }
        }
        val codigo = h.responseCode
        // Um download interrompido não pode virar um arquivo pela metade: só o corpo dos erros é opcional.
        val dados =
            if (codigo < 400) {
                h.inputStream.use { it.readBytes() }
            } else {
                runCatching { h.errorStream?.use { it.readBytes() } }.getOrNull() ?: ByteArray(0)
            }
        return Resposta(codigo, dados)
    }

    private fun erro(codigo: Int): IOException =
        when (codigo) {
            401 -> ErroPermanente("Token inválido ou expirado")
            403 -> ErroPermanente("Token sem permissão de escrita em Contents, ou limite de requisições")
            404 -> ErroPermanente("Repositório/branch não encontrado ou token sem acesso a ele")
            429 -> IOException("Limite de requisições do GitHub; nova tentativa em breve")
            else -> IOException("GitHub respondeu $codigo")
        }

    /** Recusa repositório público: os prints podem conter dados sensíveis. */
    fun testar() {
        val r = pedir("/repos/${config.repo}")
        if (r.codigo != 200) throw erro(r.codigo)
        if ("\"private\":true" !in r.texto.replace(" ", "")) throw ErroPermanente("O repositório é público; use um privado")
    }

    /** Cria o arquivo. Se já existir: ignora ou, com [atualizar], reescreve só se o conteúdo mudou. */
    fun enviar(
        caminho: String,
        dados: ByteArray,
        mensagem: String,
        atualizar: Boolean,
    ) {
        var sha: String? = null
        repeat(2) { tentativa ->
            val campoSha = if (sha != null) "\"sha\":\"$sha\"," else ""
            val json =
                "{\"message\":\"${limpa(mensagem)}\",\"branch\":\"${config.branch}\",$campoSha" +
                    "\"content\":\"${Base64.getEncoder().encodeToString(dados)}\"}"
            val r = pedir(conteudo(caminho), "PUT", json)
            when {
                r.codigo == 200 || r.codigo == 201 -> return
                r.codigo == 422 && "sha" in r.texto -> {
                    if (!atualizar) return
                    if (tentativa == 1) throw IOException("Conflito ao atualizar $caminho")
                    sha = shaSeDiferente(caminho, dados) ?: return
                }
                else -> throw erro(r.codigo)
            }
        }
    }

    /** Lista todos os arquivos de coletas/ em uma só requisição. */
    fun arvore(): Arvore {
        val r = pedir("/repos/${config.repo}/git/trees/${config.branch}?recursive=1")
        if (r.codigo == 409) return Arvore() // repositório ainda vazio
        if (r.codigo != 200) throw erro(r.codigo)
        val blobs = BLOB.findAll(r.texto).associate { it.groupValues[1] to it.groupValues[2] }
        return Arvore(blobs.toMutableMap(), "\"truncated\":true" in r.texto.replace(" ", ""))
    }

    fun baixar(caminho: String): ByteArray {
        val r = pedir(conteudo(caminho) + "?ref=${config.branch}", aceita = "application/vnd.github.raw+json")
        if (r.codigo != 200) throw erro(r.codigo)
        return r.dados
    }

    /** Apaga um arquivo (o histórico do Git continua guardando o conteúdo). Já inexistente conta como feito. */
    fun apagar(
        caminho: String,
        sha: String,
        mensagem: String,
    ) {
        val json = "{\"message\":\"${limpa(mensagem)}\",\"branch\":\"${config.branch}\",\"sha\":\"$sha\"}"
        when (val codigo = pedir(conteudo(caminho), "DELETE", json).codigo) {
            200, 404 -> Unit
            409, 422 -> throw IOException("Conflito ao apagar $caminho")
            else -> throw erro(codigo)
        }
    }

    private fun shaSeDiferente(
        caminho: String,
        novo: ByteArray,
    ): String? {
        val r = pedir(conteudo(caminho) + "?ref=${config.branch}")
        if (r.codigo != 200) throw erro(r.codigo)
        val sha = SHA.find(r.texto)?.groupValues?.get(1) ?: throw IOException("Resposta sem sha para $caminho")
        val atual =
            CONTEUDO.find(r.texto)?.groupValues?.get(1)?.let { c ->
                runCatching { Base64.getDecoder().decode(c.replace("\\n", "")) }.getOrNull()
            }
        return sha.takeUnless { atual != null && atual.contentEquals(novo) }
    }

    private fun limpa(mensagem: String) = mensagem.replace(Regex("[^\\w .:-]"), "")

    private companion object {
        val REPO = Regex("[\\w-]+/(?!\\.{1,2}$)[\\w.-]+")
        val BRANCH = Regex("[\\w./-]{1,100}")
        val SHA = Regex("\"sha\"\\s*:\\s*\"([0-9a-f]{40})\"")
        val CONTEUDO = Regex("\"content\"\\s*:\\s*\"([^\"]*)\"")
        val BLOB =
            Regex(
                "\"path\"\\s*:\\s*\"(coletas/[^\"]+)\"\\s*,\\s*\"mode\"\\s*:\\s*\"100\\d+\"\\s*,\\s*" +
                    "\"type\"\\s*:\\s*\"blob\"\\s*,\\s*\"sha\"\\s*:\\s*\"([0-9a-f]{40})\"",
            )
    }
}

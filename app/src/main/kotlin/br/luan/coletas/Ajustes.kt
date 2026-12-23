package br.luan.coletas

import android.content.Context
import androidx.core.content.edit
import br.luan.coletas.nucleo.Git
import br.luan.familia.AppMode
import br.luan.familia.ThemeMode

/** O que muda em cada modo, em uma frase. */
val AppMode.resumo: String
    get() =
        when (this) {
            AppMode.ULTRA -> "A última coleta em destaque, pronta para abrir"
            AppMode.MINIMAL -> "Lista, busca, nota de voz e sincronização"
            AppMode.FULL -> "Tudo: filtros, seleção de várias, branch e títulos"
        }

/** Preferências do app, no mesmo arquivo das versões anteriores. */
class Ajustes(private val contexto: Context) {
    private val p = contexto.applicationContext.getSharedPreferences("cfg", Context.MODE_PRIVATE)

    /** Gravado na primeira leitura, para uma atualização futura não mudar o modo de ninguém. */
    var modo: AppMode
        get() = AppMode.parse(p.getString("modo", null)) ?: modoAnterior().also { modo = it }
        set(v) = p.edit { putString("modo", v.name) }

    /** Até a 2.6 o modo era um "completo" sim ou não. */
    private fun modoAnterior(): AppMode =
        when {
            !p.contains("completo") -> AppMode.initial(contexto)
            p.getBoolean("completo", false) -> AppMode.FULL
            else -> AppMode.MINIMAL
        }

    var tema: ThemeMode
        get() = ThemeMode.entries.firstOrNull { it.name == p.getString("tema", null) } ?: ThemeMode.SYSTEM
        set(v) = p.edit { putString("tema", v.name) }

    /** Pede a tela de bloqueio do Android para abrir o app. */
    var trava: Boolean
        get() = p.getBoolean("trava", false)
        set(v) = p.edit { putBoolean("trava", v) }

    /** Busca o título das páginas salvas. */
    var titulos: Boolean
        get() = p.getBoolean("titulo", true)
        set(v) = p.edit { putBoolean("titulo", v) }

    /** O que está nos campos, mesmo incompleto. */
    val repositorio: Git.Config
        get() =
            Git.Config(
                repo = p.getString("repo", null).orEmpty(),
                branch = p.getString("branch", null) ?: "main",
                token = p.getString("token", null).orEmpty(),
            )

    /** Nulo enquanto a sincronização não foi configurada. */
    val sincronizacao: Git.Config? get() = repositorio.takeUnless { it.repo.isEmpty() && it.token.isEmpty() }

    /** Grava o repositório. Se ele mudou, o histórico de sincronização anterior deixa de valer. */
    fun salvarRepositorio(novo: Git.Config) {
        val atual = repositorio
        if (novo.repo != atual.repo || novo.branch != atual.branch) Db.de(contexto).limparBases()
        p.edit {
            putString("repo", novo.repo)
            putString("branch", novo.branch)
            putString("token", novo.token)
        }
    }
}

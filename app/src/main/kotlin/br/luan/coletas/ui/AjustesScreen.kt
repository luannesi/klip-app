package br.luan.coletas.ui

import android.app.KeyguardManager
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.luan.coletas.Modelo
import br.luan.coletas.Ui
import br.luan.coletas.nucleo.Git
import br.luan.coletas.resumo
import br.luan.familia.ActionRow
import br.luan.familia.AppIcons
import br.luan.familia.InlineNotice
import br.luan.familia.ModeSection
import br.luan.familia.NoticeKind
import br.luan.familia.PrimaryButton
import br.luan.familia.SectionLabel
import br.luan.familia.SettingsNote
import br.luan.familia.SettingsPage
import br.luan.familia.Space
import br.luan.familia.SwitchRow
import br.luan.familia.ThemeSection
import kotlinx.coroutines.launch

@Composable
fun AjustesScreen(modelo: Modelo, onVoltar: () -> Unit, onLixeira: () -> Unit) {
    val ui by modelo.ui.collectAsStateWithLifecycle()
    val contexto = LocalContext.current
    SettingsPage(onVoltar) {
        ModeSection(ui.modo, modelo::modo) { it.resumo }
        ThemeSection(ui.tema, modelo::tema)
        Repositorio(ui, modelo)
        SectionLabel("Privacidade")
        SwitchRow("Pedir o bloqueio de tela para abrir", ui.trava, { ligar ->
            if (ligar && !contexto.getSystemService(KeyguardManager::class.java).isDeviceSecure) {
                Toast.makeText(contexto, "Defina antes um PIN, padrão ou biometria no Android", Toast.LENGTH_LONG).show()
            } else {
                modelo.trava(ligar)
            }
        }, summary = "Também esconde o app nos recentes")
        if (ui.modo.isFull) {
            SwitchRow("Buscar o título das páginas", ui.titulos, modelo::titulos, summary = "Acessa cada link salvo para saber o nome dele")
        }
        ActionRow(
            "Lixeira",
            onLixeira,
            summary = if (ui.lixeira.isEmpty()) "Vazia" else "${ui.lixeira.size} por até 30 dias",
            icon = AppIcons.Trash2,
        )
    }
}

/** Onde as coletas são guardadas. O token fica só neste celular. */
@Composable
private fun Repositorio(ui: Ui, modelo: Modelo) {
    val escopo = rememberCoroutineScope()
    var repo by rememberSaveable { mutableStateOf(ui.repositorio.repo) }
    var branch by rememberSaveable { mutableStateOf(ui.repositorio.branch) }
    var token by rememberSaveable { mutableStateOf(ui.repositorio.token) }
    var testando by remember { mutableStateOf(false) }
    var resultado by remember { mutableStateOf<Pair<String, Boolean>?>(null) }

    SectionLabel("Repositório no GitHub")
    Column(Modifier.padding(horizontal = Space.screen), verticalArrangement = Arrangement.spacedBy(Space.m)) {
        Campo(repo, { repo = it }, "Repositório privado", "usuario/klip-data")
        if (ui.modo.isFull) Campo(branch, { branch = it }, "Branch", "main")
        Campo(token, { token = it }, "Token de acesso", "github_pat_…", secreto = true)
        resultado?.let { (texto, certo) -> InlineNotice(texto, kind = if (certo) NoticeKind.INFO else NoticeKind.WARNING) }
        PrimaryButton(
            if (testando) "Testando…" else "Salvar e testar",
            {
                testando = true
                escopo.launch {
                    resultado = modelo.salvarRepositorio(Git.Config(repo.trim(), branch.trim().ifEmpty { "main" }, token.trim()))
                    testando = false
                }
            },
            Modifier.fillMaxWidth(),
            enabled = !testando,
        )
    }
    SettingsNote("O token precisa de \"Contents: Read and write\" só nesse repositório e fica apenas neste celular.")
}

@Composable
private fun Campo(valor: String, mudar: (String) -> Unit, nome: String, exemplo: String, secreto: Boolean = false) {
    OutlinedTextField(
        value = valor,
        onValueChange = mudar,
        label = { Text(nome) },
        placeholder = { Text(exemplo) },
        singleLine = true,
        shape = MaterialTheme.shapes.small,
        visualTransformation = if (secreto) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions =
            KeyboardOptions(
                keyboardType = if (secreto) KeyboardType.Password else KeyboardType.Uri,
                autoCorrectEnabled = false,
            ),
        modifier = Modifier.fillMaxWidth(),
    )
}

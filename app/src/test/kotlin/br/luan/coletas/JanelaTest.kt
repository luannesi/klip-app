package br.luan.coletas

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import br.luan.coletas.ui.JanelaEtiquetas
import br.luan.familia.AppDialog
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xhdpi")
class JanelaTest {
    @get:Rule val compose = createComposeRule()

    private fun parar(nome: String, conteudo: @Composable () -> Unit) {
        compose.setContent(conteudo)
        compose.waitForIdle()
        println("PAROU $nome")
    }

    @Test fun a_soCampo() = parar("campo") { AppDialog("t", {}, "ok", {}) { OutlinedTextField("", {}) } }

    @Test fun b_campoComRotulo() = parar("rotulo") { AppDialog("t", {}, "ok", {}) { OutlinedTextField("", {}, label = { Text("r") }) } }

    @Test fun c_rolagem() =
        parar("rolagem") {
            AppDialog("t", {}, "ok", {}) { Column(Modifier.verticalScroll(rememberScrollState())) { OutlinedTextField("", {}) } }
        }

    @Test fun d_semCampo() =
        parar("sem campo") { AppDialog("t", {}, "ok", {}) { Column(Modifier.verticalScroll(rememberScrollState())) { Text("x") } } }

    @Test fun e_inteira() = parar("inteira") { JanelaEtiquetas("t", listOf("recibos"), listOf("recibos"), {}) {} }

    @Test fun f_foraDaJanela() = parar("fora") { OutlinedTextField("", {}, label = { Text("r") }) }
}

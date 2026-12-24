package br.luan.coletas

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import br.luan.coletas.ui.CamposEtiquetas
import org.junit.Assert.assertEquals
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

    @Test fun marcaDesmarcaEDigita() {
        var escolhidas by mutableStateOf(listOf("recibos"))
        var novas by mutableStateOf("")
        compose.setContent {
            CamposEtiquetas(listOf("recibos"), listOf("Recibos", "tese"), escolhidas, { escolhidas = it }, novas, { novas = it })
        }
        compose.onNodeWithText("Recibos").assertDoesNotExist()
        compose.onNodeWithText("tese").performClick()
        compose.onNodeWithText("recibos").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("ler depois")
        compose.runOnIdle {
            assertEquals(listOf("tese"), escolhidas)
            assertEquals("ler depois", novas)
        }
    }
}

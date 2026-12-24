package br.luan.coletas

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import br.luan.familia.AppMode
import br.luan.familia.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import java.io.File

/** Abre o app de verdade nos três modos e salva imagens das telas para revisão. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w393dp-h851dp-xhdpi")
class TelasTest {
    @get:Rule val compose = createAndroidComposeRule<Main>()

    init {
        // Sem internet e sem o reconhecedor do Android nos testes.
        Completar.titulo = { "Título achado na página" }
        Leitor.motor = { "Nota fiscal\nReunião de orçamento, 15h" }
    }

    private val modelo get() = androidx.lifecycle.ViewModelProvider(compose.activity)[Modelo::class.java]

    private fun esperar(o: String, condicao: () -> Boolean) =
        try {
            compose.waitUntil(15_000, condicao)
        } catch (e: Throwable) {
            throw AssertionError("Não apareceu: $o\n" + compose.onAllNodes(isRoot()).printToString(maxDepth = 40), e)
        }

    private fun textos(t: String) = compose.onAllNodesWithText(t).fetchSemanticsNodes().size

    private fun icones(t: String) = compose.onAllNodesWithContentDescription(t).fetchSemanticsNodes().size

    // Um teste só: o banco fica aberto entre os testes.
    @Test fun osTresModos() {
        esperar("lista vazia") { textos("Nenhuma coleta ainda") == 1 }
        val db = Db.de(compose.activity)
        val agora = System.currentTimeMillis()
        db.inserir(
            Coleta(ts = agora, plataforma = "YouTube", url = "https://youtube.com/watch?v=x", titulo = "Introdução a metaheurísticas"),
        )
        db.inserir(Coleta(ts = agora - 1000, plataforma = "Nota de voz", texto = "Lembrar de revisar o artigo", enviado = true))
        db.inserir(Coleta(ts = agora - 86_400_000, plataforma = "Chrome", texto = "Um trecho selecionado", nota = "usar na aula"))
        modelo.buscar("")
        esperar("coletas") { textos("Introdução a metaheurísticas") == 1 }
        assertEquals("sem filtros no Minimal", 0, textos("Todas"))
        assertEquals(1, textos("Colar"))
        assertEquals("selecionar é do Pro", 0, icones("Selecionar"))
        foto("2_minimal")

        compose.onNodeWithContentDescription("Ajustes").performClick()
        esperar("ajustes") { textos("Modo de uso") == 1 }
        foto("4_ajustes")
        compose.onNodeWithText(AppMode.ULTRA.label).performClick()
        compose.onNodeWithContentDescription("Voltar").performClick()
        esperar("início do Zen") { textos("Última coleta") == 1 && textos("Ver as 3 coletas") == 1 }
        assertEquals("sem busca no Zen", 0, textos("Buscar"))
        foto("1_zen")

        modelo.modo(AppMode.FULL)
        modelo.tema(ThemeMode.DARK)
        esperar("filtros") { textos("Todas") == 1 }
        foto("3_pro_escuro")
        compose.onNodeWithContentDescription("Selecionar").performClick()
        esperar("seleção") { textos("Selecione") == 1 && textos("Colar") == 0 }
        compose.onNodeWithContentDescription("Cancelar seleção").performClick()
        esperar("fim da seleção") { textos("Colar") == 1 }

        // Um link e um print novos ganham título e texto sozinhos, mesmo sem repositório configurado.
        val print = File(compose.activity.filesDir, "print_1.jpg")
        print.outputStream().use { Bitmap.createBitmap(300, 600, Bitmap.Config.ARGB_8888).compress(Bitmap.CompressFormat.JPEG, 80, it) }
        db.inserir(Coleta(ts = agora + 1000, plataforma = "LinkedIn", url = "https://exemplo.com/a"))
        db.inserir(Coleta(ts = agora + 2000, plataforma = "Banco", imagem = print.path, etiquetas = "recibos"))
        Envio.sincronizar(compose.activity)
        esperar("título automático") { textos("Título achado na página") == 1 }
        esperar("texto do print") { textos("Nota fiscal Reunião de orçamento, 15h") == 1 }
        assertEquals("filtro de etiqueta", 1, textos("recibos"))
        foto("5_titulo_print_etiqueta")

        // A busca acha dentro do print e não diferencia acento.
        modelo.buscar("orcamento")
        esperar("só o print") { textos("Título achado na página") == 0 && textos("Print de tela") == 1 }
        modelo.buscar("")
        modelo.etiqueta("recibos")
        esperar("só a etiqueta") { textos("Título achado na página") == 0 && textos("Print de tela") == 1 }
        compose.onNodeWithText("Print de tela").performClick()
        esperar("texto nas opções") { textos("Texto do print") == 1 && textos("Etiquetas") == 1 }
        // Na janela, o campo de texto recebe o foco, e o cursor piscando nunca deixa a tela "parada" para o teste.
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Etiquetas").performClick()
        for (i in 1..200) {
            if (textos("Nova etiqueta") > 0) break
            compose.mainClock.advanceTimeByFrame()
            Thread.sleep(10)
        }
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Nova etiqueta").assertIsFocused()
        foto("6_etiquetas", janela = true)
        compose.onNodeWithText("Salvar").performClick()
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.autoAdvance = true
        modelo.etiqueta(null)

        esperar("todas de volta") { textos("Introdução a metaheurísticas") == 1 }
        compose.onNodeWithText("Introdução a metaheurísticas").performClick()
        esperar("opções") { textos("Adicionar nota") == 1 }
    }

    private fun foto(nome: String, janela: Boolean = false) {
        compose.waitForIdle()
        val tela = if (janela) checkNotNull(ShadowDialog.getLatestDialog().window).decorView else compose.activity.window.decorView
        val bitmap = Bitmap.createBitmap(tela.width, tela.height, Bitmap.Config.ARGB_8888)
        compose.runOnUiThread { tela.draw(Canvas(bitmap)) }
        val pasta = File("build/screenshots").apply { mkdirs() }
        File(pasta, "$nome.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

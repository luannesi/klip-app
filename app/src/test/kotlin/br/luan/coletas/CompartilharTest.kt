package br.luan.coletas

import android.content.Intent
import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Compartilhar é a entrada principal de coletas. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CompartilharTest {
    private val app get() = RuntimeEnvironment.getApplication()

    @Test fun umLinkCompartilhadoVaiParaOBanco() {
        val pedido = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, "https://www.youtube.com/watch?v=abc")
        Robolectric.buildActivity(Compartilhar::class.java, pedido).create()
        var c: Coleta? = null
        for (i in 1..100) {
            c = Db.de(app).todas().firstOrNull { it.url?.contains("abc") == true }
            if (c != null) break
            Thread.sleep(50)
        }
        assertEquals("YouTube", c!!.plataforma)
        assertNull(c.texto)
    }

    @Test fun textoComLinkGuardaOsDois() {
        val c = Compartilhar.texto("Trecho lido https://exemplo.com/artigo", "Chrome", ehSelecao = false)
        assertEquals("https://exemplo.com/artigo", c.url)
        assertTrue(c.texto!!.contains("Trecho lido"))
    }

    @Test fun selecaoGuardaSoOTrecho() {
        val c = Compartilhar.texto("Veja https://exemplo.com para saber mais", "Chrome", ehSelecao = true)
        assertNull(c.url)
        assertEquals("Chrome", c.plataforma)
    }

    /** Apps de banco tratam a Acessibilidade como ameaça (docs/adr/app/0001). */
    @Test fun semAcessibilidade() {
        val p = app.packageManager.getPackageInfo(app.packageName, PackageManager.GET_SERVICES)
        p.services.orEmpty().forEach { assertNotEquals("android.permission.BIND_ACCESSIBILITY_SERVICE", it.permission) }
    }
}

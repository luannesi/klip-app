package br.luan.coletas.nucleo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EtiquetasTest {
    @Test fun separaELimpa() {
        assertEquals(listOf("Tese", "para ler", "IA"), Etiquetas.ler(" #Tese, para   ler;tese ,, IA\nia"))
        assertEquals(listOf("Reunião"), Etiquetas.ler("Reunião, reuniao"))
        assertEquals(emptyList<String>(), Etiquetas.ler(null))
        assertEquals("a, b", Etiquetas.gravar(listOf("a", "b", "A")))
        assertNull(Etiquetas.gravar(listOf(" ")))
    }

    @Test fun comparaSemAcento() {
        assertTrue(Etiquetas.tem("Reunião, tese", "reuniao"))
        assertFalse("não casa pedaço", Etiquetas.tem("reuniões", "reuniao"))
    }
}

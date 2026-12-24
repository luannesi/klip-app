package br.luan.coletas

import android.graphics.Bitmap
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.TimeUnit

/** Lê o texto de um print no próprio celular: a imagem não sai dele (docs/adr/app/0004). Chamar fora da tela principal. */
object Leitor {
    private val mlKit by lazy { TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS) }

    /** Trocado nos testes, que não têm o reconhecedor do Android. */
    internal var motor: (Bitmap) -> String = { b ->
        Tasks.await(mlKit.process(InputImage.fromBitmap(b, 0)), 30, TimeUnit.SECONDS).text
    }

    fun ler(caminho: String): String {
        // Texto de tela é nítido: metade da resolução de um print grande basta e poupa memória.
        val b = Imagens.miniatura(caminho, LADO) ?: return ""
        return try {
            motor(b).trim().take(MAX_TEXTO)
        } finally {
            b.recycle()
        }
    }

    private const val LADO = 1080
    private const val MAX_TEXTO = 20_000
}

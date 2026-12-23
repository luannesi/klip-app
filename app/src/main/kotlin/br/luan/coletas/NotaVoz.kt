package br.luan.coletas

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import kotlinx.coroutines.launch

/** Ouve, transcreve pelo Android e salva a nota. Aberta pelo widget e pelo botão de voz. */
class NotaVoz : ComponentActivity() {
    private val ouvir =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            if (r.resultCode == RESULT_OK) {
                salvar(
                    r.data
                        ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                        ?.firstOrNull()
                        .orEmpty()
                        .trim(),
                )
            }
            finish()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        val pedido =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR")
                .putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale sua nota")
                .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        try {
            ouvir.launch(pedido)
        } catch (e: ActivityNotFoundException) {
            avisar("Reconhecimento de voz indisponível neste celular")
            finish()
        }
    }

    private fun salvar(texto: String) {
        if (texto.isEmpty()) return avisar("Não entendi o áudio. Tente de novo.")
        Db.de(this).inserir(Coleta(plataforma = "Nota de voz", texto = texto))
        Compartilhar.vibrar(this)
        avisar("Nota salva")
        Envio.sincronizar(this)
    }

    private fun avisar(texto: String) = Toast.makeText(this, texto, Toast.LENGTH_SHORT).show()
}

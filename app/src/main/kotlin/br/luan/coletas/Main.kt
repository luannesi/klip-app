package br.luan.coletas

import android.app.KeyguardManager
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import br.luan.coletas.ui.KlipApp
import br.luan.familia.Familia
import br.luan.familia.FamiliaTheme
import br.luan.familia.isDark
import kotlinx.coroutines.launch

/** Abre o app. Com a trava ligada, só mostra as coletas depois da tela de bloqueio do Android. */
class Main : ComponentActivity() {
    private val modelo: Modelo by viewModels()
    private var bloqueado by mutableStateOf(true)
    private var pedindo = false

    private val confirmar =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
            pedindo = false
            if (r.resultCode == RESULT_OK) liberar() else finish()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Ajustes(this).trava) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        setContent {
            val ui by modelo.ui.collectAsStateWithLifecycle()
            LaunchedEffect(ui.trava) {
                // Também esconde o conteúdo da tela de apps recentes.
                val secreta = WindowManager.LayoutParams.FLAG_SECURE
                if (ui.trava) window.addFlags(secreta) else window.clearFlags(secreta)
            }
            FamiliaTheme(dark = ui.tema.isDark()) {
                Surface(Modifier.fillMaxSize(), color = Familia.tokens.bg) { if (!bloqueado) KlipApp(modelo) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!Ajustes(this).trava || SystemClock.elapsedRealtime() < liberadoAte) return liberar()
        bloqueado = true
        if (pedindo) return
        @Suppress("DEPRECATION")
        val pedido =
            getSystemService(KeyguardManager::class.java)
                .createConfirmDeviceCredentialIntent("Klip", "Confirme para ver suas coletas")
        // Sem PIN, padrão ou biometria no celular, não há o que confirmar.
        if (pedido == null) return liberar()
        pedindo = true
        confirmar.launch(pedido)
    }

    override fun onPause() {
        super.onPause()
        if (!bloqueado) liberadoAte = SystemClock.elapsedRealtime() + TOLERANCIA
    }

    private fun liberar() {
        bloqueado = false
        liberadoAte = SystemClock.elapsedRealtime() + TOLERANCIA
        modelo.aoAbrir()
    }

    private companion object {
        /** Voltar em até um minuto não pede a senha de novo. */
        const val TOLERANCIA = 60_000L
        var liberadoAte = 0L
    }
}

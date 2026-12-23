package br.luan.coletas

import android.content.Context
import android.content.Intent
import br.luan.familia.QuickWidget

/** Widget "Nota de voz": um toque abre o reconhecimento de voz. */
class VozWidget : QuickWidget(R.drawable.widget_icone) {
    override fun target(context: Context, widgetId: Int) = Intent(context, NotaVoz::class.java)

    override fun description(context: Context, widgetId: Int): String = context.getString(R.string.nota_de_voz)
}

package br.luan.coletas

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/** Widget "Nota de voz": um toque abre o reconhecimento de voz. */
class VozWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val abrir = Intent(context, NotaVoz::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val toque = PendingIntent.getActivity(context, 0, abrir, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val visao = RemoteViews(context.packageName, R.layout.widget)
        visao.setOnClickPendingIntent(R.id.raiz, toque)
        ids.forEach { manager.updateAppWidget(it, visao) }
    }
}

package br.luan.coletas;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.widget.RemoteViews;
public class VozWidget extends AppWidgetProvider {
  @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
    int layout = c.getResources().getIdentifier("widget", "layout", c.getPackageName());
    int raiz = c.getResources().getIdentifier("raiz", "id", c.getPackageName());
    Intent i = new Intent(c, NotaVoz.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    PendingIntent pi = PendingIntent.getActivity(c, 0, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    for (int id : ids) {
      RemoteViews rv = new RemoteViews(c.getPackageName(), layout);
      rv.setOnClickPendingIntent(raiz, pi);
      m.updateAppWidget(id, rv);
    }
  }
}

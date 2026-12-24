package br.luan.coletas;
import android.app.Activity;
import android.content.*;
import android.os.*;
import android.speech.RecognizerIntent;
import android.widget.Toast;
import java.util.*;
public class NotaVoz extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    if (b != null) return;
    Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
    i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "pt-BR");
    i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Fale sua nota");
    i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
    try { startActivityForResult(i, 1); }
    catch (ActivityNotFoundException e) { Toast.makeText(this, "Reconhecimento de voz indisponível neste celular", Toast.LENGTH_LONG).show(); finish(); }
  }
  @Override protected void onActivityResult(int req, int res, Intent d) {
    super.onActivityResult(req, res, d);
    if (res == RESULT_OK && d != null) {
      ArrayList<String> r = d.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
      String t = r == null || r.isEmpty() ? "" : r.get(0).trim();
      if (t.length() == 0) Toast.makeText(this, "Não entendi o áudio", Toast.LENGTH_SHORT).show();
      else {
        Db.Item i = new Db.Item();
        i.id = UUID.randomUUID().toString(); i.ts = System.currentTimeMillis(); i.plataforma = "Nota de voz"; i.texto = t;
        Db.de(this).inserir(i);
        ((Vibrator) getSystemService(VIBRATOR_SERVICE)).vibrate(120);
        Toast.makeText(this, "Nota salva", Toast.LENGTH_SHORT).show();
        Envio.sincronizar(this, null);
      }
    }
    finish();
  }
}

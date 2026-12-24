package br.luan.coletas;
import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.net.Uri;
import android.os.*;
import android.widget.Toast;
import java.io.*;
import java.util.UUID;
public class Compartilhar extends Activity {
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    final Intent in = getIntent();
    final Context c = getApplicationContext();
    final String origem = origem();
    final Handler h = new Handler(Looper.getMainLooper());
    new Thread(new Runnable() { public void run() {
      final String msg = processar(c, in, origem);
      h.post(new Runnable() { public void run() { Toast.makeText(c, msg, Toast.LENGTH_SHORT).show(); } });
    }}).start();
    finish();
  }
  private String origem() {
    try {
      Uri r = getReferrer();
      if (r != null && "android-app".equals(r.getScheme())) {
        String p = r.getHost(); PackageManager m = getPackageManager();
        return m.getApplicationLabel(m.getApplicationInfo(p, 0)).toString();
      }
    } catch (Exception e) {}
    return "Compartilhado";
  }
  private static String processar(Context c, Intent in, String origem) {
    try {
      String tipo = in.getType() == null ? "" : in.getType();
      Db.Item i = new Db.Item();
      i.id = UUID.randomUUID().toString(); i.ts = System.currentTimeMillis();
      if (tipo.startsWith("image/")) {
        Uri u = (Uri) in.getParcelableExtra(Intent.EXTRA_STREAM);
        if (u == null) return "Nenhuma imagem recebida";
        i.imagem = salvarImagem(c, u); i.plataforma = origem;
      } else {
        CharSequence cs = in.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
        boolean selecao = cs != null;
        String bruto = cs != null ? cs.toString() : in.getStringExtra(Intent.EXTRA_TEXT);
        if (bruto == null || bruto.trim().length() == 0) return "Nada para salvar";
        String url = Url.extrair(bruto), resto = bruto.replaceFirst("(?i)https?://\\S+", "").trim();
        if (selecao && resto.length() > 0) url = null; // link citado no meio de um trecho selecionado não é a origem dele
        if (url != null) {
          i.url = url; i.plataforma = Url.plataforma(url);
          if (resto.length() > 0) i.texto = limitar(bruto.trim());
        } else { i.texto = limitar(bruto.trim()); i.plataforma = origem; }
      }
      if (i.url != null && i.texto == null && Db.de(c).existeUrlHoje(i.url)) return "Link já salvo hoje: " + i.plataforma;
      Db.de(c).inserir(i);
      ((Vibrator) c.getSystemService(Context.VIBRATOR_SERVICE)).vibrate(120);
      Envio.sincronizar(c, null);
      return (i.url != null ? "Link salvo: " : i.imagem != null ? "Imagem salva: " : "Texto salvo: ") + i.plataforma;
    } catch (Exception e) { return "Não foi possível salvar: " + e.getClass().getSimpleName(); }
  }
  private static String limitar(String t) { return t.length() > 20000 ? t.substring(0, 20000) : t; }
  private static String salvarImagem(Context c, Uri u) throws IOException {
    BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true;
    InputStream a = c.getContentResolver().openInputStream(u); BitmapFactory.decodeStream(a, null, o); a.close();
    int lado = Math.max(o.outWidth, o.outHeight), amostra = 1;
    while (lado / amostra > 3000) amostra *= 2;
    o = new BitmapFactory.Options(); o.inSampleSize = amostra;
    a = c.getContentResolver().openInputStream(u); Bitmap b = BitmapFactory.decodeStream(a, null, o); a.close();
    if (b == null) throw new IOException("imagem ilegível");
    File f = new File(c.getFilesDir(), "print_" + System.currentTimeMillis() + ".jpg");
    FileOutputStream s = new FileOutputStream(f); b.compress(Bitmap.CompressFormat.JPEG, 85, s); s.close();
    return f.getAbsolutePath();
  }
}

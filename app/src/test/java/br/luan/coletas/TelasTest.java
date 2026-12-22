package br.luan.coletas;
import static org.junit.Assert.*;
import android.graphics.*;
import android.view.*;
import android.widget.TextView;
import java.io.*;
import java.util.UUID;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
// Abre o app nos dois modos e salva imagens das telas em app/build/screenshots.
@RunWith(RobolectricTestRunner.class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = 34, qualifiers = "w393dp-h851dp-xhdpi")
public class TelasTest {
  private void inserir(String plataforma, String url, String titulo, String texto) {
    Db.Item i = new Db.Item(); i.id = UUID.randomUUID().toString(); i.ts = System.currentTimeMillis();
    i.plataforma = plataforma; i.url = url; i.titulo = titulo; i.texto = texto;
    Db.de(RuntimeEnvironment.getApplication()).inserir(i);
  }
  private View abrir(boolean completo, String nome) throws Exception {
    Modo.definir(RuntimeEnvironment.getApplication(), completo);
    inserir("YouTube", "https://youtube.com/watch?v=x", "Introdução a metaheurísticas", null);
    inserir("Nota de voz", null, null, "Lembrar de revisar o artigo");
    View v = Robolectric.buildActivity(Main.class).setup().get().getWindow().getDecorView();
    Bitmap b = Bitmap.createBitmap(v.getWidth(), v.getHeight(), Bitmap.Config.ARGB_8888); v.draw(new Canvas(b));
    File d = new File("build/screenshots"); d.mkdirs();
    try (OutputStream o = new FileOutputStream(new File(d, nome + ".png"))) { b.compress(Bitmap.CompressFormat.PNG, 100, o); }
    return v;
  }
  private boolean visivel(View v, String t) {
    if (v.getVisibility() != View.VISIBLE) return false;
    if (v instanceof TextView && t.contentEquals(((TextView) v).getText())) return true;
    if (v instanceof ViewGroup) for (int i = 0; i < ((ViewGroup) v).getChildCount(); i++) if (visivel(((ViewGroup) v).getChildAt(i), t)) return true;
    return false;
  }
  @Test public void instalacaoNovaComecaMinimalista() { assertFalse(Modo.completo(RuntimeEnvironment.getApplication())); }
  @Test public void minimalista() throws Exception {
    View v = abrir(false, "minimalista");
    assertTrue(visivel(v, "Introdução a metaheurísticas")); assertFalse(visivel(v, "Todas")); assertFalse(visivel(v, "Voz"));
  }
  @Test @Config(qualifiers = "+night") public void completoEscuro() throws Exception {
    View v = abrir(true, "completo_escuro");
    assertTrue(visivel(v, "Todas")); assertTrue(visivel(v, "Voz"));
  }
}

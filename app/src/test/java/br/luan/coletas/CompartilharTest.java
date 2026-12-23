package br.luan.coletas;
import static org.junit.Assert.*;
import android.content.Intent;
import android.content.pm.*;
import java.util.List;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
// Compartilhar é a entrada principal de coletas; o app não pode voltar a declarar Acessibilidade.
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class CompartilharTest {
  private Db.Item salvar(Class<? extends Compartilhar> tela, Intent in) throws Exception {
    Robolectric.buildActivity(tela, in.setType("text/plain")).create();
    Db db = Db.de(RuntimeEnvironment.getApplication());
    for (int k = 0; k < 100 && db.todos().isEmpty(); k++) Thread.sleep(50);
    List<Db.Item> l = db.todos(); assertEquals(1, l.size()); return l.get(0);
  }
  @Test public void link() throws Exception {
    Db.Item i = salvar(Compartilhar.class, new Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, "https://www.youtube.com/watch?v=abc"));
    assertTrue(i.url.contains("abc")); assertNull(i.texto);
  }
  @Test public void textoComLink() throws Exception {
    Db.Item i = salvar(Compartilhar.class, new Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, "Trecho lido https://exemplo.com/artigo"));
    assertTrue(i.url.contains("exemplo.com/artigo")); assertTrue(i.texto.contains("Trecho lido"));
  }
  @Test public void selecao() throws Exception {
    Db.Item i = salvar(Selecao.class, new Intent(Intent.ACTION_PROCESS_TEXT).putExtra(Intent.EXTRA_PROCESS_TEXT, "Só o trecho"));
    assertNull(i.url); assertEquals("Só o trecho", i.texto);
  }
  @Test public void semAcessibilidade() throws Exception {
    PackageInfo p = RuntimeEnvironment.getApplication().getPackageManager().getPackageInfo("br.luan.coletas", PackageManager.GET_SERVICES);
    for (ServiceInfo s : p.services) assertNotEquals("android.permission.BIND_ACCESSIBILITY_SERVICE", s.permission);
  }
}

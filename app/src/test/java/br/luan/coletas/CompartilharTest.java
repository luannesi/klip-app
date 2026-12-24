package br.luan.coletas;
import static org.junit.Assert.*;
import android.content.Intent;
import android.content.pm.*;
import java.util.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
// Compartilhar é a entrada principal de coletas; o app não pode voltar a declarar Acessibilidade.
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class CompartilharTest {
  private Db.Item salvar(Class<? extends Compartilhar> tela, Intent in) throws Exception {
    Db db = Db.de(RuntimeEnvironment.getApplication()); // a mesma instância atravessa os casos: procura só a coleta nova
    Set<String> antes = new HashSet<String>(); for (Db.Item i : db.todos()) antes.add(i.id);
    Robolectric.buildActivity(tela, in.setType("text/plain")).create();
    for (int k = 0; k < 100; k++) {
      for (Db.Item i : db.todos()) if (!antes.contains(i.id)) return i;
      Thread.sleep(50);
    }
    throw new AssertionError("Nada foi salvo");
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

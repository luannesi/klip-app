package br.luan.coletas;
import org.junit.Test;
// Os testes são programas Java puros; aqui eles rodam no Gradle.
public class TodosOsTestes {
  @Test public void geral() { TesteGeral.main(new String[0]); }
  @Test public void git() throws Exception { TesteGit.main(new String[0]); }
  @Test public void sincronizacao() throws Exception { TesteSync.main(new String[0]); }
  @Test public void titulo() throws Exception { TesteTitulo.main(new String[0]); }
}

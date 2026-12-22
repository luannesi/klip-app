package br.luan.coletas;
import br.luan.coletas.Sync.Acao;
public class TesteSync {
  static int n;
  static void ok(boolean c, String m) { n++; System.out.println((c ? "OK   " : "FALHA ") + m); if (!c) throw new AssertionError(m); }
  static void d(String m, Acao esperado, boolean lixeira, boolean pend, String remoto, String base, String local) {
    Acao a = Sync.decidir(lixeira, pend, remoto, base, local); ok(a == esperado, m + " -> " + a);
  }
  public static void main(String[] x) throws Exception {
    ok(Sync.blobSha("hello\n".getBytes("UTF-8")).equals("ce013625030ba8dba906f756967f9e9ca394464a"), "blobSha igual ao git hash-object");
    ok(Sync.blobSha(new byte[0]).equals("e69de29bb2d1d6434b8b29ae775ad8c2e48c5391"), "blobSha de arquivo vazio");
    ok("ab12cd34".equals(Sync.id8("coletas/2026-12-19/09-10-11_YouTube_ab12cd34.md")) && "ab12cd34".equals(Sync.id8("coletas/2026-12-19/09-10-11_Nota-de-voz_ab12cd34.md")), "id8 de caminho de coleta");
    ok(Sync.id8("coletas/2026-12-19/09-10-11_YouTube_ab12cd34.jpg") == null && Sync.id8("coletas/README.md") == null && Sync.id8("INDICE.md") == null && Sync.id8("coletas/x/09-10-11_Y_ab12cd34.md") == null, "id8 ignora jpg, README e fora do padrão");
    // item visível
    d("em dia", Acao.NADA, false, false, "A", "A", "A");
    d("novo no app (nunca enviado)", Acao.ENVIAR, false, true, null, null, "L");
    d("nota editada no app", Acao.ENVIAR, false, true, "A", "A", "L");
    d("editado no app e no GitHub: o app vence", Acao.ENVIAR, false, true, "B", "A", "L");
    d("pendente mas igual ao remoto", Acao.MARCAR_SINCRONIZADO, false, true, "L", "A", "L");
    d("editado no GitHub", Acao.BAIXAR_EDICAO, false, false, "B", "A", "L");
    d("apagado no GitHub (já sincronizado)", Acao.REMOVER_LOCAL, false, false, null, "A", "L");
    d("apagado no GitHub mas editado aqui: reenvia", Acao.ENVIAR, false, true, null, "A", "L");
    d("item antigo sem base, já no remoto e igual", Acao.MARCAR_SINCRONIZADO, false, false, "L", null, "L");
    d("item antigo sem base, remoto diferente: não sobrescreve nada", Acao.MARCAR_SINCRONIZADO, false, false, "B", null, "L");
    d("item antigo sem base e ausente no remoto: envia (não apaga)", Acao.ENVIAR, false, false, null, null, "L");
    d("remoto igual ao local mas base velha", Acao.MARCAR_SINCRONIZADO, false, false, "L", "A", "L");
    d("local difere sem edição e remoto = base", Acao.NADA, false, false, "A", "A", "L");
    // lixeira
    d("lixeira, arquivo ainda no GitHub", Acao.APAGAR_REMOTO, true, false, "A", "A", null);
    d("lixeira, item antigo sem base, arquivo no GitHub", Acao.APAGAR_REMOTO, true, false, "A", null, null);
    d("lixeira editada e pendente, arquivo no GitHub", Acao.APAGAR_REMOTO, true, true, "A", "A", null);
    d("lixeira, já apagado no GitHub", Acao.LIMPAR_BASE, true, false, null, "A", null);
    d("lixeira, nunca foi ao GitHub", Acao.NADA, true, true, null, null, null);
    // ciclo de vida: apagar -> restaurar -> reenvio
    d("restaurado depois de apagar no GitHub", Acao.ENVIAR, false, true, null, null, "L");
    // Markdown: gerar -> ler -> gerar
    String[][] c = {{"YouTube","Aula | Prática","https://youtube.com/x",null,"ler depois","comentário\nlinha 2"},{"Nota de voz",null,null,null,null,"lembrar\n\nde comprar pão"},
      {"Instagram",null,"https://instagram.com/p/X/","foto.jpg",null,null},{"Chrome","T",null,"a.jpg","n","x"},{"Texto",null,null,null,null,"> citação com seta"}};
    for (String[] k : c) {
      String md = Md.gerar(k[0], "19/12/2026 10:00:00", k[1], k[2], k[3], k[5], k[4]);
      Md.Lido l = Md.ler(md);
      ok(l != null && Md.gerar(l.plataforma, "19/12/2026 10:00:00", l.titulo, l.url, l.imagem, l.texto, l.nota).equals(md), "Md: ida e volta de " + k[0] + (k[5] != null ? " (texto)" : ""));
      ok(l.plataforma.equals(k[0]) && eq(l.titulo, k[1]) && eq(l.url, k[2]) && eq(l.imagem, k[3]) && eq(l.nota, k[4]) && eq(l.texto, k[5]), "Md: campos lidos de " + k[0]);
    }
    ok(Md.ler("sem cabeçalho") == null && Md.ler("") == null && Md.ler("#sem espaço") == null, "Md.ler recusa o que não é coleta");
    Md.Lido e = Md.ler("# Web\n\n- Data: x\n- Nota: editada no GitHub\n- Título: \n- URL: https://a.b/\n\nlinha solta\n");
    ok("editada no GitHub".equals(e.nota) && e.titulo == null && "https://a.b/".equals(e.url) && e.texto == null, "Md.ler tolera edição manual (campo vazio, linha solta)");
    System.out.println(n + " verificações");
  }
  static boolean eq(String a, String b) { return a == null ? b == null : a.equals(b); }
}

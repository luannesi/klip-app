package br.luan.coletas;
public class TesteGeral {
  static void ok(boolean c, String m) { System.out.println((c ? "OK   " : "FALHA ") + m); if (!c) throw new AssertionError(m); }
  public static void main(String[] a) {
    String md = Md.gerar("YouTube", "19/12/2026 23:31:00", "Aula & \"Prática\"", "https://youtube.com/x", "foto.jpg", "comentário\nlinha 2", "ler depois\ncom quebra");
    ok(md.contains("- Título: Aula & \"Prática\"\n") && md.contains("- Nota: ler depois com quebra\n") && md.contains("> linha 2"), "Md: título, nota em uma linha e texto como citação");
    ok(!Md.gerar("Chrome", "x", null, null, null, "t", "  ").contains("Nota") && !Md.gerar("Chrome", "x", "", null, null, "t", null).contains("Título"), "Md: nota e título vazios não aparecem");
    ok(Url.extrair("https://www.instagram.com/p/DEF/?igsh=MW&utm_source=ig").equals("https://www.instagram.com/p/DEF/"), "Url: remove rastreadores");
    String[][] c = {{"com.nu.production", "Nubank", "t"}, {"com.itau.app", "Itaú", "t"}, {"com.x8bit.bitwarden", "Bitwarden", "t"}, {"com.instagram.android", "Instagram", "f"}, {"com.android.chrome", "Chrome", "f"}};
    for (String[] x : c) ok(Bloqueio.heuristica(x[0], x[1]) == x[2].equals("t"), "Bloqueio: " + x[1]);
  }
}

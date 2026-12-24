package br.luan.coletas;
public class Md {
  static String gerar(String plataforma, String quando, String titulo, String url, String imagem, String texto, String nota) {
    StringBuilder b = new StringBuilder("# " + plataforma + "\n\n- Data: " + quando + "\n");
    if (titulo != null && titulo.trim().length() > 0) b.append("- Título: ").append(titulo.trim().replace("\n", " ")).append("\n");
    if (url != null) b.append("- URL: ").append(url).append("\n");
    if (imagem != null) b.append("- Print: ![print](").append(imagem).append(")\n");
    if (nota != null && nota.trim().length() > 0) b.append("- Nota: ").append(nota.trim().replace("\r", "").replace("\n", " ")).append("\n");
    if (texto != null) {
      b.append("\n");
      for (String l : texto.replace("\r", "").split("\n", -1)) b.append("> ").append(l).append("\n");
    }
    return b.toString();
  }
  static class Lido { String plataforma, titulo, url, imagem, nota, texto; }
  // Faz o caminho inverso de gerar(); devolve null se não parecer uma coleta.
  static Lido ler(String md) {
    String[] ls = md.replace("\r", "").split("\n", -1);
    if (ls.length == 0 || !ls[0].startsWith("# ") || ls[0].trim().length() < 3) return null;
    Lido l = new Lido(); l.plataforma = ls[0].substring(2).trim();
    StringBuilder t = null;
    for (int k = 1; k < ls.length; k++) {
      String x = ls[k];
      if (x.startsWith("> ") || x.equals(">")) { if (t == null) t = new StringBuilder(); else t.append("\n"); t.append(x.length() > 2 ? x.substring(2) : ""); }
      else if (x.startsWith("- Título: ")) l.titulo = x.substring(10).trim();
      else if (x.startsWith("- URL: ")) l.url = x.substring(7).trim();
      else if (x.startsWith("- Nota: ")) l.nota = x.substring(8).trim();
      else if (x.startsWith("- Print: ![print](") && x.endsWith(")")) l.imagem = x.substring(18, x.length() - 1);
    }
    l.texto = t == null ? null : t.toString();
    if (l.titulo != null && l.titulo.length() == 0) l.titulo = null;
    if (l.url != null && l.url.length() == 0) l.url = null;
    if (l.nota != null && l.nota.length() == 0) l.nota = null;
    return l;
  }
}

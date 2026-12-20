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
}

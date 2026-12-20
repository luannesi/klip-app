package br.luan.coletas;
public class Md {
  static String gerar(String plataforma, String quando, String url, String imagem, String texto) {
    StringBuilder b = new StringBuilder("# " + plataforma + "\n\n- Data: " + quando + "\n");
    if (url != null) b.append("- URL: ").append(url).append("\n");
    if (imagem != null) b.append("- Print: ![print](").append(imagem).append(")\n");
    if (texto != null) {
      b.append("\n");
      for (String l : texto.replace("\r", "").split("\n", -1)) b.append("> ").append(l).append("\n");
    }
    return b.toString();
  }
}

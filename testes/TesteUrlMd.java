package br.luan.coletas;
public class TesteUrlMd { public static void main(String[] a) {
  System.out.println(Md.gerar("Chrome", "19/12/2026 23:30:00", null, null, "Linha um\nLinha \"dois\"\n\nlinha 4"));
  System.out.println(Md.gerar("Instagram", "19/12/2026 23:31:00", "https://instagram.com/p/x", "foto.jpg", "comentário"));
  System.out.println("resto: [" + "Olha isso https://youtu.be/abc ".replaceFirst("(?i)https?://\\S+", "").trim() + "] vazio: [" + "https://youtu.be/abc".replaceFirst("(?i)https?://\\S+", "").trim() + "]");
} }

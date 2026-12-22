package br.luan.coletas;
import java.util.regex.*;
public class Url {
  private static final Pattern P = Pattern.compile("(?i)^(https?://)?(([\\p{L}\\p{N}-]+\\.)+\\p{L}{2,}|(\\d{1,3}\\.){3}\\d{1,3})(:\\d+)?([/?#]\\S*)?$");
  static String normalizar(String t) {
    if (t == null) return null;
    t = t.replace("\u200e", "").replace("\u200f", "").trim();
    if (!P.matcher(t).matches()) return null;
    return t.regionMatches(true, 0, "http", 0, 4) && t.contains("://") ? t : "https://" + t;
  }
  private static final Pattern LINK = Pattern.compile("https?://[^\\s<>\"]+", Pattern.CASE_INSENSITIVE);
  // Primeiro link de um texto compartilhado, sem rastreadores (igsh, utm_*, fbclid).
  static String extrair(String texto) {
    if (texto == null) return null;
    Matcher m = LINK.matcher(texto);
    String u = m.find() ? m.group().replaceAll("[.,;:!?)\\]'\"]+$", "") : texto.trim();
    u = normalizar(u);
    if (u == null) return null;
    int q = u.indexOf('?');
    if (q < 0) return u;
    int f = u.indexOf('#'); String frag = f > q ? u.substring(f) : "";
    String consulta = u.substring(q + 1, f > q ? f : u.length());
    StringBuilder b = new StringBuilder();
    for (String par : consulta.split("&")) {
      String k = par.split("=", 2)[0].toLowerCase();
      if (par.length() == 0 || k.equals("igsh") || k.equals("igshid") || k.equals("fbclid") || k.startsWith("utm_")) continue;
      b.append(b.length() == 0 ? "?" : "&").append(par);
    }
    return u.substring(0, q) + b + frag;
  }
  static String plataforma(String url) {
    String h = url.substring(url.indexOf("://") + 3).split("[/?#:]")[0].toLowerCase();
    h = h.replaceFirst("^(www|m|mobile)\\.", "");
    String[][] n = {{"youtube.com","YouTube"},{"youtu.be","YouTube"},{"linkedin.com","LinkedIn"},{"instagram.com","Instagram"},{"github.com","GitHub"},{"x.com","X"},{"twitter.com","X"},{"facebook.com","Facebook"},{"reddit.com","Reddit"},{"arxiv.org","arXiv"},{"medium.com","Medium"},{"tiktok.com","TikTok"}};
    for (String[] p : n) if (h.equals(p[0]) || h.endsWith("." + p[0])) return p[1];
    return h;
  }
}

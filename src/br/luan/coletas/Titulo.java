package br.luan.coletas;
import java.io.*;
import java.net.*;
import java.util.regex.*;
// Busca o título de uma página. Recusa endereços locais/privados para não consultar a rede interna.
public class Titulo {
  static boolean permitirLocal; // só para testes
  static boolean permitido(String host) {
    if (permitirLocal) return true;
    try {
      for (InetAddress a : InetAddress.getAllByName(host)) {
        if (a.isAnyLocalAddress() || a.isLoopbackAddress() || a.isSiteLocalAddress() || a.isLinkLocalAddress() || a.isMulticastAddress()) return false;
        byte[] b = a.getAddress();
        if (b.length == 16 && (b[0] & 0xfe) == 0xfc) return false;
        if (b.length == 4 && (b[0] & 0xff) == 100 && (b[1] & 0xc0) == 64) return false;
      }
      return true;
    } catch (Exception e) { return false; }
  }
  static String buscar(String url) {
    try {
      String atual = url;
      for (int salto = 0; salto < 4; salto++) {
        URL u = new URL(atual);
        if (!u.getProtocol().equals("https") && !u.getProtocol().equals("http")) return null;
        if (!permitido(u.getHost())) return null;
        HttpURLConnection h = (HttpURLConnection) u.openConnection();
        h.setInstanceFollowRedirects(false); h.setConnectTimeout(6000); h.setReadTimeout(6000);
        h.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) Coletas");
        h.setRequestProperty("Accept", "text/html"); h.setRequestProperty("Accept-Language", "pt-BR,pt;q=0.9,en;q=0.5");
        int cod = h.getResponseCode();
        if (cod >= 300 && cod < 400) {
          String l = h.getHeaderField("Location"); if (l == null) return null;
          atual = new URL(u, l).toString(); continue;
        }
        String ct = h.getContentType();
        if (cod != 200 || (ct != null && !ct.toLowerCase().contains("html"))) return null;
        String cs = "UTF-8"; Matcher m = ct == null ? null : Pattern.compile("charset=([\\w-]+)", Pattern.CASE_INSENSITIVE).matcher(ct);
        if (m != null && m.find()) cs = m.group(1);
        InputStream in = h.getInputStream(); ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] t = new byte[8192]; int n;
        while (b.size() < 65536 && (n = in.read(t)) > 0) b.write(t, 0, n);
        in.close();
        return extrair(b.toString(cs));
      }
    } catch (Exception e) {}
    return null;
  }
  static String extrair(String html) {
    String t = null;
    Matcher o = Pattern.compile("<meta[^>]+property=[\"']og:title[\"'][^>]*content=[\"']([^\"']*)[\"']|<meta[^>]+content=[\"']([^\"']*)[\"'][^>]*property=[\"']og:title[\"']", Pattern.CASE_INSENSITIVE).matcher(html);
    if (o.find()) t = o.group(1) != null ? o.group(1) : o.group(2);
    if (t == null || t.trim().length() == 0) {
      Matcher m = Pattern.compile("<title[^>]*>(.*?)</title>", Pattern.CASE_INSENSITIVE | Pattern.DOTALL).matcher(html);
      t = m.find() ? m.group(1) : null;
    }
    if (t == null) return null;
    t = decodificar(t).replaceAll("\\s+", " ").trim();
    return t.length() == 0 ? null : t.length() > 200 ? t.substring(0, 200) : t;
  }
  private static String decodificar(String s) {
    Matcher m = Pattern.compile("&(#x?[0-9a-fA-F]+|amp|lt|gt|quot|apos|nbsp);").matcher(s);
    StringBuffer b = new StringBuffer();
    while (m.find()) {
      String e = m.group(1), r;
      if (e.equals("amp")) r = "&"; else if (e.equals("lt")) r = "<"; else if (e.equals("gt")) r = ">"; else if (e.equals("quot")) r = "\"";
      else if (e.equals("apos")) r = "'"; else if (e.equals("nbsp")) r = " ";
      else { try { int cp = e.charAt(1) == 'x' ? Integer.parseInt(e.substring(2), 16) : Integer.parseInt(e.substring(1)); r = new String(Character.toChars(cp)); } catch (Exception x) { r = m.group(); } }
      m.appendReplacement(b, Matcher.quoteReplacement(r));
    }
    m.appendTail(b); return b.toString();
  }
}

package br.luan.coletas;
import com.sun.net.httpserver.*;
import java.net.*;
public class TesteTitulo {
  static void ok(boolean c, String m) { System.out.println((c ? "OK   " : "FALHA ") + m); if (!c) throw new AssertionError(m); }
  public static void main(String[] a) throws Exception {
    ok("Olá & mundo".equals(Titulo.extrair("<html><head><TITLE>\n  Olá &amp; mundo \n</TITLE>")), "extrai <title> com espaços e entidade");
    ok("Vídeo \"legal\" — ok".equals(Titulo.extrair("<title>Outro</title><meta property=\"og:title\" content=\"V&#237;deo &quot;legal&quot; &#x2014; ok\">")), "prefere og:title e decodifica entidades numéricas");
    ok("Invertido".equals(Titulo.extrair("<meta content=\"Invertido\" property='og:title'/>")), "og:title com atributos invertidos");
    ok(Titulo.extrair("<html>sem titulo</html>") == null, "sem título -> null");
    ok(Titulo.extrair("<title>" + "x".repeat(500) + "</title>").length() == 200, "limita a 200 caracteres");
    for (String h : new String[]{"127.0.0.1", "192.168.0.10", "10.0.0.1", "172.16.5.5", "169.254.1.1", "100.64.0.1", "[::1]", "[fd00::1]", "0.0.0.0"}) ok(!Titulo.permitido(h), "bloqueia rede local: " + h);
    ok(Titulo.permitido("8.8.8.8"), "permite endereço público");
    ok(Titulo.buscar("http://127.0.0.1:1/") == null && Titulo.buscar("file:///etc/passwd") == null && Titulo.buscar("ftp://x/") == null, "buscar recusa local, file: e ftp:");
    HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    s.createContext("/ok", x -> { byte[] b = "<title>Página OK</title>".getBytes("UTF-8"); x.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8"); x.sendResponseHeaders(200, b.length); x.getResponseBody().write(b); x.close(); });
    s.createContext("/redir", x -> { x.getResponseHeaders().add("Location", "/ok"); x.sendResponseHeaders(302, -1); x.close(); });
    s.createContext("/loop", x -> { x.getResponseHeaders().add("Location", "/loop"); x.sendResponseHeaders(302, -1); x.close(); });
    s.createContext("/img", x -> { x.getResponseHeaders().add("Content-Type", "image/png"); byte[] b = "<title>não</title>".getBytes(); x.sendResponseHeaders(200, b.length); x.getResponseBody().write(b); x.close(); });
    s.start(); String base = "http://127.0.0.1:" + s.getAddress().getPort(); Titulo.permitirLocal = true;
    ok("Página OK".equals(Titulo.buscar(base + "/ok")), "busca título em servidor simulado (UTF-8)");
    ok("Página OK".equals(Titulo.buscar(base + "/redir")), "segue redirecionamento");
    ok(Titulo.buscar(base + "/loop") == null, "laço de redirecionamentos termina");
    ok(Titulo.buscar(base + "/img") == null, "ignora conteúdo que não é HTML");
    s.stop(0);
  }
}

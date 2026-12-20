package br.luan.coletas;
import com.sun.net.httpserver.*;
import java.io.*; import java.net.*; import java.util.*;
public class TesteGit {
  static Map<String,String> arq = new HashMap<>();
  static void ok(boolean c, String m) { System.out.println((c ? "OK   " : "FALHA ") + m); if (!c) System.exit(1); }
  public static void main(String[] a) throws Exception {
    HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    s.createContext("/", x -> {
      String auth = x.getRequestHeaders().getFirst("Authorization"), p = x.getRequestURI().getPath(); int cod; String r = "{}";
      String corpo = new String(x.getRequestBody().readAllBytes(), "UTF-8");
      if (!"Bearer github_pat_TOKENVALIDO123456".equals(auth)) { cod = 401; }
      else if (p.equals("/repos/eu/privado")) { cod = 200; r = "{\"private\":true}"; }
      else if (p.equals("/repos/eu/publico")) { cod = 200; r = "{\"private\": false}"; }
      else if (p.startsWith("/repos/eu/privado/contents/") && x.getRequestMethod().equals("PUT")) {
        if (arq.containsKey(p)) { cod = 422; r = "{\"message\":\"Invalid request.\\n\\n\\\"sha\\\" wasn't supplied.\"}"; }
        else { arq.put(p, corpo); cod = 201; }
      } else cod = 404;
      byte[] b = r.getBytes("UTF-8"); x.sendResponseHeaders(cod, b.length); x.getResponseBody().write(b); x.close();
    });
    s.start(); Git.base = "http://127.0.0.1:" + s.getAddress().getPort();
    Git.Cfg c = new Git.Cfg(); c.repo = "eu/privado"; c.branch = "main"; c.token = "github_pat_TOKENVALIDO123456";
    ok(Git.validar(c) == null, "config válida");
    Git.testar(c); ok(true, "repositório privado aceito");
    byte[] dados = "# YouTube\n- URL: https://youtube.com/x\n".getBytes("UTF-8");
    Git.enviar(c, "coletas/2026-12-19/09-00-00_YouTube_aaaa1111.md", dados, "Coleta 2026-12-19");
    String corpo = arq.values().iterator().next();
    ok(corpo.contains("\"branch\":\"main\"") && new String(Base64.getDecoder().decode(corpo.replaceAll(".*\"content\":\"([^\"]*)\".*", "$1")), "UTF-8").contains("youtube.com/x"), "arquivo criado com conteúdo correto na branch");
    Git.enviar(c, "coletas/2026-12-19/09-00-00_YouTube_aaaa1111.md", dados, "Coleta"); ok(true, "reenvio (422) tratado como já enviado");
    Git.Cfg pub = new Git.Cfg(); pub.repo = "eu/publico"; pub.branch = "main"; pub.token = c.token;
    try { Git.testar(pub); ok(false, "público deveria ser recusado"); } catch (IOException e) { ok(e.getMessage().contains("público"), "repositório público recusado: " + e.getMessage()); }
    Git.Cfg ruim = new Git.Cfg(); ruim.repo = c.repo; ruim.branch = "main"; ruim.token = "github_pat_ERRADO000000000000";
    try { Git.testar(ruim); ok(false, "token errado deveria falhar"); } catch (IOException e) { ok(e.getMessage().contains("Token"), "token errado: " + e.getMessage()); }
    Git.Cfg nf = new Git.Cfg(); nf.repo = "eu/naoexiste"; nf.branch = "main"; nf.token = c.token;
    try { Git.testar(nf); ok(false, "404 deveria falhar"); } catch (IOException e) { ok(e.getMessage().contains("não encontrado"), "repo inexistente: " + e.getMessage()); }
    c.repo = "../x"; ok(Git.validar(c) != null, "repo malformado recusado");
    c.repo = "eu/privado"; c.branch = "m\"ain"; ok(Git.validar(c) != null, "branch com aspas recusada (evita injeção no JSON)");
    s.stop(0);
  }
}

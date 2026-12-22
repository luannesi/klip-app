package br.luan.coletas;
import com.sun.net.httpserver.*;
import java.io.*; import java.net.*; import java.util.*; import java.util.regex.*;
public class TesteGit {
  static Map<String,String[]> arq = new HashMap<>(); // caminho -> {base64, sha}
  static int puts, gets, dels; static boolean truncada;
  static void ok(boolean c, String m) { System.out.println((c ? "OK   " : "FALHA ") + m); if (!c) throw new AssertionError(m); }
  static String g(String s, String re) { Matcher m = Pattern.compile(re).matcher(s); return m.find() ? m.group(1) : null; }
  public static void main(String[] a) throws Exception {
    HttpServer s = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    s.createContext("/", x -> {
      String auth = x.getRequestHeaders().getFirst("Authorization"), p = x.getRequestURI().getPath(); int cod; String r = "{}";
      String corpo = new String(x.getRequestBody().readAllBytes(), "UTF-8");
      if (!"Bearer github_pat_TOKENVALIDO123456".equals(auth)) cod = 401;
      else if (p.equals("/repos/eu/privado")) { cod = 200; r = "{\"private\":true}"; }
      else if (p.equals("/repos/eu/publico")) { cod = 200; r = "{\"private\": false}"; }
      else if (p.equals("/repos/eu/privado/git/trees/main")) {
        StringBuilder t = new StringBuilder("{\"sha\":\"" + "0".repeat(40) + "\",\"tree\":[{\"path\":\"coletas\",\"mode\":\"040000\",\"type\":\"tree\",\"sha\":\"" + "1".repeat(40) + "\"},{\"path\":\"INDICE.md\",\"mode\":\"100644\",\"type\":\"blob\",\"sha\":\"" + "2".repeat(40) + "\",\"size\":1}");
        for (String k : new TreeSet<>(arq.keySet())) t.append(",{\"path\":\"" + k.substring("/repos/eu/privado/contents/".length()) + "\",\"mode\":\"100644\",\"type\":\"blob\",\"sha\":\"" + arq.get(k)[1] + "\",\"size\":1,\"url\":\"u\"}");
        t.append("],\"truncated\":" + truncada + "}"); cod = 200; r = t.toString();
      }
      else if (p.equals("/repos/eu/vazio/git/trees/main")) { cod = 409; r = "{\"message\":\"Git Repository is empty.\"}"; }
      else if (p.startsWith("/repos/eu/privado/contents/") && x.getRequestMethod().equals("DELETE")) {
        String[] f = arq.get(p); dels++;
        if (f == null) cod = 404; else if (!f[1].equals(g(corpo, "\"sha\":\"([0-9a-f]{40})\""))) cod = 409; else { arq.remove(p); cod = 200; }
      }
      else if (p.startsWith("/repos/eu/privado/contents/") && String.valueOf(x.getRequestHeaders().getFirst("Accept")).contains("raw")) {
        String[] f = arq.get(p); if (f == null) cod = 404; else { cod = 200; byte[] cru = Base64.getDecoder().decode(f[0]); x.sendResponseHeaders(200, cru.length); x.getResponseBody().write(cru); x.close(); return; }
      }
      else if (p.startsWith("/repos/eu/privado/contents/")) {
        String[] f = arq.get(p);
        if (x.getRequestMethod().equals("GET")) { gets++;
          if (f == null) cod = 404; else { cod = 200; r = "{\"name\":\"x\",\"sha\":\"" + f[1] + "\",\"content\":\"" + f[0].replaceAll("(.{20})", "$1\\\\n") + "\\n\"}"; } }
        else { puts++; String b64 = g(corpo, "\"content\":\"([^\"]*)\""), sha = g(corpo, "\"sha\":\"([0-9a-f]{40})\"");
          if (f == null) { arq.put(p, new String[]{b64, String.format("%040x", puts)}); cod = 201; }
          else if (sha == null) { cod = 422; r = "{\"message\":\"Invalid request.\\n\\n\\\"sha\\\" wasn't supplied.\"}"; }
          else if (!sha.equals(f[1])) cod = 409;
          else { arq.put(p, new String[]{b64, String.format("%040x", puts)}); cod = 200; } }
      } else cod = 404;
      byte[] b = r.getBytes("UTF-8"); x.sendResponseHeaders(cod, b.length); x.getResponseBody().write(b); x.close();
    });
    s.start(); Git.base = "http://127.0.0.1:" + s.getAddress().getPort();
    Git.Cfg c = new Git.Cfg(); c.repo = "eu/privado"; c.branch = "main"; c.token = "github_pat_TOKENVALIDO123456";
    ok(Git.validar(c) == null, "config válida"); Git.testar(c); ok(true, "repositório privado aceito");
    String cam = "coletas/2026-12-19/09-00-00_YouTube_aaaa1111.md";
    Git.enviar(c, cam, "v1".getBytes(), "Coleta", true); ok(arq.size() == 1 && puts == 1, "arquivo criado");
    Git.enviar(c, cam, "v1".getBytes(), "Coleta", true); ok(puts == 2 && gets == 1, "reenvio igual: não reescreve (1 GET, nenhum PUT novo com conteúdo)");
    int antes = puts; Git.enviar(c, cam, "v2 com nota".getBytes(), "Coleta", true);
    ok(new String(Base64.getDecoder().decode(arq.get("/repos/eu/privado/contents/" + cam)[0])).equals("v2 com nota"), "conteúdo atualizado com sha (nota editada)");
    String img = "coletas/2026-12-19/foto.jpg"; Git.enviar(c, img, new byte[]{1}, "Coleta", false); int p0 = puts; Git.enviar(c, img, new byte[]{2}, "Coleta", false);
    ok(puts == p0 + 1 && Base64.getDecoder().decode(arq.get("/repos/eu/privado/contents/" + img)[0])[0] == 1, "imagem existente não é sobrescrita");
    Git.Cfg pub = new Git.Cfg(); pub.repo = "eu/publico"; pub.branch = "main"; pub.token = c.token;
    try { Git.testar(pub); ok(false, "público"); } catch (Git.Permanente e) { ok(true, "repo público: erro permanente (sem reenvio automático)"); }
    Git.Cfg ruim = new Git.Cfg(); ruim.repo = c.repo; ruim.branch = "main"; ruim.token = "github_pat_ERRADO000000000000";
    try { Git.testar(ruim); ok(false, "token"); } catch (Git.Permanente e) { ok(true, "token errado: erro permanente"); }
    Git.Cfg nf = new Git.Cfg(); nf.repo = "eu/naoexiste"; nf.branch = "main"; nf.token = c.token;
    try { Git.testar(nf); ok(false, "404"); } catch (Git.Permanente e) { ok(true, "repo inexistente: erro permanente"); }
    // --- árvore, download e exclusão (sincronização bidirecional)
    Git.Arvore av = Git.arvore(c);
    ok(av.blobs.size() == 2 && av.blobs.containsKey(cam) && av.blobs.containsKey(img) && !av.blobs.containsKey("INDICE.md") && !av.incompleta, "árvore: só arquivos de coletas/, ignora pastas e INDICE.md");
    ok(av.blobs.get(cam).equals(arq.get("/repos/eu/privado/contents/" + cam)[1]), "árvore: sha de cada arquivo");
    ok(new String(Git.baixar(c, cam), "UTF-8").equals("v2 com nota"), "baixar: conteúdo cru do arquivo");
    ok(Arrays.equals(Git.baixar(c, img), new byte[]{1}), "baixar: binário (print) intacto");
    try { Git.baixar(c, "coletas/nao/existe.md"); ok(false, "404"); } catch (Git.Permanente e) { ok(true, "baixar inexistente: erro"); }
    truncada = true; ok(Git.arvore(c).incompleta, "árvore truncada é sinalizada (não conclui remoções)"); truncada = false;
    Git.Cfg vz = new Git.Cfg(); vz.repo = "eu/vazio"; vz.branch = "main"; vz.token = c.token; ok(Git.arvore(vz).blobs.isEmpty(), "repositório vazio: árvore vazia, sem erro");
    try { Git.apagar(c, cam, "f".repeat(40), "Remove"); ok(false, "sha errado"); } catch (IOException e) { ok(!(e instanceof Git.Permanente) && arq.containsKey("/repos/eu/privado/contents/" + cam), "apagar com sha desatualizado: falha sem apagar"); }
    Git.apagar(c, cam, av.blobs.get(cam), "Remove coleta"); ok(!arq.containsKey("/repos/eu/privado/contents/" + cam), "apagar: arquivo removido do repositório");
    Git.apagar(c, cam, av.blobs.get(cam), "Remove coleta"); ok(true, "apagar de novo (já inexistente) não é erro");
    ok(!Git.arvore(c).blobs.containsKey(cam), "árvore reflete a exclusão");
    c.repo = "../x"; ok(Git.validar(c) != null, "repo malformado recusado");
    c.repo = "eu/privado"; c.branch = "m\"ain"; ok(Git.validar(c) != null, "branch com aspas recusada");
    s.stop(0);
    ServerSocket fechado = new ServerSocket(0); int porta = fechado.getLocalPort(); fechado.close();
    Git.base = "http://127.0.0.1:" + porta; c.branch = "main";
    try { Git.testar(c); ok(false, "rede"); } catch (IOException e) { ok(!(e instanceof Git.Permanente), "sem rede: erro transitório (reenvio automático) -> " + e.getClass().getSimpleName()); }
  }
}

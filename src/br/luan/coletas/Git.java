package br.luan.coletas;
import java.io.*;
import java.net.*;
import java.util.Arrays;
import java.util.Base64;
import java.util.regex.*;
public class Git {
  static String base = "https://api.github.com";
  static class Cfg { String repo, branch, token; }
  // Erro que não se resolve sozinho (token, repositório, permissão): não vale reenviar automaticamente.
  static class Permanente extends IOException { Permanente(String m) { super(m); } }
  static String validar(Cfg c) {
    if (c == null || c.repo == null || !c.repo.matches("[\\w-]+/(?!\\.{1,2}$)[\\w.-]+")) return "Repositório deve ser no formato dono/nome";
    if (c.branch == null || !c.branch.matches("[\\w./-]{1,100}")) return "Branch inválida";
    if (c.token == null || c.token.trim().length() < 20 || !c.token.matches("\\S+")) return "Token ausente ou inválido";
    return null;
  }
  private static HttpURLConnection abrir(Cfg c, String caminho, String metodo) throws IOException {
    HttpURLConnection h = (HttpURLConnection) new URL(base + caminho).openConnection();
    h.setRequestMethod(metodo); h.setConnectTimeout(20000); h.setReadTimeout(60000); h.setInstanceFollowRedirects(false);
    h.setRequestProperty("Authorization", "Bearer " + c.token);
    h.setRequestProperty("Accept", "application/vnd.github+json");
    h.setRequestProperty("X-GitHub-Api-Version", "2022-11-28");
    h.setRequestProperty("User-Agent", "Coletas-Android");
    return h;
  }
  private static String corpo(HttpURLConnection h) {
    try { InputStream in = h.getResponseCode() < 400 ? h.getInputStream() : h.getErrorStream();
      if (in == null) return "";
      ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] t = new byte[8192]; int n;
      while ((n = in.read(t)) > 0) b.write(t, 0, n);
      in.close(); return b.toString("UTF-8");
    } catch (IOException e) { return ""; }
  }
  private static IOException erro(int cod) {
    if (cod == 401) return new Permanente("Token inválido ou expirado");
    if (cod == 403) return new Permanente("Token sem permissão de escrita em Contents, ou limite de requisições");
    if (cod == 404) return new Permanente("Repositório/branch não encontrado ou token sem acesso a ele");
    if (cod == 429) return new IOException("Limite de requisições do GitHub; nova tentativa em breve");
    return new IOException("GitHub respondeu " + cod);
  }
  // Recusa repositório público: os prints podem conter dados sensíveis.
  static void testar(Cfg c) throws IOException {
    HttpURLConnection h = abrir(c, "/repos/" + c.repo, "GET");
    int cod = h.getResponseCode(); String r = corpo(h);
    if (cod != 200) throw erro(cod);
    if (!r.replace(" ", "").contains("\"private\":true")) throw new Permanente("O repositório é público; use um privado");
  }
  // Cria o arquivo. Se já existir: ignora, ou, com "atualizar", reescreve apenas se o conteúdo mudou.
  static void enviar(Cfg c, String caminho, byte[] dados, String mensagem, boolean atualizar) throws IOException {
    String sha = null;
    for (int t = 0; t < 2; t++) {
      HttpURLConnection h = abrir(c, "/repos/" + c.repo + "/contents/" + caminho, "PUT");
      h.setDoOutput(true); h.setRequestProperty("Content-Type", "application/json; charset=utf-8");
      String json = "{\"message\":\"" + mensagem.replaceAll("[^\\w .:-]", "") + "\",\"branch\":\"" + c.branch + "\","
        + (sha != null ? "\"sha\":\"" + sha + "\"," : "") + "\"content\":\"" + Base64.getEncoder().encodeToString(dados) + "\"}";
      OutputStream o = h.getOutputStream(); o.write(json.getBytes("UTF-8")); o.close();
      int cod = h.getResponseCode(); String r = corpo(h);
      if (cod == 200 || cod == 201) return;
      if (cod == 422 && r.contains("sha")) {
        if (!atualizar) return;
        if (t == 1) throw new IOException("Conflito ao atualizar " + caminho);
        sha = shaSeDiferente(c, caminho, dados);
        if (sha == null) return;
        continue;
      }
      throw erro(cod);
    }
  }
  static class Arvore { final java.util.Map<String, String> blobs = new java.util.HashMap<String, String>(); boolean incompleta; }
  // Lista todos os arquivos de coletas/ com o sha de cada um, em uma só requisição.
  static Arvore arvore(Cfg c) throws IOException {
    HttpURLConnection h = abrir(c, "/repos/" + c.repo + "/git/trees/" + c.branch + "?recursive=1", "GET");
    int cod = h.getResponseCode(); String r = corpo(h);
    Arvore a = new Arvore();
    if (cod == 409) return a;                       // repositório ainda vazio
    if (cod != 200) throw erro(cod);
    a.incompleta = r.replace(" ", "").contains("\"truncated\":true");
    Matcher m = Pattern.compile("\"path\"\\s*:\\s*\"(coletas/[^\"]+)\"\\s*,\\s*\"mode\"\\s*:\\s*\"100\\d+\"\\s*,\\s*\"type\"\\s*:\\s*\"blob\"\\s*,\\s*\"sha\"\\s*:\\s*\"([0-9a-f]{40})\"").matcher(r);
    while (m.find()) a.blobs.put(m.group(1), m.group(2));
    return a;
  }
  static byte[] baixar(Cfg c, String caminho) throws IOException {
    HttpURLConnection h = abrir(c, "/repos/" + c.repo + "/contents/" + caminho + "?ref=" + c.branch, "GET");
    h.setRequestProperty("Accept", "application/vnd.github.raw+json");
    int cod = h.getResponseCode();
    if (cod != 200) { corpo(h); throw erro(cod); }
    InputStream in = h.getInputStream(); ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] t = new byte[8192]; int n;
    while ((n = in.read(t)) > 0) b.write(t, 0, n);
    in.close(); return b.toByteArray();
  }
  // Apaga um arquivo (o histórico do Git continua guardando o conteúdo). Já inexistente conta como feito.
  static void apagar(Cfg c, String caminho, String sha, String mensagem) throws IOException {
    HttpURLConnection h = abrir(c, "/repos/" + c.repo + "/contents/" + caminho, "DELETE");
    h.setDoOutput(true); h.setRequestProperty("Content-Type", "application/json; charset=utf-8");
    String json = "{\"message\":\"" + mensagem.replaceAll("[^\\w .:-]", "") + "\",\"branch\":\"" + c.branch + "\",\"sha\":\"" + sha + "\"}";
    OutputStream o = h.getOutputStream(); o.write(json.getBytes("UTF-8")); o.close();
    int cod = h.getResponseCode(); corpo(h);
    if (cod == 200 || cod == 404) return;
    if (cod == 409 || cod == 422) throw new IOException("Conflito ao apagar " + caminho);
    throw erro(cod);
  }
  private static String shaSeDiferente(Cfg c, String caminho, byte[] novo) throws IOException {
    HttpURLConnection h = abrir(c, "/repos/" + c.repo + "/contents/" + caminho + "?ref=" + c.branch, "GET");
    int cod = h.getResponseCode(); String r = corpo(h);
    if (cod != 200) throw erro(cod);
    Matcher s = Pattern.compile("\"sha\"\\s*:\\s*\"([0-9a-f]{40})\"").matcher(r);
    Matcher k = Pattern.compile("\"content\"\\s*:\\s*\"([^\"]*)\"").matcher(r);
    if (!s.find()) throw new IOException("Resposta sem sha para " + caminho);
    if (k.find()) {
      try { if (Arrays.equals(Base64.getDecoder().decode(k.group(1).replace("\\n", "")), novo)) return null; }
      catch (IllegalArgumentException e) { /* conteúdo ilegível: atualiza */ }
    }
    return s.group(1);
  }
}

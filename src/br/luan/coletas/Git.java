package br.luan.coletas;
import java.io.*;
import java.net.*;
import java.util.Base64;
public class Git {
  static String base = "https://api.github.com";
  static class Cfg { String repo, branch, token; }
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
    if (cod == 401) return new IOException("Token inválido ou expirado");
    if (cod == 403 || cod == 429) return new IOException("Token sem permissão de escrita em Contents, ou limite de requisições");
    if (cod == 404) return new IOException("Repositório/branch não encontrado ou token sem acesso a ele");
    return new IOException("GitHub respondeu " + cod);
  }
  // Recusa repositório público: os prints podem conter dados sensíveis.
  static void testar(Cfg c) throws IOException {
    HttpURLConnection h = abrir(c, "/repos/" + c.repo, "GET");
    int cod = h.getResponseCode(); String r = corpo(h);
    if (cod != 200) throw erro(cod);
    if (!r.replace(" ", "").contains("\"private\":true")) throw new IOException("O repositório é público; use um privado");
  }
  // Cria o arquivo. Se ele já existir (envio repetido), considera enviado.
  static void enviar(Cfg c, String caminho, byte[] dados, String mensagem) throws IOException {
    HttpURLConnection h = abrir(c, "/repos/" + c.repo + "/contents/" + caminho, "PUT");
    h.setDoOutput(true); h.setRequestProperty("Content-Type", "application/json; charset=utf-8");
    String json = "{\"message\":\"" + mensagem.replaceAll("[^\\w .:-]", "") + "\",\"branch\":\"" + c.branch + "\",\"content\":\""
      + Base64.getEncoder().encodeToString(dados) + "\"}";
    OutputStream o = h.getOutputStream(); o.write(json.getBytes("UTF-8")); o.close();
    int cod = h.getResponseCode(); String r = corpo(h);
    if (cod == 200 || cod == 201) return;
    if (cod == 422 && r.contains("sha")) return;
    throw erro(cod);
  }
}

package br.luan.coletas;
import java.security.MessageDigest;
// Regras da sincronização bidirecional com o repositório (sem dependência do Android, para poder testar).
public class Sync {
  enum Acao { NADA, ENVIAR, MARCAR_SINCRONIZADO, BAIXAR_EDICAO, REMOVER_LOCAL, APAGAR_REMOTO, LIMPAR_BASE }

  // SHA-1 de blob do Git: é o mesmo identificador que o GitHub guarda, então dá para comparar sem baixar o arquivo.
  static String blobSha(byte[] d) {
    try {
      MessageDigest m = MessageDigest.getInstance("SHA-1");
      m.update(("blob " + d.length + "\0").getBytes("UTF-8")); m.update(d);
      StringBuilder s = new StringBuilder(); for (byte b : m.digest()) s.append(String.format("%02x", b & 0xff));
      return s.toString();
    } catch (Exception e) { throw new RuntimeException(e); }
  }

  // remoto: sha do .md no repositório (null = não existe). base: sha da última sincronização (null = nunca/desconhecido).
  // local: sha do .md que o app geraria hoje para o item.
  static Acao decidir(boolean naLixeira, boolean pendente, String remoto, String base, String local) {
    if (naLixeira) return remoto != null ? Acao.APAGAR_REMOTO : (base != null ? Acao.LIMPAR_BASE : Acao.NADA);
    if (remoto == null) return base != null && !pendente ? Acao.REMOVER_LOCAL : Acao.ENVIAR; // apagado no GitHub, ou nunca enviado
    if (pendente) return remoto.equals(local) ? Acao.MARCAR_SINCRONIZADO : Acao.ENVIAR;      // edição local vence conflito
    if (remoto.equals(local)) return remoto.equals(base) ? Acao.NADA : Acao.MARCAR_SINCRONIZADO;
    if (base == null) return Acao.MARCAR_SINCRONIZADO;   // item antigo sem histórico: não sobrescreve nada
    return remoto.equals(base) ? Acao.NADA : Acao.BAIXAR_EDICAO;
  }

  // "coletas/2026-12-19/09-10-11_YouTube_ab12cd34.md" -> "ab12cd34" (null se não for uma coleta)
  static String id8(String caminho) {
    java.util.regex.Matcher m = java.util.regex.Pattern.compile("^coletas/\\d{4}-\\d{2}-\\d{2}/\\d{2}-\\d{2}-\\d{2}_[^/]+_([0-9a-f]{8})\\.md$").matcher(caminho);
    return m.find() ? m.group(1) : null;
  }
}

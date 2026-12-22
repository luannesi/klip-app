package br.luan.coletas;
// Apps cujo print é bloqueado por padrão (bancos, carteiras, senhas), até o usuário escolher a própria lista.
public class Bloqueio {
  private static final String[] CHAVES = {"bank", "banco", "nubank", "com.nu.", "itau", "bradesco", "santander", "caixa", "mercadopago", "picpay",
    "carteira", "wallet", "authenticator", "password", "senha", "bitwarden", "1password", "lastpass", "keepass", "gov.br"};
  static boolean heuristica(String pacote, String rotulo) {
    String t = ((pacote == null ? "" : pacote) + " " + (rotulo == null ? "" : rotulo)).toLowerCase();
    for (String c : CHAVES) if (t.contains(c)) return true;
    return false;
  }
}

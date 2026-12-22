package br.luan.coletas;
import android.content.*;
import android.content.pm.*;
// Modo de uso: o Minimalista mostra só a lista, a busca e a sincronização; o Completo mostra tudo.
// Só muda as telas: trocar de modo não apaga coletas nem desliga o que foi ajustado.
public class Modo {
  static final String NOME_MINIMALISTA = "Minimalista", NOME_COMPLETO = "Completo";
  static boolean completo(Context c) {
    SharedPreferences p = c.getSharedPreferences("cfg", 0);
    if (!p.contains("completo")) definir(c, atualizado(c)); // grava na primeira abertura, para uma atualização futura não mudar o modo
    return p.getBoolean("completo", false);
  }
  static void definir(Context c, boolean completo) { c.getSharedPreferences("cfg", 0).edit().putBoolean("completo", completo).apply(); }
  // Instalação nova começa no Minimalista. Quem atualiza de uma versão anterior continua com tudo o que já tinha.
  private static boolean atualizado(Context c) {
    try { PackageInfo i = c.getPackageManager().getPackageInfo(c.getPackageName(), 0); return i.firstInstallTime != i.lastUpdateTime; }
    catch (PackageManager.NameNotFoundException e) { return false; }
  }
}

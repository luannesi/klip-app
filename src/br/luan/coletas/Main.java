package br.luan.coletas;
import android.app.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;
public class Main extends Activity {
  private LinearLayout lista;
  private TextView status;
  private Button filtro;
  private String plataforma;
  private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
  private Button botao(ViewGroup p, String t, final Runnable r) {
    Button b = new Button(this); b.setText(t); b.setAllCaps(false);
    b.setOnClickListener(new View.OnClickListener() { public void onClick(View v) { r.run(); } });
    p.addView(b); return b;
  }
  private TextView texto(ViewGroup p, String t, int sp) {
    TextView v = new TextView(this); v.setText(t); v.setTextSize(sp); v.setPadding(0, dp(4), 0, dp(4)); p.addView(v); return v;
  }
  @Override public void onCreate(Bundle s) {
    super.onCreate(s);
    LinearLayout raiz = new LinearLayout(this); raiz.setOrientation(LinearLayout.VERTICAL); raiz.setPadding(dp(12), dp(8), dp(12), dp(8));
    status = texto(raiz, "", 14);
    LinearLayout barra = new LinearLayout(this); raiz.addView(barra);
    filtro = botao(barra, "", new Runnable() { public void run() { escolherPlataforma(); } });
    botao(barra, "Voz", new Runnable() { public void run() { startActivity(new Intent(Main.this, NotaVoz.class)); } });
    botao(barra, "Ajustes", new Runnable() { public void run() { ajustes(); } });
    ScrollView rolagem = new ScrollView(this);
    lista = new LinearLayout(this); lista.setOrientation(LinearLayout.VERTICAL);
    rolagem.addView(lista); raiz.addView(rolagem);
    setContentView(raiz);
  }
  @Override protected void onResume() { super.onResume(); mostrar(); sincronizar(); }
  private void sincronizar() { Envio.sincronizar(this, new Runnable() { public void run() { runOnUiThread(new Runnable() { public void run() { mostrar(); } }); } }); }
  private void escolherPlataforma() {
    final List<String> l = Db.de(this).plataformas(); l.add(0, "Todas");
    new AlertDialog.Builder(this).setTitle("Plataforma").setItems(l.toArray(new String[0]), new DialogInterface.OnClickListener() {
      public void onClick(DialogInterface d, int i) { plataforma = i == 0 ? null : l.get(i); mostrar(); }
    }).show();
  }
  private void mostrar() {
    int pend = Db.de(this).listar("enviado=0", null, null).size();
    String s = Coletor.ativo != null ? "● Coleta ativa" : "○ Coleta inativa: toque em Ajustes e ative a acessibilidade";
    s += "\n" + (Envio.config(this) == null ? "Git não configurado" : pend == 0 ? "Repositório em dia" : pend + " pendente(s) de envio");
    if (Envio.erro.length() > 0) s += " (" + Envio.erro + ")";
    status.setText(s);
    filtro.setText("Plataforma: " + (plataforma == null ? "Todas" : plataforma));
    lista.removeAllViews();
    List<Db.Item> itens = Db.de(this).listar(plataforma == null ? null : "plataforma=?", plataforma == null ? null : new String[]{plataforma}, "ts desc");
    if (itens.isEmpty()) texto(lista, "Nenhuma coleta ainda.", 16);
    String dia = "";
    for (final Db.Item i : itens) {
      String d = new SimpleDateFormat("dd/MM/yyyy", Locale.US).format(new Date(i.ts));
      if (!d.equals(dia)) { dia = d; texto(lista, d, 18).setTypeface(null, Typeface.BOLD); }
      String linha = new SimpleDateFormat("HH:mm", Locale.US).format(new Date(i.ts)) + " · " + i.plataforma + (i.enviado ? " ✓" : "") + "\n" + resumo(i);
      TextView v = texto(lista, linha, 15); v.setMaxLines(3); v.setPadding(dp(8), dp(12), dp(8), dp(12));
      v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { opcoes(i); } });
    }
  }
  private String resumo(Db.Item i) {
    String t = i.texto == null ? null : i.texto.replaceAll("\\s+", " ");
    if (t != null && t.length() > 140) t = t.substring(0, 140) + "…";
    if (i.url != null) return t == null ? i.url : i.url + "\n" + t;
    if (i.imagem != null) return "Print de tela";
    return t == null ? "" : t;
  }
  private void opcoes(final Db.Item i) {
    final List<String> o = new ArrayList<String>();
    if (i.url != null) o.add("Abrir link"); else if (i.imagem != null) o.add("Ver print");
    if (i.texto != null) o.add("Ver texto");
    o.add("Compartilhar"); o.add("Excluir do celular");
    new AlertDialog.Builder(this).setItems(o.toArray(new String[0]), new DialogInterface.OnClickListener() {
      public void onClick(DialogInterface d, int n) {
        String q = o.get(n);
        if (q.equals("Abrir link") || q.equals("Ver print")) abrir(i);
        else if (q.equals("Ver texto")) verTexto(i);
        else if (q.equals("Compartilhar")) compartilhar(i);
        else excluir(i);
      }
    }).show();
  }
  private void verTexto(Db.Item i) {
    TextView v = new TextView(this); v.setText(i.texto); v.setTextIsSelectable(true); v.setTextSize(16); v.setPadding(dp(20), dp(12), dp(20), dp(12));
    ScrollView s = new ScrollView(this); s.addView(v);
    new AlertDialog.Builder(this).setTitle(i.plataforma).setView(s).setPositiveButton("Fechar", null).show();
  }
  private void abrir(Db.Item i) {
    try {
      if (i.url != null) startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(i.url)));
      else {
        ImageView v = new ImageView(this); v.setAdjustViewBounds(true); v.setImageBitmap(BitmapFactory.decodeFile(i.imagem));
        ScrollView s = new ScrollView(this); s.addView(v);
        new AlertDialog.Builder(this).setView(s).setPositiveButton("Fechar", null).show();
      }
    } catch (Exception e) { Toast.makeText(this, "Não foi possível abrir", Toast.LENGTH_SHORT).show(); }
  }
  private void compartilhar(Db.Item i) {
    Intent x = new Intent(Intent.ACTION_SEND);
    if (i.imagem != null && i.url == null) {
      Uri u = Uri.parse("content://br.luan.coletas.img/" + new File(i.imagem).getName());
      x.setType("image/jpeg"); x.putExtra(Intent.EXTRA_STREAM, u); x.setClipData(ClipData.newRawUri("", u)); x.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
    } else {
      x.setType("text/plain"); x.putExtra(Intent.EXTRA_TEXT, i.url != null ? i.url : i.texto);
    }
    startActivity(Intent.createChooser(x, "Compartilhar"));
  }
  private void excluir(final Db.Item i) {
    new AlertDialog.Builder(this).setMessage(i.enviado ? "Excluir do celular? A cópia no repositório permanece." : "Esta coleta ainda não foi enviada ao repositório. Excluir mesmo assim?")
      .setNegativeButton("Cancelar", null).setPositiveButton("Excluir", new DialogInterface.OnClickListener() {
        public void onClick(DialogInterface d, int n) { Db.de(Main.this).excluir(i.id); if (i.imagem != null) new File(i.imagem).delete(); mostrar(); }
      }).show();
  }
  private void ajustes() {
    final SharedPreferences p = getSharedPreferences("cfg", 0);
    LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(dp(20), dp(8), dp(20), 0);
    botao(l, "Abrir Acessibilidade", new Runnable() { public void run() { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); } });
    botao(l, "Informações do app (configurações restritas)", new Runnable() { public void run() {
      startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } });
    texto(l, "Repositório privado (dono/nome):", 14);
    final EditText er = new EditText(this); er.setSingleLine(true); er.setHint("usuario/coletas"); er.setText(p.getString("repo", "")); l.addView(er);
    texto(l, "Branch:", 14);
    final EditText eb = new EditText(this); eb.setSingleLine(true); eb.setText(p.getString("branch", "main")); l.addView(eb);
    texto(l, "Token de acesso (fica só neste celular):", 14);
    final EditText et = new EditText(this); et.setSingleLine(true); et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    et.setText(p.getString("token", "")); l.addView(et);
    texto(l, "Força para agitar (esquerda = mais sensível):", 14);
    final SeekBar b = new SeekBar(this); b.setMax(20); b.setProgress(p.getInt("forca", 27) - 18); l.addView(b);
    ScrollView s = new ScrollView(this); s.addView(l);
    new AlertDialog.Builder(this).setTitle("Ajustes").setView(s).setNegativeButton("Cancelar", null)
      .setPositiveButton("Salvar", new DialogInterface.OnClickListener() {
        public void onClick(DialogInterface d, int n) {
          Git.Cfg g = new Git.Cfg(); g.repo = er.getText().toString().trim(); g.branch = eb.getText().toString().trim(); g.token = et.getText().toString().trim();
          boolean vazio = g.repo.length() == 0 && g.token.length() == 0;
          String err = vazio ? null : Git.validar(g);
          SharedPreferences.Editor ed = p.edit().putInt("forca", b.getProgress() + 18);
          if (err != null) Toast.makeText(Main.this, err, Toast.LENGTH_LONG).show();
          else ed.putString("repo", g.repo).putString("branch", g.branch.length() == 0 ? "main" : g.branch).putString("token", g.token);
          ed.apply();
          mostrar(); sincronizar();
        }
      }).show();
  }
}

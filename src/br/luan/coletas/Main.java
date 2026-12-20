package br.luan.coletas;
import android.app.*;
import android.content.*;
import android.content.pm.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.*;
import android.provider.Settings;
import android.text.*;
import android.text.style.ForegroundColorSpan;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.*;
public class Main extends Activity {
  private static long liberadoAte;
  private boolean pedindo;
  private LinearLayout raiz, chips;
  private TextView status, erro, enviarAgora, vazio;
  private EditText busca;
  private ListView lista;
  private BaseAdapter adaptador;
  private final List<Object> linhas = new ArrayList<Object>();
  private String plataforma, termo = "";
  private int periodo;
  private LinearLayout barra;
  private TextView desfazerTxt, desfazerAcao;
  private final Handler mao = new Handler(Looper.getMainLooper());
  private final Runnable esconder = new Runnable() { public void run() { if (barra != null) barra.setVisibility(View.GONE); } };
  private static final String[] PERIODOS = {"Qualquer data", "Hoje", "Últimos 7 dias", "Últimos 30 dias"};

  private int cor(int id) { return getResources().getColor(id, getTheme()); }
  private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }
  private GradientDrawable forma(int fundo, int raio, int borda) {
    GradientDrawable g = new GradientDrawable(); g.setColor(fundo); g.setCornerRadius(dp(raio));
    if (borda != 0) g.setStroke(dp(1), borda);
    return g;
  }
  private TextView texto(String t, int sp, int cor) {
    TextView v = new TextView(this); v.setText(t); v.setTextSize(sp); v.setTextColor(cor); return v;
  }
  private TextView acao(String t, final Runnable r) {
    TextView v = texto(t, 15, cor(R.color.acento)); v.setPadding(dp(12), dp(8), dp(0), dp(8));
    v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
    return v;
  }

  @Override public void onCreate(Bundle s) {
    super.onCreate(s);
    boolean noite = (getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    getWindow().setStatusBarColor(cor(R.color.fundo)); getWindow().setNavigationBarColor(cor(R.color.fundo));
    if (!noite) getWindow().getDecorView().setSystemUiVisibility(0x2000 | 0x10);
    if (getSharedPreferences("cfg", 0).getBoolean("trava", false)) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);

    raiz = new LinearLayout(this); raiz.setOrientation(LinearLayout.VERTICAL); raiz.setBackgroundColor(cor(R.color.fundo));
    raiz.setPadding(dp(20), dp(12), dp(20), 0);
    LinearLayout topo = new LinearLayout(this); topo.setGravity(Gravity.CENTER_VERTICAL);
    TextView titulo = texto("Coletas", 28, cor(R.color.texto)); titulo.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    topo.addView(titulo, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
    topo.addView(acao("Voz", new Runnable() { public void run() { startActivity(new Intent(Main.this, NotaVoz.class)); } }));
    topo.addView(acao("Ajustes", new Runnable() { public void run() { ajustes(); } }));
    raiz.addView(topo);

    LinearLayout linhaStatus = new LinearLayout(this); linhaStatus.setGravity(Gravity.CENTER_VERTICAL);
    status = texto("", 13, cor(R.color.texto2)); status.setPadding(0, dp(4), 0, dp(4));
    status.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
      if (Coletor.ativo == null) startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); } });
    linhaStatus.addView(status, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
    enviarAgora = acao("Enviar agora", new Runnable() { public void run() {
      Toast.makeText(Main.this, "Enviando…", Toast.LENGTH_SHORT).show(); sincronizar(); } });
    linhaStatus.addView(enviarAgora);
    raiz.addView(linhaStatus);
    erro = texto("", 12, cor(R.color.aviso)); erro.setVisibility(View.GONE); raiz.addView(erro);

    busca = new EditText(this); busca.setHint("Buscar"); busca.setSingleLine(true); busca.setTextSize(15);
    busca.setTextColor(cor(R.color.texto)); busca.setHintTextColor(cor(R.color.texto2));
    busca.setBackground(forma(cor(R.color.superficie), 14, cor(R.color.linha))); busca.setPadding(dp(16), dp(12), dp(16), dp(12));
    busca.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    busca.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence c, int a, int b, int d) {}
      public void onTextChanged(CharSequence c, int a, int b, int d) {}
      public void afterTextChanged(Editable e) { termo = e.toString().trim(); atualizar(); }
    });
    LinearLayout.LayoutParams lpb = new LinearLayout.LayoutParams(-1, -2); lpb.topMargin = dp(8); raiz.addView(busca, lpb);

    HorizontalScrollView rolagem = new HorizontalScrollView(this); rolagem.setHorizontalScrollBarEnabled(false);
    chips = new LinearLayout(this); rolagem.addView(chips);
    LinearLayout.LayoutParams lpc = new LinearLayout.LayoutParams(-1, -2); lpc.topMargin = dp(10); lpc.bottomMargin = dp(4); raiz.addView(rolagem, lpc);

    vazio = texto("", 15, cor(R.color.texto2)); vazio.setGravity(Gravity.CENTER); vazio.setPadding(0, dp(48), 0, 0); raiz.addView(vazio);
    lista = new ListView(this); lista.setDivider(null); lista.setDividerHeight(0); lista.setSelector(new ColorDrawable(Color.TRANSPARENT));
    lista.setVerticalScrollBarEnabled(false);
    adaptador = new BaseAdapter() {
      public int getCount() { return linhas.size(); }
      public Object getItem(int i) { return linhas.get(i); }
      public long getItemId(int i) { return i; }
      public int getViewTypeCount() { return 2; }
      public int getItemViewType(int i) { return linhas.get(i) instanceof String ? 0 : 1; }
      public boolean areAllItemsEnabled() { return false; }
      public boolean isEnabled(int i) { return linhas.get(i) instanceof Db.Item; }
      public View getView(int i, View v, ViewGroup p) {
        Object o = linhas.get(i);
        return o instanceof String ? cabecalho((String) o) : item((Db.Item) o);
      }
    };
    lista.setAdapter(adaptador);
    lista.setOnItemClickListener(new AdapterView.OnItemClickListener() {
      public void onItemClick(AdapterView<?> a, View v, int i, long id) { Object o = linhas.get(i); if (o instanceof Db.Item) opcoes((Db.Item) o); } });
    raiz.addView(lista, new LinearLayout.LayoutParams(-1, 0, 1));
    barra = new LinearLayout(this); barra.setGravity(Gravity.CENTER_VERTICAL); barra.setPadding(dp(16), dp(4), dp(8), dp(4));
    barra.setBackground(forma(cor(R.color.superficie), 14, cor(R.color.linha))); barra.setVisibility(View.GONE);
    desfazerTxt = texto("", 14, cor(R.color.texto)); barra.addView(desfazerTxt, new LinearLayout.LayoutParams(0, -2, 1));
    desfazerAcao = acao("Desfazer", new Runnable() { public void run() {} }); barra.addView(desfazerAcao);
    LinearLayout.LayoutParams lpd = new LinearLayout.LayoutParams(-1, -2); lpd.topMargin = dp(6); lpd.bottomMargin = dp(12); raiz.addView(barra, lpd);
    setContentView(raiz);
  }

  @Override protected void onResume() {
    super.onResume();
    SharedPreferences p = getSharedPreferences("cfg", 0);
    if (p.getBoolean("trava", false) && SystemClock.elapsedRealtime() > liberadoAte) {
      raiz.setVisibility(View.INVISIBLE);
      if (!pedindo) {
        Intent i = ((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).createConfirmDeviceCredentialIntent("Coletas", "Confirme para ver suas coletas");
        if (i != null) { pedindo = true; startActivityForResult(i, 7); return; }
      } else return;
    }
    raiz.setVisibility(View.VISIBLE);
    Db.de(this).purgar(System.currentTimeMillis() - 30L * 86400000L);
    atualizar(); sincronizar();
  }
  @Override protected void onPause() {
    super.onPause();
    if (raiz.getVisibility() == View.VISIBLE) liberadoAte = SystemClock.elapsedRealtime() + 60000;
  }
  @Override protected void onActivityResult(int req, int res, Intent d) {
    super.onActivityResult(req, res, d);
    if (req != 7) return;
    pedindo = false;
    if (res == RESULT_OK) liberadoAte = SystemClock.elapsedRealtime() + 60000; else finish();
  }

  private void sincronizar() {
    Envio.sincronizar(this, new Runnable() { public void run() { runOnUiThread(new Runnable() { public void run() { atualizar(); } }); } });
  }

  private long inicio(int p) {
    Calendar c = Calendar.getInstance(); c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
    c.add(Calendar.DAY_OF_YEAR, p == 1 ? 0 : p == 2 ? -6 : -29);
    return c.getTimeInMillis();
  }

  private void atualizar() {
    List<String> w = new ArrayList<String>(), a = new ArrayList<String>();
    if (plataforma != null) { w.add("plataforma=?"); a.add(plataforma); }
    if (periodo > 0) { w.add("ts>=?"); a.add(String.valueOf(inicio(periodo))); }
    if (termo.length() > 0) {
      String q = "%" + termo.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
      w.add("(plataforma like ? escape '\\' or url like ? escape '\\' or texto like ? escape '\\' or nota like ? escape '\\' or titulo like ? escape '\\')");
      for (int i = 0; i < 5; i++) a.add(q);
    }
    StringBuilder onde = new StringBuilder();
    for (String c : w) onde.append(onde.length() == 0 ? "" : " and ").append(c);
    List<Db.Item> itens = Db.de(this).listar(w.isEmpty() ? null : onde.toString(), w.isEmpty() ? null : a.toArray(new String[0]), "ts desc");
    linhas.clear();
    SimpleDateFormat f = new SimpleDateFormat("dd/MM/yyyy", Locale.US);
    String hoje = f.format(new Date()), ontem = f.format(new Date(System.currentTimeMillis() - 86400000L)), dia = "";
    for (Db.Item i : itens) {
      String d = f.format(new Date(i.ts));
      if (!d.equals(dia)) { dia = d; linhas.add(d.equals(hoje) ? "Hoje" : d.equals(ontem) ? "Ontem" : d); }
      linhas.add(i);
    }
    adaptador.notifyDataSetChanged();
    boolean filtrando = plataforma != null || periodo > 0 || termo.length() > 0;
    vazio.setText(filtrando ? "Nada encontrado com esses filtros." : "Nenhuma coleta ainda.\nAgite o celular ou compartilhe um link.");
    vazio.setVisibility(itens.isEmpty() ? View.VISIBLE : View.GONE); lista.setVisibility(itens.isEmpty() ? View.GONE : View.VISIBLE);
    montarChips(); montarStatus();
  }

  private void montarStatus() {
    int pend = Db.de(this).listar("enviado=0", null, null).size();
    boolean ativo = Coletor.ativo != null, cfg = Envio.config(this) != null;
    SpannableStringBuilder b = new SpannableStringBuilder("● ");
    b.setSpan(new ForegroundColorSpan(ativo ? cor(R.color.acento) : cor(R.color.aviso)), 0, 1, 0);
    b.append(ativo ? "Coleta ativa" : "Coleta inativa: toque para ativar").append("  ·  ")
     .append(!cfg ? "Repositório não configurado" : pend == 0 ? "Tudo enviado" : pend + (pend == 1 ? " pendente" : " pendentes"));
    status.setText(b);
    enviarAgora.setVisibility(pend > 0 && cfg ? View.VISIBLE : View.GONE);
    erro.setText(Envio.erro); erro.setVisibility(Envio.erro.length() > 0 && pend > 0 ? View.VISIBLE : View.GONE);
  }

  private TextView chip(String t, boolean marcado, final Runnable r) {
    TextView v = texto(t, 14, marcado ? cor(R.color.sobre_acento) : cor(R.color.texto));
    v.setPadding(dp(16), dp(8), dp(16), dp(8));
    v.setBackground(marcado ? forma(cor(R.color.acento), 20, 0) : forma(cor(R.color.superficie), 20, cor(R.color.linha)));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2); lp.rightMargin = dp(8); v.setLayoutParams(lp);
    v.setOnClickListener(new View.OnClickListener() { public void onClick(View x) { r.run(); } });
    return v;
  }
  private void montarChips() {
    chips.removeAllViews();
    chips.addView(chip(PERIODOS[periodo] + " ▾", periodo > 0, new Runnable() { public void run() {
      new AlertDialog.Builder(Main.this).setItems(PERIODOS, new DialogInterface.OnClickListener() {
        public void onClick(DialogInterface d, int n) { periodo = n; atualizar(); } }).show(); } }));
    chips.addView(chip("Todas", plataforma == null, new Runnable() { public void run() { plataforma = null; atualizar(); } }));
    for (final String p : Db.de(this).plataformas())
      chips.addView(chip(p, p.equals(plataforma), new Runnable() { public void run() { plataforma = p; atualizar(); } }));
  }

  private View cabecalho(String t) {
    TextView v = texto(t, 13, cor(R.color.texto2)); v.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    v.setPadding(0, dp(20), 0, dp(6)); return v;
  }
  private String resumo(Db.Item i) {
    String t = i.texto == null ? null : i.texto.replaceAll("\\s+", " ");
    if (t != null && t.length() > 160) t = t.substring(0, 160) + "…";
    if (i.url != null) return t == null ? i.url : i.url + "\n" + t;
    if (i.imagem != null) return "Print de tela";
    return t == null ? "" : t;
  }
  private View item(Db.Item i) {
    LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(0, dp(10), 0, 0);
    LinearLayout l1 = new LinearLayout(this);
    String hora = new SimpleDateFormat("HH:mm", Locale.US).format(new Date(i.ts));
    TextView meta = texto(hora + "  ·  " + i.plataforma, 13, cor(R.color.texto2));
    l1.addView(meta, new LinearLayout.LayoutParams(0, -2, 1));
    if (!i.enviado) l1.addView(texto("pendente", 12, cor(R.color.aviso)));
    c.addView(l1);
    boolean tt = i.url != null && i.titulo != null && i.titulo.length() > 0;
    TextView corpo = texto(tt ? i.titulo : resumo(i), 16, cor(R.color.texto)); corpo.setMaxLines(3); corpo.setEllipsize(TextUtils.TruncateAt.END); corpo.setPadding(0, dp(2), 0, 0);
    c.addView(corpo);
    if (tt) { TextView u = texto(i.url, 13, cor(R.color.texto2)); u.setSingleLine(true); u.setEllipsize(TextUtils.TruncateAt.END); u.setPadding(0, dp(2), 0, 0); c.addView(u); }
    if (i.nota != null && i.nota.trim().length() > 0) {
      TextView n = texto(i.nota.trim(), 13, cor(R.color.acento)); n.setMaxLines(2); n.setEllipsize(TextUtils.TruncateAt.END); n.setPadding(0, dp(4), 0, 0); c.addView(n);
    }
    View linha = new View(this); linha.setBackgroundColor(cor(R.color.linha));
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 1); lp.topMargin = dp(12); c.addView(linha, lp);
    return c;
  }

  private void opcoes(final Db.Item i) {
    final List<String> o = new ArrayList<String>();
    if (i.url != null) o.add("Abrir link"); else if (i.imagem != null) o.add("Ver print");
    if (i.texto != null) o.add("Ver texto");
    o.add(i.nota == null || i.nota.trim().length() == 0 ? "Adicionar nota" : "Editar nota");
    o.add("Compartilhar"); o.add("Excluir do celular");
    new AlertDialog.Builder(this).setItems(o.toArray(new String[0]), new DialogInterface.OnClickListener() {
      public void onClick(DialogInterface d, int n) {
        String q = o.get(n);
        if (q.equals("Abrir link") || q.equals("Ver print")) abrir(i);
        else if (q.equals("Ver texto")) verTexto(i);
        else if (q.endsWith("nota")) editarNota(i);
        else if (q.equals("Compartilhar")) compartilhar(i);
        else excluir(i);
      }
    }).show();
  }
  private void editarNota(final Db.Item i) {
    final EditText e = new EditText(this); e.setText(i.nota); e.setHint("Por que salvei isto?"); e.setMinLines(2);
    e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
    FrameLayout f = new FrameLayout(this); f.setPadding(dp(20), dp(8), dp(20), 0); f.addView(e);
    new AlertDialog.Builder(this).setTitle("Nota").setView(f).setNegativeButton("Cancelar", null)
      .setPositiveButton("Salvar", new DialogInterface.OnClickListener() {
        public void onClick(DialogInterface d, int n) { Db.de(Main.this).nota(i.id, e.getText().toString().trim()); atualizar(); sincronizar(); }
      }).show();
  }
  private void verTexto(Db.Item i) {
    TextView v = texto(i.texto, 16, cor(R.color.texto)); v.setTextIsSelectable(true); v.setPadding(dp(20), dp(12), dp(20), dp(12));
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
    } else { x.setType("text/plain"); x.putExtra(Intent.EXTRA_TEXT, i.url != null ? i.url : i.texto); }
    startActivity(Intent.createChooser(x, "Compartilhar"));
  }
  private void excluir(final Db.Item i) {
    Db.de(this).paraLixeira(i.id); atualizar();
    desfazerTxt.setText(i.url != null ? "Link excluído" : i.imagem != null ? "Print excluído" : "Coleta excluída");
    desfazerAcao.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
      Db.de(Main.this).restaurar(i.id); barra.setVisibility(View.GONE); atualizar(); sincronizar(); } });
    barra.setVisibility(View.VISIBLE); mao.removeCallbacks(esconder); mao.postDelayed(esconder, 6000);
  }
  private void lixeira() {
    final List<Db.Item> l = Db.de(this).lixeira();
    if (l.isEmpty()) { Toast.makeText(this, "Lixeira vazia", Toast.LENGTH_SHORT).show(); return; }
    String[] n = new String[l.size()];
    for (int k = 0; k < n.length; k++) { Db.Item i = l.get(k); String r = resumo(i).replaceAll("\\s+", " "); n[k] = i.plataforma + " · " + (r.length() > 50 ? r.substring(0, 50) + "…" : r); }
    new AlertDialog.Builder(this).setTitle("Lixeira (apagada após 30 dias)").setItems(n, new DialogInterface.OnClickListener() {
      public void onClick(DialogInterface d, int k) { itemLixeira(l.get(k)); } })
      .setNeutralButton("Esvaziar", new DialogInterface.OnClickListener() { public void onClick(DialogInterface d, int k) {
        new AlertDialog.Builder(Main.this).setMessage("Apagar de vez tudo da lixeira? As cópias já enviadas ao repositório permanecem.").setNegativeButton("Cancelar", null)
          .setPositiveButton("Esvaziar", new DialogInterface.OnClickListener() { public void onClick(DialogInterface x, int y) { Db.de(Main.this).purgar(Long.MAX_VALUE); } }).show(); } })
      .setPositiveButton("Fechar", null).show();
  }
  private void itemLixeira(final Db.Item i) {
    new AlertDialog.Builder(this).setItems(new String[]{"Restaurar", "Excluir definitivamente"}, new DialogInterface.OnClickListener() {
      public void onClick(DialogInterface d, int n) {
        if (n == 0) { Db.de(Main.this).restaurar(i.id); atualizar(); sincronizar(); }
        else { Db.de(Main.this).apagar(i); Toast.makeText(Main.this, "Excluído definitivamente", Toast.LENGTH_SHORT).show(); }
      } }).show();
  }

  private TextView rotulo(String t) { TextView v = texto(t, 13, cor(R.color.texto2)); v.setPadding(0, dp(16), 0, dp(2)); return v; }
  private void ajustes() {
    final SharedPreferences p = getSharedPreferences("cfg", 0);
    LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(dp(24), dp(8), dp(24), 0);
    l.addView(acao("Abrir Acessibilidade", new Runnable() { public void run() { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); } }));
    l.addView(acao("Configurações restritas do app", new Runnable() { public void run() {
      startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } }));
    l.addView(rotulo("Repositório privado (dono/nome)"));
    final EditText er = new EditText(this); er.setSingleLine(true); er.setHint("usuario/coletas"); er.setText(p.getString("repo", "")); l.addView(er);
    l.addView(rotulo("Branch"));
    final EditText eb = new EditText(this); eb.setSingleLine(true); eb.setText(p.getString("branch", "main")); l.addView(eb);
    l.addView(rotulo("Token de acesso (fica só neste celular)"));
    final EditText et = new EditText(this); et.setSingleLine(true); et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
    et.setText(p.getString("token", "")); l.addView(et);
    l.addView(acao("Testar conexão", new Runnable() { public void run() {
      final Git.Cfg g = new Git.Cfg(); g.repo = er.getText().toString().trim(); g.branch = eb.getText().toString().trim(); g.token = et.getText().toString().trim();
      final String err = Git.validar(g);
      if (err != null) { Toast.makeText(Main.this, err, Toast.LENGTH_LONG).show(); return; }
      new Thread(new Runnable() { public void run() {
        String r; try { Git.testar(g); r = "Conexão ok: repositório privado acessível"; } catch (Exception e) { r = String.valueOf(e.getMessage()); }
        final String m = r; runOnUiThread(new Runnable() { public void run() { Toast.makeText(Main.this, m, Toast.LENGTH_LONG).show(); } });
      }}).start(); } }));
    l.addView(rotulo("Força para agitar (esquerda = mais sensível)"));
    final SeekBar b = new SeekBar(this); b.setMax(20); b.setProgress(p.getInt("forca", 27) - 18); l.addView(b);
    l.addView(rotulo("Privacidade"));
    final Switch trava = new Switch(this); trava.setText("Pedir bloqueio de tela para abrir o app"); trava.setTextColor(cor(R.color.texto));
    trava.setChecked(p.getBoolean("trava", false)); l.addView(trava);
    trava.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
      public void onCheckedChanged(CompoundButton v, boolean on) {
        if (on && !((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).isDeviceSecure()) {
          v.setChecked(false); Toast.makeText(Main.this, "Defina antes um PIN, padrão ou biometria no Android", Toast.LENGTH_LONG).show(); } } });
    final Switch titulo = new Switch(this); titulo.setText("Buscar o título das páginas salvas"); titulo.setTextColor(cor(R.color.texto));
    titulo.setChecked(p.getBoolean("titulo", true)); titulo.setPadding(0, dp(8), 0, 0); l.addView(titulo);
    l.addView(acao("Lixeira…", new Runnable() { public void run() { lixeira(); } }));
    l.addView(acao("Apps sem print…", new Runnable() { public void run() { appsBloqueados(); } }));
    ScrollView s = new ScrollView(this); s.addView(l);
    new AlertDialog.Builder(this).setTitle("Ajustes").setView(s).setNegativeButton("Cancelar", null)
      .setPositiveButton("Salvar", new DialogInterface.OnClickListener() {
        public void onClick(DialogInterface d, int n) {
          Git.Cfg g = new Git.Cfg(); g.repo = er.getText().toString().trim(); g.branch = eb.getText().toString().trim(); g.token = et.getText().toString().trim();
          boolean vazioCfg = g.repo.length() == 0 && g.token.length() == 0;
          String err = vazioCfg ? null : Git.validar(g);
          SharedPreferences.Editor ed = p.edit().putInt("forca", b.getProgress() + 18).putBoolean("trava", trava.isChecked()).putBoolean("titulo", titulo.isChecked());
          if (err != null) Toast.makeText(Main.this, err, Toast.LENGTH_LONG).show();
          else ed.putString("repo", g.repo).putString("branch", g.branch.length() == 0 ? "main" : g.branch).putString("token", g.token);
          ed.apply();
          if (trava.isChecked()) getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE); else getWindow().clearFlags(WindowManager.LayoutParams.FLAG_SECURE);
          atualizar(); sincronizar();
        }
      }).show();
  }

  private void appsBloqueados() {
    final SharedPreferences p = getSharedPreferences("cfg", 0);
    final PackageManager pm = getPackageManager();
    List<ResolveInfo> rs = pm.queryIntentActivities(new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
    final List<String[]> apps = new ArrayList<String[]>(); // {pacote, rótulo}
    Set<String> vistos = new HashSet<String>();
    for (ResolveInfo r : rs) {
      String pk = r.activityInfo.packageName;
      if (pk.equals(getPackageName()) || !vistos.add(pk)) continue;
      apps.add(new String[]{pk, String.valueOf(r.loadLabel(pm))});
    }
    Collections.sort(apps, new Comparator<String[]>() { public int compare(String[] a, String[] b) { return a[1].compareToIgnoreCase(b[1]); } });
    boolean cfg = p.getBoolean("bloq_cfg", false);
    Set<String> salvo = p.getStringSet("bloq", new HashSet<String>());
    final boolean[] marc = new boolean[apps.size()]; String[] nomes = new String[apps.size()];
    for (int i = 0; i < apps.size(); i++) {
      nomes[i] = apps.get(i)[1];
      marc[i] = cfg ? salvo.contains(apps.get(i)[0]) : Bloqueio.heuristica(apps.get(i)[0], apps.get(i)[1]);
    }
    new AlertDialog.Builder(this).setTitle("Não tirar print destes apps")
      .setMultiChoiceItems(nomes, marc, new DialogInterface.OnMultiChoiceClickListener() { public void onClick(DialogInterface d, int i, boolean on) { marc[i] = on; } })
      .setNegativeButton("Cancelar", null).setPositiveButton("Salvar", new DialogInterface.OnClickListener() {
        public void onClick(DialogInterface d, int n) {
          Set<String> novo = new HashSet<String>();
          for (int i = 0; i < marc.length; i++) if (marc[i]) novo.add(apps.get(i)[0]);
          p.edit().putStringSet("bloq", novo).putBoolean("bloq_cfg", true).apply();
        } }).show();
  }
}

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
  private boolean completo;
  private TextView voz;
  private HorizontalScrollView rolagem;
  private LinearLayout raiz, chips;
  private TextView status, erro, enviarAgora, vazio;
  private EditText busca;
  private ListView lista;
  private BaseAdapter adaptador;
  private final List<Object> linhas = new ArrayList<Object>();
  private String plataforma, termo = "";
  private int periodo;
  private LinearLayout barra, selBarra;
  private final Set<String> sel = new HashSet<String>();
  private TextView selTxt;
  private float x0, y0; private int posToque = -1; private boolean deslizando, puxando, noTopo;
  private TextView dica;
  private final android.util.LruCache<String, Bitmap> miniaturas = new android.util.LruCache<String, Bitmap>(60);
  private final java.util.concurrent.ExecutorService fundo = java.util.concurrent.Executors.newSingleThreadExecutor();
  private TextView desfazerTxt, desfazerAcao;
  private final Handler mao = new Handler(Looper.getMainLooper());
  private final Runnable esconder = new Runnable() { public void run() { if (barra != null) barra.setVisibility(View.GONE); sincronizar(); } };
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
    raiz.setPadding(dp(24), dp(12), dp(24), 0);
    LinearLayout topo = new LinearLayout(this); topo.setGravity(Gravity.CENTER_VERTICAL);
    TextView titulo = texto("Klip", 24, cor(R.color.texto)); titulo.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
    topo.addView(titulo, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
    voz = acao("Voz", new Runnable() { public void run() { startActivity(new Intent(Main.this, NotaVoz.class)); } });
    TextView aj = acao("Ajustes", new Runnable() { public void run() { ajustes(); } });
    voz.setTextColor(cor(R.color.texto2)); aj.setTextColor(cor(R.color.texto2));
    topo.addView(voz); topo.addView(aj);
    raiz.addView(topo);

    LinearLayout linhaStatus = new LinearLayout(this); linhaStatus.setGravity(Gravity.CENTER_VERTICAL);
    status = texto("", 13, cor(R.color.texto2)); status.setPadding(0, dp(4), 0, dp(4));
    status.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
      if (Coletor.ativo == null) startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); } });
    linhaStatus.addView(status, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
    enviarAgora = acao("Sincronizar", new Runnable() { public void run() { sincronizarManual(); } });
    linhaStatus.addView(enviarAgora);
    raiz.addView(linhaStatus);
    erro = texto("", 12, cor(R.color.aviso)); erro.setVisibility(View.GONE); raiz.addView(erro);

    busca = new EditText(this); busca.setHint("Buscar"); busca.setSingleLine(true); busca.setTextSize(15);
    busca.setTextColor(cor(R.color.texto)); busca.setHintTextColor(cor(R.color.texto2));
    busca.setBackground(forma(cor(R.color.superficie), 10, cor(R.color.linha))); busca.setPadding(dp(16), dp(12), dp(16), dp(12));
    busca.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
    busca.addTextChangedListener(new TextWatcher() {
      public void beforeTextChanged(CharSequence c, int a, int b, int d) {}
      public void onTextChanged(CharSequence c, int a, int b, int d) {}
      public void afterTextChanged(Editable e) { termo = e.toString().trim(); atualizar(); }
    });
    LinearLayout.LayoutParams lpb = new LinearLayout.LayoutParams(-1, -2); lpb.topMargin = dp(8); raiz.addView(busca, lpb);

    rolagem = new HorizontalScrollView(this); rolagem.setHorizontalScrollBarEnabled(false);
    chips = new LinearLayout(this); rolagem.addView(chips);
    LinearLayout.LayoutParams lpc = new LinearLayout.LayoutParams(-1, -2); lpc.topMargin = dp(10); lpc.bottomMargin = dp(4); raiz.addView(rolagem, lpc);

    selBarra = new LinearLayout(this); selBarra.setGravity(Gravity.CENTER_VERTICAL); selBarra.setVisibility(View.GONE);
    selBarra.setPadding(dp(14), dp(2), dp(6), dp(2)); selBarra.setBackground(forma(cor(R.color.acento_leve), 10, cor(R.color.acento)));
    selTxt = texto("", 15, cor(R.color.texto)); selBarra.addView(selTxt, new LinearLayout.LayoutParams(0, -2, 1));
    selBarra.addView(acao("Todos", new Runnable() { public void run() { for (Object o : linhas) if (o instanceof Db.Item) sel.add(((Db.Item) o).id); selecao(); } }));
    selBarra.addView(acao("Excluir", new Runnable() { public void run() { excluirSelecionados(); } }));
    selBarra.addView(acao("Cancelar", new Runnable() { public void run() { sel.clear(); selecao(); } }));
    LinearLayout.LayoutParams lps = new LinearLayout.LayoutParams(-1, -2); lps.topMargin = dp(6); raiz.addView(selBarra, lps);
    dica = texto("", 13, cor(R.color.texto2)); dica.setGravity(Gravity.CENTER); dica.setIncludeFontPadding(false);
    raiz.addView(dica, new LinearLayout.LayoutParams(-1, 0));
    vazio = texto("", 15, cor(R.color.texto2)); vazio.setGravity(Gravity.CENTER_HORIZONTAL); vazio.setPadding(0, dp(48), 0, 0);
    raiz.addView(vazio, new LinearLayout.LayoutParams(-1, 0, 1));
    vazio.setOnTouchListener(new View.OnTouchListener() { public boolean onTouch(View v, MotionEvent e) { deslizar(e); return true; } });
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
      public void onItemClick(AdapterView<?> a, View v, int i, long id) {
        Object o = linhas.get(i); if (!(o instanceof Db.Item)) return;
        Db.Item it = (Db.Item) o;
        if (!completo) { if (it.url == null && it.imagem == null) verTexto(it); else abrir(it); }
        else if (sel.isEmpty()) opcoes(it);
        else { if (!sel.remove(it.id)) sel.add(it.id); selecao(); } } });
    lista.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
      public boolean onItemLongClick(AdapterView<?> a, View v, int i, long id) {
        Object o = linhas.get(i); if (!(o instanceof Db.Item)) return false;
        if (!completo) { opcoes((Db.Item) o); return true; }
        sel.add(((Db.Item) o).id); selecao(); return true; } });
    lista.setOnTouchListener(new View.OnTouchListener() {
      public boolean onTouch(View v, MotionEvent e) { return deslizar(e); } });
    raiz.addView(lista, new LinearLayout.LayoutParams(-1, 0, 1));
    barra = new LinearLayout(this); barra.setGravity(Gravity.CENTER_VERTICAL); barra.setPadding(dp(16), dp(4), dp(8), dp(4));
    barra.setBackground(forma(cor(R.color.superficie), 10, cor(R.color.linha))); barra.setVisibility(View.GONE);
    desfazerTxt = texto("", 15, cor(R.color.texto)); barra.addView(desfazerTxt, new LinearLayout.LayoutParams(0, -2, 1));
    desfazerAcao = acao("Desfazer", new Runnable() { public void run() {} }); barra.addView(desfazerAcao);
    LinearLayout.LayoutParams lpd = new LinearLayout.LayoutParams(-1, -2); lpd.topMargin = dp(6); lpd.bottomMargin = dp(12); raiz.addView(barra, lpd);
    setContentView(raiz);
    aplicarModo();
  }

  // No Minimalista: sem filtros, seleção múltipla nem atalho de voz. Tocar abre a coleta; segurar mostra as opções.
  private void aplicarModo() {
    completo = Modo.completo(this);
    if (!completo) { plataforma = null; periodo = 0; sel.clear(); }
    voz.setVisibility(completo ? View.VISIBLE : View.GONE);
    rolagem.setVisibility(completo ? View.VISIBLE : View.GONE);
  }

  @Override protected void onResume() {
    super.onResume();
    SharedPreferences p = getSharedPreferences("cfg", 0);
    if (p.getBoolean("trava", false) && SystemClock.elapsedRealtime() > liberadoAte) {
      raiz.setVisibility(View.INVISIBLE);
      if (!pedindo) {
        Intent i = ((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).createConfirmDeviceCredentialIntent("Klip", "Confirme para ver suas coletas");
        if (i != null) { pedindo = true; startActivityForResult(i, 7); return; }
      } else return;
    }
    raiz.setVisibility(View.VISIBLE);
    Db.de(this).purgar(System.currentTimeMillis() - 30L * 86400000L);
    atualizar(); sincronizar();
  }
  @Override protected void onPause() {
    super.onPause();
    if (barra != null && barra.getVisibility() == View.VISIBLE) { mao.removeCallbacks(esconder); barra.setVisibility(View.GONE); sincronizar(); }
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

  private void alturaDica(int h) { LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) dica.getLayoutParams(); lp.height = h; dica.setLayoutParams(lp); }
  private void recolherDica() {
    final int de = dica.getHeight(); if (de <= 0) return;
    android.animation.ValueAnimator va = android.animation.ValueAnimator.ofInt(de, 0); va.setDuration(160);
    va.addUpdateListener(new android.animation.ValueAnimator.AnimatorUpdateListener() { public void onAnimationUpdate(android.animation.ValueAnimator a) { alturaDica((Integer) a.getAnimatedValue()); } });
    va.start();
  }
  private void sincronizarManual() {
    if (Envio.config(this) == null) { Toast.makeText(this, "Configure o repositório em Ajustes", Toast.LENGTH_LONG).show(); recolherDica(); return; }
    dica.setText("Sincronizando…"); alturaDica(dp(40)); enviarAgora.setEnabled(false);
    Envio.sincronizar(this, new Runnable() { public void run() { runOnUiThread(new Runnable() { public void run() {
      enviarAgora.setEnabled(true); recolherDica(); atualizar();
      String m = Envio.erro.length() > 0 ? "Falha: " + Envio.erro : Envio.resumo.length() > 0 ? Envio.resumo : "Tudo em dia";
      Toast.makeText(Main.this, m, Toast.LENGTH_LONG).show();
    } }); } });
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
    Set<String> ids = new HashSet<String>(); for (Db.Item i : itens) ids.add(i.id);
    sel.retainAll(ids);
    atualizarSelecao(); montarChips(); montarStatus();
  }
  private void atualizarSelecao() {
    selBarra.setVisibility(sel.isEmpty() ? View.GONE : View.VISIBLE);
    selTxt.setText(sel.size() == 1 ? "1 selecionada" : sel.size() + " selecionadas");
  }
  private void selecao() { atualizarSelecao(); adaptador.notifyDataSetChanged(); }
  @Override public void onBackPressed() { if (!sel.isEmpty()) { sel.clear(); selecao(); } else super.onBackPressed(); }

  // Arrastar a linha para a esquerda exclui (com "Desfazer"). Só funciona fora do modo de seleção.
  private View linhaVisivel(int pos) { return lista.getChildAt(pos - lista.getFirstVisiblePosition()); }
  private boolean deslizar(MotionEvent e) {
    switch (e.getActionMasked()) {
      case MotionEvent.ACTION_DOWN: {
        x0 = e.getRawX(); y0 = e.getRawY(); deslizando = false; puxando = false;
        noTopo = lista.getFirstVisiblePosition() == 0 && (lista.getChildCount() == 0 || lista.getChildAt(0).getTop() >= 0);
        int p = lista.pointToPosition((int) e.getX(), (int) e.getY());
        posToque = p >= 0 && p < linhas.size() && linhas.get(p) instanceof Db.Item && sel.isEmpty() ? p : -1;
        return false;
      }
      case MotionEvent.ACTION_MOVE: {
        float dx = e.getRawX() - x0, dy = e.getRawY() - y0;
        if (!puxando && !deslizando && noTopo && dy > dp(14) && dy > Math.abs(dx) * 1.5f) {
          puxando = true; lista.requestDisallowInterceptTouchEvent(true);
          MotionEvent c = MotionEvent.obtain(e); c.setAction(MotionEvent.ACTION_CANCEL); lista.onTouchEvent(c); c.recycle();
        }
        if (puxando) {
          float f = dy * 0.5f; // dy em coordenadas da tela: a lista desce junto com o dedo e não pode entrar na conta
          alturaDica((int) Math.min(f, dp(72)));
          dica.setText(f >= dp(44) ? "Solte para sincronizar" : "Puxe para sincronizar");
          return true;
        }
        if (posToque < 0) return false;
        if (!deslizando) {
          if (dx < -dp(16) && Math.abs(dx) > Math.abs(dy) * 1.5f) {
            deslizando = true; lista.requestDisallowInterceptTouchEvent(true);
            MotionEvent c = MotionEvent.obtain(e); c.setAction(MotionEvent.ACTION_CANCEL); lista.onTouchEvent(c); c.recycle();
          } else return false;
        }
        View f = linhaVisivel(posToque);
        if (f != null) { float t = Math.min(0, dx); f.setTranslationX(t); f.setAlpha(Math.max(0.25f, 1 + t / Math.max(1, f.getWidth()))); }
        return true;
      }
      case MotionEvent.ACTION_UP: case MotionEvent.ACTION_CANCEL: {
        if (puxando) {
          puxando = false;
          if (e.getActionMasked() == MotionEvent.ACTION_UP && (e.getRawY() - y0) * 0.5f >= dp(44)) sincronizarManual(); else recolherDica();
          return true;
        }
        if (!deslizando) return false;
        deslizando = false;
        final int pos = posToque; posToque = -1;
        final View f = linhaVisivel(pos);
        if (f == null || pos < 0 || pos >= linhas.size() || !(linhas.get(pos) instanceof Db.Item)) return true;
        final Db.Item it = (Db.Item) linhas.get(pos);
        if (e.getActionMasked() == MotionEvent.ACTION_UP && e.getRawX() - x0 < -f.getWidth() * 0.35f) {
          f.animate().translationX(-f.getWidth()).alpha(0).setDuration(140).withEndAction(new Runnable() { public void run() { excluir(it); } });
        } else f.animate().translationX(0).alpha(1).setDuration(140);
        return true;
      }
    }
    return false;
  }

  private void miniatura(final ImageView v, final String caminho) {
    Bitmap b = miniaturas.get(caminho);
    if (b != null) { v.setImageBitmap(b); return; }
    fundo.execute(new Runnable() { public void run() {
      final Bitmap m = criarMiniatura(caminho);
      if (m == null) return;
      miniaturas.put(caminho, m);
      runOnUiThread(new Runnable() { public void run() { v.setImageBitmap(m); } });
    } });
  }
  private Bitmap criarMiniatura(String caminho) {
    try {
      BitmapFactory.Options o = new BitmapFactory.Options(); o.inJustDecodeBounds = true; BitmapFactory.decodeFile(caminho, o);
      if (o.outWidth <= 0 || o.outHeight <= 0) return null;
      int amostra = 1, menor = Math.min(o.outWidth, o.outHeight);
      while (menor / (amostra * 2) >= 160) amostra *= 2;
      o.inJustDecodeBounds = false; o.inSampleSize = amostra;
      Bitmap g = BitmapFactory.decodeFile(caminho, o); if (g == null) return null;
      int l = Math.min(g.getWidth(), g.getHeight());
      Bitmap q = Bitmap.createBitmap(g, (g.getWidth() - l) / 2, (g.getHeight() - l) / 2, l, l);
      return Bitmap.createScaledBitmap(q, 160, 160, true);
    } catch (Throwable t) { return null; }
  }

  private void montarStatus() {
    int pend = Db.de(this).listar("enviado=0", null, null).size();
    boolean ativo = Coletor.ativo != null, cfg = Envio.config(this) != null;
    SpannableStringBuilder b = new SpannableStringBuilder("● ");
    b.setSpan(new ForegroundColorSpan(ativo ? cor(R.color.sucesso) : cor(R.color.aviso)), 0, 1, 0);
    b.append(ativo ? "Coleta ativa" : "Coleta inativa: toque para ativar").append("  ·  ")
     .append(!cfg ? "Repositório não configurado" : pend == 0 ? (Envio.ultima > 0 ? "Sincronizado às " + new SimpleDateFormat("HH:mm", Locale.US).format(new Date(Envio.ultima)) : "Tudo enviado") : pend + (pend == 1 ? " pendente" : " pendentes"));
    status.setText(b);
    enviarAgora.setVisibility(cfg ? View.VISIBLE : View.GONE);
    erro.setText(Envio.erro); erro.setVisibility(Envio.erro.length() > 0 && pend > 0 ? View.VISIBLE : View.GONE);
  }

  private TextView chip(String t, boolean marcado, final Runnable r) {
    TextView v = texto(t, 13, marcado ? cor(R.color.acento) : cor(R.color.texto));
    v.setPadding(dp(16), dp(8), dp(16), dp(8));
    v.setBackground(marcado ? forma(cor(R.color.acento_leve), 20, cor(R.color.acento)) : forma(cor(R.color.superficie), 20, cor(R.color.linha)));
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
    TextView v = texto(t, 12, cor(R.color.texto2));
    v.setPadding(0, dp(20), 0, dp(6)); return v;
  }
  private String resumo(Db.Item i) {
    String t = i.texto == null ? null : i.texto.replaceAll("\\s+", " ");
    if (t != null && t.length() > 160) t = t.substring(0, 160) + "…";
    if (i.url != null) return t == null ? i.url : i.url + "\n" + t;
    if (i.imagem != null) return "Print de tela";
    return t == null ? "" : t;
  }
  private View item(final Db.Item i) {
    LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(0, dp(10), 0, 0);
    boolean marcado = sel.contains(i.id);
    if (marcado) c.setBackgroundColor(cor(R.color.acento_leve));
    LinearLayout col = new LinearLayout(this); col.setOrientation(LinearLayout.VERTICAL);
    LinearLayout l1 = new LinearLayout(this);
    String hora = new SimpleDateFormat("HH:mm", Locale.US).format(new Date(i.ts));
    String pre = sel.isEmpty() ? "" : (marcado ? "\u2611  " : "\u2610  ");
    TextView meta = texto(pre + hora + "  ·  " + i.plataforma, 13, marcado ? cor(R.color.acento) : cor(R.color.texto2));
    l1.addView(meta, new LinearLayout.LayoutParams(0, -2, 1));
    if (!i.enviado) l1.addView(texto("pendente", 12, cor(R.color.atencao)));
    col.addView(l1);
    boolean tt = i.url != null && i.titulo != null && i.titulo.length() > 0;
    TextView corpo = texto(tt ? i.titulo : resumo(i), 15, cor(R.color.texto)); corpo.setMaxLines(3); corpo.setEllipsize(TextUtils.TruncateAt.END); corpo.setPadding(0, dp(2), 0, 0);
    col.addView(corpo);
    if (tt) { TextView u = texto(i.url, 13, cor(R.color.texto2)); u.setSingleLine(true); u.setEllipsize(TextUtils.TruncateAt.END); u.setPadding(0, dp(2), 0, 0); col.addView(u); }
    if (i.nota != null && i.nota.trim().length() > 0) {
      TextView n = texto(i.nota.trim(), 13, cor(R.color.texto2)); n.setMaxLines(2); n.setEllipsize(TextUtils.TruncateAt.END); n.setPadding(0, dp(4), 0, 0); col.addView(n);
    }
    LinearLayout linhaConteudo = new LinearLayout(this);
    linhaConteudo.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
    if (i.imagem != null) {
      ImageView m = new ImageView(this); m.setScaleType(ImageView.ScaleType.CENTER_CROP);
      m.setBackground(forma(cor(R.color.superficie2), 10, cor(R.color.linha)));
      m.setClipToOutline(true);
      m.setOutlineProvider(new ViewOutlineProvider() { public void getOutline(View v, Outline o) { o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(10)); } });
      LinearLayout.LayoutParams lpm = new LinearLayout.LayoutParams(dp(52), dp(52)); lpm.leftMargin = dp(12);
      linhaConteudo.addView(m, lpm);
      miniatura(m, i.imagem);
    }
    c.addView(linhaConteudo);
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
    TextView v = texto(i.texto, 15, cor(R.color.texto)); v.setTextIsSelectable(true); v.setPadding(dp(20), dp(12), dp(20), dp(12));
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
  private void excluirSelecionados() {
    List<Db.Item> l = new ArrayList<Db.Item>();
    for (Object o : linhas) if (o instanceof Db.Item && sel.contains(((Db.Item) o).id)) l.add((Db.Item) o);
    if (!l.isEmpty()) excluir(l);
  }
  private void excluir(Db.Item i) { excluir(Collections.singletonList(i)); }
  private void excluir(final List<Db.Item> l) {
    for (Db.Item i : l) Db.de(this).paraLixeira(i.id);
    sel.clear(); atualizar();
    Db.Item p = l.get(0);
    desfazerTxt.setText(l.size() > 1 ? l.size() + " coletas excluídas" : p.url != null ? "Link excluído" : p.imagem != null ? "Print excluído" : "Coleta excluída");
    desfazerAcao.setOnClickListener(new View.OnClickListener() { public void onClick(View v) {
      for (Db.Item i : l) Db.de(Main.this).restaurar(i.id);
      barra.setVisibility(View.GONE); atualizar(); sincronizar(); } });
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
          .setPositiveButton("Esvaziar", new DialogInterface.OnClickListener() { public void onClick(DialogInterface x, int y) { for (Db.Item t : Db.de(Main.this).lixeira()) Db.de(Main.this).apagar(t); sincronizar(); } }).show(); } })
      .setPositiveButton("Fechar", null).show();
  }
  private void itemLixeira(final Db.Item i) {
    new AlertDialog.Builder(this).setItems(new String[]{"Restaurar", "Excluir definitivamente"}, new DialogInterface.OnClickListener() {
      public void onClick(DialogInterface d, int n) {
        if (n == 0) { Db.de(Main.this).restaurar(i.id); atualizar(); sincronizar(); }
        else { Db.de(Main.this).apagar(i); sincronizar(); Toast.makeText(Main.this, "Excluído definitivamente", Toast.LENGTH_SHORT).show(); }
      } }).show();
  }

  private TextView rotulo(String t) { TextView v = texto(t, 13, cor(R.color.texto2)); v.setPadding(0, dp(16), 0, dp(2)); return v; }
  private void ajustes() {
    final SharedPreferences p = getSharedPreferences("cfg", 0);
    LinearLayout l = new LinearLayout(this); l.setOrientation(LinearLayout.VERTICAL); l.setPadding(dp(24), dp(8), dp(24), 0);
    // Itens que só aparecem no modo Completo.
    final List<View> soCompleto = new ArrayList<View>();
    l.addView(rotulo("Modo de uso"));
    final RadioGroup modos = new RadioGroup(this);
    final RadioButton mMin = new RadioButton(this), mComp = new RadioButton(this);
    mMin.setId(View.generateViewId()); mComp.setId(View.generateViewId());
    mMin.setText(Modo.NOME_MINIMALISTA + "\nSó a lista, a busca e a sincronização"); mComp.setText(Modo.NOME_COMPLETO + "\nFiltros, seleção, voz e todos os ajustes");
    for (RadioButton r : new RadioButton[]{mMin, mComp}) { r.setTextSize(15); r.setTextColor(cor(R.color.texto)); r.setPadding(dp(8), dp(8), 0, dp(8)); modos.addView(r); }
    l.addView(modos);
    l.addView(acao("Abrir Acessibilidade", new Runnable() { public void run() { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); } }));
    l.addView(acao("Configurações restritas do app", new Runnable() { public void run() {
      startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))); } }));
    l.addView(rotulo("Repositório privado (dono/nome)"));
    final EditText er = new EditText(this); er.setSingleLine(true); er.setHint("usuario/coletas"); er.setText(p.getString("repo", "")); l.addView(er);
    soCompleto.add(rotulo("Branch")); l.addView(soCompleto.get(0));
    final EditText eb = new EditText(this); eb.setSingleLine(true); eb.setText(p.getString("branch", "main")); l.addView(eb); soCompleto.add(eb);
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
    TextView rf = rotulo("Força para agitar (esquerda = mais sensível)"); l.addView(rf); soCompleto.add(rf);
    final SeekBar b = new SeekBar(this); b.setMax(20); b.setProgress(p.getInt("forca", 27) - 18); l.addView(b); soCompleto.add(b);
    l.addView(rotulo("Privacidade"));
    final Switch trava = new Switch(this); trava.setText("Pedir bloqueio de tela para abrir o app"); trava.setTextColor(cor(R.color.texto));
    trava.setChecked(p.getBoolean("trava", false)); l.addView(trava);
    trava.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
      public void onCheckedChanged(CompoundButton v, boolean on) {
        if (on && !((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).isDeviceSecure()) {
          v.setChecked(false); Toast.makeText(Main.this, "Defina antes um PIN, padrão ou biometria no Android", Toast.LENGTH_LONG).show(); } } });
    final Switch titulo = new Switch(this); titulo.setText("Buscar o título das páginas salvas"); titulo.setTextColor(cor(R.color.texto));
    titulo.setChecked(p.getBoolean("titulo", true)); titulo.setPadding(0, dp(8), 0, 0); l.addView(titulo); soCompleto.add(titulo);
    l.addView(acao("Lixeira…", new Runnable() { public void run() { lixeira(); } }));
    TextView semPrint = acao("Apps sem print…", new Runnable() { public void run() { appsBloqueados(); } }); l.addView(semPrint); soCompleto.add(semPrint);
    modos.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() { public void onCheckedChanged(RadioGroup g, int id) {
      for (View v : soCompleto) v.setVisibility(id == mComp.getId() ? View.VISIBLE : View.GONE); } });
    modos.check(completo ? mComp.getId() : mMin.getId());
    ScrollView s = new ScrollView(this); s.addView(l);
    new AlertDialog.Builder(this).setTitle("Ajustes").setView(s).setNegativeButton("Cancelar", null)
      .setPositiveButton("Salvar", new DialogInterface.OnClickListener() {
        public void onClick(DialogInterface d, int n) {
          Git.Cfg g = new Git.Cfg(); g.repo = er.getText().toString().trim(); g.branch = eb.getText().toString().trim(); g.token = et.getText().toString().trim();
          boolean vazioCfg = g.repo.length() == 0 && g.token.length() == 0;
          String err = vazioCfg ? null : Git.validar(g);
          SharedPreferences.Editor ed = p.edit().putInt("forca", b.getProgress() + 18).putBoolean("trava", trava.isChecked()).putBoolean("titulo", titulo.isChecked());
          if (err != null) Toast.makeText(Main.this, err, Toast.LENGTH_LONG).show();
          else {
            if (!g.repo.equals(p.getString("repo", "")) || !(g.branch.length() == 0 ? "main" : g.branch).equals(p.getString("branch", "main"))) Db.de(Main.this).limparBases();
            ed.putString("repo", g.repo).putString("branch", g.branch.length() == 0 ? "main" : g.branch).putString("token", g.token); }
          ed.apply();
          Modo.definir(Main.this, modos.getCheckedRadioButtonId() == mComp.getId()); aplicarModo();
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

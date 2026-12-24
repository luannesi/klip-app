package br.luan.coletas;
import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.hardware.*;
import android.os.*;
import android.view.accessibility.*;
import android.widget.Toast;
import java.io.*;
import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.Executor;
public class Coletor extends AccessibilityService implements SensorEventListener {
  static Coletor ativo;
  private final Handler h = new Handler(Looper.getMainLooper());
  private long ultimoPico, ultimaColeta;
  private boolean ouvindo, ocupado;
  private static final String[] BARRAS = {
    "com.android.chrome:id/url_bar", "com.chrome.beta:id/url_bar", "com.microsoft.emmx:id/url_bar", "com.brave.browser:id/url_bar",
    "com.sec.android.app.sbrowser:id/location_bar_edit_text", "org.mozilla.firefox:id/mozac_browser_toolbar_url_view"};
  private final BroadcastReceiver tela = new BroadcastReceiver() {
    public void onReceive(Context c, Intent i) {
      boolean ligada = Intent.ACTION_SCREEN_ON.equals(i.getAction());
      ouvir(ligada);
      if (ligada) Envio.sincronizar(c, null);
    }
  };
  @Override protected void onServiceConnected() {
    ativo = this;
    IntentFilter f = new IntentFilter(Intent.ACTION_SCREEN_ON); f.addAction(Intent.ACTION_SCREEN_OFF);
    registerReceiver(tela, f);
    ouvir(((PowerManager) getSystemService(POWER_SERVICE)).isInteractive());
    Envio.sincronizar(this, null);
  }
  @Override public boolean onUnbind(Intent i) {
    ouvir(false); ativo = null;
    try { unregisterReceiver(tela); } catch (Exception e) {}
    return false;
  }
  private void ouvir(boolean sim) {
    SensorManager m = (SensorManager) getSystemService(SENSOR_SERVICE);
    if (sim && !ouvindo) ouvindo = m.registerListener(this, m.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_UI);
    else if (!sim && ouvindo) { m.unregisterListener(this); ouvindo = false; }
  }
  public void onSensorChanged(SensorEvent e) {
    float x = e.values[0], y = e.values[1], z = e.values[2];
    double g = Math.sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH;
    float limite = getSharedPreferences("cfg", 0).getInt("forca", 27) / 10f;
    if (g < limite) return;
    long t = SystemClock.elapsedRealtime(), dt = t - ultimoPico;
    if (dt < 150) return;
    ultimoPico = t;
    if (dt < 700 && t - ultimaColeta > 3000) coletar();
  }
  public void onAccuracyChanged(Sensor s, int a) {}
  public void onAccessibilityEvent(AccessibilityEvent e) {}
  public void onInterrupt() {}
  void coletarPeloBotao() {
    performGlobalAction(15); // fecha a cortina de notificacoes (Android 12+)
    h.postDelayed(new Runnable() { public void run() { coletar(); } }, 1000);
  }
  private void aviso(String t) { Toast.makeText(this, t, Toast.LENGTH_SHORT).show(); }
  private void coletar() {
    if (ocupado || ((KeyguardManager) getSystemService(KEYGUARD_SERVICE)).isKeyguardLocked()) return;
    AccessibilityNodeInfo raiz = getRootInActiveWindow();
    String pacote = raiz == null || raiz.getPackageName() == null ? "" : raiz.getPackageName().toString();
    if (pacote.equals(getPackageName()) || pacote.equals("com.android.systemui")) return;
    ultimaColeta = SystemClock.elapsedRealtime();
    String url = raiz == null ? null : urlDaBarra(raiz, pacote);
    if (url != null) { salvar(Url.plataforma(url), url, null); return; }
    if (bloqueado(pacote)) { aviso("Print bloqueado neste app"); return; }
    print(nomeDoApp(pacote));
  }
  private String urlDaBarra(AccessibilityNodeInfo raiz, String pacote) {
    for (String id : BARRAS) {
      if (!id.startsWith(pacote + ":")) continue;
      for (AccessibilityNodeInfo n : raiz.findAccessibilityNodeInfosByViewId(id)) {
        String url = n.getText() == null || n.isFocused() ? null : Url.normalizar(n.getText().toString());
        if (url != null && n.isVisibleToUser()) return url;
      }
    }
    return null;
  }
  // Lê a barra de endereço do navegador visível atrás da tela atual (usado ao salvar texto selecionado). Não guarda histórico.
  String urlAtras() {
    try {
      for (AccessibilityWindowInfo w : getWindows()) {
        AccessibilityNodeInfo r = w.getRoot();
        if (r == null || r.getPackageName() == null) continue;
        String u = urlDaBarra(r, r.getPackageName().toString());
        if (u != null) return u;
      }
    } catch (Exception e) {}
    return null;
  }
  private boolean bloqueado(String pacote) {
    SharedPreferences p = getSharedPreferences("cfg", 0);
    if (p.getBoolean("bloq_cfg", false)) return p.getStringSet("bloq", new HashSet<String>()).contains(pacote);
    return Bloqueio.heuristica(pacote, nomeDoApp(pacote));
  }
  private String nomeDoApp(String p) {
    try { PackageManager m = getPackageManager(); return m.getApplicationLabel(m.getApplicationInfo(p, 0)).toString(); }
    catch (Exception e) { return p.length() == 0 ? "Desconhecido" : p; }
  }
  private void salvar(String plataforma, String url, String imagem) {
    if (url != null && Db.de(this).existeUrlHoje(url)) {
      ((Vibrator) getSystemService(VIBRATOR_SERVICE)).vibrate(40);
      aviso("Link já salvo hoje: " + plataforma); return;
    }
    Db.Item i = new Db.Item();
    i.id = UUID.randomUUID().toString(); i.ts = System.currentTimeMillis(); i.plataforma = plataforma; i.url = url; i.imagem = imagem;
    Db.de(this).inserir(i);
    ((Vibrator) getSystemService(VIBRATOR_SERVICE)).vibrate(120);
    aviso(url != null ? "URL coletada: " + plataforma : "Print coletado: " + plataforma);
    Envio.sincronizar(this, null);
  }
  // takeScreenshot (API 30) por reflexao: o kit de compilacao e API 23
  private void print(final String plataforma) {
    try {
      Class<?> cb = Class.forName("android.accessibilityservice.AccessibilityService$TakeScreenshotCallback");
      Executor ex = new Executor() { public void execute(Runnable r) { h.post(r); } };
      Object retorno = Proxy.newProxyInstance(cb.getClassLoader(), new Class<?>[]{cb}, new InvocationHandler() {
        public Object invoke(Object p, Method m, Object[] a) {
          if (m.getName().equals("onSuccess")) { ocupado = false; gravar(a[0], plataforma); }
          else if (m.getName().equals("onFailure")) { ocupado = false; aviso("Não foi possível tirar o print (código " + a[0] + ")"); }
          else if (m.getName().equals("hashCode")) return System.identityHashCode(p);
          else if (m.getName().equals("equals")) return p == a[0];
          else if (m.getName().equals("toString")) return "retornoPrint";
          return null;
        }
      });
      ocupado = true;
      AccessibilityService.class.getMethod("takeScreenshot", int.class, Executor.class, cb).invoke(this, 0, ex, retorno);
    } catch (Exception e) { ocupado = false; aviso("Falha no print: " + e.getClass().getSimpleName()); }
  }
  private void gravar(Object resultado, String plataforma) {
    try {
      Object buffer = resultado.getClass().getMethod("getHardwareBuffer").invoke(resultado);
      Object cor = resultado.getClass().getMethod("getColorSpace").invoke(resultado);
      Bitmap b = (Bitmap) Bitmap.class.getMethod("wrapHardwareBuffer", Class.forName("android.hardware.HardwareBuffer"), Class.forName("android.graphics.ColorSpace")).invoke(null, buffer, cor);
      Bitmap copia = b.copy(Bitmap.Config.ARGB_8888, false);
      buffer.getClass().getMethod("close").invoke(buffer);
      File f = new File(getFilesDir(), "print_" + System.currentTimeMillis() + ".jpg");
      FileOutputStream o = new FileOutputStream(f); copia.compress(Bitmap.CompressFormat.JPEG, 80, o); o.close();
      salvar(plataforma, null, f.getAbsolutePath());
    } catch (Exception e) { aviso("Falha ao salvar o print: " + e.getClass().getSimpleName()); }
  }
}

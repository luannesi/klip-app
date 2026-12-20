package br.luan.coletas;
import android.app.job.*;
import android.content.*;
import java.io.*;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.*;
public class Envio {
  private static final ExecutorService fila = Executors.newSingleThreadExecutor();
  static volatile String erro = "";
  static volatile boolean tentarDeNovo;
  static Git.Cfg config(Context c) {
    SharedPreferences p = c.getSharedPreferences("cfg", 0);
    Git.Cfg g = new Git.Cfg(); g.repo = p.getString("repo", ""); g.branch = p.getString("branch", "main"); g.token = p.getString("token", "");
    return g.repo.length() == 0 && g.token.length() == 0 ? null : g;
  }
  static void sincronizar(Context ctx, Runnable fim) { sincronizar(ctx, fim, false); }
  static void sincronizar(Context ctx, final Runnable fim, final boolean emJob) {
    final Context c = ctx.getApplicationContext();
    fila.execute(new Runnable() { public void run() {
      Git.Cfg g = config(c);
      List<Db.Item> pend = Db.de(c).listar("enviado=0", null, "ts asc");
      boolean repetir = false;
      if (g != null && !pend.isEmpty()) {
        try {
          String e = Git.validar(g); if (e != null) throw new Git.Permanente(e);
          Git.testar(g);
          boolean buscarTitulo = c.getSharedPreferences("cfg", 0).getBoolean("titulo", true);
          for (Db.Item i : pend) {
            if (buscarTitulo && i.url != null && i.titulo == null) { String t = Titulo.buscar(i.url); i.titulo = t == null ? "" : t; Db.de(c).titulo(i.id, i.titulo); }
            enviar(g, i); Db.de(c).enviado(i.id);
          }
          erro = "";
        } catch (Git.Permanente e) { erro = String.valueOf(e.getMessage());
        } catch (Exception e) { erro = String.valueOf(e.getMessage()); repetir = true; }
      }
      tentarDeNovo = repetir;
      if (!emJob) { if (repetir) agendar(c); else cancelar(c); }
      if (fim != null) fim.run();
    }});
  }
  // Tenta de novo quando houver rede, com espera crescente entre as tentativas.
  private static void agendar(Context c) {
    JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
    js.schedule(new JobInfo.Builder(1, new ComponentName(c, SyncJob.class)).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
      .setBackoffCriteria(60000, JobInfo.BACKOFF_POLICY_EXPONENTIAL).build());
  }
  private static void cancelar(Context c) { ((JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE)).cancel(1); }
  static String seguro(String t) {
    return Normalizer.normalize(t, Normalizer.Form.NFD).replaceAll("\\p{M}", "").replaceAll("[^A-Za-z0-9._-]+", "-");
  }
  private static void enviar(Git.Cfg g, Db.Item i) throws Exception {
    Date d = new Date(i.ts);
    String dia = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d);
    String base = "coletas/" + dia + "/" + new SimpleDateFormat("HH-mm-ss", Locale.US).format(d) + "_" + seguro(i.plataforma) + "_" + i.id.substring(0, 8);
    String quando = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(d);
    String msg = "Coleta " + dia;
    String nomeImg = null;
    if (i.imagem != null) {
      File f = new File(i.imagem);
      if (!f.exists()) throw new Git.Permanente("Arquivo do print não encontrado");
      nomeImg = base.substring(base.lastIndexOf('/') + 1) + ".jpg";
      Git.enviar(g, base + ".jpg", ler(new FileInputStream(f)), msg, false);
    }
    String md = Md.gerar(i.plataforma, quando, i.titulo, i.url, nomeImg, i.texto, i.nota);
    Git.enviar(g, base + ".md", md.getBytes("UTF-8"), msg, true);
  }
  private static byte[] ler(InputStream in) throws IOException {
    ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] t = new byte[8192]; int n;
    while ((n = in.read(t)) > 0) b.write(t, 0, n);
    in.close(); return b.toByteArray();
  }
}

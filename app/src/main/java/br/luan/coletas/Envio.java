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
  static volatile String erro = "", resumo = "";
  static volatile boolean tentarDeNovo;
  static volatile long ultima;
  private static final int LIMITE_IMPORTAR = 60;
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
      boolean repetir = false;
      if (g != null) {
        try {
          String e = Git.validar(g); if (e != null) throw new Git.Permanente(e);
          Git.testar(g);
          resumo = completo(c, g);
          erro = ""; ultima = System.currentTimeMillis();
        } catch (Git.Permanente e) { erro = String.valueOf(e.getMessage());
        } catch (Exception e) { erro = String.valueOf(e.getMessage()); repetir = true; }
      }
      tentarDeNovo = repetir;
      if (!emJob) { if (repetir) agendar(c); else cancelar(c); }
      if (fim != null) fim.run();
    }});
  }

  static class Contagem { int enviadas, baixadas, editadas, apagadasNoGit, removidas, faltam;
    String texto() {
      List<String> l = new ArrayList<String>();
      if (enviadas > 0) l.add(enviadas + (enviadas == 1 ? " enviada" : " enviadas"));
      if (baixadas > 0) l.add(baixadas + (baixadas == 1 ? " baixada" : " baixadas"));
      if (editadas > 0) l.add(editadas + (editadas == 1 ? " editada no GitHub" : " editadas no GitHub"));
      if (apagadasNoGit > 0) l.add(apagadasNoGit + " apagada(s) no GitHub");
      if (removidas > 0) l.add(removidas + " removida(s) daqui, pois foram apagadas no GitHub");
      if (faltam > 0) l.add("faltam " + faltam + " a baixar: puxe de novo");
      StringBuilder b = new StringBuilder(); for (String s : l) b.append(b.length() == 0 ? "" : "; ").append(s);
      return b.toString();
    }
  }

  // Uma rodada completa: compara o app com o repositório e aplica o que mudou, nos dois sentidos.
  private static String completo(Context c, Git.Cfg g) throws Exception {
    Db db = Db.de(c); Contagem n = new Contagem();
    boolean buscarTitulo = c.getSharedPreferences("cfg", 0).getBoolean("titulo", true);
    Git.Arvore arv = Git.arvore(g);
    Map<String, String> remoto = arv.blobs;
    Set<String> conhecidos = new HashSet<String>();

    for (Db.Item i : db.todos()) {
      conhecidos.add(i.id.substring(0, 8));
      String base = caminhoBase(i), md = base + ".md", img = base + ".jpg";
      boolean lixeira = i.excluido > 0, pendente = !i.enviado;
      String r = remoto.get(md), local = null;
      if (!lixeira) {
        if (buscarTitulo && i.url != null && i.titulo == null && (pendente || r == null)) { String t = Titulo.buscar(i.url); i.titulo = t == null ? "" : t; db.titulo(i.id, i.titulo); }
        local = Sync.blobSha(gerarMd(i, base).getBytes("UTF-8"));
      }
      Sync.Acao a = Sync.decidir(lixeira, pendente, r, i.sha, local);
      if (a == Sync.Acao.REMOVER_LOCAL && arv.incompleta) a = Sync.Acao.NADA; // lista parcial do GitHub: não conclui que foi apagado
      switch (a) {
        case ENVIAR: {
          String novo = enviar(g, i, base);
          db.enviado(i.id, novo); remoto.put(md, novo); n.enviadas++; break; }
        case MARCAR_SINCRONIZADO: db.enviado(i.id, r); break;
        case BAIXAR_EDICAO: {
          Md.Lido l = Md.ler(new String(Git.baixar(g, md), "UTF-8"));
          if (l != null) { i.titulo = l.titulo; i.url = l.url; i.texto = l.texto; i.nota = l.nota; db.aplicarRemoto(i, r); n.editadas++; }
          break; }
        case REMOVER_LOCAL: db.removidoRemotamente(i.id); n.removidas++; break;
        case APAGAR_REMOTO:
          Git.apagar(g, md, r, "Remove coleta");
          String ri = remoto.get(img); if (ri != null) Git.apagar(g, img, ri, "Remove print");
          remoto.remove(md); remoto.remove(img); db.sha(i.id, null); n.apagadasNoGit++; break;
        case LIMPAR_BASE: db.sha(i.id, null); break;
        default: break;
      }
    }

    // Coletas que existem só no repositório (outro aparelho, reinstalação): baixa, das mais novas para as mais antigas.
    List<String> novos = new ArrayList<String>();
    for (String p : remoto.keySet()) { String id8 = Sync.id8(p); if (id8 != null && !conhecidos.contains(id8)) novos.add(p); }
    Collections.sort(novos, Collections.reverseOrder());
    for (String p : novos) {
      if (n.baixadas >= LIMITE_IMPORTAR) { n.faltam = novos.size() - n.baixadas; break; }
      if (importar(c, g, p, remoto)) n.baixadas++;
    }
    db.limparResiduos();
    return n.texto();
  }

  private static boolean importar(Context c, Git.Cfg g, String caminho, Map<String, String> remoto) throws Exception {
    Md.Lido l = Md.ler(new String(Git.baixar(g, caminho), "UTF-8"));
    if (l == null) return false;
    Db.Item i = new Db.Item();
    String id8 = Sync.id8(caminho), nome = caminho.substring(caminho.lastIndexOf('/') + 1);
    i.id = id8 + UUID.randomUUID().toString().substring(8);
    try { i.ts = new SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.US).parse(caminho.substring(8, 18) + " " + nome.substring(0, 8)).getTime(); }
    catch (Exception e) { return false; }
    i.plataforma = l.plataforma; i.titulo = l.titulo; i.url = l.url; i.texto = l.texto; i.nota = l.nota; i.enviado = true; i.sha = remoto.get(caminho);
    String jpg = caminho.substring(0, caminho.length() - 3) + ".jpg";
    if (l.imagem != null && remoto.containsKey(jpg)) {
      byte[] b = Git.baixar(g, jpg);
      File f; long k = System.currentTimeMillis();
      do { f = new File(c.getFilesDir(), "print_" + (k++) + ".jpg"); } while (f.exists());
      FileOutputStream o = new FileOutputStream(f); o.write(b); o.close(); i.imagem = f.getAbsolutePath();
    }
    Db.de(c).inserir(i);
    return true;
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
  static String caminhoBase(Db.Item i) {
    Date d = new Date(i.ts);
    return "coletas/" + new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d) + "/" + new SimpleDateFormat("HH-mm-ss", Locale.US).format(d) + "_" + seguro(i.plataforma) + "_" + i.id.substring(0, 8);
  }
  private static String gerarMd(Db.Item i, String base) {
    String quando = new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.US).format(new Date(i.ts));
    String nomeImg = i.imagem == null ? null : base.substring(base.lastIndexOf('/') + 1) + ".jpg";
    return Md.gerar(i.plataforma, quando, i.titulo, i.url, nomeImg, i.texto, i.nota);
  }
  // Devolve o sha do .md gravado no repositório.
  private static String enviar(Git.Cfg g, Db.Item i, String base) throws Exception {
    String dia = base.substring(8, 18), msg = "Coleta " + dia;
    if (i.imagem != null) {
      File f = new File(i.imagem);
      if (!f.exists()) throw new Git.Permanente("Arquivo do print não encontrado");
      Git.enviar(g, base + ".jpg", ler(new FileInputStream(f)), msg, false);
    }
    byte[] md = gerarMd(i, base).getBytes("UTF-8");
    Git.enviar(g, base + ".md", md, msg, true);
    return Sync.blobSha(md);
  }
  private static byte[] ler(InputStream in) throws IOException {
    ByteArrayOutputStream b = new ByteArrayOutputStream(); byte[] t = new byte[8192]; int n;
    while ((n = in.read(t)) > 0) b.write(t, 0, n);
    in.close(); return b.toByteArray();
  }
}

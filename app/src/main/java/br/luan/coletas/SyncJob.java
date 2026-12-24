package br.luan.coletas;
import android.app.job.*;
public class SyncJob extends JobService {
  @Override public boolean onStartJob(final JobParameters p) {
    Envio.sincronizar(this, new Runnable() { public void run() { jobFinished(p, Envio.tentarDeNovo); } }, true);
    return true;
  }
  @Override public boolean onStopJob(JobParameters p) { return true; }
}

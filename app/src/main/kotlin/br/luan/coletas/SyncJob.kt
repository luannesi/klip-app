package br.luan.coletas

import android.app.job.JobParameters
import android.app.job.JobService

/** Nova tentativa de sincronização, quando a rede volta. */
class SyncJob : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        Envio.sincronizar(this, emTarefa = true) { repetir -> jobFinished(params, repetir) }
        return true
    }

    override fun onStopJob(params: JobParameters) = true
}

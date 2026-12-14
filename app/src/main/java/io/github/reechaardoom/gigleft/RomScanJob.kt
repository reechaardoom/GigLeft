package io.github.reechaardoom.gigleft

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context

/**
 * Scannt den ROM-Ordner im Hintergrund (Android-JobScheduler, keine externe Bibliothek).
 * Danach werden alle Widgets neu gezeichnet.
 */
class RomScanJob : JobService() {

    @Volatile
    private var abgebrochen = false

    override fun onStartJob(params: JobParameters): Boolean {
        // Nur nachzeichnen (siehe nachzeichnen()), kein Scan
        if (params.jobId == ID_ZEICHNEN_1 || params.jobId == ID_ZEICHNEN_2) {
            SpeicherWidget.alleAktualisieren(applicationContext)
            return false
        }
        abgebrochen = false
        laeuft = true
        Thread {
            try {
                RomOrdner.scannen(applicationContext) { abgebrochen }
            } finally {
                laeuft = false
                if (!abgebrochen) SpeicherWidget.alleAktualisieren(applicationContext)
                jobFinished(params, false)
            }
        }.start()
        return true // läuft noch im eigenen Thread
    }

    override fun onStopJob(params: JobParameters): Boolean {
        abgebrochen = true
        laeuft = false
        return true // später erneut versuchen
    }

    companion object {
        /** true, solange ein Scan läuft (für die Anzeige in der App). */
        @Volatile
        var laeuft = false
            private set

        private const val ID_JETZT = 4201
        private const val ID_REGELMAESSIG = 4202
        private const val ID_ZEICHNEN_1 = 4203
        private const val ID_ZEICHNEN_2 = 4204
        private const val ALLE_6_STUNDEN = 6L * 60 * 60 * 1000

        private fun scheduler(ctx: Context) = ctx.getSystemService(JobScheduler::class.java)
        private fun komponente(ctx: Context) = ComponentName(ctx, RomScanJob::class.java)

        /** Sofort einmal scannen (z. B. nach der Ordnerauswahl oder beim Antippen des Widgets). */
        fun jetzt(ctx: Context) {
            if (!RomOrdner.gesetzt(ctx)) return
            laeuft = true // sofort anzeigen, auch wenn Android den Job erst gleich startet
            scheduler(ctx).schedule(
                JobInfo.Builder(ID_JETZT, komponente(ctx))
                    .setOverrideDeadline(0)
                    .build()
            )
        }

        /**
         * Regelmäßigen Scan einplanen, falls noch nicht geschehen.
         * Wird bei jedem Widget-Update aufgerufen; nach einem Neustart plant
         * das erste Widget-Update ihn wieder ein (deshalb kein setPersisted nötig).
         */
        fun planen(ctx: Context) {
            val s = scheduler(ctx)
            if (!RomOrdner.gesetzt(ctx)) {
                s.cancel(ID_REGELMAESSIG)
                return
            }
            if (s.getPendingJob(ID_REGELMAESSIG) != null) return
            s.schedule(
                JobInfo.Builder(ID_REGELMAESSIG, komponente(ctx))
                    .setPeriodic(ALLE_6_STUNDEN)
                    .build()
            )
        }

        /**
         * Widgets nach 20 und nach 60 Sekunden noch einmal zeichnen. Cocoon baut ein frisch
         * hinzugefügtes Widget nach dem Bearbeiten neu auf und zeigt dann den Platzhalter,
         * bis GigLeft wieder zeichnet.
         */
        fun nachzeichnen(ctx: Context) {
            val s = scheduler(ctx)
            for ((id, sek) in listOf(ID_ZEICHNEN_1 to 20L, ID_ZEICHNEN_2 to 60L)) {
                s.schedule(
                    JobInfo.Builder(id, komponente(ctx))
                        .setMinimumLatency(sek * 1000)
                        .setOverrideDeadline((sek + 10) * 1000)
                        .build()
                )
            }
        }

        fun abbestellen(ctx: Context) {
            scheduler(ctx).cancel(ID_JETZT)
            scheduler(ctx).cancel(ID_REGELMAESSIG)
        }
    }
}

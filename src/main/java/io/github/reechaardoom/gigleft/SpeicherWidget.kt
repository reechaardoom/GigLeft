package io.github.reechaardoom.gigleft

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.format.DateFormat
import android.util.SizeF
import android.widget.RemoteViews
import java.util.Date

/**
 * Layout-Stufen mit der Mindestgröße (in dp), ab der sie genommen werden.
 * Gemessen an Cocoon auf dem Ayn Thor (1 Zelle ≈ 80 dp):
 *   1×1 → MINI, 2×1 / 3×1 → KLEIN, 2×2 / 3×2 → MITTEL, 3×3 → GROSS
 */
enum class Groesse(val layout: Int, val abBreite: Float, val abHoehe: Float) {
    MINI(R.layout.widget_mini, 0f, 0f),
    KLEIN(R.layout.widget_klein, 120f, 0f),
    MITTEL(R.layout.widget_speicher, 120f, 120f),
    GROSS(R.layout.widget_gross, 210f, 210f);

    companion object {
        /** Größte Stufe, die in die gegebene Fläche passt. */
        fun fuer(breite: Float, hoehe: Float): Groesse =
            entries.last { breite >= it.abBreite && hoehe >= it.abHoehe }
    }
}

/** Ein einziges GigLeft-Widget, das sich der Größe anpasst. */
class SpeicherWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { zeichnen(ctx, mgr, it) }

        // Manche Launcher (z. B. Cocoon) bauen das Widget beim Hinzufügen erst nach
        // dem ersten Update auf – dann bleibt es leer. Deshalb danach mehrfach nachzeichnen.
        // (goAsync erlaubt knapp 10 Sekunden.)
        val ergebnis = goAsync()
        val handler = Handler(Looper.getMainLooper())
        handler.postDelayed({ ids.forEach { zeichnen(ctx, mgr, it) } }, 1000)
        handler.postDelayed({ ids.forEach { zeichnen(ctx, mgr, it) } }, 4000)
        handler.postDelayed({
            try {
                ids.forEach { zeichnen(ctx, mgr, it) }
            } finally {
                ergebnis.finish()
            }
        }, 8000)
    }

    /** Wird aufgerufen, wenn das Widget vergrößert/verkleinert wird. */
    override fun onAppWidgetOptionsChanged(
        ctx: Context, mgr: AppWidgetManager, id: Int, optionen: Bundle
    ) {
        zeichnen(ctx, mgr, id)
    }

    override fun onReceive(ctx: Context, intent: Intent) {
        super.onReceive(ctx, intent)
        if (intent.action == ACTION_REFRESH) alleAktualisieren(ctx)
    }

    companion object {
        const val ACTION_REFRESH = "io.github.reechaardoom.gigleft.REFRESH"

        fun alleAktualisieren(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            mgr.getAppWidgetIds(ComponentName(ctx, SpeicherWidget::class.java))
                .forEach { zeichnen(ctx, mgr, it) }
        }

        private fun zeichnen(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val intern = Speicher.intern(ctx)
            val sd = Speicher.sdKarte(ctx)

            val views = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Android 12+: alle Stufen mitgeben, Android wählt beim Größenändern selbst
                RemoteViews(Groesse.entries.associate {
                    SizeF(it.abBreite, it.abHoehe) to ansicht(ctx, it, intern, sd)
                })
            } else {
                // Ältere Versionen: Stufe aus den gemeldeten Maßen bestimmen
                val o = mgr.getAppWidgetOptions(id)
                val b = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).toFloat()
                val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).toFloat()
                ansicht(ctx, Groesse.fuer(b, h), intern, sd)
            }
            mgr.updateAppWidget(id, views)
        }

        /** Baut die Ansicht einer Stufe. Nur IDs setzen, die es im Layout gibt! */
        private fun ansicht(ctx: Context, g: Groesse, intern: Belegung, sd: Belegung?): RemoteViews {
            val v = RemoteViews(ctx.packageName, g.layout)
            val keineSd = ctx.getString(R.string.keine_sd)
            val internProzent = Speicher.prozent(ctx, intern)
            val sdProzent = sd?.let { Speicher.prozent(ctx, it) } ?: "–"

            v.setProgressBar(R.id.intern_balken, 1000, intern.promille, false)
            v.setProgressBar(R.id.sd_balken, 1000, sd?.promille ?: 0, false)

            when (g) {
                Groesse.MINI, Groesse.KLEIN -> {
                    v.setTextViewText(R.id.intern_wert, internProzent)
                    v.setTextViewText(R.id.sd_wert, sdProzent)
                }
                Groesse.MITTEL -> {
                    v.setTextViewText(R.id.intern_prozent, internProzent)
                    v.setTextViewText(R.id.intern_wert, Speicher.belegtText(intern))
                    v.setTextViewText(R.id.sd_prozent, sdProzent)
                    v.setTextViewText(R.id.sd_wert, sd?.let { Speicher.belegtText(it) } ?: keineSd)
                }
                Groesse.GROSS -> {
                    v.setTextViewText(R.id.intern_prozent, internProzent)
                    v.setTextViewText(R.id.intern_wert, Speicher.belegtText(intern))
                    v.setTextViewText(R.id.intern_frei, Speicher.freiText(ctx, intern))
                    v.setTextViewText(R.id.sd_prozent, sdProzent)
                    v.setTextViewText(R.id.sd_wert, sd?.let { Speicher.belegtText(it) } ?: keineSd)
                    v.setTextViewText(R.id.sd_frei, sd?.let { Speicher.freiText(ctx, it) } ?: "")
                    // Uhrzeit im Format des Systems (24 h / 12 h)
                    v.setTextViewText(R.id.stand, DateFormat.getTimeFormat(ctx).format(Date()))
                }
            }

            // Antippen = neu laden
            val intent = Intent(ctx, SpeicherWidget::class.java).setAction(ACTION_REFRESH)
            val pi = PendingIntent.getBroadcast(
                ctx, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            v.setOnClickPendingIntent(R.id.root, pi)
            return v
        }
    }
}

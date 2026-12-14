package io.github.reechaardoom.gigleft

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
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
 *   1×1 → MINI, 2×1 / 3×1 → KLEIN, 2×2 / 3×2 → MITTEL, 3×3 → GROSS,
 *   1×3 → SCHMAL_HOCH, 2×3 → HOCH
 *
 * [layout] ist die normale Ansicht. [romLayout] ist die Ansicht mit der scrollbaren
 * Liste der System-Ordner (nur wenn ein ROM-Ordner gewählt ist), [kachel] das Layout
 * einer Zeile darin.
 */
enum class Groesse(
    val layout: Int,
    val abBreite: Float,
    val abHoehe: Float,
    val romLayout: Int? = null,
    val kachel: Int? = null,
) {
    MINI(R.layout.widget_mini, 0f, 0f),
    KLEIN(R.layout.widget_klein, 120f, 0f),
    MITTEL(R.layout.widget_speicher, 120f, 120f),
    // Breite 1 statt 0, damit Android 1×3 eindeutig von 1×1 unterscheidet
    SCHMAL_HOCH(R.layout.widget_mini, 1f, 210f, R.layout.widget_roms_schmal, R.layout.kachel_schmal),
    HOCH(R.layout.widget_speicher, 120f, 210f, R.layout.widget_roms_hoch, R.layout.kachel_hoch),
    GROSS(R.layout.widget_gross, 210f, 210f, R.layout.widget_roms, R.layout.kachel_gross);

    companion object {
        /**
         * Für Android 11: passende Stufe, die der Widget-Größe am nächsten kommt
         * (so wählt auch Android 12+ aus den mitgegebenen Stufen).
         */
        fun fuer(breite: Float, hoehe: Float): Groesse =
            entries.filter { breite >= it.abBreite && hoehe >= it.abHoehe }
                .minByOrNull { (breite - it.abBreite) * (breite - it.abBreite) + (hoehe - it.abHoehe) * (hoehe - it.abHoehe) }
                ?: MINI
    }
}

/** Ein einziges GigLeft-Widget, das sich der Größe anpasst. */
class SpeicherWidget : AppWidgetProvider() {

    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        ids.forEach { zeichnen(ctx, mgr, it) }
        RomScanJob.planen(ctx)
        // Cocoon baut ein neues Widget nach dem Bearbeiten noch einmal auf und zeigt dann
        // den Platzhalter – deshalb später zusätzlich nachzeichnen (20 s und 60 s).
        RomScanJob.nachzeichnen(ctx)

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
        if (intent.action == ACTION_REFRESH) {
            RomScanJob.jetzt(ctx) // ROM-Größen gleich mit neu berechnen
            alleAktualisieren(ctx) // danach zeichnen, damit der Knopf "Scannt …" zeigt
        }
    }

    companion object {
        const val ACTION_REFRESH = "io.github.reechaardoom.gigleft.REFRESH"

        fun alleAktualisieren(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, SpeicherWidget::class.java))
            ids.forEach { zeichnen(ctx, mgr, it) }
            // Inhalt der Listen neu laden (neues Scan-Ergebnis)
            mgr.notifyAppWidgetViewDataChanged(ids, R.id.widget_liste)
        }

        private fun zeichnen(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val intern = Speicher.intern(ctx)
            val sd = Speicher.sdKarte(ctx)

            val views = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                // Android 12+: alle Stufen mitgeben, Android wählt selbst die passende
                val varianten = LinkedHashMap<SizeF, RemoteViews>()
                for (g in Groesse.entries) {
                    varianten[SizeF(g.abBreite, g.abHoehe)] = ansicht(ctx, g, intern, sd, id)
                }
                RemoteViews(varianten)
            } else {
                // Android 11: Stufe aus den gemeldeten Maßen bestimmen
                val o = mgr.getAppWidgetOptions(id)
                val b = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).toFloat()
                val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).toFloat()
                ansicht(ctx, Groesse.fuer(b, h), intern, sd, id)
            }
            try {
                mgr.updateAppWidget(id, views)
            } catch (_: Exception) {
                // Launcher nicht erreichbar – beim nächsten Update erneut
            }
        }

        /** Baut die Ansicht einer Stufe. Nur IDs setzen, die es im Layout gibt! */
        private fun ansicht(
            ctx: Context, g: Groesse, intern: Belegung, sd: Belegung?, widgetId: Int
        ): RemoteViews {
            // Mit gewähltem ROM-Ordner zeigen 1×3, 2×3 und 3×3 die ROM-Liste
            val romLayout = if (RomOrdner.gesetzt(ctx)) g.romLayout else null
            val v = RemoteViews(ctx.packageName, romLayout ?: g.layout)
            val keineSd = ctx.getString(R.string.keine_sd)
            val internProzent = Speicher.prozent(ctx, intern)
            val sdProzent = sd?.let { Speicher.prozent(ctx, it) } ?: "–"

            v.setProgressBar(R.id.intern_balken, 1000, intern.promille, false)
            v.setProgressBar(R.id.sd_balken, 1000, sd?.promille ?: 0, false)

            if (romLayout != null) {
                v.setTextViewText(R.id.intern_prozent, internProzent)
                v.setTextViewText(R.id.sd_prozent, sdProzent)
                if (g == Groesse.GROSS) {
                    v.setTextViewText(R.id.intern_wert, Speicher.belegtText(intern))
                    v.setTextViewText(R.id.sd_wert, sd?.let { Speicher.belegtText(it) } ?: keineSd)
                }
                if (g != Groesse.SCHMAL_HOCH) v.setTextViewText(R.id.rom_titel, RomOrdner.titel(ctx))
                romListe(ctx, v, g, widgetId)
                val scanText = when {
                    g == Groesse.SCHMAL_HOCH -> if (RomScanJob.laeuft) "…" else "↻"
                    RomScanJob.laeuft -> ctx.getString(R.string.rom_widget_scannt)
                    else -> ctx.getString(R.string.rom_widget_scan)
                }
                v.setTextViewText(R.id.rom_scan, scanText)
            } else when (g) {
                Groesse.MINI, Groesse.KLEIN, Groesse.SCHMAL_HOCH -> {
                    v.setTextViewText(R.id.intern_wert, internProzent)
                    v.setTextViewText(R.id.sd_wert, sdProzent)
                }
                Groesse.MITTEL, Groesse.HOCH -> {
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

            // Neu laden (+ ROM-Scan)
            val neuLaden = PendingIntent.getBroadcast(
                ctx, 0, Intent(ctx, SpeicherWidget::class.java).setAction(ACTION_REFRESH),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (romLayout != null) {
                // ROM-Ansicht: Knopf unten scannt neu, Kacheln öffnen ihren Ordner,
                // der Rest des Widgets öffnet die App
                v.setOnClickPendingIntent(R.id.rom_scan, neuLaden)
                val app = PendingIntent.getActivity(
                    ctx, 0, Intent(ctx, MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                v.setOnClickPendingIntent(R.id.root, app)
            } else {
                // Antippen = neu laden
                v.setOnClickPendingIntent(R.id.root, neuLaden)
            }
            return v
        }

        /** Verbindet die scrollbare Liste mit dem RomListeService. */
        private fun romListe(ctx: Context, v: RemoteViews, g: Groesse, widgetId: Int) {
            val kachel = g.kachel ?: return
            // Eigene Adresse pro Widget und Stufe, damit Android jede Liste einzeln verwaltet
            val dienst = Intent(ctx, RomListeService::class.java)
                .putExtra(RomListeService.EXTRA_KACHEL, kachel)
                .setData(Uri.parse("gigleft://liste/$widgetId/${g.name}"))
            v.setRemoteAdapter(R.id.widget_liste, dienst)

            // Hinweis, solange die Liste leer ist
            val hinweis = if (RomOrdner.stand(ctx) == 0L) R.string.rom_scannt else R.string.rom_leer
            v.setTextViewText(R.id.rom_hinweis, ctx.getString(hinweis))
            v.setEmptyView(R.id.widget_liste, R.id.rom_hinweis)

            // Vorlage für das Antippen einer Kachel; die Kachel ergänzt die Ordner-ID
            val vorlage = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, OrdnerOeffnen::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            v.setPendingIntentTemplate(R.id.widget_liste, vorlage)
        }
    }
}

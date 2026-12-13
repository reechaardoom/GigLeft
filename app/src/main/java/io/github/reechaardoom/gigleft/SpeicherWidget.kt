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
import android.view.View
import android.widget.RemoteViews
import java.util.Date

/**
 * Layout-Stufen mit der Mindestgröße (in dp), ab der sie genommen werden.
 * Gemessen an Cocoon auf dem Ayn Thor (1 Zelle ≈ 80 dp):
 *   1×1 → MINI, 2×1 / 3×1 → KLEIN, 2×2 / 3×2 → MITTEL, 3×3 → GROSS,
 *   1×3 → SCHMAL_HOCH, 2×3 → HOCH
 *
 * [layout] ist die normale Ansicht, [romLayout] die Ansicht mit ROM-Liste
 * (nur wenn ein ROM-Ordner gewählt ist). Für die ROM-Liste: [oben] = Platz in dp
 * über der Liste, [zeile] = Höhe einer Zeile in dp.
 */
enum class Groesse(
    val layout: Int,
    val abBreite: Float,
    val abHoehe: Float,
    val romLayout: Int? = null,
    val oben: Float = 0f,
    val zeile: Float = 0f,
) {
    MINI(R.layout.widget_mini, 0f, 0f),
    KLEIN(R.layout.widget_klein, 120f, 0f),
    MITTEL(R.layout.widget_speicher, 120f, 120f),
    // Breite 1 statt 0, damit Android 1×3 eindeutig von 1×1 unterscheidet
    SCHMAL_HOCH(R.layout.widget_mini, 1f, 210f, R.layout.widget_roms_schmal, 42f, 22f),
    HOCH(R.layout.widget_speicher, 120f, 210f, R.layout.widget_roms_hoch, 85f, 23f),
    GROSS(R.layout.widget_gross, 210f, 210f, R.layout.widget_roms, 100f, 25f);

    /** Wie viele ROM-Zeilen bei dieser Höhe (dp) passen. */
    fun zeilenFuer(hoehe: Float): Int =
        if (zeile <= 0f) 0 else ((hoehe - oben) / zeile).toInt().coerceIn(3, MAX_ZEILEN)

    companion object {
        /** So viele ROM-Zeilen gibt es höchstens in den Layouts. */
        const val MAX_ZEILEN = 10

        /** Höhen (dp), für die es bei den hohen Stufen je eine eigene Variante gibt. */
        val HOEHEN = floatArrayOf(210f, 260f, 310f, 360f)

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
            alleAktualisieren(ctx)
            RomScanJob.jetzt(ctx) // ROM-Größen gleich mit neu berechnen
        }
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
                // Android 12+: alle Stufen mitgeben, Android wählt selbst die passende.
                // Die hohen Stufen gibt es in mehreren Höhen mit unterschiedlich vielen
                // ROM-Zeilen – so muss der Launcher uns die Höhe nicht melden (Cocoon tut das
                // bei neu hinzugefügten Widgets nicht zuverlässig).
                val varianten = LinkedHashMap<SizeF, RemoteViews>()
                for (g in Groesse.entries) {
                    if (g.romLayout == null) {
                        varianten[SizeF(g.abBreite, g.abHoehe)] = ansicht(ctx, g, intern, sd, 0)
                    } else {
                        for (h in Groesse.HOEHEN) {
                            val hoehe = maxOf(h, g.abHoehe)
                            varianten[SizeF(g.abBreite, hoehe)] = ansicht(ctx, g, intern, sd, g.zeilenFuer(hoehe))
                        }
                    }
                }
                RemoteViews(varianten)
            } else {
                // Android 11: Stufe und Zeilen aus den gemeldeten Maßen bestimmen
                val o = mgr.getAppWidgetOptions(id)
                val b = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).toFloat()
                val h = o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).toFloat()
                val g = Groesse.fuer(b, h)
                ansicht(ctx, g, intern, sd, g.zeilenFuer(h))
            }
            mgr.updateAppWidget(id, views)
        }

        private val zeilen = intArrayOf(R.id.rom_zeile_1, R.id.rom_zeile_2, R.id.rom_zeile_3, R.id.rom_zeile_4, R.id.rom_zeile_5, R.id.rom_zeile_6, R.id.rom_zeile_7, R.id.rom_zeile_8, R.id.rom_zeile_9, R.id.rom_zeile_10)
        private val icons = intArrayOf(R.id.rom_icon_1, R.id.rom_icon_2, R.id.rom_icon_3, R.id.rom_icon_4, R.id.rom_icon_5, R.id.rom_icon_6, R.id.rom_icon_7, R.id.rom_icon_8, R.id.rom_icon_9, R.id.rom_icon_10)
        private val namen = intArrayOf(R.id.rom_name_1, R.id.rom_name_2, R.id.rom_name_3, R.id.rom_name_4, R.id.rom_name_5, R.id.rom_name_6, R.id.rom_name_7, R.id.rom_name_8, R.id.rom_name_9, R.id.rom_name_10)
        private val groessen = intArrayOf(R.id.rom_gb_1, R.id.rom_gb_2, R.id.rom_gb_3, R.id.rom_gb_4, R.id.rom_gb_5, R.id.rom_gb_6, R.id.rom_gb_7, R.id.rom_gb_8, R.id.rom_gb_9, R.id.rom_gb_10)

        /** Baut die Ansicht einer Stufe. Nur IDs setzen, die es im Layout gibt! */
        private fun ansicht(
            ctx: Context, g: Groesse, intern: Belegung, sd: Belegung?, zeilenAnzahl: Int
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
                romListe(ctx, v, zeilenAnzahl, mitNamen = g != Groesse.SCHMAL_HOCH)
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

            // Antippen = neu laden
            val intent = Intent(ctx, SpeicherWidget::class.java).setAction(ACTION_REFRESH)
            val pi = PendingIntent.getBroadcast(
                ctx, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            v.setOnClickPendingIntent(R.id.root, pi)
            return v
        }

        /** Füllt die ROM-Liste (größte Ordner zuerst), höchstens [anzahl] Zeilen. */
        private fun romListe(ctx: Context, v: RemoteViews, anzahl: Int, mitNamen: Boolean) {
            if (mitNamen) v.setTextViewText(R.id.rom_titel, RomOrdner.titel(ctx))
            val liste = RomOrdner.ergebnis(ctx)

            if (liste.isEmpty()) {
                val hinweis = if (RomOrdner.stand(ctx) == 0L) R.string.rom_scannt else R.string.rom_leer
                v.setTextViewText(R.id.rom_hinweis, ctx.getString(hinweis))
                v.setViewVisibility(R.id.rom_hinweis, View.VISIBLE)
            }

            for (i in zeilen.indices) {
                val eintrag = if (i < anzahl) liste.getOrNull(i) else null
                if (eintrag == null) {
                    v.setViewVisibility(zeilen[i], View.GONE)
                    continue
                }
                val konsole = Systeme.erkennen(eintrag.ordner)
                v.setViewVisibility(zeilen[i], View.VISIBLE)
                v.setImageViewResource(icons[i], konsole.icon)
                if (mitNamen) v.setTextViewText(namen[i], konsole.name)
                v.setTextViewText(groessen[i], Speicher.groesse(eintrag.bytes))
            }
        }
    }
}

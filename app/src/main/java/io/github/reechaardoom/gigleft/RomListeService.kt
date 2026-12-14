package io.github.reechaardoom.gigleft

import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService

/**
 * Liefert die Kacheln für die scrollbare System-Liste im Widget.
 * Android fragt hier Zeile für Zeile nach, während man durch die Liste wischt.
 */
class RomListeService : RemoteViewsService() {

    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory =
        Fabrik(applicationContext, intent.getIntExtra(EXTRA_KACHEL, R.layout.kachel_gross))

    private class Fabrik(val ctx: Context, val kachel: Int) : RemoteViewsFactory {

        private var liste: List<RomEintrag> = emptyList()
        private var konsolen: List<Konsole> = emptyList()

        override fun onCreate() {}

        /** Wird nach jedem Scan aufgerufen (notifyAppWidgetViewDataChanged). */
        override fun onDataSetChanged() {
            liste = RomOrdner.ergebnis(ctx)
            konsolen = Systeme.anzeigen(liste)
        }

        override fun onDestroy() {}

        override fun getCount(): Int = liste.size

        override fun getViewAt(position: Int): RemoteViews {
            val v = RemoteViews(ctx.packageName, kachel)
            val eintrag = liste.getOrNull(position) ?: return v
            val konsole = konsolen.getOrNull(position) ?: return v
            v.setImageViewResource(R.id.kachel_icon, konsole.icon)
            if (kachel != R.layout.kachel_schmal) v.setTextViewText(R.id.kachel_name, konsole.name)
            v.setTextViewText(R.id.kachel_gb, Speicher.groesse(eintrag.bytes))

            // Antippen = Ordner öffnen (ergänzt die Vorlage aus SpeicherWidget)
            RomOrdner.ordnerId(ctx, eintrag)?.let { id ->
                v.setOnClickFillInIntent(R.id.kachel, OrdnerOeffnen.ergaenzung(id))
            }
            return v
        }

        override fun getLoadingView(): RemoteViews? = null
        override fun getViewTypeCount(): Int = 1
        override fun getItemId(position: Int): Long = position.toLong()
        override fun hasStableIds(): Boolean = false
    }

    companion object {
        const val EXTRA_KACHEL = "kachel"
    }
}

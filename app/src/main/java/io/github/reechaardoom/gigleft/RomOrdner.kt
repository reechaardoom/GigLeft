package io.github.reechaardoom.gigleft

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import org.json.JSONArray
import org.json.JSONObject

/**
 * Ein Unterordner des ROM-Ordners mit seiner Gesamtgröße in Bytes.
 * [id] ist die Document-ID des Ordners (zum Öffnen im Datei-Manager);
 * bei Ergebnissen aus 1.1 fehlt sie und wird aus dem Namen abgeleitet.
 */
data class RomEintrag(val ordner: String, val bytes: Long, val id: String? = null)

/**
 * Der optionale ROM-Ordner.
 *
 * Der Ordner wird über die Android-Ordnerauswahl gewählt. Dadurch bekommt
 * GigLeft nur Lesezugriff auf genau diesen Ordner – keine allgemeine
 * Speicher-Berechtigung. Gelesen werden nur Namen und Dateigrößen,
 * nie Dateiinhalte.
 */
object RomOrdner {

    private const val PREFS = "gigleft"
    private const val KEY_URI = "rom_uri"
    private const val KEY_ERGEBNIS = "rom_ergebnis"
    private const val KEY_STAND = "rom_stand"

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** Gewählter Ordner, oder null, wenn keiner gewählt ist. */
    fun uri(ctx: Context): Uri? = prefs(ctx).getString(KEY_URI, null)?.let(Uri::parse)

    fun gesetzt(ctx: Context): Boolean = uri(ctx) != null

    /** Ordner aus der Ordnerauswahl übernehmen und den Zugriff dauerhaft behalten. */
    fun setzen(ctx: Context, neu: Uri) {
        entfernen(ctx)
        ctx.contentResolver.takePersistableUriPermission(neu, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        prefs(ctx).edit().putString(KEY_URI, neu.toString()).apply()
    }

    /** Ordner vergessen und den Zugriff wieder abgeben. */
    fun entfernen(ctx: Context) {
        uri(ctx)?.let {
            try {
                ctx.contentResolver.releasePersistableUriPermission(it, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
            }
        }
        prefs(ctx).edit().remove(KEY_URI).remove(KEY_ERGEBNIS).remove(KEY_STAND).apply()
    }

    /** Ordnername für die Anzeige, z. B. "Roms (SD)". */
    fun titel(ctx: Context): String {
        val docId = uri(ctx)?.let { DocumentsContract.getTreeDocumentId(it) } ?: return ""
        // Document-IDs sehen aus wie "primary:Roms" (intern) oder "1234-ABCD:Spiele/Roms" (SD)
        val volume = docId.substringBefore(':')
        val name = docId.substringAfter(':').trimEnd('/').substringAfterLast('/')
            .ifEmpty { ctx.getString(if (volume == "primary") R.string.intern else R.string.sd) }
        val ort = ctx.getString(if (volume == "primary") R.string.ort_intern else R.string.ort_sd)
        return ctx.getString(R.string.rom_titel, name, ort)
    }

    /**
     * Document-ID eines Unterordners. Fehlt sie (Ergebnis aus 1.1), wird sie aus
     * dem gewählten Ordner und dem Namen gebaut: "primary:Roms" + "nes" → "primary:Roms/nes".
     */
    fun ordnerId(ctx: Context, e: RomEintrag): String? {
        e.id?.let { return it }
        val wurzelId = uri(ctx)?.let { DocumentsContract.getTreeDocumentId(it) } ?: return null
        return if (wurzelId.endsWith(":")) wurzelId + e.ordner else wurzelId.trimEnd('/') + "/" + e.ordner
    }

    /** Letztes Scan-Ergebnis, nur erkannte Systeme, größte zuerst. Leer, wenn noch nicht gescannt. */
    fun ergebnis(ctx: Context): List<RomEintrag> =
        alle(ctx).filter { Systeme.erkennen(it.ordner) != null }

    /** Ordner, die kein bekanntes System sind und deshalb ausgeblendet werden (größte zuerst). */
    fun ausgeblendetEintraege(ctx: Context): List<RomEintrag> =
        alle(ctx).filter { Systeme.erkennen(it.ordner) == null }

    /** Alle Unterordner aus dem letzten Scan, auch die ausgeblendeten. */
    private fun alle(ctx: Context): List<RomEintrag> {
        val json = prefs(ctx).getString(KEY_ERGEBNIS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map {
                val o = arr.getJSONObject(it)
                RomEintrag(o.getString("n"), o.getLong("b"), o.optString("d").ifEmpty { null })
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Zeitpunkt des letzten Scans (Millisekunden), 0 = noch nie. */
    fun stand(ctx: Context): Long = prefs(ctx).getLong(KEY_STAND, 0L)

    /**
     * Rechnet die Größe jedes Unterordners aus und speichert das Ergebnis.
     * Läuft im Hintergrund (RomScanJob), kann bei vielen Dateien etwas dauern.
     * @return false, wenn der Ordner nicht erreichbar war (z. B. SD-Karte entfernt).
     */
    fun scannen(ctx: Context, abbrechen: () -> Boolean = { false }): Boolean {
        val wurzel = uri(ctx) ?: return false
        return try {
            val wurzelId = DocumentsContract.getTreeDocumentId(wurzel)
            val eintraege = kinder(ctx, wurzel, wurzelId)
                ?.filter { it.istOrdner && !it.name.startsWith(".") }
                ?: return false

            val liste = mutableListOf<RomEintrag>()
            for (ordner in eintraege) {
                if (abbrechen()) return false
                liste += RomEintrag(ordner.name, groesse(ctx, wurzel, ordner.id, abbrechen), ordner.id)
            }
            liste.sortByDescending { it.bytes }

            val arr = JSONArray()
            liste.filter { it.bytes > 0 }.forEach {
                arr.put(JSONObject().put("n", it.ordner).put("b", it.bytes).put("d", it.id))
            }
            prefs(ctx).edit()
                .putString(KEY_ERGEBNIS, arr.toString())
                .putLong(KEY_STAND, System.currentTimeMillis())
                .apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    private class Kind(val id: String, val name: String, val istOrdner: Boolean, val bytes: Long)

    /** Inhalt eines Ordners – eine einzige Abfrage pro Ordner, das ist deutlich schneller als DocumentFile. */
    private fun kinder(ctx: Context, wurzel: Uri, ordnerId: String): List<Kind>? {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(wurzel, ordnerId)
        val spalten = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
        )
        val c = ctx.contentResolver.query(uri, spalten, null, null, null) ?: return null
        return c.use {
            val liste = ArrayList<Kind>(it.count)
            while (it.moveToNext()) {
                val mime = it.getString(2) ?: ""
                liste += Kind(
                    id = it.getString(0),
                    name = it.getString(1) ?: "",
                    istOrdner = mime == DocumentsContract.Document.MIME_TYPE_DIR,
                    bytes = if (it.isNull(3)) 0L else it.getLong(3),
                )
            }
            liste
        }
    }

    /** Gesamtgröße eines Ordners mit allen Unterordnern (ohne Rekursion, damit tiefe Ordner nicht abstürzen). */
    private fun groesse(ctx: Context, wurzel: Uri, startId: String, abbrechen: () -> Boolean): Long {
        var summe = 0L
        val offen = ArrayDeque<String>().apply { add(startId) }
        while (offen.isNotEmpty()) {
            if (abbrechen()) break
            val inhalt = kinder(ctx, wurzel, offen.removeFirst()) ?: continue
            for (k in inhalt) {
                if (k.istOrdner) offen.add(k.id) else summe += k.bytes
            }
        }
        return summe
    }
}

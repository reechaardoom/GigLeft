package io.github.reechaardoom.gigleft

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.DocumentsContract
import android.widget.Toast

/**
 * Öffnet einen Unterordner des ROM-Ordners in einem Datei-Manager – nur zum Ansehen.
 * GigLeft selbst löscht oder ändert nie etwas.
 *
 * Unsichtbare Activity, damit auch ein Tippen im Widget den Ordner öffnen kann:
 * Sie startet den Datei-Manager und schließt sich sofort wieder.
 */
class OrdnerOeffnen : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        intent.getStringExtra(EXTRA_ID)?.let { oeffnen(this, it) }
        finish()
    }

    companion object {
        private const val EXTRA_ID = "ordner_id"

        /** Ergänzung für die Kachel-Vorlage im Widget: welcher Ordner geöffnet werden soll. */
        fun ergaenzung(ordnerId: String): Intent =
            Intent()
                // eigene Adresse pro Ordner, damit Android die Kacheln auseinanderhält
                .setData(Uri.parse("gigleft://ordner/" + Uri.encode(ordnerId)))
                .putExtra(EXTRA_ID, ordnerId)

        /**
         * 1. Datei-Manager bitten, den Ordner anzuzeigen. Übergeben wird der Ordner innerhalb
         *    des gewählten ROM-Ordners mit Lesefreigabe – das verstehen die System-App
         *    "Dateien" und z. B. Solid Explorer. Gibt es mehrere, fragt Android
         *    ("Immer" / "Nur diesmal").
         * 2. Sonst: Android-Ordnerauswahl direkt in diesem Ordner öffnen (zum Reinschauen).
         * 3. Sonst: kurzer Hinweis.
         */
        fun oeffnen(ctx: Context, ordnerId: String) {
            val baum = RomOrdner.uri(ctx) ?: return
            val ordner = DocumentsContract.buildDocumentUriUsingTree(baum, ordnerId)

            val ansehen = Intent(Intent.ACTION_VIEW)
                .setDataAndType(ordner, DocumentsContract.Document.MIME_TYPE_DIR)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (starten(ctx, ansehen)) return

            val auswahl = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                .putExtra(DocumentsContract.EXTRA_INITIAL_URI, ordner)
            if (starten(ctx, auswahl)) return

            Toast.makeText(ctx, R.string.rom_oeffnen_fehler, Toast.LENGTH_LONG).show()
        }

        private fun starten(ctx: Context, i: Intent): Boolean = try {
            if (ctx !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            ctx.startActivity(i)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }
}

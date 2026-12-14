package io.github.reechaardoom.gigleft

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.text.format.DateFormat
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import java.util.Date

class MainActivity : Activity() {

    companion object {
        private const val ORDNER_WAEHLEN = 1
    }

    private val blau = 0xFF4FC3F7.toInt()
    private val orange = 0xFFFFB74D.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<View>(R.id.karte_intern).findViewById<TextView>(R.id.karte_titel)
            .setText(R.string.intern)
        findViewById<View>(R.id.karte_sd).findViewById<TextView>(R.id.karte_titel)
            .setText(R.string.sd)

        // Irgendwo antippen = neu laden

        // ROM-Ordner: Android-Ordnerauswahl öffnen
        findViewById<View>(R.id.rom_waehlen).setOnClickListener {
            try {
                startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT_TREE), ORDNER_WAEHLEN)
            } catch (e: ActivityNotFoundException) {
                findViewById<TextView>(R.id.rom_status).setText(R.string.rom_keine_auswahl)
            }
        }
        findViewById<View>(R.id.rom_neu).setOnClickListener {
            RomScanJob.jetzt(this)
            aktualisieren()
            aufScanWarten()
        }
        findViewById<View>(R.id.rom_entfernen).setOnClickListener {
            RomOrdner.entfernen(this)
            RomScanJob.abbestellen(this)
            aktualisieren()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (requestCode == ORDNER_WAEHLEN && resultCode == RESULT_OK && uri != null) {
            RomOrdner.setzen(this, uri)
            RomScanJob.jetzt(this)
            RomScanJob.planen(this)
            aktualisieren()
            aufScanWarten()
        }
    }

    override fun onResume() {
        super.onResume()
        aktualisieren()
        if (RomScanJob.laeuft) aufScanWarten()
    }

    override fun onPause() {
        super.onPause()
        findViewById<View>(R.id.app_root).removeCallbacks(scanPruefen)
    }

    /** Prüft alle 2 Sekunden, ob der Scan fertig ist, und frischt dann die Anzeige auf. */
    private val scanPruefen = object : Runnable {
        override fun run() {
            if (RomScanJob.laeuft) {
                findViewById<View>(R.id.app_root).postDelayed(this, 2000)
            } else {
                aktualisieren()
            }
        }
    }

    private fun aufScanWarten() {
        val root = findViewById<View>(R.id.app_root)
        root.removeCallbacks(scanPruefen)
        root.postDelayed(scanPruefen, 2000)
    }

    private fun aktualisieren() {
        karteFuellen(findViewById(R.id.karte_intern), Speicher.intern(this), blau)
        karteFuellen(findViewById(R.id.karte_sd), Speicher.sdKarte(this), orange)

        val uhrzeit = DateFormat.getTimeFormat(this).format(Date())
        findViewById<TextView>(R.id.app_stand).text = getString(R.string.stand, uhrzeit)

        romKarteFuellen()
        SpeicherWidget.alleAktualisieren(this)
    }

    private fun romKarteFuellen() {
        val status = findViewById<TextView>(R.id.rom_status)
        val waehlen = findViewById<TextView>(R.id.rom_waehlen)
        val entfernen = findViewById<View>(R.id.rom_entfernen)
        val neu = findViewById<View>(R.id.rom_neu)
        val listeView = findViewById<ViewGroup>(R.id.rom_liste)
        listeView.removeAllViews()

        if (!RomOrdner.gesetzt(this)) {
            status.setText(R.string.rom_aus)
            waehlen.setText(R.string.rom_waehlen)
            entfernen.visibility = View.GONE
            neu.visibility = View.GONE
            return
        }
        waehlen.setText(R.string.rom_aendern)
        entfernen.visibility = View.VISIBLE
        neu.visibility = if (RomScanJob.laeuft) View.GONE else View.VISIBLE

        val liste = RomOrdner.ergebnis(this)
        val stand = RomOrdner.stand(this)
        status.text = when {
            stand == 0L -> getString(R.string.rom_status_scannt, RomOrdner.titel(this))
            RomScanJob.laeuft -> getString(
                R.string.rom_status_laeuft, RomOrdner.titel(this),
                DateFormat.getTimeFormat(this).format(Date(stand))
            )
            else -> getString(
                R.string.rom_status, RomOrdner.titel(this), liste.size,
                Speicher.groesse(liste.sumOf { it.bytes }),
                DateFormat.getTimeFormat(this).format(Date(stand))
            )
        }

        // Übersicht: alle Ordner mit Icon, Name, Größe und Anteil am größten Ordner
        val groesster = liste.maxOfOrNull { it.bytes } ?: 0L
        for (eintrag in liste) {
            val konsole = Systeme.erkennen(eintrag.ordner)
            val zeile = layoutInflater.inflate(R.layout.rom_zeile_app, listeView, false)
            zeile.findViewById<ImageView>(R.id.zeile_icon).setImageResource(konsole.icon)
            zeile.findViewById<TextView>(R.id.zeile_name).text = konsole.name
            zeile.findViewById<TextView>(R.id.zeile_groesse).text = Speicher.groesse(eintrag.bytes)
            zeile.findViewById<ProgressBar>(R.id.zeile_balken).progress =
                if (groesster > 0) (eintrag.bytes * 1000 / groesster).toInt() else 0
            listeView.addView(zeile)
        }
    }

    private fun karteFuellen(karte: View, b: Belegung?, farbe: Int) {
        val ring = karte.findViewById<RingView>(R.id.karte_ring)
        val wert = karte.findViewById<TextView>(R.id.karte_wert)
        val frei = karte.findViewById<TextView>(R.id.karte_frei)
        ring.farbe = farbe

        if (b == null) {
            ring.beschriftung = "–"
            ring.zeigeAnteil(0f)
            wert.setText(R.string.keine_sd)
            frei.text = ""
        } else {
            ring.beschriftung = Speicher.prozent(this, b)
            ring.zeigeAnteil(b.anteil)
            wert.text = Speicher.belegtLang(this, b)
            frei.text = Speicher.freiText(this, b)
        }
    }
}

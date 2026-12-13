package io.github.reechaardoom.gigleft

import android.app.Activity
import android.os.Bundle
import android.text.format.DateFormat
import android.view.View
import android.widget.TextView
import java.util.Date

class MainActivity : Activity() {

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
        findViewById<View>(R.id.app_root).setOnClickListener { aktualisieren() }
    }

    override fun onResume() {
        super.onResume()
        aktualisieren()
    }

    private fun aktualisieren() {
        karteFuellen(findViewById(R.id.karte_intern), Speicher.intern(this), blau)
        karteFuellen(findViewById(R.id.karte_sd), Speicher.sdKarte(this), orange)

        val uhrzeit = DateFormat.getTimeFormat(this).format(Date())
        findViewById<TextView>(R.id.app_stand).text = getString(R.string.stand, uhrzeit)

        SpeicherWidget.alleAktualisieren(this)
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

package io.github.reechaardoom.gigleft

import android.app.usage.StorageStatsManager
import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import java.text.NumberFormat

/** Belegter und gesamter Speicher in Bytes. */
data class Belegung(val belegt: Long, val gesamt: Long) {
    val frei: Long get() = gesamt - belegt
    val anteil: Float get() = if (gesamt > 0) belegt.toFloat() / gesamt else 0f
    val promille: Int get() = (anteil * 1000).toInt()
    val prozent: Int get() = Math.round(anteil * 100)
}

object Speicher {

    /**
     * Interner Speicher. StorageStatsManager liefert die gleiche Gesamtgröße
     * wie die Android-Einstellungen (z. B. 512 GB statt der Partitionsgröße).
     * Braucht keine Berechtigung.
     */
    fun intern(ctx: Context): Belegung {
        return try {
            val ssm = ctx.getSystemService(StorageStatsManager::class.java)
            val gesamt = ssm.getTotalBytes(StorageManager.UUID_DEFAULT)
            val frei = ssm.getFreeBytes(StorageManager.UUID_DEFAULT)
            Belegung(gesamt - frei, gesamt)
        } catch (e: Exception) {
            val fs = StatFs(Environment.getDataDirectory().path)
            Belegung(fs.totalBytes - fs.availableBytes, fs.totalBytes)
        }
    }

    /**
     * SD-Karte, oder null, wenn keine eingelegt ist.
     * Über den app-eigenen Ordner auf der Karte – dafür ist keine
     * Speicher-Berechtigung nötig; StatFs meldet trotzdem die ganze Karte.
     */
    fun sdKarte(ctx: Context): Belegung? {
        return try {
            val ordner = ctx.getExternalFilesDirs(null)
                .filterNotNull()
                .firstOrNull {
                    Environment.isExternalStorageRemovable(it) &&
                        Environment.getExternalStorageState(it) == Environment.MEDIA_MOUNTED
                } ?: return null
            val fs = StatFs(ordner.path)
            Belegung(fs.totalBytes - fs.availableBytes, fs.totalBytes)
        } catch (e: Exception) {
            null
        }
    }

    /** GB wie in den Android-Einstellungen (1 GB = 1000³ Bytes), Zahlformat der Systemsprache. */
    fun gb(bytes: Long): String {
        val wert = bytes / 1_000_000_000.0
        val nf = NumberFormat.getNumberInstance()
        nf.isGroupingUsed = false
        nf.minimumFractionDigits = if (wert >= 100) 0 else 1
        nf.maximumFractionDigits = if (wert >= 100) 0 else 1
        return nf.format(wert)
    }

    /** Größe eines Ordners: ab 0,1 GB in GB, darunter in MB ("1,2 GB", "640 MB"). */
    fun groesse(bytes: Long): String =
        if (bytes >= 100_000_000) "${gb(bytes)} GB"
        else "${maxOf(1L, Math.round(bytes / 1_000_000.0))} MB"

    /** "187 / 512 GB" */
    fun belegtText(b: Belegung): String = "${gb(b.belegt)} / ${gb(b.gesamt)} GB"

    /** "187 / 512 GB used" bzw. "… belegt" */
    fun belegtLang(ctx: Context, b: Belegung): String =
        ctx.getString(R.string.gb_belegt, gb(b.belegt), gb(b.gesamt))

    /** "325 GB free" bzw. "… frei" */
    fun freiText(ctx: Context, b: Belegung): String =
        ctx.getString(R.string.gb_frei, gb(b.frei))

    /** "37%" bzw. "37 %" */
    fun prozent(ctx: Context, b: Belegung): String =
        ctx.getString(R.string.prozent, b.prozent)
}

package io.github.reechaardoom.gigleft

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import kotlin.math.min

/** Ring-Anzeige mit Prozentzahl in der Mitte; animiert beim Aktualisieren. */
class RingView @JvmOverloads constructor(
    ctx: Context, attrs: AttributeSet? = null
) : View(ctx, attrs) {

    var farbe: Int = Color.WHITE
        set(wert) { field = wert; bogen.color = wert; invalidate() }

    var beschriftung: String = ""
        set(wert) { field = wert; invalidate() }

    private var anteil = 0f
    private var animator: ValueAnimator? = null

    private val spur = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = 0xFF262626.toInt()
    }
    private val bogen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val schrift = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val rechteck = RectF()

    /** Ziel-Anteil 0..1, wird weich animiert. */
    fun zeigeAnteil(ziel: Float) {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(anteil, ziel.coerceIn(0f, 1f)).apply {
            duration = 700
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                anteil = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val g = min(width, height).toFloat()
        val strich = g * 0.1f
        spur.strokeWidth = strich
        bogen.strokeWidth = strich

        val cx = width / 2f
        val cy = height / 2f
        val r = (g - strich) / 2f
        rechteck.set(cx - r, cy - r, cx + r, cy + r)

        canvas.drawCircle(cx, cy, r, spur)
        if (anteil > 0f) canvas.drawArc(rechteck, -90f, 360f * anteil, false, bogen)

        schrift.textSize = g * 0.22f
        val y = cy - (schrift.descent() + schrift.ascent()) / 2f
        canvas.drawText(beschriftung, cx, y, schrift)
    }
}

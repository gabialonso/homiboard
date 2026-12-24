// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.glass

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.SweepGradient
import helium314.keyboard.design.Tokens
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Soft light caught by the edge of a piece of glass, fading towards the inside over [width].
 * How bright it is depends on where the edge is facing: [alphas] are evenly spaced directions, clockwise from the top.
 * Their number must be a multiple of 4.
 * [clear] takes away what is below instead of adding light, so the edge shows more of the blurred app and lights up in its colors.
 */
class GlassRim(
    val radius: Float, private val width: Float, private val alphas: FloatArray, private val clear: GlassRim? = null
) {
    private val paint = Paint().apply { color = Color.WHITE }
    private val clearPaint = Paint().apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT) }
    private val bitmaps = HashMap<Pair<Int, Int>, Bitmap>() // a keyboard has only a few key sizes

    fun draw(canvas: Canvas, width: Int, height: Int) {
        if (width <= 0 || height <= 0) return
        clear?.draw(canvas, width, height, clearPaint)
        draw(canvas, width, height, paint)
    }

    private fun draw(canvas: Canvas, width: Int, height: Int, paint: Paint) =
        canvas.drawBitmap(bitmaps.getOrPut(width to height) { createBitmap(width, height) }, 0f, 0f, paint)

    fun radiusFor(width: Int, height: Int) = min(radius, min(width, height) / 2f)

    /** Many rings are slow to draw, so do it only once. */
    private fun createBitmap(w: Int, h: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ALPHA_8)
        val canvas = Canvas(bitmap)
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f
            shader = createShader(w.toFloat(), h.toFloat())
        }
        var inset = 0.5f
        while (inset < width) {
            ring.alpha = (brightness((inset - 0.5f) / width) * 255).toInt()
            val r = (radiusFor(w, h) - inset).coerceAtLeast(0f)
            canvas.drawRoundRect(inset, inset, w - inset, h - inset, r, r, ring)
            inset++
        }
        return bitmap
    }

    /** a thin bright line at the edge, then fading fast */
    private fun brightness(position: Float) = (1 - position) * (1 - position)

    /** A sweep gradient goes by position, so place the colors where the outline has the matching direction. */
    private fun createShader(width: Float, height: Float): SweepGradient {
        val r = radiusFor(width.toInt(), height.toInt())
        val perCorner = alphas.size / 4
        val stops = ArrayList<Pair<Float, Int>>()
        for (corner in 0..3) for (i in 0..perCorner) {
            val index = corner * perCorner + i
            val direction = 2 * PI * index / alphas.size
            val x = (if (corner < 2) width / 2 - r else r - width / 2) + r * sin(direction)
            val y = (if (corner == 1 || corner == 2) height / 2 - r else r - height / 2) - r * cos(direction)
            val position = (atan2(y, x) / (2 * PI) + 1) % 1
            stops.add(position.toFloat() to Color.argb((alphas[index % alphas.size] * 255).toInt(), 255, 255, 255))
        }
        stops.sortBy { it.first }
        // the gradient starts in the middle of the right side
        val right = Color.argb((alphas[perCorner] * 255).toInt(), 255, 255, 255)
        val positions = floatArrayOf(0f) + stops.map { it.first } + 1f
        val colors = intArrayOf(right) + stops.map { it.second } + right
        return SweepGradient(width / 2, height / 2, colors, positions)
    }

    companion object {
        /** [onBlur] is only for glass with nothing but the blurred app behind it */
        fun create(radius: Float, density: Float, isNight: Boolean, onBlur: Boolean = false): GlassRim {
            val width = Tokens.EFFECT_GLASS_RIM_WIDTH_DP * density
            val clear = if (isNight && onBlur) GlassRim(radius, width, Tokens.EFFECT_GLASS_RIM_CLEAR_ALPHA) else null
            return GlassRim(radius, width, if (isNight) Tokens.EFFECT_GLASS_RIM_ALPHA_DARK else Tokens.EFFECT_GLASS_RIM_ALPHA_LIGHT, clear)
        }
    }
}

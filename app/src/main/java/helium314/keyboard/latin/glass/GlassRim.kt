// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.glass

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.SweepGradient
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * The light caught by the edge of a piece of glass. How bright it is depends on where the edge is facing:
 * [alphas] are evenly spaced directions, clockwise from the top. Their number must be a multiple of 4.
 */
class GlassRim(val radius: Float, strokeWidth: Float, private val alphas: FloatArray) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        this.strokeWidth = strokeWidth
    }
    private val shaders = HashMap<Pair<Int, Int>, SweepGradient>() // a keyboard has only a few key sizes

    fun draw(canvas: Canvas, width: Int, height: Int) {
        paint.shader = shaders.getOrPut(width to height) { createShader(width.toFloat(), height.toFloat()) }
        val inset = paint.strokeWidth / 2
        val r = radiusFor(width, height) - inset
        canvas.drawRoundRect(inset, inset, width - inset, height - inset, r, r, paint)
    }

    fun radiusFor(width: Int, height: Int) = min(radius, min(width, height) / 2f)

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
}

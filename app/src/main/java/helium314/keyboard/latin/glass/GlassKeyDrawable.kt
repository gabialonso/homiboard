// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.glass

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.LinearGradient
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import androidx.core.graphics.ColorUtils

/** Background of a key made of glass: a bit lighter at the bottom, with a lit edge. Nothing is drawn if [top] is transparent. */
class GlassKeyDrawable(
    private val top: Int, private val bottom: Int, private val pressedOverlay: Int,
    private val normalRim: GlassRim, private val roundRim: GlassRim, private val grain: Paint? = null
) : Drawable() {
    /** whether the ends are half circles */
    var isRound = false
    /** space for the content of the view this is the background of */
    var padding = 0

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shaders = HashMap<Pair<Int, Boolean>, Shader>()

    override fun draw(canvas: Canvas) {
        val pressed = android.R.attr.state_pressed in state
        val visible = Color.alpha(top) != 0
        if (!visible && !pressed || android.R.attr.state_empty in state) return
        val width = bounds.width()
        val height = bounds.height()
        if (width <= 0 || height <= 0) return
        paint.shader = shaders.getOrPut(height to pressed) {
            val overlay = if (pressed) pressedOverlay else Color.TRANSPARENT
            LinearGradient(0f, 0f, 0f, height.toFloat(), ColorUtils.compositeColors(overlay, top),
                ColorUtils.compositeColors(overlay, bottom), Shader.TileMode.CLAMP)
        }
        val rim = if (isRound) roundRim else normalRim
        val radius = rim.radiusFor(width, height)
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, paint)
        grain?.let { canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, it) }
        if (visible) rim.draw(canvas, width, height)
        canvas.translate(-bounds.left.toFloat(), -bounds.top.toFloat())
    }

    override fun getPadding(rect: Rect): Boolean {
        rect.set(padding, padding, padding, padding)
        return padding != 0
    }

    override fun getOutline(outline: Outline) =
        outline.setRoundRect(bounds, normalRim.radiusFor(bounds.width(), bounds.height()))

    override fun isStateful() = true

    override fun onStateChange(state: IntArray): Boolean {
        invalidateSelf()
        return true
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.keyboard

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.Drawable
import helium314.keyboard.design.Tokens
import helium314.keyboard.latin.common.GlassColors
import helium314.keyboard.latin.settings.Settings
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Light around a pressed key, which spreads to the keys next to it and fades after release.
 * Only the keys are lit, not the space between them.
 * Drawn in the overlay of [view], so the keys are not drawn again while it moves.
 */
class KeyLight(private val view: KeyboardView) {
    private val lights = HashMap<Key, Light>()
    private val duration = view.resources.getInteger(android.R.integer.config_shortAnimTime).toLong()

    fun press(key: Key) {
        // without animations the key is still highlighted, as part of drawing it
        if (!ValueAnimator.areAnimatorsEnabled()) return
        val colors = Settings.getValues().mColors as? GlassColors ?: return
        lights.remove(key)?.let { view.overlay.remove(it) }
        val centerX = view.paddingLeft + key.drawX + key.drawWidth / 2f
        val top = view.paddingTop + key.y
        val reach = key.drawWidth * (0.5f + Tokens.EFFECT_GLASS_PRESS_SPREAD)
        val light = Light(if (colors.isNight) Tokens.COLOR_PRESSED_DARK else Tokens.COLOR_PRESSED_LIGHT,
            keyShapes(centerX - reach, centerX + reach, key.y))
        lights[key] = light
        view.overlay.add(light)
        ValueAnimator.ofFloat(0f, 1f).setDuration(duration).apply {
            addUpdateListener {
                val halfWidth = key.drawWidth * (0.5f + Tokens.EFFECT_GLASS_PRESS_SPREAD * it.animatedValue as Float)
                light.setBounds((centerX - halfWidth).roundToInt(), top, (centerX + halfWidth).roundToInt(), top + key.height)
                light.invalidateSelf()
            }
            start()
        }
    }

    fun release(key: Key) {
        val light = lights.remove(key) ?: return
        ValueAnimator.ofInt(255, 0).setDuration(duration).apply {
            addUpdateListener { light.alpha = it.animatedValue as Int }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) = view.overlay.remove(light)
            })
            start()
        }
    }

    /** the keys of the row at [y] which are between [left] and [right] */
    private fun keyShapes(left: Float, right: Float, y: Int) = Path().apply {
        val corner = Tokens.SHAPE_RADIUS_KEY_DP * view.resources.displayMetrics.density
        for (key in view.keyboard?.sortedKeys.orEmpty()) {
            val x = (view.paddingLeft + key.drawX).toFloat()
            if (key.isSpacer || key.y != y || x > right || x + key.drawWidth < left) continue
            val top = (view.paddingTop + key.y).toFloat()
            val half = min(key.drawWidth, key.height) / 2f
            val radius = if (view.isRoundKey(key)) half else min(corner, half)
            addRoundRect(x, top, x + key.drawWidth, top + key.height, radius, radius, Path.Direction.CW)
        }
    }

    /** for when the keys are replaced, so they will not be released */
    fun releaseAll() = lights.keys.toList().forEach { release(it) }

    private class Light(color: Int, private val keys: Path) : Drawable() {
        // a circle of radius 1, stretched to the bounds
        private val circle = RadialGradient(0f, 0f, 1f, color, color and Color.WHITE.ushr(8), Shader.TileMode.CLAMP)
        private val stretch = Matrix()
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = circle }

        override fun onBoundsChange(bounds: Rect) {
            stretch.setScale(bounds.width() / 2f, bounds.height() / 2f)
            stretch.postTranslate(bounds.exactCenterX(), bounds.exactCenterY())
            circle.setLocalMatrix(stretch)
        }

        override fun draw(canvas: Canvas) = canvas.drawPath(keys, paint)

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
            invalidateSelf()
        }

        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }
}

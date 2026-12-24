// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.keyboard

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.view.View
import helium314.keyboard.design.Tokens
import helium314.keyboard.latin.common.GlassColors
import helium314.keyboard.latin.settings.Settings
import kotlin.math.roundToInt

/**
 * Light around a pressed key, which spreads to the keys next to it and fades after release.
 * Drawn in the overlay of [view], so the keys are not drawn again while it moves.
 */
class KeyLight(private val view: View) {
    private val lights = HashMap<Key, Light>()
    private val duration = view.resources.getInteger(android.R.integer.config_shortAnimTime).toLong()

    fun press(key: Key) {
        // without animations the key is still highlighted, as part of drawing it
        if (!ValueAnimator.areAnimatorsEnabled()) return
        val colors = Settings.getValues().mColors as? GlassColors ?: return
        lights.remove(key)?.let { view.overlay.remove(it) }
        val light = Light(if (colors.isNight) Tokens.COLOR_PRESSED_DARK else Tokens.COLOR_PRESSED_LIGHT)
        lights[key] = light
        view.overlay.add(light)
        val centerX = view.paddingLeft + key.drawX + key.drawWidth / 2f
        val top = view.paddingTop + key.y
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

    /** for when the keys are replaced, so they will not be released */
    fun releaseAll() = lights.keys.toList().forEach { release(it) }

    private class Light(color: Int) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(0f, 0f, 1f, color, color and Color.WHITE.ushr(8), Shader.TileMode.CLAMP)
        }

        // a circle of radius 1, stretched to the bounds
        override fun draw(canvas: Canvas) {
            val save = canvas.save()
            canvas.translate(bounds.exactCenterX(), bounds.exactCenterY())
            canvas.scale(bounds.width() / 2f, bounds.height() / 2f)
            canvas.drawCircle(0f, 0f, 1f, paint)
            canvas.restoreToCount(save)
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
            invalidateSelf()
        }

        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }
}

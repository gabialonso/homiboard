// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.glass

import android.app.Dialog
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.WindowManager.LayoutParams

/**
 * Blurs the app behind the keyboard, using public API only. Android blurs whole windows, and the keyboard window covers
 * the screen, so this is a separate window right behind it. It moves and hides together with the keyboard window.
 */
class BlurWindow(private val panel: View, radius: Float, blurRadius: Int) {
    private val dialog = Dialog(panel.context)
    private val window = dialog.window!!
    private val bounds = Rect()

    init {
        dialog.setContentView(View(panel.context)) // creates the decor view, which is necessary for setting the blur
        window.setType(LayoutParams.TYPE_APPLICATION_MEDIA) // the only public type placed behind its parent
        window.setFlags(FLAGS, FLAGS or LayoutParams.FLAG_DIM_BEHIND)
        window.setGravity(Gravity.TOP or Gravity.START)
        window.setWindowAnimations(0)
        // blur follows the outline of the background, and supports only a single radius for all corners
        window.setBackgroundDrawable(GradientDrawable().apply { cornerRadius = radius })
        window.setBackgroundBlurRadius(blurRadius)
        window.attributes = window.attributes.apply {
            token = panel.windowToken
            fitInsetsTypes = 0
            layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
    }

    /** Moves the blur to where the panel is, extended by [extraHeight] at the bottom. */
    fun update(extraHeight: Int) {
        if (panel.width == 0 || panel.height == 0) return
        val position = IntArray(2).also { panel.getLocationInWindow(it) }
        val height = panel.height + extraHeight
        val newBounds = Rect(position[0], position[1], position[0] + panel.width, position[1] + height)
        if (newBounds != bounds) {
            bounds.set(newBounds)
            window.attributes = window.attributes.apply {
                x = bounds.left
                y = bounds.top
                width = bounds.width()
                this.height = bounds.height()
            }
        }
        if (!dialog.isShowing) dialog.show()
    }

    fun dismiss() = dialog.dismiss()

    companion object {
        private const val FLAGS = LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCHABLE or
            LayoutParams.FLAG_LAYOUT_NO_LIMITS or LayoutParams.FLAG_LAYOUT_IN_SCREEN

        fun isAvailable(view: View) =
            view.context.getSystemService(WindowManager::class.java).isCrossWindowBlurEnabled
    }
}

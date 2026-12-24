// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.glass

import android.content.Context
import android.graphics.Outline
import android.graphics.drawable.GradientDrawable
import android.os.PowerManager
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowInsets
import helium314.keyboard.latin.common.GlassColors
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.Log

/**
 * The sheet behind the keyboard when using the glass theme. It is separate from the views showing keys, so that
 * drawing a pressed key does not involve the glass.
 */
class GlassPanelView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    enum class Level { GLASS, BLUR, SOLID }

    private val density = resources.displayMetrics.density
    private val radius = CORNER_RADIUS_DP * density
    private val shape = GradientDrawable().apply {
        cornerRadii = floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
    }
    private var level: Level? = null
    private var appliedNight = false
    private var appliedSaving = false

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        background = shape
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            // only the top corners are rounded, so move the bottom ones out of the view
            override fun getOutline(view: View, outline: Outline) =
                outline.setRoundRect(0, 0, view.width, view.height + radius.toInt(), radius)
        }
    }

    /** Selects the best available material. Cheap if nothing changed, so it can be called whenever the window is shown. */
    fun refresh() {
        val colors = Settings.getValues()?.mColors as? GlassColors
        if (colors == null) {
            if (level != null) HyperGlass.clear(this)
            level = null
            visibility = GONE
            return
        }
        visibility = VISIBLE
        if (!isAttachedToWindow) return
        val saving = context.getSystemService(PowerManager::class.java).isPowerSaveMode
        if (level != null && appliedNight == colors.isNight && appliedSaving == saving) return

        if (level != null) HyperGlass.clear(this)
        val newLevel = when {
            saving -> Level.SOLID
            HyperGlass.applyGlass(this, colors.isNight) -> Level.GLASS
            HyperGlass.applyBlur(this, (BLUR_RADIUS_DP * density).toInt()) -> Level.BLUR
            else -> Level.SOLID
        }
        // the glass is drawn in the shape of the background, so it must stay even if it's transparent
        shape.setColor(colors.panelColor)
        shape.alpha = when (newLevel) {
            Level.GLASS -> 0
            Level.BLUR -> BLUR_TINT_ALPHA
            Level.SOLID -> 255
        }
        level = newLevel
        appliedNight = colors.isNight
        appliedSaving = saving
        Log.i(TAG, "using $newLevel, night: $appliedNight, power saving: $saving")
    }

    /** Places the panel behind [keyboard], extended below the navigation bar unless the keyboard is floating. */
    fun layoutBehind(keyboard: View) {
        val navigationBar = if (Settings.getValues().mIsFloatingKeyboard) 0
            else rootWindowInsets?.getInsets(WindowInsets.Type.navigationBars())?.bottom ?: 0
        layout(keyboard.left, keyboard.top, keyboard.right, keyboard.bottom + navigationBar)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // the part behind the navigation bar is outside our parents
        var ancestor = parent
        while (ancestor is ViewGroup) {
            ancestor.clipChildren = false
            ancestor.clipToPadding = false
            ancestor = ancestor.parent
        }
        post { refresh() }
    }

    override fun onDetachedFromWindow() {
        if (level != null) HyperGlass.clear(this)
        level = null
        super.onDetachedFromWindow()
    }

    companion object {
        private const val TAG = "GlassPanelView"
        private const val CORNER_RADIUS_DP = 28f
        private const val BLUR_RADIUS_DP = 40f
        private const val BLUR_TINT_ALPHA = 0xB0
    }
}

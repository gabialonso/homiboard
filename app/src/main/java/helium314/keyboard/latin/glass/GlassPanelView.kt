// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.glass

import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.view.WindowInsets
import helium314.keyboard.design.Tokens
import helium314.keyboard.latin.common.GlassColors
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.Log
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * The sheet behind the keyboard when using the glass theme: tint and a lit edge
 * on top of the system blur (see [BlurWindow]).
 * It is separate from the views showing keys, so it is not drawn again when a key is pressed.
 */
class GlassPanelView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    private val density = resources.displayMetrics.density
    private val radius = Tokens.SHAPE_RADIUS_PANEL_DP * density
    private val sheet = GradientDrawable()
    private var rim: GlassRim? = null
    private var blurWindow: BlurWindow? = null
    private var image: Drawable? = null
    private var tint = 0
    private var applied: Triple<Boolean, Boolean, Drawable?>? = null // night, blur, image

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        background = sheet
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) =
                outline.setRoundRect(0, 0, view.width, view.height + hiddenHeight(), radius)
        }
    }

    /** Updates the material. Cheap if nothing changed, so it can be called whenever the window is shown. */
    fun refresh() {
        val colors = Settings.getValues()?.mColors as? GlassColors
        if (colors == null) {
            clear()
            visibility = GONE
            return
        }
        visibility = VISIBLE
        if (!isAttachedToWindow) return
        // the system disables blur for saving power, on user request, and when the device is too hot
        val blur = colors.backgroundImage == null && BlurWindow.isAvailable(this)
        val material = Triple(colors.isNight, blur, colors.backgroundImage)
        if (applied == material) return

        clear()
        applied = material
        setMaterial(colors, blur)
        if (blur) updateBlurWindow { BlurWindow(this, radius, (Tokens.EFFECT_BLUR_RADIUS_DP * density).toInt()) }
        Log.i(TAG, "night: ${colors.isNight}, blur: ${blurWindow != null}")
    }

    private fun setMaterial(colors: GlassColors, blur: Boolean) {
        sheet.setColor(if (blur) colors.panelTint else colors.panelColor)
        image = colors.backgroundImage
        tint = colors.panelTint
        rim = colors.createRim(radius, density)
        invalidate()
    }

    /** Places the panel behind [keyboard], extended below the navigation bar unless the keyboard is floating. */
    fun layoutBehind(keyboard: View) {
        val navigationBar = if (isFloating()) 0
            else rootWindowInsets?.getInsets(WindowInsets.Type.navigationBars())?.bottom ?: 0
        layout(keyboard.left, keyboard.top, keyboard.right, keyboard.bottom + navigationBar)
        if (blurWindow != null) post { updateBlurWindow() } // our parents are not positioned yet
    }

    override fun onDraw(canvas: Canvas) {
        image?.let {
            // fill the panel without distorting the image
            val scale = max(width.toFloat() / it.intrinsicWidth, height.toFloat() / it.intrinsicHeight)
            val imageWidth = (it.intrinsicWidth * scale).roundToInt()
            val imageHeight = (it.intrinsicHeight * scale).roundToInt()
            val left = (width - imageWidth) / 2
            val top = (height - imageHeight) / 2
            it.setBounds(left, top, left + imageWidth, top + imageHeight)
            it.draw(canvas)
            canvas.drawColor(tint) // keeps the keys readable
        }
        rim?.draw(canvas, width, height + hiddenHeight())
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
        clear()
        super.onDetachedFromWindow()
    }

    // The bottom corners are only visible when floating. Otherwise they are moved out of the view.
    private fun hiddenHeight() = if (isFloating()) 0 else radius.toInt()

    private fun isFloating() = Settings.getValues()?.mIsFloatingKeyboard == true

    /** The blur is only decoration, so if the system refuses it we use an opaque panel instead of crashing. */
    private fun updateBlurWindow(getWindow: () -> BlurWindow? = { blurWindow }) {
        try {
            blurWindow = getWindow()
            blurWindow?.update(hiddenHeight())
        } catch (e: RuntimeException) {
            Log.w(TAG, "blur failed, using an opaque panel", e)
            blurWindow?.dismiss()
            blurWindow = null
            (Settings.getValues()?.mColors as? GlassColors)?.let { setMaterial(it, false) }
        }
    }

    private fun clear() {
        blurWindow?.dismiss()
        blurWindow = null
        applied = null
    }

    companion object {
        private const val TAG = "GlassPanelView"
    }
}

// SPDX-License-Identifier: GPL-3.0-only

package helium314.keyboard.latin.common

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.PorterDuff
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import androidx.annotation.ColorInt
import androidx.core.graphics.BlendModeColorFilterCompat
import androidx.core.graphics.BlendModeCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.DrawableCompat
import helium314.keyboard.design.Tokens
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.ColorType.*
import helium314.keyboard.latin.glass.GlassGrain
import helium314.keyboard.latin.glass.GlassKeyDrawable
import helium314.keyboard.latin.glass.GlassRim
import helium314.keyboard.latin.utils.brightenOrDarken
import java.util.EnumMap
import kotlin.math.max

interface Colors {
    /** get the colorInt */
    @ColorInt fun get(color: ColorType): Int

    /** apply a color to the [drawable], may be through color filter or tint (with or without state list) */
    fun setColor(drawable: Drawable, color: ColorType)

    /** set a foreground color to the [view] */
    fun setColor(view: ImageView, color: ColorType)

    /** set a background to the [view], may replace or adjust existing background */
    fun setBackground(view: View, color: ColorType)

    /** returns a drawable for the background of keys */
    fun createKeyBackground(color: ColorType): Drawable
}

/** Colors everything as in [colorMap], without any glass. */
private class PlainColors(private val colorMap: Map<ColorType, Int>) {
    private val stateListMap = EnumMap<ColorType, ColorStateList>(ColorType::class.java)
    private val colorFilters = EnumMap<ColorType, ColorFilter>(ColorType::class.java)

    fun get(color: ColorType): Int = colorMap.getValue(color)

    fun setColor(drawable: Drawable, color: ColorType) {
        val colorStateList = stateListMap.getOrPut(color) { pressedStateList(brightenOrDarken(get(color), true), get(color)) }
        DrawableCompat.setTintMode(drawable, PorterDuff.Mode.MULTIPLY)
        DrawableCompat.setTintList(drawable, colorStateList)
    }

    fun setColor(view: ImageView, color: ColorType) {
        if (color == TOOL_BAR_KEY) setColor(view.drawable, color)
        else view.colorFilter = colorFilters.getOrPut(color) { colorFilter(get(color)) }
    }

    fun setBackground(view: View, color: ColorType) {
        if (view.background == null)
            view.setBackgroundColor(Color.WHITE) // set white to make the color filters work
        // the button has no separate background color
        setColor(view.background, if (color == ONE_HANDED_MODE_BUTTON) MAIN_BACKGROUND else color)
    }
}

private fun colorFilter(color: Int, mode: BlendModeCompat = BlendModeCompat.MODULATE): ColorFilter {
    // using !! for the color filter because null is only returned for unsupported blend modes, which are not used
    return BlendModeColorFilterCompat.createBlendModeColorFilterCompat(color, mode)!!
}

private fun pressedStateList(pressed: Int, normal: Int): ColorStateList {
    val states = arrayOf(intArrayOf(android.R.attr.state_pressed), intArrayOf(-android.R.attr.state_pressed))
    return ColorStateList(states, intArrayOf(pressed, normal))
}

/** Translucent keys for use on top of [helium314.keyboard.latin.glass.GlassPanelView], which provides the background */
class GlassColors private constructor(
    private val base: PlainColors, private val density: Float, val isNight: Boolean
) : Colors {
    /** opaque color of the panel, for when the glass is not available */
    val panelColor = getPanelColor(isNight)

    /** color of the panel on top of the blurred app, must be dense enough for reading keys on any app */
    val panelTint = withAlpha(panelColor,
        if (isNight) Tokens.EFFECT_GLASS_PANEL_ALPHA_DARK else Tokens.EFFECT_GLASS_PANEL_ALPHA_LIGHT)

    /** light caught by the edge of the panel and the keys */
    fun createRim(radius: Float, density: Float, onBlur: Boolean = false) = GlassRim.create(radius, density, isNight, onBlur)

    override fun get(color: ColorType) = base.get(color)

    override fun setColor(view: ImageView, color: ColorType) = base.setColor(view, color)

    override fun setColor(drawable: Drawable, color: ColorType) {
        when (color) {
            // the panel or the glass is visible instead
            MAIN_BACKGROUND, STRIP_BACKGROUND -> {
                DrawableCompat.setTintMode(drawable, PorterDuff.Mode.MULTIPLY)
                val pressed = if (color == STRIP_BACKGROUND) pressedOverlay(isNight) else Color.TRANSPARENT
                DrawableCompat.setTintList(drawable, pressedStateList(pressed, Color.TRANSPARENT))
            }
            else -> base.setColor(drawable, color)
        }
    }

    override fun setBackground(view: View, color: ColorType) {
        when (color) {
            MAIN_BACKGROUND, STRIP_BACKGROUND -> Unit
            POPUP_KEYS_BACKGROUND, MORE_SUGGESTIONS_BACKGROUND -> {
                val gap = Tokens.SPACE_KEY_GAP_DP * density
                view.elevation = Tokens.EFFECT_ELEVATION_POPUP_DP * density
                if (view.background !is GlassKeyDrawable)
                    view.background = createPopup(color, Tokens.SHAPE_RADIUS_KEY_DP * density + gap).apply { padding = gap.toInt() }
                return
            }
            KEY_PREVIEW_BACKGROUND -> {
                view.elevation = Tokens.EFFECT_ELEVATION_POPUP_DP * density
                // the view also covers the key, but the key should stay visible
                if (view.background !is LayerDrawable)
                    view.background = LayerDrawable(arrayOf(createPopup(color, Tokens.SHAPE_RADIUS_KEY_DP * density))).apply {
                        val left = view.paddingLeft
                        val top = view.paddingTop
                        val bottom = view.paddingBottom
                        setPadding(left, top, left, bottom)
                        setLayerInsetBottom(0, max(0, bottom - top))
                    }
                return
            }
            else -> return base.setBackground(view, color)
        }
        if (view.background == null)
            view.setBackgroundColor(Color.WHITE)
        setColor(view.background, color)
    }

    fun createGrain() = GlassGrain.paint(if (isNight) Tokens.EFFECT_GLASS_GRAIN_ALPHA_DARK else Tokens.EFFECT_GLASS_GRAIN_ALPHA_LIGHT)

    /** The popup of a suggested word is above the keyboard, so it can be the same glass as the panel if there is a [blur] behind it. */
    fun createWordPopupBackground(blur: Boolean): Drawable {
        val color = if (blur) panelTint else panelColor
        val rim = createRim(Tokens.SHAPE_RADIUS_PANEL_DP * density, density, blur)
        return GlassKeyDrawable(color, color, Color.TRANSPARENT, rim, rim, if (blur) createGrain() else null)
            .apply { padding = (Tokens.SPACE_KEY_GAP_DP * density).toInt() }
    }

    /** A pill for the short messages shown on top of the keyboard. */
    fun createMessageBackground(): Drawable = createPopup(POPUP_KEYS_BACKGROUND, Float.MAX_VALUE)

    /** Dense glass, because it is on top of keys. */
    private fun createPopup(color: ColorType, radius: Float): GlassKeyDrawable {
        val rim = createRim(radius, density)
        return GlassKeyDrawable(get(color), get(color), Color.TRANSPARENT, rim, rim)
    }

    /**
     * What is behind a button or word of the strip: nothing, and while pressed the same round highlight as in popups.
     * With [fillWidth] it is a pill over the whole width, otherwise a circle.
     */
    fun createButtonBackground(fillWidth: Boolean = false): Drawable = createStripShape(fillWidth, Color.TRANSPARENT)

    /** Behind a suggested word. While activated, which means space inserts it, there is a pill made like a key. */
    fun createWordBackground(): Drawable = StateListDrawable().apply {
        addState(intArrayOf(android.R.attr.state_activated), createStripShape(true, get(KEY_BACKGROUND)))
        addState(intArrayOf(), createButtonBackground(true))
    }

    private fun createStripShape(fillWidth: Boolean, color: Int): Drawable {
        val rim = createRim(Float.MAX_VALUE, density)
        val size = (Tokens.SIZE_STRIP_PRESS_DP * density).toInt()
        val top = if (Color.alpha(color) == 0) color else withAlpha(color,
            if (isNight) Tokens.EFFECT_GLASS_KEY_ALPHA_TOP_DARK else Tokens.EFFECT_GLASS_KEY_ALPHA_TOP_LIGHT)
        val shape = GlassKeyDrawable(top, color, pressedOverlay(isNight), rim, rim)
        return LayerDrawable(arrayOf(shape)).apply {
            setLayerHeight(0, size)
            if (!fillWidth) setLayerWidth(0, size)
            setLayerGravity(0, if (fillWidth) Gravity.CENTER_VERTICAL or Gravity.FILL_HORIZONTAL else Gravity.CENTER)
        }
    }

    override fun createKeyBackground(color: ColorType): Drawable {
        // letters in the popup of a key are only visible when selected, words of the strip are pills like keys
        val isInPopup = color == POPUP_KEYS_BACKGROUND
        val bottom = if (isInPopup) Color.TRANSPARENT else get(color)
        // the action key has a solid color, the others let the panel through
        val top = if (color == ACTION_KEY_BACKGROUND || color == ACTION_KEY_POPUP_KEYS_BACKGROUND || Color.alpha(bottom) == 0) bottom
            else withAlpha(bottom, if (isNight) Tokens.EFFECT_GLASS_KEY_ALPHA_TOP_DARK else Tokens.EFFECT_GLASS_KEY_ALPHA_TOP_LIGHT)
        // light glass has bright edges, but around a solid color they would be an outline
        val darkRim = isNight || Color.alpha(top) == 255
        return GlassKeyDrawable(top, bottom, pressedOverlay(isNight),
            GlassRim.create(Tokens.SHAPE_RADIUS_KEY_DP * density, density, darkRim), GlassRim.create(Float.MAX_VALUE, density, darkRim))
    }

    companion object {
        fun create(context: Context, isNight: Boolean): GlassColors {
            val accent = if (isNight) Tokens.COLOR_ACCENT_DARK else Tokens.COLOR_ACCENT_LIGHT
            val text = if (isNight) Tokens.COLOR_TEXT_DARK else Tokens.COLOR_TEXT_LIGHT
            val hint = withAlpha(text, Tokens.COLOR_HINT_ALPHA)
            val key = withAlpha(Color.WHITE,
                if (isNight) Tokens.EFFECT_GLASS_KEY_ALPHA_BOTTOM_DARK else Tokens.EFFECT_GLASS_KEY_ALPHA_BOTTOM_LIGHT)
            // these are shown in separate windows or on top of keys, so there is no glass behind them
            val popup = if (isNight) Tokens.COLOR_CARD_DARK else Tokens.COLOR_CARD_LIGHT
            val colors = EnumMap<ColorType, Int>(ColorType::class.java)
            ColorType.entries.forEach {
                colors[it] = when (it) {
                    KEY_BACKGROUND, FUNCTIONAL_KEY_BACKGROUND, SPACE_BAR_BACKGROUND, CLIPBOARD_SUGGESTION_BACKGROUND, EMOJI_SEARCH_BACKGROUND,
                        MORE_SUGGESTIONS_WORD_BACKGROUND -> key
                    TOOL_BAR_EXPAND_KEY_BACKGROUND -> Color.TRANSPARENT
                    ACTION_KEY_BACKGROUND, ACTION_KEY_POPUP_KEYS_BACKGROUND, GESTURE_TRAIL, EMOJI_CATEGORY_SELECTED,
                        CLIPBOARD_PIN, TOOL_BAR_KEY_ENABLED_BACKGROUND -> accent
                    ACTION_KEY_ICON -> Color.WHITE
                    KEY_PREVIEW_BACKGROUND, POPUP_KEYS_BACKGROUND, GESTURE_PREVIEW, AUTOFILL_BACKGROUND_CHIP -> popup
                    // like a small keyboard, so the words in it look like keys
                    MORE_SUGGESTIONS_BACKGROUND -> getPanelColor(isNight)
                    KEY_HINT_TEXT, SPACE_BAR_TEXT -> hint
                    // transparent, but the brightness decides about the color of the navigation bar icons
                    NAVIGATION_BAR, MAIN_BACKGROUND, STRIP_BACKGROUND, ONE_HANDED_MODE_BUTTON ->
                        ColorUtils.setAlphaComponent(getPanelColor(isNight), 0)
                    else -> text
                }
            }
            return GlassColors(PlainColors(colors), context.resources.displayMetrics.density, isNight)
        }

        private fun getPanelColor(isNight: Boolean) = if (isNight) Tokens.COLOR_PANEL_DARK else Tokens.COLOR_PANEL_LIGHT

        private fun pressedOverlay(isNight: Boolean) = if (isNight) Tokens.COLOR_PRESSED_DARK else Tokens.COLOR_PRESSED_LIGHT

        private fun withAlpha(color: Int, alpha: Float) = ColorUtils.setAlphaComponent(color, (alpha * 255).toInt())
    }
}

enum class ColorType {
    ACTION_KEY_ICON,
    ACTION_KEY_BACKGROUND,
    ACTION_KEY_POPUP_KEYS_BACKGROUND,
    AUTOFILL_BACKGROUND_CHIP,
    CLIPBOARD_PIN,
    EMOJI_CATEGORY,
    EMOJI_CATEGORY_SELECTED,
    EMOJI_KEY_TEXT,
    EMOJI_SEARCH_TEXT,
    EMOJI_SEARCH_BACKGROUND,
    FUNCTIONAL_KEY_TEXT,
    FUNCTIONAL_KEY_BACKGROUND,
    GESTURE_TRAIL,
    GESTURE_PREVIEW,
    KEY_BACKGROUND,
    KEY_ICON,
    KEY_TEXT,
    KEY_HINT_TEXT,
    KEY_PREVIEW_BACKGROUND,
    KEY_PREVIEW_TEXT,
    MORE_SUGGESTIONS_BACKGROUND,
    MORE_SUGGESTIONS_WORD_BACKGROUND,
    POPUP_KEYS_BACKGROUND,
    POPUP_KEY_TEXT,
    POPUP_KEY_ICON,
    NAVIGATION_BAR,
    SHIFT_KEY_ICON,
    SPACE_BAR_BACKGROUND,
    SPACE_BAR_TEXT,
    ONE_HANDED_MODE_BUTTON,
    REMOVE_SUGGESTION_ICON,
    STRIP_BACKGROUND,
    CLIPBOARD_SUGGESTION_BACKGROUND,
    CLIPBOARD_SUGGESTION_ICON,
    SUGGESTED_WORD,
    TOOL_BAR_EXPAND_KEY,
    TOOL_BAR_EXPAND_KEY_BACKGROUND,
    TOOL_BAR_KEY,
    TOOL_BAR_KEY_ENABLED_BACKGROUND,
    MAIN_BACKGROUND,
}

// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import android.animation.ValueAnimator
import android.graphics.drawable.ColorDrawable
import android.widget.EditText
import android.graphics.Outline
import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.WindowManager
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.TextView
import androidx.core.content.edit
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import helium314.keyboard.accessibility.KeyCodeDescriptionMapper
import helium314.keyboard.design.Tokens
import helium314.keyboard.keyboard.Key
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.latin.InputStyle
import helium314.keyboard.latin.InputView
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.R
import helium314.keyboard.latin.suggestions.SuggestedWords
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.GlassColors
import helium314.keyboard.latin.glass.BlurWindow
import helium314.keyboard.latin.glass.GlassGrain
import helium314.keyboard.latin.glass.GlassKeyDrawable
import helium314.keyboard.latin.glass.GlassRim
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.setFloatingKeyboardEnabled
import helium314.keyboard.latin.suggestion
import helium314.keyboard.latin.suggestions.MoreSuggestions
import helium314.keyboard.latin.suggestions.MoreSuggestionsView
import helium314.keyboard.latin.suggestions.SuggestionStripView
import helium314.keyboard.latin.utils.ToolbarKey
import helium314.keyboard.latin.utils.prefs
import java.util.concurrent.TimeUnit
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowSystemProperties
import org.robolectric.util.ReflectionHelpers

/** There is no blur in most of these tests, so they are about the fallback, which must never leave keys without a background. */
@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ShadowInputMethodService::class])
@GraphicsMode(GraphicsMode.Mode.NATIVE) // for looking at pixels
class GlassThemeTest {
    init {
        // read once by the framework, without this it ignores blur
        ShadowSystemProperties.override("ro.surface_flinger.supports_background_blur", "1")
    }

    private val latinIME = Robolectric.setupService(LatinIME::class.java)

    // the preferences object is static, so changes would be visible in the next test
    @BeforeTest fun clearPrefs() = latinIME.prefs().edit { clear() }

    @Test fun panelIsOpaqueWithoutSystemGlass() {
        val panel = showKeyboard()
        assertOpaque(panel)
    }

    @Test fun floatingKeyboardHasPanel() {
        setFloatingKeyboardEnabled(latinIME, true)
        val panel = showKeyboard()
        assertOpaque(panel)
    }

    // apps do not draw behind rounded corners of a docked keyboard, which leaves black wedges there
    @Test fun onlyTheFloatingPanelHasRoundedCorners() {
        val radius = { panel: View -> Outline().also { panel.outlineProvider.getOutline(panel, it) }.radius }
        assertEquals(0f, radius(showKeyboard()), "docked")
        setFloatingKeyboardEnabled(latinIME, true)
        assertTrue(radius(showKeyboard()) > 0f, "floating")
    }

    // the framework draws this field in landscape, with its own light background
    @Test fun fullScreenTextFieldUsesKeyboardColors() {
        showKeyboard()
        val colors = Settings.getValues().mColors as GlassColors
        val view = latinIME.onCreateExtractTextView()
        assertEquals(colors.panelColor, (view.background as ColorDrawable).color)
        val field = view.findViewById<EditText>(android.R.id.inputExtractEditText)
        assertEquals(colors.get(ColorType.KEY_TEXT), field.currentTextColor)
    }

    @Test fun themeModeOverridesSystem() {
        for ((mode, isNight) in listOf(KeyboardTheme.MODE_LIGHT to false, KeyboardTheme.MODE_DARK to true)) {
            latinIME.prefs().edit { putString(Settings.PREF_THEME_MODE, mode) }
            assertEquals(isNight, KeyboardTheme.getColorsForCurrentTheme(latinIME).isNight, mode)
        }
    }

    @Test fun toolbarKeysOnlyShowABackgroundWhilePressed() {
        val strip = showStrip()
        for (key in listOf(ToolbarKey.EMOJI, ToolbarKey.VOICE)) {
            val button = strip.findViewById<ViewGroup>(R.id.toolbar).findViewWithTag<ImageButton>(key)
            val draw = { state: IntArray ->
                val bitmap = Bitmap.createBitmap(160, 160, Bitmap.Config.ARGB_8888)
                button.background.apply { this.state = state; setBounds(0, 0, 160, 160) }.draw(Canvas(bitmap))
                bitmap
            }
            assertEquals(0, Color.alpha(draw(intArrayOf()).getPixel(80, 80)), "$key at rest")
            val pressed = draw(intArrayOf(android.R.attr.state_pressed))
            assertTrue(Color.alpha(pressed.getPixel(80, 80)) > 0, "$key pressed")
            assertEquals(0, Color.alpha(pressed.getPixel(2, 2)), "$key must be round")
        }
    }

    @Test fun onlyWordsWhileTyping() {
        latinIME.prefs().edit { putBoolean(Settings.PREF_ALWAYS_INCOGNITO_MODE, true) }
        val strip = laidOutStrip()
        val icons = listOf(R.id.suggestions_strip_toolbar_key, R.id.pinned_keys).map { strip.findViewById<View>(it) }
        val words = strip.findViewById<ViewGroup>(R.id.suggestions_strip)
        strip.setSuggestions(typing(willAutoCorrect = true), false)
        assertTrue(icons.none { it.isVisible }, "icons while typing")
        assertEquals(3, words.childCount, "only the words, without dividers")
        for (i in 0..2)
            assertTrue((words.getChildAt(i) as TextView).compoundDrawables.all { it == null }, "no hint under word $i")
        strip.setSuggestions(SuggestedWords.emptyInstance, false)
        assertTrue(icons.all { it.isVisible }, "icons back when nothing is typed")
        strip.setSuggestions(typing(willAutoCorrect = true), false)
        strip.setExternalSuggestionView(View(latinIME), false)
        assertTrue(icons.all { it.isVisible }, "icons next to the clipboard suggestion")
    }

    @Test fun onlyTheWordSpaceInsertsIsHighlighted() {
        val strip = laidOutStrip()
        val words = strip.findViewById<ViewGroup>(R.id.suggestions_strip)
        val word = { i: Int -> words.getChildAt(i) as TextView }
        val fill = { view: View ->
            val bitmap = Bitmap.createBitmap(300, 150, Bitmap.Config.ARGB_8888)
            view.background.apply { state = view.drawableState; setBounds(0, 0, 300, 150) }.draw(Canvas(bitmap))
            Color.alpha(bitmap.getPixel(150, 75))
        }
        strip.setSuggestions(typing(willAutoCorrect = true), false)
        assertTrue(fill(word(1)) > 0, "no capsule")
        assertEquals(listOf(0, 0), listOf(fill(word(0)), fill(word(2))))
        assertTrue(Color.alpha(word(0).currentTextColor) < Color.alpha(word(1).currentTextColor), "others are not dimmed")
        strip.setSuggestions(typing(willAutoCorrect = false), false)
        assertEquals(listOf(0, 0, 0), (0..2).map { fill(word(it)) })
        assertEquals(1, (0..2).map { word(it).currentTextColor }.distinct().size)
    }

    private fun typing(willAutoCorrect: Boolean) = SuggestedWords(
        arrayListOf(suggestion("ola", 9), suggestion("hola", 8), suggestion("olas", 7), suggestion("ole", 6), suggestion("oler", 5)),
        null, null, false, willAutoCorrect, false, InputStyle.TYPING, 0)

    private fun laidOutStrip(): SuggestionStripView = showStrip().apply {
        measure(View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(150, View.MeasureSpec.EXACTLY))
        layout(0, 0, 1000, 150)
    }

    @Test fun lightOfAPressedKeySpreadsToItsNeighbors() {
        val keyboard = KeyboardPixels()
        val before = keyboard.besideG() to keyboard.farFromG()
        val background = keyboard.betweenKeys()
        keyboard.press()
        assertEquals(background, keyboard.betweenKeys(), "light on the background")
        assertNotEquals(before.first, keyboard.besideG(), "no light on the key next to the pressed one")
        assertEquals(before.second, keyboard.farFromG(), "light reaches too far")
        keyboard.release()
        assertEquals(before.first, keyboard.besideG(), "light stays after release")
    }

    @Test fun lightDoesNotSpreadWithoutAnimations() {
        val setScale = { scale: Float -> ReflectionHelpers.callStaticMethod<Unit>(ValueAnimator::class.java, "setDurationScale",
            ReflectionHelpers.ClassParameter.from(Float::class.javaPrimitiveType, scale)) }
        setScale(0f)
        try {
            val keyboard = KeyboardPixels()
            val before = keyboard.besideG()
            keyboard.press()
            assertEquals(before, keyboard.besideG())
        } finally {
            setScale(1f)
        }
    }

    /** Looks at pixels of the letters around "g" */
    private inner class KeyboardPixels {
        private val view = run {
            showKeyboard()
            KeyboardSwitcher.getInstance().loadKeyboard(EditorInfo(), Settings.getValues(), 0, null, null)
            ShadowLooper.idleMainLooper()
            KeyboardSwitcher.getInstance().mainKeyboardView!!.apply {
                measure(View.MeasureSpec.makeMeasureSpec(keyboard!!.mOccupiedWidth, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(keyboard!!.mOccupiedHeight, View.MeasureSpec.EXACTLY))
                layout(0, 0, measuredWidth, measuredHeight)
            }
        }
        private val g = key('g')

        private fun key(letter: Char) = view.keyboard!!.sortedKeys.single { it.code == letter.code }

        // at the vertical center of the letters
        private fun pixel(x: Int): Int {
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            return bitmap.getPixel(view.paddingLeft + x, view.paddingTop + g.y + g.height / 2)
        }

        // the right edge of the key, where there is no label
        private fun rightEdge(key: Key) = key.drawX + key.drawWidth - 3

        fun besideG() = pixel(rightEdge(key('f')))
        fun farFromG() = pixel(rightEdge(key('s')))
        fun betweenKeys() = pixel((key('f').let { it.drawX + it.drawWidth } + g.drawX) / 2)

        fun press() {
            view.onKeyPressed(g, false)
            ShadowLooper.idleMainLooper(2, TimeUnit.SECONDS)
        }

        fun release() {
            view.onKeyReleased(g, false)
            ShadowLooper.idleMainLooper(2, TimeUnit.SECONDS)
        }
    }

    @Test fun toolbarKeysAreSpacedEvenly() {
        val strip = showStrip()
        strip.setToolbarVisibility(true)
        strip.measure(View.MeasureSpec.makeMeasureSpec(1000, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(150, View.MeasureSpec.EXACTLY))
        strip.layout(0, 0, 1000, 150)
        val toolbar = strip.findViewById<ViewGroup>(R.id.toolbar)
        val views = listOf(strip.findViewById<View>(R.id.suggestions_strip_toolbar_key)) +
            (0 until toolbar.childCount).map { toolbar.getChildAt(it) }.filter { it.isVisible }
        val centers = views.map { view ->
            var x = view.width / 2f
            var v = view
            while (v !== strip) { x += v.left; v = v.parent as View }
            x
        }
        val steps = centers.zipWithNext { a, b -> b - a }
        assertTrue(steps.max() - steps.min() <= 2, "uneven: $centers")
        assertEquals(centers.first(), 1000 - centers.last(), 4f, "not centered: $centers") // widths are whole pixels
    }

    @Test fun wordPopupCanDeleteTheWord() {
        showKeyboard()
        KeyboardSwitcher.getInstance().loadKeyboard(EditorInfo(), Settings.getValues(), 0, null, null)
        val view = View.inflate(KeyboardSwitcher.getInstance().mainKeyboardView!!.context, R.layout.more_suggestions, null)
            .findViewById<MoreSuggestionsView>(R.id.more_suggestions_view)
        val words = SuggestedWords(arrayListOf(suggestion("uno", 3), suggestion("dos", 2)), null, null, false, false, false, InputStyle.TYPING, 0)
        val panel = MoreSuggestions.Builder(view.context, view)
            .layout(words, words.size, 900, 300, 3, KeyboardSwitcher.getInstance().mainKeyboardView!!.keyboard!!, "dos")
            .build()
        val key = panel.sortedKeys.single()
        assertEquals(latinIME.getString(R.string.do_not_suggest, "dos"), key.label) // an icon alone does not say what it does
        assertEquals("dos", (key as MoreSuggestions.RemoveKey).mWord)
        val spoken = KeyCodeDescriptionMapper.instance.getDescriptionForKey(latinIME, panel, key, false)
        assertEquals(key.label, spoken)
        assertTrue(key.width > panel.mOccupiedWidth * 0.9, "${key.width}")
        var removed: String? = null
        view.onRemove = { removed = it }
        // protected, and normally called by touching the key
        MoreSuggestionsView::class.java.getDeclaredMethod("onKeyInput", Key::class.java, Int::class.java, Int::class.java)
            .apply { isAccessible = true }.invoke(view, key, 0, 0)
        assertEquals("dos", removed)
    }

    @Test fun wordPopupIsOnlyTranslucentOnABlur() {
        for (night in listOf(true, false)) {
            val colors = GlassColors.create(latinIME, night)
            val fill = { blur: Boolean ->
                val bitmap = Bitmap.createBitmap(300, 200, Bitmap.Config.ARGB_8888)
                colors.createWordPopupBackground(blur).apply { setBounds(0, 0, 300, 200) }.draw(Canvas(bitmap))
                bitmap.getPixel(150, 100)
            }
            assertEquals(colors.panelColor, fill(false))
            assertTrue(Color.alpha(fill(true)) in 1..254)
        }
    }

    @Test fun wordPopupIsOpaqueIfTheSystemRefusesTheBlur() {
        showKeyboard()
        val view = View.inflate(KeyboardSwitcher.getInstance().mainKeyboardView!!.context, R.layout.more_suggestions, null)
            .findViewById<MoreSuggestionsView>(R.id.more_suggestions_view)
        view.showBlur { throw WindowManager.BadTokenException() }
        val bitmap = Bitmap.createBitmap(300, 200, Bitmap.Config.ARGB_8888)
        view.background.apply { setBounds(0, 0, 300, 200) }.draw(Canvas(bitmap))
        assertEquals((Settings.getValues().mColors as GlassColors).panelColor, bitmap.getPixel(150, 100))
    }

    // the edge lights up in the colors of the app, but never shows an app that is not blurred
    @Test fun edgeOfDarkGlassLetsMoreOfTheAppThrough() {
        val alpha = { blur: Boolean, y: Int ->
            val bitmap = Bitmap.createBitmap(300, 200, Bitmap.Config.ARGB_8888)
            GlassColors.create(latinIME, true).createWordPopupBackground(blur).apply { setBounds(0, 0, 300, 200) }.draw(Canvas(bitmap))
            Color.alpha(bitmap.getPixel(150, y))
        }
        assertTrue(alpha(true, 0) < alpha(true, 100) - 20, "edge ${alpha(true, 0)}, inside ${alpha(true, 100)}")
        assertEquals(255, alpha(false, 0))
    }

    @Test fun wordsInPopupsAreReadable() {
        for (night in listOf(true, false)) {
            val colors = GlassColors.create(latinIME, night)
            val pill = ColorUtils.compositeColors(colors.get(ColorType.MORE_SUGGESTIONS_WORD_BACKGROUND),
                colors.get(ColorType.MORE_SUGGESTIONS_BACKGROUND))
            val contrast = ColorUtils.calculateContrast(colors.get(ColorType.POPUP_KEY_TEXT), pill)
            assertTrue(contrast >= 4.5, "contrast $contrast, night: $night")
        }
    }

    @Test fun messagesLookLikeTheOtherPopups() {
        showKeyboard()
        KeyboardSwitcher.getInstance().showToast("copied", true)
        val colors = Settings.getValues().mColors as GlassColors
        val toast = KeyboardSwitcher.getInstance().visibleToast()
        assertTrue(toast.background is GlassKeyDrawable, "${toast.background}")
        assertEquals(colors.get(ColorType.KEY_TEXT), toast.currentTextColor)
        assertTrue(toast.compoundDrawables.all { it == null }, "no app icon")
    }

    private fun KeyboardSwitcher.visibleToast(): TextView {
        val root = (mainKeyboardView!!.rootView as ViewGroup)
        return root.findViewById<TextView>(R.id.fakeToast).also { assertTrue(it.isVisible) }
    }

    @Test fun blurWindowIsShownBehindPanel() {
        val panel = showKeyboard()
        val blurWindow = BlurWindow(panel, 28f, 40)
        blurWindow.update()
        assertTrue(ShadowDialog.getLatestDialog().isShowing)
        blurWindow.dismiss()
        assertFalse(ShadowDialog.getLatestDialog().isShowing)
    }

    @Test fun keysAreLitFromTheTopLeft() {
        val key = drawKey(Color.argb(30, 255, 255, 255))
        val topLeft = Color.alpha(key.getPixel(6, 6))
        val bottomRight = Color.alpha(key.getPixel(93, 143))
        val topRight = Color.alpha(key.getPixel(93, 6))
        val inside = Color.alpha(key.getPixel(50, 75))
        assertTrue(topLeft > bottomRight && bottomRight > topRight && topRight > inside, "$topLeft $bottomRight $topRight $inside")
        assertEquals(key.getPixel(30, 0), key.getPixel(70, 0), "light must be even along straight edges")
    }

    @Test fun keysWithoutBackgroundHaveNoRim() {
        val key = drawKey(Color.TRANSPARENT)
        assertEquals(0, Color.alpha(key.getPixel(50, 0)))
    }

    @Test fun roundKeysHaveNoCorners() {
        val corner = { round: Boolean -> Color.alpha(drawKey(Color.WHITE, round).getPixel(12, 12)) }
        assertEquals(255, corner(false))
        assertEquals(0, corner(true))
    }

    @Test fun popupsAreGlassAndReadable() {
        for (night in listOf(true, false)) {
            val colors = GlassColors.create(latinIME, night)
            for (type in listOf(ColorType.KEY_PREVIEW_BACKGROUND, ColorType.POPUP_KEYS_BACKGROUND, ColorType.MORE_SUGGESTIONS_BACKGROUND)) {
                val view = View(latinIME)
                colors.setBackground(view, type)
                val bitmap = Bitmap.createBitmap(300, 200, Bitmap.Config.ARGB_8888)
                view.background.apply { setBounds(0, 0, 300, 200) }.draw(Canvas(bitmap))
                assertEquals(0, Color.alpha(bitmap.getPixel(0, 0)), "$type has no round corners")
                assertEquals(colors.get(type), bitmap.getPixel(150, 20), "$type must hide the keys behind it")
                val selected = ColorUtils.compositeColors(if (night) Tokens.COLOR_PRESSED_DARK else Tokens.COLOR_PRESSED_LIGHT, colors.get(type))
                val contrast = ColorUtils.calculateContrast(colors.get(ColorType.KEY_TEXT), selected)
                assertTrue(contrast >= 4.5, "contrast $contrast, night: $night")
            }
        }
    }

    @Test fun actionKeyIsReadable() {
        for (night in listOf(true, false)) {
            val colors = GlassColors.create(latinIME, night)
            assertEquals(if (night) Tokens.COLOR_ACCENT_DARK else Tokens.COLOR_ACCENT_LIGHT, colors.get(ColorType.ACTION_KEY_BACKGROUND))
            assertEquals(Color.WHITE, colors.get(ColorType.ACTION_KEY_ICON))
            // icons and large text need less contrast than other text
            val contrast = ColorUtils.calculateContrast(Color.WHITE, colors.get(ColorType.ACTION_KEY_BACKGROUND))
            assertTrue(contrast >= 3, "contrast $contrast, night: $night")
        }
    }

    @Test fun edgeLightFadesTowardsTheInside() {
        val bitmap = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888)
        GlassRim(20f, 8f, FloatArray(12) { 1f }).draw(Canvas(bitmap), 100, 100)
        val light = listOf(2, 4, 6, 9).map { Color.alpha(bitmap.getPixel(50, it)) }
        assertEquals(light.sortedDescending(), light)
        assertEquals(4, light.distinct().size, "$light")
        assertEquals(0, light.last())
        assertEquals(255, Color.alpha(bitmap.getPixel(50, 0))) // the very edge has all of the light
    }

    // texture for the blurred panel: it must show, without changing the color or repeating as a flat tint
    @Test fun grainAddsTextureAndKeepsTheColor() {
        val bitmap = Bitmap.createBitmap(200, 200, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.GRAY)
        canvas.drawPaint(GlassGrain.paint(0.04f))
        val levels = (0 until 200).flatMap { x -> (0 until 200).map { y -> Color.red(bitmap.getPixel(x, y)) } }
        val gray = Color.red(Color.GRAY)
        assertTrue(levels.distinct().size > 5, "no texture: ${levels.distinct()}")
        assertTrue(levels.all { kotlin.math.abs(it - gray) <= 12 }, "too strong: ${levels.min()}..${levels.max()}")
        assertEquals(gray.toDouble(), levels.average(), 1.0)
    }

    @Test fun textIsReadableOnAnyApp() {
        for (night in listOf(true, false)) for (app in listOf(Color.BLACK, Color.WHITE)) {
            val colors = GlassColors.create(latinIME, night)
            // the strongest grain dot which lowers the contrast
            val grain = if (night) Tokens.EFFECT_GLASS_GRAIN_ALPHA_DARK else Tokens.EFFECT_GLASS_GRAIN_ALPHA_LIGHT
            val dot = ColorUtils.setAlphaComponent(if (night) Color.WHITE else Color.BLACK, (grain * 255).toInt())
            val panel = ColorUtils.compositeColors(dot, ColorUtils.compositeColors(colors.panelTint, app))
            for (type in listOf(ColorType.KEY_BACKGROUND, ColorType.FUNCTIONAL_KEY_BACKGROUND, ColorType.STRIP_BACKGROUND)) {
                val background = ColorUtils.compositeColors(colors.get(type), panel)
                val contrast = ColorUtils.calculateContrast(colors.get(ColorType.KEY_TEXT), background)
                assertTrue(contrast >= 4.5, "$type has contrast $contrast, night: $night, app: ${Integer.toHexString(app)}")
            }
            // suggested words which are not chosen are dimmed
            val words = ColorUtils.calculateContrast(ColorUtils.compositeColors(colors.get(ColorType.KEY_HINT_TEXT), panel), panel)
            assertTrue(words >= 4.5, "dimmed words have contrast $words, night: $night, app: ${Integer.toHexString(app)}")
        }
    }

    private fun drawKey(color: Int, round: Boolean = false): Bitmap {
        val rim = { radius: Float -> GlassRim(radius, 3f, Tokens.EFFECT_GLASS_RIM_ALPHA_DARK) }
        val bitmap = Bitmap.createBitmap(100, 150, Bitmap.Config.ARGB_8888)
        GlassKeyDrawable(color, color, Color.TRANSPARENT, rim(20f), rim(Float.MAX_VALUE))
            .apply { isRound = round; setBounds(0, 0, 100, 150) }.draw(Canvas(bitmap))
        return bitmap
    }

    private fun assertOpaque(panel: View) {
        assertEquals(View.VISIBLE, panel.visibility)
        assertEquals(255, Color.alpha((panel.background as GradientDrawable).color!!.defaultColor))
    }

    private fun showStrip(): SuggestionStripView =
        (showKeyboard().parent as View).rootView.findViewById(R.id.suggestion_strip_view)

    private fun showKeyboard(): View {
        Settings.getInstance().loadSettings(latinIME, Settings.getValues().mLocale, Settings.getValues().mInputAttributes)
        val switcher = KeyboardSwitcher.getInstance()
        val inputView = switcher.onCreateInputView(latinIME, true) as InputView
        Robolectric.buildActivity(Activity::class.java).setup().get().setContentView(FrameLayout(latinIME).apply { addView(inputView) })
        inputView.refreshGlass()
        ShadowLooper.idleMainLooper()
        return inputView.findViewById(R.id.glass_panel)
    }
}

// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.FrameLayout
import androidx.core.content.edit
import androidx.core.graphics.ColorUtils
import helium314.keyboard.design.Tokens
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.latin.InputView
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.GlassColors
import helium314.keyboard.latin.glass.BlurWindow
import helium314.keyboard.latin.glass.GlassKeyDrawable
import helium314.keyboard.latin.glass.GlassRim
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.settings.setFloatingKeyboardEnabled
import helium314.keyboard.latin.utils.prefs
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowSystemProperties
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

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

    @Test fun themeModeOverridesSystem() {
        for ((mode, isNight) in listOf(KeyboardTheme.MODE_LIGHT to false, KeyboardTheme.MODE_DARK to true)) {
            latinIME.prefs().edit { putString(Settings.PREF_THEME_MODE, mode) }
            assertEquals(isNight, KeyboardTheme.getColorsForCurrentTheme(latinIME).isNight, mode)
        }
    }

    @Test fun backgroundImageIsShownOnPanel() {
        val file = Settings.getCustomBackgroundFile(latinIME, false, false)
        file.parentFile!!.mkdirs()
        val image = Bitmap.createBitmap(40, 20, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }
        file.outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        Settings.clearCachedBackgroundImages()
        try {
            val panel = showKeyboard()
            val bitmap = Bitmap.createBitmap(panel.width, panel.height, Bitmap.Config.ARGB_8888)
            panel.draw(Canvas(bitmap))
            val expected = ColorUtils.compositeColors((Settings.getValues().mColors as GlassColors).panelTint, Color.RED)
            val actual = bitmap.getPixel(panel.width / 2, panel.height / 2)
            assertEquals(Color.red(expected).toFloat(), Color.red(actual).toFloat(), 2f)
            assertEquals(Color.green(expected).toFloat(), Color.green(actual).toFloat(), 2f)
        } finally {
            file.delete()
            Settings.clearCachedBackgroundImages()
        }
    }

    @Test fun blurWindowIsShownBehindPanel() {
        val panel = showKeyboard()
        val blurWindow = BlurWindow(panel, 28f, 40)
        blurWindow.update(0)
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
    }

    @Test fun textIsReadableOnAnyApp() {
        for (night in listOf(true, false)) for (app in listOf(Color.BLACK, Color.WHITE)) {
            val colors = GlassColors.create(latinIME, night)
            val panel = ColorUtils.compositeColors(colors.panelTint, app)
            for (type in listOf(ColorType.KEY_BACKGROUND, ColorType.FUNCTIONAL_KEY_BACKGROUND, ColorType.STRIP_BACKGROUND)) {
                val background = ColorUtils.compositeColors(colors.get(type), panel)
                val contrast = ColorUtils.calculateContrast(colors.get(ColorType.KEY_TEXT), background)
                assertTrue(contrast >= 4.5, "$type has contrast $contrast, night: $night, app: ${Integer.toHexString(app)}")
            }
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

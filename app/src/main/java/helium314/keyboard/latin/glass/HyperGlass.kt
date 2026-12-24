// SPDX-License-Identifier: Apache-2.0 AND GPL-3.0-only
// The HyperOS call sequence is adapted from mos-input-glass, Copyright 2026 熠寻, Apache-2.0
// https://github.com/superboyyy/mos-input-glass (changed: Kotlin, checked results, separate view)
package helium314.keyboard.latin.glass

import android.annotation.SuppressLint
import android.view.View
import dalvik.system.PathClassLoader
import helium314.keyboard.latin.utils.Log

/**
 * Access to the glass material HyperOS draws in its own surfaces. None of this is public API, so everything
 * goes through reflection, and every function reports failure instead of throwing.
 */
@SuppressLint("PrivateApi", "SoonBlockedPrivateApi", "BlockedPrivateApi")
object HyperGlass {
    private const val TAG = "HyperGlass"
    private const val MIUIX_JAR = "/system_ext/framework/miuix.jar"
    private const val TOKEN_CLASS = "miuix.theme.token.GlassToken"
    private const val TOKEN_LIGHT = "Glass_Common_Medium_Thin_High"
    private const val TOKEN_DARK = "Glass_Common_Medium_Regular_Dark"
    private const val PARAMETER_COUNT = 42

    private class Preset(val parameters: FloatArray, val smallBlur: Int, val bigBlur: Int)

    private val int = Int::class.javaPrimitiveType!!
    private val boolean = Boolean::class.javaPrimitiveType!!

    val hasBlur by lazy { hasMethod("setMiBackgroundBlurMode", int) }
    private val hasGlass by lazy { hasBlur && hasMethod("setMiGlass", FloatArray::class.java) }

    private val lightPreset by lazy { loadPreset(TOKEN_LIGHT) }
    private val darkPreset by lazy { loadPreset(TOKEN_DARK) }

    /** Applies the refracting system material to [view], which must be attached to a window. */
    fun applyGlass(view: View, night: Boolean): Boolean {
        if (!hasGlass) return false
        val preset = (if (night) darkPreset else lightPreset) ?: return false
        if (!enableWindowContent(view)) return false
        return attempt("glass") {
            call(view, "setMiBackgroundBlurMode", int to 1)
            call(view, "setMiViewBlurMode", int to 1)
            call(view, "setMiViewMaterialType", int to 1)
            call(view, "setMiGlassBlurRadius", int to preset.smallBlur, int to preset.bigBlur)
            call(view, "setMiGlass", FloatArray::class.java to preset.parameters)
            // optional, only affects which windows contribute to the backdrop
            attempt("window type") { call(view, "setMiBlurWinType", int to 1) }
        }.also { if (!it) clear(view) }
    }

    /** Applies the plain system blur, without refraction. */
    fun applyBlur(view: View, radiusPx: Int): Boolean {
        if (!hasBlur) return false
        return attempt("blur") {
            call(view, "setMiBackgroundBlurMode", int to 1)
            call(view, "setMiBackgroundBlurRadius", int to radiusPx.coerceIn(0, 400))
        }.also { if (!it) clear(view) }
    }

    fun clear(view: View) {
        if (!hasBlur) return
        if (hasGlass) attempt("clear glass") { call(view, "setMiGlass", FloatArray::class.java to null) }
        attempt("clear view mode") { call(view, "setMiViewBlurMode", int to 0) }
        attempt("clear blur") { call(view, "setMiBackgroundBlurMode", int to 0) }
    }

    /**
     * The glass refracts what is behind the window, which the compositor only provides after this call.
     * HyperOS checks an allow list inside our own process first, so the check is switched off here.
     * It is switched on again for each new window, so this can't be done just once.
     * The app never gets to see the window content, it is only used by the compositor.
     */
    private fun enableWindowContent(view: View): Boolean {
        attempt("window filter") {
            Class.forName("android.view.ViewRootImpl").getDeclaredField("sIsEnabledPassWindowBlurFilter")
                .apply { isAccessible = true }.setBoolean(null, false)
        }
        // returns false if it was enabled already, so only the resulting state is relevant
        attempt("window content") { call(view, "setPassWindowBlurEnabled", boolean to true) }
        var enabled = false
        attempt("window content state") { enabled = call(view, "getPassWindowBlurEnabled") == true }
        if (!enabled) Log.w(TAG, "window content is not available for the glass")
        return enabled
    }

    private fun loadPreset(name: String): Preset? {
        var preset: Preset? = null
        attempt("preset $name") {
            val loader = PathClassLoader(MIUIX_JAR, View::class.java.classLoader)
            val tokenClass = Class.forName(TOKEN_CLASS, true, loader)
            val token = tokenClass.getField(name).get(null)!!
            val parameters = tokenClass.getMethod("toShaderParams").invoke(token) as FloatArray
            check(parameters.size == PARAMETER_COUNT) { "unexpected parameter count ${parameters.size}" }
            val radius = tokenClass.getField("blurRadius").get(token)!!
            preset = Preset(
                parameters,
                radius.javaClass.getField("smallBlurRadius").getInt(radius),
                radius.javaClass.getField("bigBlurRadius").getInt(radius)
            )
        }
        return preset
    }

    private fun hasMethod(name: String, vararg types: Class<*>) =
        try {
            View::class.java.getMethod(name, *types)
            true
        } catch (_: ReflectiveOperationException) {
            false
        }

    private fun call(view: View, name: String, vararg args: Pair<Class<*>, Any?>): Any? =
        View::class.java.getMethod(name, *args.map { it.first }.toTypedArray())
            .invoke(view, *args.map { it.second }.toTypedArray())

    // vendor code may fail in any way, including missing classes (LinkageError)
    private inline fun attempt(what: String, block: () -> Unit): Boolean =
        try {
            block()
            true
        } catch (e: ReflectiveOperationException) {
            Log.w(TAG, "$what failed: ${e.cause ?: e}")
            false
        } catch (e: RuntimeException) {
            Log.w(TAG, "$what failed: $e")
            false
        } catch (e: LinkageError) {
            Log.w(TAG, "$what failed: $e")
            false
        }
}

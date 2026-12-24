// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.keyboard

import android.content.Context
import helium314.keyboard.latin.common.GlassColors
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.ResourceUtils
import helium314.keyboard.latin.utils.prefs

object KeyboardTheme {
    const val MODE_AUTO = "auto"
    const val MODE_LIGHT = "light"
    const val MODE_DARK = "dark"

    @JvmStatic
    fun getColorsForCurrentTheme(context: Context) = GlassColors.create(context, isNight(context))

    private fun isNight(context: Context) = when (context.prefs().getString(Settings.PREF_THEME_MODE, Defaults.PREF_THEME_MODE)) {
        MODE_LIGHT -> false
        MODE_DARK -> true
        else -> ResourceUtils.isNight(context.resources)
    }
}

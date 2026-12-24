// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import androidx.core.content.edit
import helium314.keyboard.latin.checkVersionUpgrade
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
class AppUpgradeTest {
    private val context = RuntimeEnvironment.getApplication()

    @Test fun valuesThatCannotBeChangedAnyMoreAreRemoved() {
        context.prefs().edit {
            putInt(Settings.PREF_VERSION_CODE, 1)
            putBoolean(Settings.PREF_URL_DETECTION, true)
            putBoolean(Settings.PREF_AUTO_CORRECTION, false)
        }
        checkVersionUpgrade(context)
        assertFalse(context.prefs().contains(Settings.PREF_URL_DETECTION))
        assertEquals(false, context.prefs().getBoolean(Settings.PREF_AUTO_CORRECTION, true))
    }

    // beta1 kept these settings per orientation, split keyboard and folded state
    @Test fun oneHandedModeSurvivesTheRemovalOfTheSplitKeyboard() {
        context.prefs().edit {
            putInt(Settings.PREF_VERSION_CODE, 4303)
            putBoolean("${Settings.PREF_ONE_HANDED_MODE_PREFIX}_true_false_false", true)
            putBoolean("${Settings.PREF_ONE_HANDED_MODE_PREFIX}_false_true_false", true) // split
            putFloat("${Settings.PREF_ONE_HANDED_SCALE_PREFIX}_false_false_false", 0.8f)
        }
        checkVersionUpgrade(context)
        assertEquals(true, Settings.readOneHandedModeEnabled(context.prefs(), true, false))
        assertEquals(false, Settings.readOneHandedModeEnabled(context.prefs(), false, false))
        assertEquals(0.8f, Settings.readOneHandedModeScale(context.prefs(), false, false))
        assertFalse(context.prefs().all.keys.any { it.startsWith(Settings.PREF_ONE_HANDED_MODE_PREFIX) && it.split("_false", "_true").size > 3 })
    }
}

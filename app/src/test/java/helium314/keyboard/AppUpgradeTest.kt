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
}

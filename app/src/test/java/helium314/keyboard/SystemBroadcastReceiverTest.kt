// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import android.content.Intent
import android.os.Process
import androidx.test.core.app.ApplicationProvider
import helium314.keyboard.latin.App
import helium314.keyboard.latin.SystemBroadcastReceiver
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowProcess
import kotlin.test.Test
import kotlin.test.assertFalse

@RunWith(RobolectricTestRunner::class)
class SystemBroadcastReceiverTest {
    // Android 15+ sends this when an app leaves the stopped state, i.e. while the settings are being opened
    @Test fun bootCompletedDoesNotCloseSettings() {
        SystemBroadcastReceiver().onReceive(ApplicationProvider.getApplicationContext<App>(), Intent(Intent.ACTION_BOOT_COMPLETED))
        assertFalse(ShadowProcess.wasKilled(Process.myPid()))
    }
}

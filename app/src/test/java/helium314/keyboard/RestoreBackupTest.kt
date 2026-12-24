// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import androidx.test.core.app.ApplicationProvider
import helium314.keyboard.latin.App
import helium314.keyboard.latin.utils.DeviceProtectedUtils
import helium314.keyboard.settings.preferences.restoreBackup
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

@RunWith(RobolectricTestRunner::class)
@Config(shadows = [ShadowInputMethodManager2::class])
class RestoreBackupTest {
    @Test fun failedRestoreKeepsExistingFiles() {
        val ctx = ApplicationProvider.getApplicationContext<App>()
        val dirs = listOf(ctx.filesDir, DeviceProtectedUtils.getFilesDir(ctx))
        val files = dirs.mapIndexed { i, dir ->
            File(dir, "layouts/keep$i").apply { parentFile!!.mkdirs(); writeText("mine $i") }
        }
        var error: String? = null

        restoreBackup(ctx, { "not a backup".byteInputStream() }) { error = it }

        assertNotNull(error)
        files.forEachIndexed { i, file -> assertEquals("mine $i", file.takeIf { it.exists() }?.readText()) }
    }
}

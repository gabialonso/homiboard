// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.latin.makedict.DictIO
import java.io.File
import kotlin.test.Test
import kotlin.test.fail
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExtraDictionaryTest {
    @Test fun `dictionary in the assets is built from its text source`() {
        val source = File("../tools/autocorrect/extra_es.combined")
        val asset = File("src/main/assets/dicts/extra_es.dict")
        val built = File.createTempFile("extra", ".dict")
        DictIO.writeBinaryDictionary(built.path, DictIO.readCombinedDictionary(source.path))
        if (!asset.isFile || !built.readBytes().contentEquals(asset.readBytes())) {
            built.copyTo(asset, overwrite = true)
            fail("$asset was rebuilt from $source, commit it")
        }
    }
}

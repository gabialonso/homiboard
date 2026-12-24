// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class LinkTest {
    @Test fun layoutsLinksInternal() {
        val links = "app/src/[-a-zA-Z0-9_+./]*".toRegex().findAll(File("../layouts.md").readText())
            .map { it.value.trimEnd('.') }.toList()
        assert(links.isNotEmpty())
        assertEquals(emptyList(), links.filterNot { File("..", it).exists() })
    }
}

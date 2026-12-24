// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.lerp
import helium314.keyboard.latin.utils.textStyle
import kotlin.test.Test

class ThemeTextTest {
    // the label of a text field animates between a style of the theme and one of Material
    @Test fun themeStylesCanBeAnimatedWithMaterialStyles() {
        lerp(textStyle(16f, FontWeight.Normal), Typography().bodySmall, 0.5f)
    }
}

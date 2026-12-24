// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.preferences

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import helium314.keyboard.design.Tokens

/** A switch like the ones of the system: a plain track without outline, and a thumb that keeps its size. */
@Composable
fun Toggle(checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    val dark = isSystemInDarkTheme()
    val position by animateFloatAsState(if (checked) 1f else 0f)
    val track by animateColorAsState(Color(
        if (checked) { if (dark) Tokens.COLOR_ACCENT_DARK else Tokens.COLOR_ACCENT_LIGHT }
        else if (dark) Tokens.COLOR_SWITCH_OFF_DARK else Tokens.COLOR_SWITCH_OFF_LIGHT
    ))
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(
        Modifier
            .toggleable(checked, interactionSource = null, indication = null, role = Role.Switch, onValueChange = onCheckedChange)
            .minimumInteractiveComponentSize()
            .size(Tokens.SIZE_SWITCH_WIDTH_DP.dp, Tokens.SIZE_SWITCH_HEIGHT_DP.dp)
    ) {
        drawRoundRect(track, cornerRadius = CornerRadius(size.height / 2))
        val x = size.height / 2 + position * (size.width - size.height)
        drawCircle(Color.White, Tokens.SIZE_SWITCH_THUMB_DP.dp.toPx() / 2, Offset(if (isRtl) size.width - x else x, size.height / 2))
    }
}

// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import helium314.keyboard.design.Tokens
import helium314.keyboard.latin.glass.GlassRim
import kotlin.math.roundToInt

class SettingsTab(@StringRes val title: Int, @DrawableRes val icon: Int, val screen: @Composable () -> Unit)

/** Height of [TabBar], which grows with the text size of the system. */
@Composable
fun tabBarHeight(): Dp {
    val label = with(LocalDensity.current) { MaterialTheme.typography.labelSmall.lineHeight.toDp() }
    return max(Tokens.SIZE_TAB_BAR_HEIGHT_DP.dp, Tokens.SIZE_TAB_ICON_DP.dp + label + Tokens.SPACE_TAB_PADDING_DP.dp * 2)
}

/**
 * A floating piece of glass for switching between [tabs], by tapping one or dragging along the bar.
 * The selection is at [position], which is not an integer while the user is swiping.
 * While dragging, [onDrag] gets the position under the finger, and [onSelect] the nearest tab on release.
 * [backdrop] is what is blurred behind the bar, and must have the size of the parent.
 */
@Composable
fun TabBar(tabs: List<SettingsTab>, position: () -> Float, selected: () -> Int, onSelect: (Int) -> Unit, onDrag: (Float) -> Unit, backdrop: GraphicsLayer, modifier: Modifier = Modifier) {
    val dark = isSystemInDarkTheme()
    val density = LocalDensity.current.density
    val tint = Color(if (dark) Tokens.COLOR_PANEL_DARK else Tokens.COLOR_PANEL_LIGHT)
        .copy(alpha = if (dark) Tokens.EFFECT_GLASS_PANEL_ALPHA_DARK else Tokens.EFFECT_GLASS_PANEL_ALPHA_LIGHT)
    val selection = Color(if (dark) Tokens.COLOR_SELECTED_DARK else Tokens.COLOR_SELECTED_LIGHT)
    val rim = remember(dark, density) { GlassRim.create(Float.MAX_VALUE, density, dark) }
    val blurred = rememberGraphicsLayer()
    var place by remember { mutableStateOf(Offset.Zero) }
    val barHeight = tabBarHeight()
    val labelStyle = MaterialTheme.typography.labelSmall
    // large text shrinks to fit its tab, but not below the normal size
    val labelSize = TextAutoSize.StepBased(minFontSize = labelStyle.fontSize / LocalDensity.current.fontScale, maxFontSize = labelStyle.fontSize)
    val rightToLeft = LocalLayoutDirection.current == LayoutDirection.Rtl
    val drag by rememberUpdatedState(onDrag)
    val select by rememberUpdatedState(onSelect)
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Tokens.SPACE_TAB_BAR_MARGIN_DP.dp)
            .height(barHeight)
            .onPlaced { place = it.positionInParent() }
            .shadow(Tokens.EFFECT_ELEVATION_TAB_BAR_DP.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = Color.Black.copy(alpha = 0.4f))
            .clip(CircleShape)
            .drawBehind {
                val radius = Tokens.EFFECT_BLUR_CONTENT_RADIUS_DP.dp.toPx()
                blurred.renderEffect = BlurEffect(radius, radius, TileMode.Clamp)
                blurred.record { translate(-place.x, -place.y) { drawLayer(backdrop) } }
                drawLayer(blurred)
                drawRect(tint)
                drawIntoCanvas { rim.draw(it.nativeCanvas, size.width.toInt(), size.height.toInt()) }
            }
            .padding(Tokens.SPACE_TAB_PADDING_DP.dp)
            .selectableGroup()
            .pointerInput(tabs.size, rightToLeft) {
                val overlap = Tokens.SPACE_TAB_OVERLAP_DP.dp.toPx()
                var finger = 0f
                detectHorizontalDragGestures(
                    onDragEnd = { select(finger.roundToInt()) },
                    onDragCancel = { select(finger.roundToInt()) }
                ) { change, _ ->
                    change.consume()
                    val distance = (size.width - overlap) / tabs.size
                    // tabs start at the right in right to left languages
                    val x = if (rightToLeft) size.width - change.position.x else change.position.x
                    finger = ((x - (distance + overlap) / 2) / distance).coerceIn(0f, tabs.lastIndex.toFloat())
                    drag(finger)
                }
            }
    ) {
        val distance = (maxWidth - Tokens.SPACE_TAB_OVERLAP_DP.dp) / tabs.size
        val width = distance + Tokens.SPACE_TAB_OVERLAP_DP.dp
        Canvas(Modifier.width(width).fillMaxHeight()) {
            translate((if (rightToLeft) -1 else 1) * position() * distance.toPx()) { drawRoundRect(selection, cornerRadius = CornerRadius(size.height / 2)) }
        }
        tabs.forEachIndexed { index, tab ->
            Column(
                Modifier
                    .offset(x = distance * index)
                    .width(width)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .selectable(index == selected(), interactionSource = null, indication = null, role = Role.Tab) { onSelect(index) },
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(painterResource(tab.icon), null, Modifier.size(Tokens.SIZE_TAB_ICON_DP.dp), tint = MaterialTheme.colorScheme.onSurface)
                Text(stringResource(tab.title), style = labelStyle, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, autoSize = labelSize)
            }
        }
    }
}

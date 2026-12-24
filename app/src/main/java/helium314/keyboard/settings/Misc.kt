// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import helium314.keyboard.latin.R
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.material3.MenuDefaults
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.VectorDrawable
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import helium314.keyboard.keyboard.internal.KeyboardIconsSet
import helium314.keyboard.latin.utils.ExpandButton
import helium314.keyboard.latin.utils.dpToPx

@Composable
fun WithSmallTitle(
    description: String,
    content: @Composable () -> Unit,
) {
    Column {
        Text(description, style = MaterialTheme.typography.titleSmall)
        content()
    }
}

@Composable
fun ActionRow(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable RowScope.() -> Unit
) {
    val clickableModifier = if (onClick != null) Modifier.clickable(onClick = onClick)
    else Modifier
    Row(
        modifier = modifier
            .then(clickableModifier)
            .fillMaxWidth()
            .heightIn(min = 44.dp),
        verticalAlignment = verticalAlignment,
        content = content
    )
}

/** Icon if resource is a vector image, (bitmap) Image otherwise */
@Composable
fun IconOrImage(@DrawableRes resId: Int, name: String?, sizeDp: Int) {
    val ctx = LocalContext.current
    val drawable = ContextCompat.getDrawable(ctx, resId)
    if (drawable is VectorDrawable)
        Icon(painterResource(resId), name, Modifier.size(sizeDp.dp))
    else {
        val px = sizeDp.dpToPx(LocalResources.current)
        Image(drawable!!.toBitmap(px, px).asImageBitmap(), name)
    }
}

@Composable
fun KeyboardIconsSet.GetIconOrEmpty(name: String?) {
    val iconId = iconIds[name?.lowercase()]
    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
        if (iconId != null)
            Icon(painterResourceCompat(iconId), name, Modifier.fillMaxSize(0.8f))
    }
}

/** [painterResource], but also works for non-vector/bitmaps (needs a size for bitmap creation) */
@Composable
fun painterResourceCompat(@DrawableRes resId: Int, sizeDp: Int = 40): Painter {
    val ctx = LocalContext.current
    val drawable = ContextCompat.getDrawable(ctx, resId)
    return if (drawable is VectorDrawable || drawable is BitmapDrawable)
        painterResource(resId)
    else {
        val px = sizeDp.dpToPx(LocalResources.current)
        BitmapPainter(drawable!!.toBitmap(px, px).asImageBitmap())
    }
}

@Composable
fun <T>DropDownField(
    items: List<T>,
    selectedItem: T,
    onSelected: (T) -> Unit,
    extraButton: @Composable (() -> Unit)? = null,
    itemContent: @Composable (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box { // the menu opens next to what it is in
        Box(
            Modifier.clickable { expanded = !expanded }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
            ) {
                Box(Modifier.weight(1f)) {
                    itemContent(selectedItem)
                }
                ExpandButton(items.size > 1) { expanded = !expanded }
                if (extraButton != null)
                    extraButton()
            }
        }
        ChoiceMenu(expanded, { expanded = false }, items, selectedItem, onSelected, itemContent)
    }
}

/** A menu for choosing one value, like the ones of the system: the current one in the accent color with a check mark. */
@Composable
fun <T> ChoiceMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    items: List<T>,
    selectedItem: T,
    onSelected: (T) -> Unit,
    itemContent: @Composable (T) -> Unit,
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismissRequest) {
        items.forEach {
            val selected = it == selectedItem
            val accent = MaterialTheme.colorScheme.primary
            DropdownMenuItem(
                text = { itemContent(it) },
                onClick = { onDismissRequest(); onSelected(it) },
                modifier = Modifier.semantics { this.selected = selected },
                colors = if (selected) MenuDefaults.itemColors(textColor = accent) else MenuDefaults.itemColors(),
                trailingIcon = if (selected) {
                    { Icon(painterResource(R.drawable.ic_check), null, tint = accent) }
                } else null,
            )
        }
    }
}

@Composable
fun isWideScreen(): Boolean {
    val width = LocalConfiguration.current.screenWidthDp
    val height = LocalConfiguration.current.screenHeightDp
    return height < 500 && width > height
}

val contentTextDirectionStyle = TextStyle(textDirection = TextDirection.Content)

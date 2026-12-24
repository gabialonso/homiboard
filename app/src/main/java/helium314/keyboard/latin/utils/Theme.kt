// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import helium314.keyboard.design.Tokens

@Composable
fun Theme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val page = Color(if (dark) Tokens.COLOR_PAGE_DARK else Tokens.COLOR_PAGE_LIGHT)
    val card = Color(if (dark) Tokens.COLOR_CARD_DARK else Tokens.COLOR_CARD_LIGHT)
    val text = Color(if (dark) Tokens.COLOR_TEXT_DARK else Tokens.COLOR_TEXT_LIGHT)
    val textSecondary = Color(if (dark) Tokens.COLOR_TEXT_SECONDARY_DARK else Tokens.COLOR_TEXT_SECONDARY_LIGHT)
    val accent = Color(if (dark) Tokens.COLOR_ACCENT_TEXT_DARK else Tokens.COLOR_ACCENT_TEXT_LIGHT)
    val control = Color(if (dark) Tokens.COLOR_SWITCH_OFF_DARK else Tokens.COLOR_SWITCH_OFF_LIGHT)
    val colorScheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = accent,
        onPrimary = page,
        primaryContainer = control,
        onPrimaryContainer = text,
        secondary = accent,
        onSecondary = page,
        secondaryContainer = control,
        onSecondaryContainer = text,
        tertiary = accent,
        onTertiary = page,
        surfaceVariant = control,
        surfaceContainerHighest = control,
        outline = textSecondary,
        outlineVariant = control,
        background = page,
        surface = page,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = card,
        onBackground = text,
        onSurface = text,
        onSurfaceVariant = textSecondary,
    )
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(
            headlineMedium = textStyle(Tokens.TYPE_TITLE_SP, FontWeight.Normal),
            headlineSmall = textStyle(Tokens.TYPE_BAR_TITLE_SP, FontWeight.Medium),
            titleLarge = textStyle(Tokens.TYPE_BAR_TITLE_SP, FontWeight.Medium),
            titleMedium = textStyle(Tokens.TYPE_BODY_SP, FontWeight.Medium),
            titleSmall = textStyle(Tokens.TYPE_SECONDARY_SP, FontWeight.Medium),
            bodyLarge = textStyle(Tokens.TYPE_BODY_SP, FontWeight.Normal),
            bodyMedium = textStyle(Tokens.TYPE_SECONDARY_SP, FontWeight.Normal),
            labelLarge = textStyle(Tokens.TYPE_BODY_SP, FontWeight.Medium),
            labelSmall = textStyle(Tokens.TYPE_TAB_SP, FontWeight.Medium),
        ),
        // menus and text fields
        shapes = Shapes(extraSmall = RoundedCornerShape(Tokens.SHAPE_RADIUS_CARD_DP.dp)),
        content = content
    )
}

// the line height of the system font
internal fun textStyle(size: Float, weight: FontWeight) = TextStyle(fontSize = size.sp, lineHeight = (size * 1.32f).sp, fontWeight = weight)

const val previewDark = true

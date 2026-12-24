// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import helium314.keyboard.design.Tokens

@Composable
fun Theme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val material3 = Typography()
    val context = LocalContext.current
    val page = Color(if (dark) Tokens.COLOR_PAGE_DARK else Tokens.COLOR_PAGE_LIGHT)
    val card = Color(if (dark) Tokens.COLOR_CARD_DARK else Tokens.COLOR_CARD_LIGHT)
    val text = Color(if (dark) Tokens.COLOR_TEXT_DARK else Tokens.COLOR_TEXT_LIGHT)
    val colorScheme = (if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)).copy(
        background = page,
        surface = page,
        surfaceContainerLow = card,
        surfaceContainer = card,
        surfaceContainerHigh = card,
        onBackground = text,
        onSurface = text,
        onSurfaceVariant = Color(if (dark) Tokens.COLOR_TEXT_SECONDARY_DARK else Tokens.COLOR_TEXT_SECONDARY_LIGHT),
    )
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography(
            titleLarge = material3.titleLarge.copy(fontWeight = FontWeight.Bold),
            titleMedium = material3.titleMedium.copy(fontWeight = FontWeight.Bold),
            titleSmall = material3.titleSmall.copy(fontWeight = FontWeight.Bold)
        ),
        //shapes = Shapes(),
        content = content
    )
}

const val previewDark = true

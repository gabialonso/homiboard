/*
 * Copyright (C) 2021 The Android Open Source Project
 * parts taken from Material3 AlertDialog.kt
 * SPDX-License-Identifier: Apache-2.0 AND GPL-3.0-only
 */
package helium314.keyboard.settings.dialogs

import android.view.WindowManager
import helium314.keyboard.design.Tokens
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.runtime.SideEffect
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import android.view.Gravity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import helium314.keyboard.latin.utils.Theme
import helium314.keyboard.latin.utils.previewDark

@Composable
fun ThreeButtonAlertDialog(
    onDismissRequest: () -> Unit,
    onConfirmed: () -> Unit,
    modifier: Modifier = Modifier,
    title: @Composable (() -> Unit)? = null,
    content: @Composable (() -> Unit)? = null,
    scrollContent: Boolean = false,
    onNeutral: () -> Unit = { },
    checkOk: () -> Boolean = { true },
    confirmButtonText: String? = stringResource(android.R.string.ok),
    cancelButtonText: String = stringResource(android.R.string.cancel),
    neutralButtonText: String? = null,
    reducePadding: Boolean = false,
    properties: DialogProperties = DialogProperties()
) {
    // as the system does: anchored to the bottom, as wide as the screen, with filled buttons
    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            dismissOnBackPress = properties.dismissOnBackPress,
            dismissOnClickOutside = properties.dismissOnClickOutside,
            securePolicy = properties.securePolicy,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = properties.decorFitsSystemWindows,
        )
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect {
            window?.setGravity(Gravity.BOTTOM)
            // so the buttons stay above the keyboard
            window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        }
        Surface(
            modifier = modifier.padding(Tokens.SPACE_CARD_MARGIN_DP.dp).widthIn(max = 560.dp).fillMaxWidth(),
            shape = RoundedCornerShape(Tokens.SHAPE_RADIUS_DIALOG_DP.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(modifier = Modifier.padding(if (reducePadding) 8.dp else 23.dp)) {
                title?.let {
                    CompositionLocalProvider(
                        LocalTextStyle provides MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(bottom = if (reducePadding) 4.dp else 16.dp),
                            contentAlignment = Alignment.Center
                        ) { title() }
                    }
                }
                content?.let {
                    CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodyLarge) {
                        val scroll = if (scrollContent) Modifier.verticalScroll(rememberScrollState()) else Modifier
                        Box(Modifier
                            .weight(weight = 1f, fill = false)
                            .padding(bottom = if (reducePadding) 8.dp else 20.dp)
                            .then(scroll)
                        ) { content() }
                    }
                }
                val confirm: @Composable (Modifier) -> Unit = { buttonModifier ->
                    if (confirmButtonText != null)
                        DialogButton(confirmButtonText, { onConfirmed(); onDismissRequest() }, buttonModifier, true, checkOk())
                }
                val cancel: @Composable (Modifier) -> Unit = { DialogButton(cancelButtonText, onDismissRequest, it) }
                val spacing = Arrangement.spacedBy(12.dp)
                // three buttons do not fit side by side, the system stacks them
                if (neutralButtonText != null)
                    Column(verticalArrangement = spacing) {
                        confirm(Modifier.fillMaxWidth())
                        DialogButton(neutralButtonText, onNeutral, Modifier.fillMaxWidth())
                        cancel(Modifier.fillMaxWidth())
                    }
                else
                    Row(horizontalArrangement = spacing) {
                        cancel(Modifier.weight(1f))
                        confirm(Modifier.weight(1f))
                    }
            }
        }
    }
}

@Composable
private fun DialogButton(text: String, onClick: () -> Unit, modifier: Modifier, primary: Boolean = false, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = Tokens.SIZE_DIALOG_BUTTON_DP.dp),
        enabled = enabled,
        shape = RoundedCornerShape(Tokens.SHAPE_RADIUS_BUTTON_DP.dp),
        colors = ButtonDefaults.buttonColors(
            // the darker blue of the light theme in both themes, so white text keeps a contrast of 4.5
            containerColor = if (primary) Color(Tokens.COLOR_ACCENT_TEXT_LIGHT) else MaterialTheme.colorScheme.secondaryContainer,
            contentColor = if (primary) Color.White else MaterialTheme.colorScheme.onSurface,
        )
    ) { Text(text, textAlign = TextAlign.Center) }
}

@Preview
@Composable
private fun Preview() {
    Theme(previewDark) {
        ThreeButtonAlertDialog(
            onDismissRequest = {},
            onConfirmed = { },
            content = { Text("hello") },
            title = { Text("title") },
            neutralButtonText = "Default"
        )
    }
}

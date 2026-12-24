// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import helium314.keyboard.design.Tokens
import helium314.keyboard.latin.BuildConfig
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.Links
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.NextScreenIcon
import helium314.keyboard.latin.utils.Theme
import helium314.keyboard.latin.utils.previewDark
import helium314.keyboard.settings.LocalTabBarSpace
import helium314.keyboard.settings.LocalTabVisible
import helium314.keyboard.settings.SearchSettingsScreen
import helium314.keyboard.settings.Setting
import helium314.keyboard.settings.SettingsDestination
import helium314.keyboard.settings.SettingsTab
import helium314.keyboard.settings.SettingsWithoutKey
import helium314.keyboard.settings.TabBar
import helium314.keyboard.settings.tabBarHeight
import helium314.keyboard.settings.initPreview
import helium314.keyboard.settings.preferences.BackupRestorePreference
import helium314.keyboard.settings.preferences.Preference
import helium314.keyboard.settings.preferences.PreferenceCard
import helium314.keyboard.settings.preferences.SwitchPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun MainSettingsScreen(onClickBack: () -> Unit) {
    val tabs = remember { listOf(
        SettingsTab(R.string.settings_screen_appearance, R.drawable.ic_tab_appearance) { AppearanceScreen(onClickBack) },
        SettingsTab(R.string.settings_tab_typing, R.drawable.ic_tab_typing) { PreferencesScreen(onClickBack) },
        SettingsTab(R.string.settings_tab_languages, R.drawable.ic_tab_languages) { LanguageScreen(onClickBack) },
        SettingsTab(R.string.settings_tab_more, R.drawable.ic_tab_more) { MoreScreen(onClickBack) },
    ) }
    val pagerState = rememberPagerState { tabs.size }
    val scope = rememberCoroutineScope()
    // Creating a tab takes longer than a frame. So do it before the user switches tabs, one by one, and keep them.
    var preparedTabs by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (preparedTabs < tabs.lastIndex) {
            delay(150)
            snapshotFlow { pagerState.isScrollInProgress }.first { !it }
            preparedTabs++
        }
    }
    val backdrop = rememberGraphicsLayer()
    val margin = Tokens.SPACE_TAB_BAR_MARGIN_DP.dp
    val barHeight = tabBarHeight()
    val fadeHeight = barHeight + margin * 2
    val page = MaterialTheme.colorScheme.background
    Box {
        CompositionLocalProvider(LocalTabBarSpace provides barHeight + margin) {
            HorizontalPager(pagerState, beyondViewportPageCount = preparedTabs, modifier = Modifier.drawWithContent {
                backdrop.record { this@drawWithContent.drawContent() }
                drawLayer(backdrop)
                // content fades out below the tab bar
                drawRect(Brush.verticalGradient(listOf(Color.Transparent, page), startY = size.height - fadeHeight.toPx()))
            }) { page ->
                CompositionLocalProvider(LocalTabVisible provides { pagerState.settledPage == page }) { tabs[page].screen() }
            }
        }
        TabBar(
            tabs = tabs,
            position = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
            selected = { pagerState.targetPage },
            onSelect = { scope.launch { pagerState.animateScrollToPage(it) } },
            onDrag = { scope.launch { pagerState.scrollToPage(it.roundToInt(), it - it.roundToInt()) } },
            backdrop = backdrop,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets(bottom = margin)))
        )
    }
}

@Composable
private fun MoreScreen(onClickBack: () -> Unit) {
    SearchSettingsScreen(
        onClickBack = onClickBack,
        title = stringResource(R.string.settings_tab_more),
        settings = listOf(
            Settings.PREF_ENABLE_HARDWARE_KEYBOARD,
            SettingsWithoutKey.BACKUP_RESTORE,
            R.string.settings_screen_about,
            SettingsWithoutKey.VERSION,
            SettingsWithoutKey.LICENSE,
            SettingsWithoutKey.GITHUB,
        ),
        header = {
            PreferenceCard {
                ScreenLink(R.string.dictionary_settings_category, null, SettingsDestination.Dictionaries)
            }
        }
    )
}

fun createMoreSettings(context: Context) = listOf(
    Setting(context, Settings.PREF_ENABLE_HARDWARE_KEYBOARD, R.string.prefs_enable_hardware_keyboard) {
        SwitchPreference(it, Defaults.PREF_ENABLE_HARDWARE_KEYBOARD)
    },
    Setting(context, SettingsWithoutKey.BACKUP_RESTORE, R.string.backup_restore_title) {
        BackupRestorePreference(it)
    },
    Setting(context, SettingsWithoutKey.VERSION, R.string.version) {
        Preference(name = it.title, description = BuildConfig.VERSION_NAME, onClick = { })
    },
    Setting(context, SettingsWithoutKey.LICENSE, R.string.license, R.string.gnu_gpl) {
        val ctx = LocalContext.current
        Preference(
            name = it.title,
            description = it.description,
            onClick = {
                val intent = Intent()
                intent.data = Links.LICENSE.toUri()
                intent.action = Intent.ACTION_VIEW
                ctx.startActivity(intent)
            }
        )
    },
    Setting(context, SettingsWithoutKey.GITHUB, R.string.about_github_link) {
        val ctx = LocalContext.current
        Preference(
            name = it.title,
            description = it.description,
            onClick = {
                val intent = Intent()
                intent.data = Links.GITHUB.toUri()
                intent.action = Intent.ACTION_VIEW
                ctx.startActivity(intent)
            }
        )
    },
)

@Composable
fun ScreenLink(title: Int, @DrawableRes icon: Int?, destination: String) {
    Preference(stringResource(title), { SettingsDestination.navigateTo(destination) }, icon = icon) { NextScreenIcon() }
}

@Preview
@Composable
private fun PreviewScreen() {
    initPreview(LocalContext.current)
    Theme(previewDark) {
        Surface {
            MainSettingsScreen {}
        }
    }
}

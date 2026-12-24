// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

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
import helium314.keyboard.design.Tokens
import helium314.keyboard.latin.R
import helium314.keyboard.latin.utils.JniUtils
import helium314.keyboard.latin.utils.NextScreenIcon
import helium314.keyboard.latin.utils.Theme
import helium314.keyboard.latin.utils.previewDark
import helium314.keyboard.settings.LocalTabBarSpace
import helium314.keyboard.settings.LocalTabVisible
import helium314.keyboard.settings.SearchSettingsScreen
import helium314.keyboard.settings.SettingsDestination
import helium314.keyboard.settings.SettingsTab
import helium314.keyboard.settings.TabBar
import helium314.keyboard.settings.initPreview
import helium314.keyboard.settings.preferences.Preference
import helium314.keyboard.settings.preferences.PreferenceCard
import helium314.keyboard.settings.screens.gesturedata.END_DATE_EPOCH_MILLIS
import helium314.keyboard.settings.screens.gesturedata.TWO_WEEKS_IN_MILLIS
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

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
    val fadeHeight = Tokens.SIZE_TAB_BAR_HEIGHT_DP.dp + margin * 2
    val page = MaterialTheme.colorScheme.background
    Box {
        CompositionLocalProvider(LocalTabBarSpace provides Tokens.SIZE_TAB_BAR_HEIGHT_DP.dp + margin) {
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
        settings = emptyList(),
        header = {
            PreferenceCard {
                ScreenLink(R.string.dictionary_settings_category, R.drawable.ic_dictionary, SettingsDestination.Dictionaries)
                ScreenLink(R.string.settings_screen_secondary_layouts, R.drawable.ic_settings_layout, SettingsDestination.Layouts)
                // we don't even show the menu if data gathering phase ended more than 2 weeks ago
                if (JniUtils.sHaveGestureLib && System.currentTimeMillis() < END_DATE_EPOCH_MILLIS + TWO_WEEKS_IN_MILLIS)
                    ScreenLink(R.string.gesture_data_screen, R.drawable.ic_settings_gesture, SettingsDestination.DataGathering)
            }
            PreferenceCard {
                ScreenLink(R.string.settings_screen_advanced, R.drawable.ic_settings_advanced, SettingsDestination.Advanced)
                ScreenLink(R.string.settings_screen_about, R.drawable.ic_settings_about, SettingsDestination.About)
            }
        }
    )
}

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

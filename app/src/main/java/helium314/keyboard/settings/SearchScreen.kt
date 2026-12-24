// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import helium314.keyboard.design.Tokens
import helium314.keyboard.latin.R
import helium314.keyboard.latin.utils.BackButton
import helium314.keyboard.latin.utils.CloseIcon
import helium314.keyboard.latin.utils.SearchIcon
import helium314.keyboard.settings.preferences.CardItem
import helium314.keyboard.settings.preferences.PreferenceCard
import helium314.keyboard.settings.preferences.PreferenceCategory

@Composable
fun SearchSettingsScreen(
    onClickBack: () -> Unit,
    title: String,
    settings: List<Any?>,
    header: @Composable ColumnScope.() -> Unit = {}, // above the settings
    content: @Composable (ColumnScope.() -> Unit)? = null // overrides settings if not null
) {
    SearchScreen(
        onClickBack = onClickBack,
        title = { Text(title) },
        content = {
            if (content != null) content()
            else {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
                ) { innerPadding ->
                    Column(
                        Modifier.verticalScroll(rememberScrollState()).padding(innerPadding).padding(bottom = LocalTabBarSpace.current)
                    ) {
                        header()
                        settings.groupByHeader().forEach { (header, keys) ->
                            if (header != null) PreferenceCategory(stringResource(header))
                            if (keys.any { it != null }) PreferenceCard {
                                keys.forEach {
                                    // this only animates appearing prefs
                                    // a solution would be using a list(visible to key)
                                    AnimatedVisibility(visible = it != null) {
                                        if (it != null)
                                            SettingsActivity.settingsContainer[it]?.Preference()
                                    }
                                }
                            }
                        }
                    }
                    // LazyColumn has janky scroll for a while, so just use a "normal" Column
                }
            }
        },
        filteredItems = { SettingsActivity.settingsContainer.filter(it) },
        itemContent = { it.Preference() }
    )
}

/** Space at the bottom that is covered by the tab bar, 0 on screens without it. */
val LocalTabBarSpace = compositionLocalOf { 0.dp }

/** Whether the tab with this screen is the current one, tabs exist even if they are not visible. */
val LocalTabVisible = compositionLocalOf { { true } }

/** Headers are string resources, everything else belongs to the header above. */
private fun List<Any?>.groupByHeader(): List<Pair<Int?, List<Any?>>> {
    val groups = mutableListOf<Pair<Int?, MutableList<Any?>>>(null to mutableListOf())
    forEach { if (it is Int) groups.add(it to mutableListOf()) else groups.last().second.add(it) }
    return groups
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <T: Any?> SearchScreen(
    onClickBack: () -> Unit,
    title: @Composable () -> Unit,
    filteredItems: (String) -> List<T>,
    itemContent: @Composable (T) -> Unit,
    icon: @Composable (() -> Unit)? = null,
    menu: List<Pair<String, () -> Unit>>? = null,
    content: @Composable (ColumnScope.() -> Unit)? = null,
) {
    // searchText and showSearch should have the same remember or rememberSaveable
    // saveable survives orientation changes and switching between screens, but shows the
    // keyboard in unexpected situations such as going back from another screen, which is rather annoying
    var searchText by remember { mutableStateOf(TextFieldValue()) }
    var showSearch by remember { mutableStateOf(false) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val isTab = LocalTabBarSpace.current > 0.dp
    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
    )
    { innerPadding ->
        Column(Modifier.fillMaxSize().padding(innerPadding)) {

            fun setShowSearch(value: Boolean) {
                showSearch = value
                if (!value) searchText = TextFieldValue()
            }
            val isVisible = LocalTabVisible.current
            LaunchedEffect(isVisible) {
                snapshotFlow(isVisible).collect { if (!it) setShowSearch(false) }
            }
            // tabs have nothing to go back to, and must not handle it for each other
            BackHandler(enabled = !isTab || showSearch) {
                if (showSearch || searchText.text.isNotEmpty()) setShowSearch(false)
                else onClickBack()
            }
            Surface(
                color = MaterialTheme.colorScheme.background,
            ) {
                Column {
                    val navigationIcon = @Composable {
                        if (showSearch || !isTab) BackButton {
                            if (showSearch) setShowSearch(false)
                            else onClickBack()
                        }
                    }
                    val actions: @Composable RowScope.() -> Unit = {
                            if (icon == null)
                                IconButton(onClick = { setShowSearch(!showSearch) }) { SearchIcon() }
                            else
                                icon()
                            if (menu != null)
                                Box {
                                    var showMenu by remember { mutableStateOf(false) }
                                    IconButton(
                                        onClick = { showMenu = true }
                                    ) { Icon(painterResource(R.drawable.ic_arrow_left), "menu", Modifier.rotate(-90f)) }
                                    DropdownMenu(
                                        expanded = showMenu,
                                        onDismissRequest = { showMenu = false }
                                    ) {
                                        menu.forEach {
                                            DropdownMenuItem(
                                                text = { Text(it.first) },
                                                onClick = { showMenu = false; it.second() }
                                            )
                                        }
                                    }
                                }
                    }
                    val colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.background)
                    if (showSearch) TopAppBar(
                        title = { SearchField(searchText) { searchText = it } },
                        navigationIcon = navigationIcon,
                        expandedHeight = 64.dp,
                        windowInsets = WindowInsets(0),
                        colors = colors
                    )
                    else LargeTopAppBar(
                        title = {
                            // aligned with the text in cards, except next to the back button
                            val isLarge = LocalTextStyle.current.fontSize.value == Tokens.TYPE_TITLE_SP
                            val margin = Tokens.SPACE_CARD_MARGIN_DP.dp
                            Box(Modifier.padding(start = if (isLarge || isTab) margin else 0.dp)) { title() }
                        },
                        navigationIcon = navigationIcon,
                        actions = actions,
                        collapsedHeight = 56.dp,
                        expandedHeight = 116.dp,
                        windowInsets = WindowInsets(0),
                        colors = colors,
                        scrollBehavior = scrollBehavior
                    )
                }
            }
            CompositionLocalProvider(LocalTextStyle provides MaterialTheme.typography.bodyLarge) {
                if (searchText.text.isBlank() && content != null) {
                    Column {
                        content()
                    }
                } else {
                    val items = filteredItems(searchText.text)
                    Scaffold(
                        contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
                    ) { innerPadding ->
                        val bottom = innerPadding.calculateBottomPadding() + LocalTabBarSpace.current
                        LazyColumn(contentPadding = PaddingValues(bottom = bottom)) {
                            itemsIndexed(items) { index, item ->
                                CardItem(index == 0, index == items.lastIndex) { itemContent(item) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Text field inside the top bar that requests focus when it appears. */
@Composable
private fun SearchField(search: TextFieldValue, onSearchChange: (TextFieldValue) -> Unit) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }
    val colors = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge
    BasicTextField(
        value = search,
        onValueChange = onSearchChange,
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = Tokens.SPACE_CARD_MARGIN_DP.dp)
            .focusRequester(focusRequester),
        singleLine = true,
        textStyle = style.merge(contentTextDirectionStyle).copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
    ) { textField ->
        Row(
            Modifier.height(44.dp).clip(CircleShape).background(colors.surfaceContainer).padding(start = Tokens.SPACE_CARD_PADDING_DP.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f)) {
                if (search.text.isEmpty()) Text(stringResource(R.string.label_search_key), style = style, color = colors.onSurfaceVariant)
                textField()
            }
            if (search.text.isNotEmpty())
                IconButton({ onSearchChange(TextFieldValue()) }) { CloseIcon(R.string.delete) }
        }
    }
}

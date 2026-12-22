package com.nlauncher.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nlauncher.app.data.AppCategory
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.AppIconAssets
import com.nlauncher.app.data.DrawerLayoutMode
import com.nlauncher.app.data.LauncherSettings
import com.nlauncher.app.data.PackageNotificationInfo
import com.nlauncher.app.data.SearchEngine
import com.nlauncher.app.ui.components.AppIconTile
import kotlinx.coroutines.launch

@Composable
fun AppDrawerSheet(
    apps: List<AppEntry>,
    suggestedApps: List<AppEntry>,
    badges: Map<String, PackageNotificationInfo>,
    settings: LauncherSettings,
    launchCounts: Map<String, Int>,
    getAssets: (AppEntry) -> AppIconAssets?,
    openKeyboardImmediately: Boolean,
    hiddenUnlocked: Boolean,
    onRequestUnlockHidden: () -> Unit,
    onClose: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onOpenSettings: () -> Unit,
    onWebSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by remember { mutableStateOf("") }
    var selectedWorkTab by remember { mutableIntStateOf(0) } // 0=Personal, 1=Work, 2=Hidden
    var selectedCategory by remember { mutableStateOf<AppCategory?>(null) }
    var activeFastLetter by remember { mutableStateOf<Char?>(null) }

    val focusRequester = remember { FocusRequester() }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(openKeyboardImmediately) {
        if (openKeyboardImmediately) {
            kotlinx.coroutines.delay(220L)
            runCatching { focusRequester.requestFocus() }
        }
    }

    val hasWorkProfile = remember(apps) { apps.any { it.isWorkProfile } }
    val hiddenApps = remember(apps, settings.hiddenPackages) {
        apps.filter { it.packageName in settings.hiddenPackages }
    }

    val baseApps = remember(apps, selectedWorkTab, hiddenUnlocked, settings.hiddenPackages, selectedCategory, settings.drawerLayoutMode) {
        when (selectedWorkTab) {
            1 -> apps.filter { it.isWorkProfile && it.packageName !in settings.hiddenPackages }
            2 -> if (hiddenUnlocked) hiddenApps else emptyList()
            else -> apps.filter { !it.isWorkProfile && it.packageName !in settings.hiddenPackages }
        }.let { list ->
            if (settings.drawerLayoutMode == DrawerLayoutMode.CATEGORIZED && selectedCategory != null) {
                list.filter { it.category == selectedCategory }
            } else {
                list
            }
        }
    }

    val displayedApps = remember(baseApps, query, launchCounts) {
        if (query.isBlank()) baseApps else SearchEngine.filterAndRankApps(baseApps, query, launchCounts)
    }

    val letters = remember(baseApps) {
        baseApps.mapNotNull { it.label.firstOrNull()?.uppercaseChar() }.distinct().sorted()
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
        modifier = modifier.fillMaxSize(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Pixel Top Search Bar inside App Drawer
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        tonalElevation = 2.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        TextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Search your phone & apps") },
                            singleLine = true,
                            leadingIcon = {
                                IconButton(onClick = onClose) {
                                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                                }
                            },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (query.isNotEmpty()) {
                                        IconButton(onClick = { query = "" }) {
                                            Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                                        }
                                    }
                                    IconButton(onClick = onOpenSettings) {
                                        Icon(Icons.Rounded.Settings, contentDescription = "N Launcher Settings")
                                    }
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = {
                                    val first = displayedApps.firstOrNull()
                                    if (first != null && query.isNotBlank()) {
                                        onLaunchApp(first)
                                    } else if (query.isNotBlank()) {
                                        onWebSearch(query)
                                    }
                                },
                            ),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester),
                        )
                    }

                    if (hiddenApps.isNotEmpty()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = {
                                if (selectedWorkTab == 2) {
                                    selectedWorkTab = 0
                                } else if (hiddenUnlocked || !settings.protectHiddenWithBiometric) {
                                    selectedWorkTab = 2
                                } else {
                                    onRequestUnlockHidden()
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = "Hidden apps",
                                tint = if (selectedWorkTab == 2) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Personal / Work Profile tabs (Pixel style)
                if (hasWorkProfile) {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                    ) {
                        SegmentedButton(
                            selected = selectedWorkTab == 0,
                            onClick = { selectedWorkTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                        ) { Text("Personal") }
                        SegmentedButton(
                            selected = selectedWorkTab == 1,
                            onClick = { selectedWorkTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                        ) { Text("Work") }
                    }
                }

                // Optional Category filter chips
                if (settings.drawerLayoutMode == DrawerLayoutMode.CATEGORIZED && query.isBlank()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = { Text("All") },
                        )
                        AppCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text(cat.label) },
                            )
                        }
                    }
                }

                // Main App Grid
                val cols = settings.gridColumns
                LazyVerticalGrid(
                    state = gridState,
                    columns = GridCells.Fixed(cols),
                    contentPadding = PaddingValues(start = 12.dp, end = 24.dp, top = 6.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    // Suggested Apps row at top (Pixel feature)
                    if (settings.drawerSuggestions && query.isBlank() && selectedWorkTab == 0 && selectedCategory == null && suggestedApps.isNotEmpty()) {
                        item(span = { GridItemSpan(cols) }) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 4.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                ) {
                                    suggestedApps.take(cols).forEach { app ->
                                        AppIconTile(
                                            app = app,
                                            assets = getAssets(app),
                                            notificationCount = badges[app.packageName]?.count ?: 0,
                                            badgeStyle = settings.notificationBadgeStyle,
                                            iconShape = settings.iconShape,
                                            themedIcons = settings.themedIcons,
                                            iconSize = (50f * settings.iconScale).dp,
                                            showLabel = true,
                                            allowLongNames = settings.drawerShowLongNames,
                                            onWallpaper = false,
                                            onClick = { onLaunchApp(app) },
                                            onLongClick = { onLongPressApp(app) },
                                            modifier = Modifier.weight(1f),
                                        )
                                    }
                                }
                            }
                        }

                        item(span = { GridItemSpan(cols) }) {
                            HorizontalDivider(
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f),
                                modifier = Modifier.padding(horizontal = 8.dp),
                            )
                        }
                    }

                    items(displayedApps, key = { it.key }) { app ->
                        AppIconTile(
                            app = app,
                            assets = getAssets(app),
                            notificationCount = badges[app.packageName]?.count ?: 0,
                            badgeStyle = settings.notificationBadgeStyle,
                            iconShape = settings.iconShape,
                            themedIcons = settings.themedIcons,
                            iconSize = (52f * settings.iconScale).dp,
                            showLabel = true,
                            allowLongNames = settings.drawerShowLongNames,
                            onWallpaper = false,
                            onClick = { onLaunchApp(app) },
                            onLongClick = { onLongPressApp(app) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    if (query.isNotBlank()) {
                        item(span = { GridItemSpan(cols) }) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { onWebSearch(query) },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "Search Google for \"$query\"",
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // A-Z Fast Scroller Rail on right edge
            if (query.isBlank() && letters.size > 3) {
                var railHeightPx by remember { mutableIntStateOf(1) }
                Column(
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(0.72f)
                        .width(22.dp)
                        .padding(end = 2.dp)
                        .onSizeChanged { railHeightPx = it.height.coerceAtLeast(1) }
                        .pointerInput(letters, displayedApps) {
                            detectVerticalDragGestures(
                                onDragEnd = { activeFastLetter = null },
                                onDragCancel = { activeFastLetter = null },
                            ) { change, _ ->
                                val fraction = (change.position.y / railHeightPx.toFloat()).coerceIn(0f, 0.999f)
                                val letterIdx = (fraction * letters.size).toInt().coerceIn(0, letters.lastIndex)
                                val targetChar = letters[letterIdx]
                                activeFastLetter = targetChar
                                val appIdx = displayedApps.indexOfFirst {
                                    it.label.firstOrNull()?.uppercaseChar() == targetChar
                                }
                                if (appIdx >= 0) {
                                    scope.launch { gridState.scrollToItem(appIdx) }
                                }
                            }
                        },
                ) {
                    letters.forEach { ch ->
                        Text(
                            text = ch.toString(),
                            fontSize = 10.sp,
                            fontWeight = if (activeFastLetter == ch) FontWeight.Bold else FontWeight.Medium,
                            color = if (activeFastLetter == ch) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.clickable {
                                val appIdx = displayedApps.indexOfFirst {
                                    it.label.firstOrNull()?.uppercaseChar() == ch
                                }
                                if (appIdx >= 0) {
                                    scope.launch { gridState.scrollToItem(appIdx) }
                                }
                            },
                        )
                    }
                }
            }

            // Floating Material 3 Fast-Scroll Letter Bubble
            activeFastLetter?.let { ch ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 42.dp)
                        .size(56.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = ch.toString(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

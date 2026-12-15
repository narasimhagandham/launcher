package com.nlauncher.app.ui.screens

import android.appwidget.AppWidgetHostView
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.provider.Settings
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.AppIconAssets
import com.nlauncher.app.data.AtAGlanceState
import com.nlauncher.app.data.BottomSearchBarMode
import com.nlauncher.app.data.HomeItem
import com.nlauncher.app.data.LauncherSettings
import com.nlauncher.app.data.LeftFeedMode
import com.nlauncher.app.data.PackageNotificationInfo
import com.nlauncher.app.data.SwipeDownAction
import com.nlauncher.app.data.WidgetHostController
import com.nlauncher.app.ui.components.AppIconTile
import com.nlauncher.app.ui.components.AtAGlanceWidget
import com.nlauncher.app.ui.components.FolderIconTile
import com.nlauncher.app.ui.components.GoogleGLogo
import com.nlauncher.app.ui.components.PixelGoogleSearchBar
import com.nlauncher.app.ui.components.PixelSearchIntents
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    apps: List<AppEntry>,
    suggestedApps: List<AppEntry>,
    homeItems: List<HomeItem>,
    dockSlots: List<AppEntry?>,
    pinnedDockKeys: Set<String>,
    badges: Map<String, PackageNotificationInfo>,
    atAGlance: AtAGlanceState,
    settings: LauncherSettings,
    quickNote: String,
    listenerConnected: Boolean,
    widgetHost: WidgetHostController,
    getAssets: (AppEntry) -> AppIconAssets?,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry, String?) -> Unit,
    onOpenFolder: (HomeItem.Folder) -> Unit,
    movingItemId: String?,
    onMovingItemChange: (String?) -> Unit,
    onMoveHomeItem: (String, Int, Int, Int) -> Unit,
    onRemoveHomeItem: (String) -> Unit,
    onOpenAppDrawer: () -> Unit,
    onOpenUniversalSearch: () -> Unit,
    onExpandNotifications: () -> Unit,
    onDoubleTapLock: () -> Unit,
    onOpenWidgetsPicker: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onOpenNotificationAccessSettings: () -> Unit,
    onBindGoogleSearchWidget: () -> Unit,
    onSwitchBottomSearchMode: (BottomSearchBarMode) -> Unit,
    onRefreshWeather: () -> Unit,
    onQuickNoteChange: (String) -> Unit,
    goToHomeSignal: Int,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val hasFeedPage = settings.leftFeedMode == LeftFeedMode.GLANCE_FEED
    val feedOffset = if (hasFeedPage) 1 else 0
    var extraEmptyPages by remember { mutableIntStateOf(0) }
    val maxHomePage = remember(homeItems, extraEmptyPages) {
        maxOf(0, homeItems.maxOfOrNull { it.page } ?: 0, extraEmptyPages)
    }
    val totalPagerPages = feedOffset + maxHomePage + 1

    val pagerState = rememberPagerState(
        initialPage = feedOffset,
        pageCount = { totalPagerPages },
    )

    // Return to main Home page (page 0) when Home button is pressed
    LaunchedEffect(goToHomeSignal, feedOffset) {
        if (goToHomeSignal > 0 && pagerState.currentPage != feedOffset) {
            pagerState.animateScrollToPage(feedOffset)
        }
    }

    var showHomeMenu by remember { mutableStateOf(false) }
    var showSearchBarMenu by remember { mutableStateOf(false) }
    var bannerDismissed by remember { mutableStateOf(false) }

    val appMap = remember(apps) { apps.associateBy { it.key } }
    val appByPkg = remember(apps) { apps.groupBy { it.packageName }.mapValues { it.value.first() } }

    fun resolveApp(packageName: String, key: String): AppEntry? =
        appMap[key] ?: appByPkg[packageName]

    val currentWorkspacePage = (pagerState.currentPage - feedOffset).coerceAtLeast(0)
    val onFeedPage = hasFeedPage && pagerState.currentPage == 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = settings.wallpaperDimScrim)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Optional gentle Notification Access tip pill on Moto G05
            androidx.compose.animation.AnimatedVisibility(
                visible = !listenerConnected && !bannerDismissed && !onFeedPage && settings.notificationBadgeStyle.name != "NONE",
                enter = fadeIn(),
                exit = fadeOut(),
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    ) {
                        Icon(
                            Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Enable notification counts on icons",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = onOpenNotificationAccessSettings) {
                            Text("Enable", fontSize = 12.sp)
                        }
                        IconButton(onClick = { bannerDismissed = true }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }

            // Moving item mode bar
            androidx.compose.animation.AnimatedVisibility(visible = movingItemId != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    ) {
                        Icon(Icons.Rounded.OpenWith, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Tap any cell to move (or drop onto an app to make a folder)",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { onMovingItemChange(null) }) {
                            Text("Cancel")
                        }
                    }
                }
            }

            // Main Workspace Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(settings.swipeDownAction, settings.doubleTapToLock) {
                        var dragAccum = 0f
                        detectVerticalDragGestures(
                            onDragStart = { dragAccum = 0f },
                            onVerticalDrag = { _, dragAmount -> dragAccum += dragAmount },
                            onDragEnd = {
                                if (!onFeedPage) {
                                    when {
                                        dragAccum < -65f -> onOpenAppDrawer()
                                        dragAccum > 65f -> {
                                            when (settings.swipeDownAction) {
                                                SwipeDownAction.NOTIFICATIONS -> onExpandNotifications()
                                                SwipeDownAction.SEARCH -> onOpenUniversalSearch()
                                                SwipeDownAction.NONE -> Unit
                                            }
                                        }
                                    }
                                }
                            },
                        )
                    },
            ) { pagerIndex ->
                if (hasFeedPage && pagerIndex == 0) {
                    GlanceFeedPage(
                        atAGlance = atAGlance,
                        suggestedApps = suggestedApps,
                        badges = badges,
                        badgeStyle = settings.notificationBadgeStyle,
                        iconShape = settings.iconShape,
                        themedIcons = settings.themedIcons,
                        quickNote = quickNote,
                        getAssets = getAssets,
                        onQuickNoteChange = onQuickNoteChange,
                        onRefreshWeather = onRefreshWeather,
                        onOpenGoogleDiscover = { PixelSearchIntents.launchGoogleSearchApp(context) },
                        onOpenNotificationsSettings = onOpenNotificationAccessSettings,
                        listenerConnected = listenerConnected,
                        onLaunchApp = onLaunchApp,
                        onLongPressApp = { onLongPressApp(it, null) },
                    )
                } else {
                    val workspacePage = pagerIndex - feedOffset
                    val pageItems = homeItems.filter { it.page == workspacePage }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(settings.doubleTapToLock) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (settings.doubleTapToLock) onDoubleTapLock()
                                    },
                                    onLongPress = {
                                        showHomeMenu = true
                                    },
                                )
                            }
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                    ) {
                        // Top Pixel At a Glance on Page 0
                        if (workspacePage == 0 && settings.atAGlanceEnabled) {
                            AtAGlanceWidget(
                                state = atAGlance,
                                onDateClick = {
                                    runCatching {
                                        val intent = Intent(Intent.ACTION_VIEW).apply {
                                            data = CalendarContract.CONTENT_URI.buildUpon().appendPath("time").build()
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(intent)
                                    }
                                },
                                onWeatherClick = {
                                    onRefreshWeather()
                                    PixelSearchIntents.launchGoogleSearchApp(context, "weather")
                                },
                                onAlarmClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                },
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // Grid Area
                        val startRow = if (workspacePage == 0 && settings.atAGlanceEnabled) 1 else 0
                        val visibleRows = (settings.gridRows - startRow).coerceAtLeast(3)

                        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            val cellHeight = (maxHeight / visibleRows).coerceAtLeast(72.dp)

                            Column(
                                verticalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                for (r in startRow until settings.gridRows) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(cellHeight),
                                    ) {
                                        for (c in 0 until settings.gridColumns) {
                                            val item = pageItems.firstOrNull { it.row == r && it.col == c }
                                            Box(
                                                contentAlignment = Alignment.TopCenter,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(cellHeight)
                                                    .let { base ->
                                                        if (movingItemId != null) {
                                                            base
                                                                .clip(RoundedCornerShape(16.dp))
                                                                .border(
                                                                    1.dp,
                                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                                                                    RoundedCornerShape(16.dp),
                                                                )
                                                                .clickable {
                                                                    val id = movingItemId ?: return@clickable
                                                                    onMoveHomeItem(id, workspacePage, r, c)
                                                                    onMovingItemChange(null)
                                                                }
                                                        } else {
                                                            base
                                                        }
                                                    },
                                            ) {
                                                when (item) {
                                                    is HomeItem.App -> {
                                                        val entry = resolveApp(item.appRef.packageName, item.appRef.key)
                                                        if (entry != null && entry.packageName !in settings.hiddenPackages) {
                                                            AppIconTile(
                                                                app = entry,
                                                                assets = getAssets(entry),
                                                                notificationCount = badges[entry.packageName]?.count ?: 0,
                                                                badgeStyle = settings.notificationBadgeStyle,
                                                                iconShape = settings.iconShape,
                                                                themedIcons = settings.themedIcons,
                                                                iconSize = (54f * settings.iconScale).dp,
                                                                showLabel = settings.showHomeLabels,
                                                                allowLongNames = false,
                                                                onWallpaper = true,
                                                                onClick = {
                                                                    if (movingItemId != null) {
                                                                        onMoveHomeItem(movingItemId, workspacePage, r, c)
                                                                        onMovingItemChange(null)
                                                                    } else {
                                                                        onLaunchApp(entry)
                                                                    }
                                                                },
                                                                onLongClick = {
                                                                    if (movingItemId == null) {
                                                                        onLongPressApp(entry, item.id)
                                                                    }
                                                                },
                                                                modifier = Modifier.fillMaxWidth(),
                                                            )
                                                        }
                                                    }

                                                    is HomeItem.Folder -> {
                                                        val resolved = item.items.mapNotNull { ref ->
                                                            resolveApp(ref.packageName, ref.key)
                                                        }.filter { it.packageName !in settings.hiddenPackages }
                                                        val totalBadge = resolved.sumOf { badges[it.packageName]?.count ?: 0 }
                                                        FolderIconTile(
                                                            folder = item,
                                                            resolvedApps = resolved,
                                                            getAssets = getAssets,
                                                            totalNotificationCount = totalBadge,
                                                            badgeStyle = settings.notificationBadgeStyle,
                                                            iconShape = settings.iconShape,
                                                            themedIcons = settings.themedIcons,
                                                            iconSize = (54f * settings.iconScale).dp,
                                                            showLabel = settings.showHomeLabels,
                                                            onClick = {
                                                                if (movingItemId != null) {
                                                                    onMoveHomeItem(movingItemId, workspacePage, r, c)
                                                                    onMovingItemChange(null)
                                                                } else {
                                                                    onOpenFolder(item)
                                                                }
                                                            },
                                                            onLongClick = { onMovingItemChange(item.id) },
                                                            modifier = Modifier.fillMaxWidth(),
                                                        )
                                                    }

                                                    is HomeItem.Widget -> {
                                                        // Rendered in widget strip below or inline compact preview
                                                        Surface(
                                                            shape = RoundedCornerShape(16.dp),
                                                            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f),
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .padding(2.dp)
                                                                .combinedClickable(
                                                                    onClick = {},
                                                                    onLongClick = { onRemoveHomeItem(item.id) },
                                                                ),
                                                        ) {
                                                            AndroidView(
                                                                factory = { ctx ->
                                                                    widgetHost.createHostView(ctx, item.appWidgetId)
                                                                        ?: AppWidgetHostView(ctx)
                                                                },
                                                                modifier = Modifier.fillMaxSize(),
                                                            )
                                                        }
                                                    }

                                                    null -> Unit
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Dock + Persistent Pixel Google Search Bar (hidden on Glance Feed page)
            if (!onFeedPage) {
                // Workspace Page Indicator Dots
                if (maxHomePage > 0) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 4.dp),
                    ) {
                        for (p in 0..maxHomePage) {
                            val active = p == currentWorkspacePage
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .size(width = if (active) 16.dp else 6.dp, height = 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) Color.White else Color.White.copy(alpha = 0.45f),
                                    ),
                            )
                        }
                    }
                }

                // Pixel Dock (with optional Material 3 frosted glass container)
                val dockModifier = if (settings.frostedDockPill) {
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.46f))
                        .border(
                            1.dp,
                            Color.White.copy(alpha = 0.20f),
                            RoundedCornerShape(28.dp),
                        )
                        .padding(horizontal = 8.dp, vertical = 8.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 4.dp)
                }

                Row(
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = dockModifier,
                ) {
                    dockSlots.forEach { slotApp ->
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.weight(1f),
                        ) {
                            if (slotApp != null) {
                                val isSuggested = settings.dockSuggestions && slotApp.key !in pinnedDockKeys &&
                                    dockSlots.count { it != null } > pinnedDockKeys.size
                                AppIconTile(
                                    app = slotApp,
                                    assets = getAssets(slotApp),
                                    notificationCount = badges[slotApp.packageName]?.count ?: 0,
                                    badgeStyle = settings.notificationBadgeStyle,
                                    iconShape = settings.iconShape,
                                    themedIcons = settings.themedIcons,
                                    iconSize = (54f * settings.iconScale).dp,
                                    showLabel = false,
                                    allowLongNames = false,
                                    onWallpaper = true,
                                    isSuggested = isSuggested,
                                    onClick = { onLaunchApp(slotApp) },
                                    onLongClick = { onLongPressApp(slotApp, null) },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }

                // Bottom Google Search Area (Material 3 Pixel Bar OR Native Google AppWidget)
                when (settings.bottomSearchBarMode) {
                    BottomSearchBarMode.MATERIAL_PIXEL -> {
                        Spacer(modifier = Modifier.height(6.dp))
                        PixelGoogleSearchBar(
                            onBarClick = {
                                if (settings.searchBarAction.name == "GOOGLE_APP") {
                                    PixelSearchIntents.launchGoogleSearchApp(context)
                                } else {
                                    onOpenUniversalSearch()
                                }
                            },
                            onBarLongClick = { showSearchBarMenu = true },
                            onVoiceClick = { PixelSearchIntents.launchVoiceSearch(context) },
                            onLensClick = { PixelSearchIntents.launchGoogleLens(context) },
                            modifier = Modifier
                                .padding(horizontal = 14.dp)
                                .padding(bottom = 12.dp),
                        )
                    }

                    BottomSearchBarMode.GOOGLE_NATIVE_WIDGET -> {
                        Spacer(modifier = Modifier.height(6.dp))
                        val validWidget = remember(settings.bottomSearchWidgetId) {
                            settings.bottomSearchWidgetId >= 0 &&
                                widgetHost.getProviderInfo(settings.bottomSearchWidgetId) != null
                        }
                        if (validWidget) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp)
                                    .padding(bottom = 10.dp)
                                    .height(60.dp)
                                    .clip(RoundedCornerShape(30.dp))
                                    .combinedClickable(
                                        onClick = {},
                                        onLongClick = { showSearchBarMenu = true },
                                    ),
                            ) {
                                AndroidView(
                                    factory = { ctx ->
                                        (widgetHost.createHostView(ctx, settings.bottomSearchWidgetId)
                                            ?: AppWidgetHostView(ctx)).apply {
                                            val opts = Bundle()
                                            updateAppWidgetSize(opts, 340, 56, 400, 64)
                                        }
                                    },
                                    update = { view ->
                                        view.updateAppWidgetSize(Bundle(), 340, 56, 400, 64)
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp)
                                    .padding(bottom = 12.dp)
                                    .height(54.dp)
                                    .clip(CircleShape)
                                    .combinedClickable(
                                        onClick = onBindGoogleSearchWidget,
                                        onLongClick = { showSearchBarMenu = true },
                                    ),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                                ) {
                                    GoogleGLogo(modifier = Modifier.size(20.dp))
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = "Tap to attach Google native widget",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }

                    BottomSearchBarMode.HIDDEN -> {
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
            }
        }
    }

    if (showSearchBarMenu) {
        ModalBottomSheet(
            onDismissRequest = { showSearchBarMenu = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Bottom Search Bar",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
                HomeMenuRow(
                    icon = Icons.Rounded.Settings,
                    title = "Material 3 Pixel Bar",
                    subtitle = "N Universal Search, Voice & Google Lens",
                    onClick = {
                        showSearchBarMenu = false
                        onSwitchBottomSearchMode(BottomSearchBarMode.MATERIAL_PIXEL)
                    },
                )
                HomeMenuRow(
                    icon = Icons.Rounded.Widgets,
                    title = "Google Native Search Widget",
                    subtitle = "Use official Google App search bar widget",
                    onClick = {
                        showSearchBarMenu = false
                        onSwitchBottomSearchMode(BottomSearchBarMode.GOOGLE_NATIVE_WIDGET)
                        onBindGoogleSearchWidget()
                    },
                )
            }
        }
    }

    // Long-press empty Home Space -> Pixel Home Options Sheet
    if (showHomeMenu) {
        ModalBottomSheet(
            onDismissRequest = { showHomeMenu = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "N Launcher",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                HomeMenuRow(
                    icon = Icons.Rounded.Wallpaper,
                    title = "Wallpaper & style",
                    subtitle = "Change Moto G05 wallpaper & Material You colors",
                    onClick = {
                        showHomeMenu = false
                        onOpenWallpaperPicker()
                    },
                )
                HomeMenuRow(
                    icon = Icons.Rounded.Widgets,
                    title = "Widgets",
                    subtitle = "Add app widgets to your Home screen",
                    onClick = {
                        showHomeMenu = false
                        onOpenWidgetsPicker(currentWorkspacePage)
                    },
                )
                HomeMenuRow(
                    icon = Icons.Rounded.AddCircleOutline,
                    title = "Add Home page",
                    subtitle = "Create a new workspace page",
                    onClick = {
                        showHomeMenu = false
                        extraEmptyPages = maxHomePage + 1
                        scope.launch { pagerState.animateScrollToPage(feedOffset + extraEmptyPages) }
                    },
                )
                HomeMenuRow(
                    icon = Icons.Rounded.Settings,
                    title = "Home settings",
                    subtitle = "Grid, badges, At a Glance, search bar & gestures",
                    onClick = {
                        showHomeMenu = false
                        onOpenSettings()
                    },
                )
            }
        }
    }
}

@Composable
private fun HomeMenuRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

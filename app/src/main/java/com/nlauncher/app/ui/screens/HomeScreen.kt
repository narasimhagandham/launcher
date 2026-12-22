package com.nlauncher.app.ui.screens

import android.appwidget.AppWidgetHostView
import android.content.Intent
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.CalendarContract
import android.widget.Toast
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.drag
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.AppIconAssets
import com.nlauncher.app.data.AppRef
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
import com.nlauncher.app.ui.components.DockRow
import com.nlauncher.app.ui.components.FolderIconTile
import com.nlauncher.app.ui.components.GoogleGLogo
import com.nlauncher.app.ui.components.PixelGoogleSearchBar
import com.nlauncher.app.ui.components.PixelSearchIntents
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.hypot
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    apps: List<AppEntry>,
    homeItems: List<HomeItem>,
    dockItems: List<AppRef>,
    onMoveDockItem: (String, String) -> Unit,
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
    onMoveHomeItem: (String, Int, Int, Int) -> Unit,
    onResizeWidget: (String, Int, Int) -> Unit,
    onRemoveHomeItem: (String) -> Unit,
    onDeletePage: (Int) -> Unit,
    onToggleLockLayout: () -> Unit,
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
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current

    val hasFeedPage = false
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

    // Launch Google Discover automatically when swiping right into page 0 in GOOGLE_DISCOVER mode
    LaunchedEffect(pagerState.currentPage, pagerState.isScrollInProgress, settings.leftFeedMode) {
        if (!pagerState.isScrollInProgress &&
            settings.leftFeedMode == LeftFeedMode.GOOGLE_DISCOVER &&
            pagerState.currentPage == 0
        ) {
            val launched = PixelSearchIntents.launchGoogleDiscover(context)
            if (launched) {
                pagerState.scrollToPage(feedOffset)
            }
        }
    }

    var showHomeMenu by remember { mutableStateOf(false) }
    var showSearchBarMenu by remember { mutableStateOf(false) }
    var bannerDismissed by remember { mutableStateOf(false) }
    var pageToDelete by remember { mutableStateOf<Int?>(null) }
    var activeWidgetMenu by remember { mutableStateOf<HomeItem.Widget?>(null) }

    // Active finger-drag state
    var draggingItem by remember { mutableStateOf<HomeItem?>(null) }
    var dragPixelOffset by remember { mutableStateOf(Offset.Zero) }
    var hoverTargetCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }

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
        // Subtle top status bar contrast scrim so Time, Network, and Battery are always legible
        if (!onFeedPage) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.34f),
                                Color.Transparent,
                            ),
                        ),
                    ),
            )
        }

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

            // Main Workspace Pager
            HorizontalPager(
                state = pagerState,
                userScrollEnabled = draggingItem == null,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .pointerInput(settings.swipeDownAction, settings.doubleTapToLock, draggingItem) {
                        if (draggingItem != null) return@pointerInput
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
                    if (settings.leftFeedMode == LeftFeedMode.GOOGLE_DISCOVER) {
                        // Google Discover launch bridge page
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                            modifier = Modifier.fillMaxSize(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(28.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Explore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(54.dp),
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Google Discover",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Opening your Google feed...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                Button(
                                    onClick = {
                                        if (!PixelSearchIntents.launchGoogleDiscover(context)) {
                                            Toast.makeText(
                                                context,
                                                "Google App not found on device",
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    },
                                ) {
                                    Text("Open Google Discover")
                                }
                            }
                        }
                    } else {
                        GlanceFeedPage(
                            atAGlance = atAGlance,
                            badges = badges,
                            settings = settings,
                            quickNote = quickNote,
                            onQuickNoteChange = onQuickNoteChange,
                            onRefreshWeather = onRefreshWeather,
                            onOpenGoogleDiscover = { PixelSearchIntents.launchGoogleDiscover(context) },
                            onOpenNotificationsSettings = onOpenNotificationAccessSettings,
                            listenerConnected = listenerConnected,
                        )
                    }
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
                            Spacer(modifier = Modifier.height(6.dp))
                        }

                        // Grid Area supporting Apps, Folders, Multi-Cell Widgets & Finger Drag-and-Drop
                        val startRow = if (workspacePage == 0 && settings.atAGlanceEnabled) 1 else 0
                        val visibleRows = (settings.gridRows - startRow).coerceAtLeast(3)

                        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            val colWidth = maxWidth / settings.gridColumns
                            val cellHeight = (maxHeight / visibleRows).coerceAtLeast(72.dp)
                            val colWidthPx = with(density) { colWidth.toPx() }
                            val cellHeightPx = with(density) { cellHeight.toPx() }

                            Box(modifier = Modifier.fillMaxSize()) {
                                // Hover cell highlight during drag
                                hoverTargetCell?.let { (hr, hc) ->
                                    if (draggingItem != null && hr in startRow until settings.gridRows && hc in 0 until settings.gridColumns) {
                                        Box(
                                            modifier = Modifier
                                                .offset(x = colWidth * hc, y = cellHeight * (hr - startRow))
                                                .size(
                                                    width = colWidth * ((draggingItem as? HomeItem.Widget)?.spanX ?: 1),
                                                    height = cellHeight * ((draggingItem as? HomeItem.Widget)?.spanY ?: 1),
                                                )
                                                .padding(4.dp)
                                                .border(
                                                    width = 2.dp,
                                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                                    shape = RoundedCornerShape(18.dp),
                                                )
                                                .background(
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                                                    RoundedCornerShape(18.dp),
                                                ),
                                        )
                                    }
                                }

                                // 1. Render Multi-Cell Android Widgets
                                pageItems.filterIsInstance<HomeItem.Widget>().forEach { widget ->
                                    val wDp = colWidth * widget.spanX
                                    val hDp = cellHeight * widget.spanY
                                    val xDp = colWidth * widget.col
                                    val yDp = cellHeight * (widget.row - startRow).coerceAtLeast(0)
                                    // Widget content area = cell span minus the 4dp padding on each side
                                    val widthInt = (wDp.value - 8f).roundToInt().coerceAtLeast(40)
                                    val heightInt = (hDp.value - 8f).roundToInt().coerceAtLeast(40)

                                    Surface(
                                        shape = RoundedCornerShape(20.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.25f),
                                        modifier = Modifier
                                            .offset(x = xDp, y = yDp)
                                            .size(width = wDp, height = hDp)
                                            .zIndex(if (draggingItem?.id == widget.id) 20f else 0f)
                                            .graphicsLayer {
                                                if (draggingItem?.id == widget.id) {
                                                    translationX = dragPixelOffset.x
                                                    translationY = dragPixelOffset.y
                                                    scaleX = 1.03f
                                                    scaleY = 1.03f
                                                }
                                            }
                                            .padding(4.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            // Observe long-press in the Initial pass so the widget view cannot swallow it
                                            .pointerInput(widget.id, widget.row, widget.col, workspacePage) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                                    val pressed = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                                                        while (true) {
                                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                                            val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull false
                                                            if (!change.pressed) return@withTimeoutOrNull false
                                                            val moved = hypot(
                                                                (change.position.x - down.position.x).toDouble(),
                                                                (change.position.y - down.position.y).toDouble(),
                                                            )
                                                            if (moved > viewConfiguration.touchSlop) return@withTimeoutOrNull false
                                                        }
                                                    }
                                                    if (pressed != null) return@awaitEachGesture
                                                    if (settings.lockHomeLayout) {
                                                        Toast.makeText(context, "Home layout is locked", Toast.LENGTH_SHORT).show()
                                                        return@awaitEachGesture
                                                    }
                                                    if (settings.hapticFeedback) {
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    }
                                                    draggingItem = widget
                                                    dragPixelOffset = Offset.Zero
                                                    var moved = false
                                                    var totalOffset = Offset.Zero
                                                    var lastPos = down.position
                                                    while (true) {
                                                        val event = awaitPointerEvent(PointerEventPass.Initial)
                                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                                        change.consume()
                                                        if (!change.pressed) break
                                                        totalOffset += change.position - lastPos
                                                        lastPos = change.position
                                                        if (!moved && hypot(totalOffset.x.toDouble(), totalOffset.y.toDouble()) > 16.0) {
                                                            moved = true
                                                        }
                                                        if (moved) {
                                                            dragPixelOffset = totalOffset
                                                            val maxCol = (settings.gridColumns - widget.spanX).coerceAtLeast(0)
                                                            val maxRow = (settings.gridRows - widget.spanY).coerceAtLeast(startRow)
                                                            hoverTargetCell = (widget.row + (totalOffset.y / cellHeightPx).roundToInt())
                                                                .coerceIn(startRow, maxRow) to
                                                                (widget.col + (totalOffset.x / colWidthPx).roundToInt()).coerceIn(0, maxCol)
                                                        }
                                                    }
                                                    val target = hoverTargetCell
                                                    draggingItem = null
                                                    dragPixelOffset = Offset.Zero
                                                    hoverTargetCell = null
                                                    if (!moved) {
                                                        activeWidgetMenu = widget
                                                    } else if (target != null && (target.first != widget.row || target.second != widget.col)) {
                                                        onMoveHomeItem(widget.id, workspacePage, target.first, target.second)
                                                    }
                                                }
                                            },
                                    ) {
                                        AndroidView(
                                            factory = { ctx ->
                                                (widgetHost.createHostView(ctx, widget.appWidgetId)
                                                    ?: AppWidgetHostView(ctx)).apply {
                                                    updateAppWidgetSize(Bundle(), widthInt, heightInt, widthInt, heightInt)
                                                }
                                            },
                                            update = { view ->
                                                view.updateAppWidgetSize(Bundle(), widthInt, heightInt, widthInt, heightInt)
                                            },
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    }
                                }

                                // 2. Render App & Folder Items with direct finger drag-and-drop
                                pageItems.filter { it !is HomeItem.Widget }.forEach { item ->
                                    key(item.id) {
                                    val isDraggingThis = draggingItem?.id == item.id
                                    val baseX = colWidth * item.col
                                    val baseY = cellHeight * (item.row - startRow).coerceAtLeast(0)
                                    val currentLocked by rememberUpdatedState(settings.lockHomeLayout)
                                    val currentStartRow by rememberUpdatedState(startRow)
                                    val currentRows by rememberUpdatedState(settings.gridRows)
                                    val currentCols by rememberUpdatedState(settings.gridColumns)

                                    Box(
                                        contentAlignment = Alignment.TopCenter,
                                        modifier = Modifier
                                            .offset(x = baseX, y = baseY)
                                            .size(width = colWidth, height = cellHeight)
                                            .zIndex(if (isDraggingThis) 20f else 1f)
                                            .graphicsLayer {
                                                if (isDraggingThis) {
                                                    translationX = dragPixelOffset.x
                                                    translationY = dragPixelOffset.y
                                                    scaleX = 1.14f
                                                    scaleY = 1.14f
                                                }
                                            }
                                            .pointerInput(item.id, item.row, item.col, workspacePage) {
                                                awaitEachGesture {
                                                    val down = awaitFirstDown(requireUnconsumed = false)
                                                    // Prevent the page-level long-press (Home menu) from also firing
                                                    down.consume()
                                                    val longPress = awaitLongPressOrCancellation(down.id)
                                                    if (longPress == null) {
                                                        val change = currentEvent.changes.firstOrNull { it.id == down.id }
                                                        val movedDist = if (change != null) {
                                                            hypot(
                                                                (change.position.x - down.position.x).toDouble(),
                                                                (change.position.y - down.position.y).toDouble(),
                                                            )
                                                        } else {
                                                            Double.MAX_VALUE
                                                        }
                                                        if (change != null && !change.pressed && movedDist < viewConfiguration.touchSlop) {
                                                            when (item) {
                                                                is HomeItem.App -> {
                                                                    resolveApp(item.appRef.packageName, item.appRef.key)?.let(onLaunchApp)
                                                                }
                                                                is HomeItem.Folder -> onOpenFolder(item)
                                                                is HomeItem.Widget -> Unit
                                                            }
                                                        }
                                                    } else {
                                                        if (settings.hapticFeedback) {
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        }
                                                        if (currentLocked) {
                                                            if (item is HomeItem.App) {
                                                                resolveApp(item.appRef.packageName, item.appRef.key)?.let {
                                                                    onLongPressApp(it, item.id)
                                                                }
                                                            } else {
                                                                Toast.makeText(context, "Home layout is locked", Toast.LENGTH_SHORT).show()
                                                            }
                                                            return@awaitEachGesture
                                                        }

                                                        var moved = false
                                                        var popupShown = false
                                                        var totalOffset = Offset.Zero
                                                        val popupJob = if (item is HomeItem.App) {
                                                            scope.launch {
                                                                delay(220L)
                                                                if (!moved && !popupShown) {
                                                                    popupShown = true
                                                                    resolveApp(item.appRef.packageName, item.appRef.key)?.let {
                                                                        onLongPressApp(it, item.id)
                                                                    }
                                                                }
                                                            }
                                                        } else {
                                                            null
                                                        }
                                                        val completed = drag(longPress.id) { change ->
                                                            if (popupShown) {
                                                                change.consume()
                                                                return@drag
                                                            }
                                                            val delta = change.positionChange()
                                                            totalOffset += delta
                                                            if (!moved && hypot(totalOffset.x.toDouble(), totalOffset.y.toDouble()) > 16.0) {
                                                                moved = true
                                                                popupJob?.cancel()
                                                                draggingItem = item
                                                            }
                                                            if (moved) {
                                                                change.consume()
                                                                dragPixelOffset = totalOffset
                                                                val targetCol = (item.col + (totalOffset.x / colWidthPx).roundToInt())
                                                                    .coerceIn(0, currentCols - 1)
                                                                val targetRow = (item.row + (totalOffset.y / cellHeightPx).roundToInt())
                                                                    .coerceIn(currentStartRow, currentRows - 1)
                                                                hoverTargetCell = targetRow to targetCol
                                                            }
                                                        }
                                                        popupJob?.cancel()

                                                        if (moved) {
                                                            val target = hoverTargetCell
                                                            draggingItem = null
                                                            dragPixelOffset = Offset.Zero
                                                            hoverTargetCell = null
                                                            if (completed && target != null && (target.first != item.row || target.second != item.col)) {
                                                                onMoveHomeItem(item.id, workspacePage, target.first, target.second)
                                                            }
                                                        } else {
                                                            draggingItem = null
                                                            dragPixelOffset = Offset.Zero
                                                            hoverTargetCell = null
                                                            if (completed && !popupShown && item is HomeItem.App) {
                                                                resolveApp(item.appRef.packageName, item.appRef.key)?.let {
                                                                    onLongPressApp(it, item.id)
                                                                }
                                                            }
                                                        }
                                                    }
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
                                                        enableClick = false,
                                                        onClick = {},
                                                        onLongClick = {},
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
                                                    enableClick = false,
                                                    onClick = {},
                                                    onLongClick = {},
                                                    modifier = Modifier.fillMaxWidth(),
                                                )
                                            }

                                            is HomeItem.Widget -> Unit
                                        }
                                    }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Simple dock: tap to launch, long-press to open options, long-press + drag to reorder
            if (!onFeedPage && dockItems.isNotEmpty()) {
                val dockEntries = remember(dockItems, appMap, appByPkg, settings.hiddenPackages) {
                    dockItems.mapNotNull { ref ->
                        (appMap[ref.key] ?: appByPkg[ref.packageName])
                            ?.takeIf { it.packageName !in settings.hiddenPackages }
                            ?.let { ref to it }
                    }
                }
                if (dockEntries.isNotEmpty()) {
                    DockRow(
                        entries = dockEntries,
                        getAssets = getAssets,
                        badges = badges,
                        settings = settings,
                        hapticsEnabled = settings.hapticFeedback,
                        onLaunch = onLaunchApp,
                        onLongPress = { onLongPressApp(it, null) },
                        onMove = onMoveDockItem,
                    )
                }
            }

            // Persistent Pixel Google Search Bar (hidden on Feed page)
            if (!onFeedPage) {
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

                // Bottom Google Search Area (Material 3 Pixel Bar OR Native Google AppWidget)
                when (settings.bottomSearchBarMode) {
                    BottomSearchBarMode.MATERIAL_PIXEL -> {
                        Spacer(modifier = Modifier.height(6.dp))
                        PixelGoogleSearchBar(
                            onGoogleLogoClick = { PixelSearchIntents.launchGoogleSearchApp(context) },
                            onBarClick = {
                                if (settings.searchBarAction.name == "GOOGLE_APP") {
                                    PixelSearchIntents.launchGoogleSearchApp(context)
                                } else {
                                    onOpenUniversalSearch()
                                }
                            },
                            onBarLongClick = { showSearchBarMenu = true },
                            onAiSearchClick = { PixelSearchIntents.launchGoogleAiSearch(context) },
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
                                            updateAppWidgetSize(Bundle(), 340, 56, 400, 64)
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

    // Widget Resize / Remove Dialog
    activeWidgetMenu?.let { widget ->
        AlertDialog(
            onDismissRequest = { activeWidgetMenu = null },
            title = { Text("Widget options") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Size: ${widget.spanX} × ${widget.spanY}")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            onResizeWidget(widget.id, widget.spanX + 1, widget.spanY)
                            activeWidgetMenu = null
                        }) { Text("Wider") }
                        Button(onClick = {
                            onResizeWidget(widget.id, (widget.spanX - 1).coerceAtLeast(1), widget.spanY)
                            activeWidgetMenu = null
                        }) { Text("Narrower") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            onResizeWidget(widget.id, widget.spanX, widget.spanY + 1)
                            activeWidgetMenu = null
                        }) { Text("Taller") }
                        Button(onClick = {
                            onResizeWidget(widget.id, widget.spanX, (widget.spanY - 1).coerceAtLeast(1))
                            activeWidgetMenu = null
                        }) { Text("Shorter") }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onRemoveHomeItem(widget.id)
                    activeWidgetMenu = null
                }) {
                    Text("Remove", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { activeWidgetMenu = null }) { Text("Close") }
            },
        )
    }

    pageToDelete?.let { page ->
        AlertDialog(
            onDismissRequest = { pageToDelete = null },
            title = { Text("Delete page ${page + 1}?") },
            text = { Text("All icons, folders and widgets on this page will be removed.") },
            confirmButton = {
                TextButton(onClick = {
                    pageToDelete = null
                    onDeletePage(page)
                    extraEmptyPages = (maxHomePage - 1).coerceAtLeast(0)
                }) { Text("Delete", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pageToDelete = null }) { Text("Cancel") }
            },
        )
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
                    subtitle = "Google G, Universal Search, AI, Voice & Lens",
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
                    icon = Icons.Rounded.DeleteOutline,
                    title = "Delete this page",
                    subtitle = "Remove page ${currentWorkspacePage + 1} and its icons & widgets",
                    onClick = {
                        showHomeMenu = false
                        if (settings.lockHomeLayout) {
                            Toast.makeText(context, "Home layout is locked", Toast.LENGTH_SHORT).show()
                        } else {
                            pageToDelete = currentWorkspacePage
                        }
                    },
                )
                HomeMenuRow(
                    icon = if (settings.lockHomeLayout) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                    title = if (settings.lockHomeLayout) "Unlock Home screen layout" else "Lock Home screen layout",
                    subtitle = if (settings.lockHomeLayout) "Allow dragging & removing icons" else "Prevent accidental icon or widget moves",
                    onClick = {
                        showHomeMenu = false
                        onToggleLockLayout()
                    },
                )
                HomeMenuRow(
                    icon = Icons.Rounded.Settings,
                    title = "Home settings",
                    subtitle = "Grid, badges, search apps, feed & gestures",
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

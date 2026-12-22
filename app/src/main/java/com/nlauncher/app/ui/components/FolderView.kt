package com.nlauncher.app.ui.components

import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.zIndex
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.AppIconAssets
import com.nlauncher.app.data.AppRef
import com.nlauncher.app.data.BadgeStyle
import com.nlauncher.app.data.HomeItem
import com.nlauncher.app.data.IconShape
import com.nlauncher.app.data.PackageNotificationInfo
import com.nlauncher.app.service.NotificationBadgeAggregator

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderIconTile(
    folder: HomeItem.Folder,
    resolvedApps: List<AppEntry>,
    getAssets: (AppEntry) -> AppIconAssets?,
    totalNotificationCount: Int,
    badgeStyle: BadgeStyle,
    iconShape: IconShape,
    themedIcons: Boolean,
    iconSize: Dp = 54.dp,
    showLabel: Boolean = true,
    enableClick: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = remember(iconShape) { iconShapeToComposeShape(iconShape) }
    val badgeText = remember(totalNotificationCount) {
        NotificationBadgeAggregator.formatBadgeCount(totalNotificationCount)
    }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .let { base ->
                if (enableClick) {
                    base.combinedClickable(onClick = onClick, onLongClick = onLongClick)
                } else {
                    base
                }
            }
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(modifier = Modifier.size(iconSize)) {
            // Translucent Material 3 Pixel folder container with 2x2 preview icons
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(iconSize)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f), shape)
                    .border(1.dp, Color.White.copy(alpha = 0.25f), shape)
                    .padding(6.dp),
            ) {
                val preview = resolvedApps.take(4)
                val miniSize = ((iconSize - 16.dp) / 2).coerceAtLeast(10.dp)
                Column(
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    for (r in 0..1) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            for (c in 0..1) {
                                val item = preview.getOrNull(r * 2 + c)
                                if (item != null) {
                                    AppIconGraphic(
                                        assets = getAssets(item),
                                        label = item.label,
                                        shape = shape,
                                        themedIcons = themedIcons,
                                        modifier = Modifier
                                            .size(miniSize)
                                            .clip(shape),
                                    )
                                } else {
                                    Spacer(modifier = Modifier.size(miniSize))
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 3.dp, y = (-3).dp),
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = totalNotificationCount > 0 && badgeStyle != BadgeStyle.NONE,
                    enter = scaleIn(),
                    exit = scaleOut(),
                ) {
                    if (badgeStyle == BadgeStyle.COUNT) {
                        Box(
                            modifier = Modifier
                                .widthIn(min = 20.dp)
                                .height(20.dp)
                                .background(Color(0xFF1A73E8), CircleShape)
                                .padding(horizontal = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = badgeText,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    } else if (badgeStyle == BadgeStyle.DOT) {
                        Box(
                            modifier = Modifier
                                .size(13.dp)
                                .background(Color(0xFF1A73E8), CircleShape),
                        )
                    }
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = folder.title,
                color = Color.White,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = TextStyle(
                    shadow = Shadow(
                        color = Color.Black.copy(alpha = 0.7f),
                        offset = Offset(0f, 1.5f),
                        blurRadius = 5f,
                    ),
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun FolderExpandedDialog(
    folder: HomeItem.Folder,
    resolvedApps: List<AppEntry>,
    getAssets: (AppEntry) -> AppIconAssets?,
    badges: Map<String, PackageNotificationInfo>,
    badgeStyle: BadgeStyle,
    iconShape: IconShape,
    themedIcons: Boolean,
    lockLayout: Boolean = false,
    onDismiss: () -> Unit,
    onRenameFolder: (String) -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    onRemoveApp: (AppEntry) -> Unit,
) {
    var editingTitle by remember { mutableStateOf(false) }
    var titleDraft by remember(folder.title) { mutableStateOf(folder.title) }
    val scope = rememberCoroutineScope()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                if (editingTitle) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = titleDraft,
                            onValueChange = { titleDraft = it },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    onRenameFolder(titleDraft)
                                    editingTitle = false
                                },
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = {
                            onRenameFolder(titleDraft)
                            editingTitle = false
                        }) {
                            Icon(Icons.Rounded.Done, contentDescription = "Save folder name")
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = folder.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { editingTitle = true }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close folder")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(resolvedApps, key = { it.key }) { app ->
                        val dragThresholdPx = with(LocalDensity.current) { 40.dp.toPx() }
                        var dragOffset by remember(app.key) { mutableStateOf(Offset.Zero) }
                        val currentOnLaunch by rememberUpdatedState(onLaunchApp)
                        val currentOnDismiss by rememberUpdatedState(onDismiss)
                        val currentOnRemove by rememberUpdatedState(onRemoveApp)
                        val currentOnLongPress by rememberUpdatedState(onLongPressApp)
                        val currentLocked by rememberUpdatedState(lockLayout)
                        Box(
                            modifier = Modifier
                                .zIndex(if (dragOffset != Offset.Zero) 10f else 0f)
                                .graphicsLayer {
                                    translationX = dragOffset.x
                                    translationY = dragOffset.y
                                    val scale = if (dragOffset == Offset.Zero) 1f else 1.12f
                                    scaleX = scale
                                    scaleY = scale
                                }
                                .pointerInput(app.key) {
                                    // Tile click handling is disabled so the long-press + drag gesture isn't
                                    // swallowed by combinedClickable; tap/long-press/drag-out are handled here.
                                    awaitEachGesture {
                                        val down = awaitFirstDown(requireUnconsumed = false)
                                        val longPress = awaitLongPressOrCancellation(down.id)
                                        if (longPress == null) {
                                            val up = currentEvent.changes.firstOrNull { it.id == down.id }
                                            if (up != null && !up.pressed &&
                                                (up.position - down.position).getDistance() < viewConfiguration.touchSlop
                                            ) {
                                                currentOnLaunch(app)
                                                currentOnDismiss()
                                            }
                                        } else if (currentLocked) {
                                            currentOnLongPress(app)
                                        } else {
                                            var total = Offset.Zero
                                            var moved = false
                                            var popupShown = false
                                            val popupJob = scope.launch {
                                                delay(320L)
                                                if (!moved && !popupShown) {
                                                    popupShown = true
                                                    currentOnLongPress(app)
                                                }
                                            }
                                            val completed = drag(longPress.id) { change ->
                                                if (popupShown) {
                                                    change.consume()
                                                    return@drag
                                                }
                                                total += change.positionChange()
                                                if (!moved && total.getDistance() > 16f) {
                                                    moved = true
                                                    popupJob.cancel()
                                                }
                                                if (moved) {
                                                    change.consume()
                                                    dragOffset = total
                                                }
                                            }
                                            popupJob.cancel()
                                            dragOffset = Offset.Zero
                                            if (completed) {
                                                if (total.getDistance() >= dragThresholdPx) {
                                                    currentOnRemove(app)
                                                } else if (!popupShown) {
                                                    currentOnLongPress(app)
                                                }
                                            }
                                        }
                                    }
                                },
                        ) {
                            AppIconTile(
                                app = app,
                                assets = getAssets(app),
                                notificationCount = badges[app.packageName]?.count ?: 0,
                                badgeStyle = badgeStyle,
                                iconShape = iconShape,
                                themedIcons = themedIcons,
                                iconSize = 52.dp,
                                showLabel = true,
                                allowLongNames = false,
                                onWallpaper = false,
                                enableClick = false,
                                onClick = {},
                                onLongClick = {},
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

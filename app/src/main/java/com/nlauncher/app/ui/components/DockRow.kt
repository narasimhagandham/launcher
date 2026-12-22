package com.nlauncher.app.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.AppIconAssets
import com.nlauncher.app.data.AppRef
import com.nlauncher.app.data.LauncherSettings
import com.nlauncher.app.data.PackageNotificationInfo
import kotlin.math.hypot

@Composable
fun DockRow(
    entries: List<Pair<AppRef, AppEntry>>,
    getAssets: (AppEntry) -> AppIconAssets?,
    badges: Map<String, PackageNotificationInfo>,
    settings: LauncherSettings,
    hapticsEnabled: Boolean,
    onLaunch: (AppEntry) -> Unit,
    onLongPress: (AppEntry) -> Unit,
    onMove: (fromKey: String, toKey: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    var localEntries by remember { mutableStateOf(entries) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    var slotWidthPx by remember { mutableIntStateOf(1) }

    LaunchedEffect(entries, draggingKey) {
        if (draggingKey == null) {
            localEntries = entries
        }
    }

    val currentEntries by rememberUpdatedState(localEntries)
    val currentLocked by rememberUpdatedState(settings.lockHomeLayout)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val currentOnLaunch by rememberUpdatedState(onLaunch)
    val currentOnLongPress by rememberUpdatedState(onLongPress)
    val currentOnMove by rememberUpdatedState(onMove)

    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .onSizeChanged { sz ->
                if (sz.width > 0 && localEntries.isNotEmpty()) {
                    slotWidthPx = (sz.width / localEntries.size).coerceAtLeast(1)
                }
            },
    ) {
        localEntries.forEach { (ref, app) ->
            key(ref.key) {
                val isDragging = draggingKey == ref.key
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .zIndex(if (isDragging) 10f else 0f)
                        .graphicsLayer {
                            if (isDragging) {
                                translationX = dragOffsetX
                                scaleX = 1.12f
                                scaleY = 1.12f
                            }
                        }
                        .pointerInput(ref.key) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val longPress = awaitLongPressOrCancellation(down.id)
                                if (longPress == null) {
                                    val up = currentEvent.changes.firstOrNull { it.id == down.id }
                                    val movedDist = if (up != null) {
                                        hypot(
                                            (up.position.x - down.position.x).toDouble(),
                                            (up.position.y - down.position.y).toDouble(),
                                        )
                                    } else {
                                        Double.MAX_VALUE
                                    }
                                    if (up != null && !up.pressed && movedDist < viewConfiguration.touchSlop) {
                                        currentOnLaunch(app)
                                    }
                                } else {
                                    if (currentHaptics) {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    }
                                    if (currentLocked) {
                                        currentOnLongPress(app)
                                        return@awaitEachGesture
                                    }

                                    var moved = false
                                    var popupShown = false
                                    var totalOffset = Offset.Zero
                                    val popupJob = scope.launch {
                                        delay(220L)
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
                                        val delta = change.positionChange()
                                        totalOffset += delta
                                        if (!moved && hypot(totalOffset.x.toDouble(), totalOffset.y.toDouble()) > 16.0) {
                                            moved = true
                                            popupJob.cancel()
                                            draggingKey = ref.key
                                        }
                                        if (moved) {
                                            change.consume()
                                            dragOffsetX += delta.x
                                            val list = currentEntries
                                            val curIdx = list.indexOfFirst { it.first.key == ref.key }
                                            val step = slotWidthPx.toFloat()
                                            if (curIdx >= 0 && step > 1f) {
                                                if (dragOffsetX > step * 0.5f && curIdx < list.lastIndex) {
                                                    val targetKey = list[curIdx + 1].first.key
                                                    val mutable = list.toMutableList()
                                                    mutable.add(curIdx + 1, mutable.removeAt(curIdx))
                                                    localEntries = mutable
                                                    dragOffsetX -= step
                                                    currentOnMove(ref.key, targetKey)
                                                } else if (dragOffsetX < -step * 0.5f && curIdx > 0) {
                                                    val targetKey = list[curIdx - 1].first.key
                                                    val mutable = list.toMutableList()
                                                    mutable.add(curIdx - 1, mutable.removeAt(curIdx))
                                                    localEntries = mutable
                                                    dragOffsetX += step
                                                    currentOnMove(ref.key, targetKey)
                                                }
                                            }
                                        }
                                    }
                                    popupJob.cancel()

                                    draggingKey = null
                                    dragOffsetX = 0f

                                    if (completed && !moved && !popupShown) {
                                        currentOnLongPress(app)
                                    }
                                }
                            }
                        },
                ) {
                    AppIconTile(
                        app = app,
                        assets = getAssets(app),
                        notificationCount = badges[app.packageName]?.count ?: 0,
                        badgeStyle = settings.notificationBadgeStyle,
                        iconShape = settings.iconShape,
                        themedIcons = settings.themedIcons,
                        iconSize = (54f * settings.iconScale).dp,
                        showLabel = false,
                        allowLongNames = false,
                        onWallpaper = true,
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

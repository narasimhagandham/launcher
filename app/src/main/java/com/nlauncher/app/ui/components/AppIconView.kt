package com.nlauncher.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.AppIconAssets
import com.nlauncher.app.data.BadgeStyle
import com.nlauncher.app.data.IconShape
import com.nlauncher.app.service.NotificationBadgeAggregator

fun iconShapeToComposeShape(iconShape: IconShape): Shape = when (iconShape) {
    IconShape.CIRCLE -> CircleShape
    IconShape.SQUIRCLE -> GenericShape { size, _ ->
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        moveTo(cx, 0f)
        cubicTo(w * 0.90f, 0f, w, h * 0.10f, w, cy)
        cubicTo(w, h * 0.90f, w * 0.90f, h, cx, h)
        cubicTo(w * 0.10f, h, 0f, h * 0.90f, 0f, cy)
        cubicTo(0f, h * 0.10f, w * 0.10f, 0f, cx, 0f)
        close()
    }
    IconShape.ROUNDED_SQUARE -> RoundedCornerShape(20)
    IconShape.TEARDROP -> RoundedCornerShape(
        topStartPercent = 50,
        topEndPercent = 50,
        bottomStartPercent = 50,
        bottomEndPercent = 12,
    )
    IconShape.PEBBLE -> GenericShape { size, _ ->
        val w = size.width
        val h = size.height
        moveTo(w * 0.5f, 0f)
        cubicTo(w * 0.92f, 0f, w, h * 0.14f, w, h * 0.52f)
        cubicTo(w, h * 0.88f, w * 0.85f, h, w * 0.48f, h)
        cubicTo(w * 0.12f, h, 0f, h * 0.86f, 0f, h * 0.48f)
        cubicTo(0f, h * 0.12f, w * 0.14f, 0f, w * 0.5f, 0f)
        close()
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    app: AppEntry,
    assets: AppIconAssets?,
    notificationCount: Int,
    badgeStyle: BadgeStyle,
    iconShape: IconShape,
    themedIcons: Boolean,
    iconSize: Dp = 54.dp,
    showLabel: Boolean = true,
    allowLongNames: Boolean = false,
    onWallpaper: Boolean = true,
    isSuggested: Boolean = false,
    enableClick: Boolean = true,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = remember(iconShape) { iconShapeToComposeShape(iconShape) }
    val badgeText = remember(notificationCount) { NotificationBadgeAggregator.formatBadgeCount(notificationCount) }

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .let { base ->
                if (enableClick) {
                    base.combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                } else {
                    base
                }
            }
            .padding(top = 6.dp, bottom = 4.dp, start = 4.dp, end = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Box(
            modifier = Modifier.size(iconSize),
            contentAlignment = Alignment.Center,
        ) {
            if (isSuggested) {
                Box(
                    modifier = Modifier
                        .size(iconSize)
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            shape = shape,
                        ),
                )
            }

            AppIconGraphic(
                assets = assets,
                label = app.label,
                shape = shape,
                themedIcons = themedIcons,
                modifier = Modifier
                    .size(if (isSuggested) iconSize - 6.dp else iconSize)
                    .clip(shape),
            )

            // Real-time Notification Count Badge or Pixel Dot
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-4).dp),
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = notificationCount > 0 && badgeStyle != BadgeStyle.NONE,
                    enter = scaleIn(),
                    exit = scaleOut(),
                ) {
                    when (badgeStyle) {
                        BadgeStyle.COUNT -> {
                            Box(
                                modifier = Modifier
                                    .widthIn(min = 20.dp)
                                    .height(20.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.error,
                                        shape = CircleShape,
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = CircleShape,
                                    )
                                    .padding(horizontal = 5.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = badgeText,
                                    color = MaterialTheme.colorScheme.onError,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                )
                            }
                        }
                        BadgeStyle.DOT -> {
                            Box(
                                modifier = Modifier
                                    .size(13.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.primary,
                                        shape = CircleShape,
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.surface,
                                        shape = CircleShape,
                                    ),
                            )
                        }
                        BadgeStyle.NONE -> Unit
                    }
                }
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = app.label,
                color = if (onWallpaper) Color.White else MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                maxLines = if (allowLongNames) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                style = if (onWallpaper) {
                    TextStyle(
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.7f),
                            offset = Offset(0f, 1.5f),
                            blurRadius = 5f,
                        ),
                    )
                } else {
                    TextStyle.Default
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun AppIconGraphic(
    assets: AppIconAssets?,
    label: String,
    shape: Shape,
    themedIcons: Boolean,
    modifier: Modifier = Modifier,
) {
    if (assets == null) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.primaryContainer, shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label.take(1).uppercase(),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
            )
        }
        return
    }

    if (themedIcons) {
        val mono = assets.monochromeIcon
        if (mono != null) {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.primaryContainer, shape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = mono,
                    contentDescription = label,
                    contentScale = ContentScale.Fit,
                    colorFilter = ColorFilter.tint(MaterialTheme.colorScheme.onPrimaryContainer),
                    modifier = Modifier.fillMaxSize(0.88f),
                )
            }
        } else {
            val grayscale = remember {
                ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
            }
            Box(
                modifier = modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, shape),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    bitmap = assets.fullIcon,
                    contentDescription = label,
                    contentScale = if (assets.isAdaptive) ContentScale.Crop else ContentScale.Fit,
                    colorFilter = grayscale,
                    alpha = 0.78f,
                    modifier = Modifier
                        .fillMaxSize(if (assets.isAdaptive) 1f else 0.78f)
                        .clip(shape),
                )
            }
        }
    } else if (assets.isAdaptive) {
        Image(
            bitmap = assets.fullIcon,
            contentDescription = label,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        // Legacy non-adaptive icons get a clean shaped backing so IconShape applies uniformly
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, shape),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                bitmap = assets.fullIcon,
                contentDescription = label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(0.80f),
            )
        }
    }
}

package com.nlauncher.app.ui.components

import android.content.pm.ShortcutInfo
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.Shortcut
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.AppIconAssets
import com.nlauncher.app.data.IconShape
import com.nlauncher.app.data.PackageNotificationInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppPopupSheet(
    app: AppEntry,
    assets: AppIconAssets?,
    iconShape: IconShape,
    themedIcons: Boolean,
    notificationInfo: PackageNotificationInfo?,
    showNotificationPreviews: Boolean,
    shortcuts: List<ShortcutInfo>,
    isOnHome: Boolean,
    isPinnedToDock: Boolean,
    onDismiss: () -> Unit,
    onOpenNotification: (android.app.PendingIntent) -> Unit,
    onClearNotifications: () -> Unit,
    onShortcutClick: (ShortcutInfo) -> Unit,
    onMoveOnHome: (() -> Unit)? = null,
    onPinOrRemoveHome: () -> Unit,
    onPinOrRemoveDock: () -> Unit,
    onAppInfo: () -> Unit,
    onHideApp: () -> Unit,
    onUninstall: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            // App header + quick icon actions (Info, Hide, Uninstall)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                AppIconGraphic(
                    assets = assets,
                    label = app.label,
                    shape = iconShapeToComposeShape(iconShape),
                    themedIcons = themedIcons,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(iconShapeToComposeShape(iconShape)),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = app.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (notificationInfo != null && notificationInfo.count > 0) {
                            "${notificationInfo.count} unread notification${if (notificationInfo.count > 1) "s" else ""}"
                        } else {
                            app.category.label
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = { onAppInfo(); onDismiss() }) {
                    Icon(Icons.Rounded.Info, contentDescription = "App info")
                }
                IconButton(onClick = { onHideApp(); onDismiss() }) {
                    Icon(Icons.Rounded.VisibilityOff, contentDescription = "Hide app")
                }
                IconButton(onClick = { onUninstall(); onDismiss() }) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Uninstall",
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }

            // Notification Previews Section (Pixel Launcher feature)
            if (showNotificationPreviews && notificationInfo != null && notificationInfo.previews.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Notifications (${notificationInfo.count})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            TextButton(onClick = { onClearNotifications(); onDismiss() }) {
                                Text("Clear all", fontSize = 12.sp)
                            }
                        }

                        notificationInfo.previews.take(3).forEachIndexed { idx, preview ->
                            if (idx > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        preview.contentIntent?.let { onOpenNotification(it) }
                                        onDismiss()
                                    }
                                    .padding(vertical = 4.dp, horizontal = 4.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = preview.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(preview.timestamp)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (preview.text.isNotBlank()) {
                                    Text(
                                        text = preview.text,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // App Shortcuts Section (Android 7.1+ dynamic & static shortcuts)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1 && shortcuts.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = "Shortcuts",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column {
                        shortcuts.forEachIndexed { index, shortcut ->
                            if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                            val label = shortcut.longLabel?.toString()
                                ?: shortcut.shortLabel?.toString()
                                ?: "Shortcut"
                            PopupActionRow(
                                icon = Icons.Rounded.Shortcut,
                                title = label,
                                onClick = {
                                    onShortcutClick(shortcut)
                                    onDismiss()
                                },
                            )
                        }
                    }
                }
            }

            // Home & Dock placement actions
            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column {
                    if (onMoveOnHome != null) {
                        PopupActionRow(
                            icon = Icons.Rounded.AddToHomeScreen,
                            title = "Move or add to folder",
                            onClick = {
                                onMoveOnHome()
                                onDismiss()
                            },
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    }
                    PopupActionRow(
                        icon = if (isOnHome) Icons.Rounded.RemoveCircleOutline else Icons.Rounded.AddToHomeScreen,
                        title = if (isOnHome) "Remove from Home screen" else "Add to Home screen",
                        onClick = {
                            onPinOrRemoveHome()
                            onDismiss()
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                    PopupActionRow(
                        icon = if (isPinnedToDock) Icons.Rounded.Dock else Icons.Rounded.PushPin,
                        title = if (isPinnedToDock) "Unpin from Dock" else "Pin to Dock",
                        onClick = {
                            onPinOrRemoveDock()
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun PopupActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .size(22.dp)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), CircleShape)
                .padding(3.dp),
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
        )
    }
}

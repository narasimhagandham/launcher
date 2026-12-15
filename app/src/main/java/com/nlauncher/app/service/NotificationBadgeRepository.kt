package com.nlauncher.app.service

import android.app.Notification
import android.app.PendingIntent
import com.nlauncher.app.data.NotificationPreview
import com.nlauncher.app.data.PackageNotificationInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class RawNotificationRecord(
    val key: String,
    val packageName: String,
    val groupKey: String,
    val isGroupSummary: Boolean,
    val isOngoing: Boolean,
    val number: Int,
    val title: String,
    val text: String,
    val timestamp: Long,
    val contentIntent: PendingIntent?,
)

object NotificationBadgeAggregator {
    /**
     * Computes accurate per-package unread notification counts and previews.
     * - Drops group-summary rows when child notifications exist in the same group so counts aren't inflated.
     * - Uses `notification.number` when > 0 (e.g. messaging apps setting unread message count), otherwise 1 per active notification.
     */
    fun aggregate(
        records: List<RawNotificationRecord>,
        includeOngoing: Boolean,
        ignoredPackages: Set<String> = emptySet(),
    ): Map<String, PackageNotificationInfo> {
        val filtered = records.filter { rec ->
            rec.packageName !in ignoredPackages && (includeOngoing || !rec.isOngoing)
        }
        if (filtered.isEmpty()) return emptyMap()

        // Track groups that have at least one non-summary child notification
        val groupsWithChildren = filtered
            .filter { !it.isGroupSummary && it.groupKey.isNotBlank() }
            .map { "${it.packageName}|${it.groupKey}" }
            .toSet()

        val effective = filtered.filter { rec ->
            if (!rec.isGroupSummary) {
                true
            } else {
                val g = "${rec.packageName}|${rec.groupKey}"
                g !in groupsWithChildren
            }
        }

        return effective
            .groupBy { it.packageName }
            .mapValues { (pkg, pkgRecords) ->
                val sorted = pkgRecords.sortedByDescending { it.timestamp }
                val totalCount = sorted.sumOf { rec ->
                    if (rec.number > 1) rec.number else 1
                }
                val previews = sorted.map { rec ->
                    NotificationPreview(
                        key = rec.key,
                        title = rec.title.ifBlank { pkg },
                        text = rec.text,
                        timestamp = rec.timestamp,
                        isOngoing = rec.isOngoing,
                        contentIntent = rec.contentIntent,
                    )
                }
                PackageNotificationInfo(
                    packageName = pkg,
                    count = totalCount,
                    previews = previews,
                    latestTimestamp = sorted.firstOrNull()?.timestamp ?: 0L,
                )
            }
    }

    fun formatBadgeCount(count: Int): String = when {
        count <= 0 -> ""
        count > 99 -> "99+"
        else -> count.toString()
    }
}

class NotificationBadgeRepository {
    private val _rawRecords = MutableStateFlow<List<RawNotificationRecord>>(emptyList())
    private val _listenerConnected = MutableStateFlow(false)
    private val _includeOngoing = MutableStateFlow(false)
    private val _badges = MutableStateFlow<Map<String, PackageNotificationInfo>>(emptyMap())

    val listenerConnected: StateFlow<Boolean> = _listenerConnected.asStateFlow()
    val badges: StateFlow<Map<String, PackageNotificationInfo>> = _badges.asStateFlow()

    var onCancelKey: ((String) -> Unit)? = null
    var onClearPackage: ((String) -> Unit)? = null

    fun setListenerConnected(connected: Boolean) {
        _listenerConnected.value = connected
        if (!connected) {
            _rawRecords.value = emptyList()
            _badges.value = emptyMap()
        }
    }

    fun setIncludeOngoing(include: Boolean) {
        if (_includeOngoing.value != include) {
            _includeOngoing.value = include
            recompute()
        }
    }

    fun updateAll(records: List<RawNotificationRecord>) {
        _rawRecords.value = records
        recompute()
    }

    fun dismissNotification(key: String) {
        onCancelKey?.invoke(key)
    }

    fun clearPackage(packageName: String) {
        onClearPackage?.invoke(packageName)
    }

    private fun recompute() {
        _badges.value = NotificationBadgeAggregator.aggregate(
            records = _rawRecords.value,
            includeOngoing = _includeOngoing.value,
            ignoredPackages = setOf("com.nlauncher.app", "android"),
        )
    }
}

fun android.service.notification.StatusBarNotification.toRawRecord(): RawNotificationRecord {
    val extras = notification.extras
    val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
    val text = (
        extras?.getCharSequence(Notification.EXTRA_TEXT)
            ?: extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: extras?.getCharSequence(Notification.EXTRA_SUB_TEXT)
        )?.toString().orEmpty()
    val isSummary = (notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0
    val isOngoing = (notification.flags and Notification.FLAG_ONGOING_EVENT) != 0 ||
        (notification.flags and Notification.FLAG_FOREGROUND_SERVICE) != 0
    return RawNotificationRecord(
        key = key,
        packageName = packageName,
        groupKey = groupKey.orEmpty(),
        isGroupSummary = isSummary,
        isOngoing = isOngoing,
        number = notification.number,
        title = title,
        text = text,
        timestamp = postTime,
        contentIntent = notification.contentIntent,
    )
}

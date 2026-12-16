package com.nlauncher.app.service

import android.app.Notification
import android.app.PendingIntent
import com.nlauncher.app.data.NotificationPreview
import com.nlauncher.app.data.PackageNotificationInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap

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
     * - Uses `notification.number` when > 1, otherwise 1 per active notification.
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
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val recordMap = ConcurrentHashMap<String, RawNotificationRecord>()
    private var recomputeJob: Job? = null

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
            recordMap.clear()
            _badges.value = emptyMap()
        }
    }

    fun setIncludeOngoing(include: Boolean) {
        if (_includeOngoing.value != include) {
            _includeOngoing.value = include
            recomputeNow()
        }
    }

    fun replaceAll(records: List<RawNotificationRecord>) {
        recordMap.clear()
        for (rec in records) {
            if (rec.packageName !in IGNORED_PACKAGES) {
                recordMap[rec.key] = rec
            }
        }
        recomputeNow()
    }

    fun upsertRecord(record: RawNotificationRecord) {
        if (record.packageName in IGNORED_PACKAGES) return
        if (!_includeOngoing.value && record.isOngoing) {
            // Skip ongoing progress/media ticks unless previously tracked
            if (recordMap.remove(record.key) != null) {
                scheduleRecompute()
            }
            return
        }
        recordMap[record.key] = record
        scheduleRecompute()
    }

    fun removeByKey(key: String) {
        if (recordMap.remove(key) != null) {
            scheduleRecompute()
        }
    }

    fun dismissNotification(key: String) {
        onCancelKey?.invoke(key)
    }

    fun clearPackage(packageName: String) {
        onClearPackage?.invoke(packageName)
    }

    private fun scheduleRecompute() {
        recomputeJob?.cancel()
        recomputeJob = scope.launch {
            delay(150L)
            recomputeNow()
        }
    }

    private fun recomputeNow() {
        _badges.value = NotificationBadgeAggregator.aggregate(
            records = recordMap.values.toList(),
            includeOngoing = _includeOngoing.value,
            ignoredPackages = IGNORED_PACKAGES,
        )
    }

    companion object {
        private val IGNORED_PACKAGES = setOf("com.nlauncher.app", "android")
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

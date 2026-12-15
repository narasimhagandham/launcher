package com.nlauncher.app

import com.nlauncher.app.service.NotificationBadgeAggregator
import com.nlauncher.app.service.RawNotificationRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationBadgeAggregatorTest {
    @Test
    fun aggregate_deduplicatesGroupSummaryWhenChildrenPresent() {
        val records = listOf(
            RawNotificationRecord(
                key = "summary",
                packageName = "com.whatsapp",
                groupKey = "g1",
                isGroupSummary = true,
                isOngoing = false,
                number = 0,
                title = "WhatsApp",
                text = "2 new messages",
                timestamp = 100L,
                contentIntent = null,
            ),
            RawNotificationRecord(
                key = "child1",
                packageName = "com.whatsapp",
                groupKey = "g1",
                isGroupSummary = false,
                isOngoing = false,
                number = 3,
                title = "Alice",
                text = "Hey!",
                timestamp = 200L,
                contentIntent = null,
            ),
            RawNotificationRecord(
                key = "child2",
                packageName = "com.whatsapp",
                groupKey = "g1",
                isGroupSummary = false,
                isOngoing = false,
                number = 1,
                title = "Bob",
                text = "Call me",
                timestamp = 300L,
                contentIntent = null,
            ),
        )

        val result = NotificationBadgeAggregator.aggregate(records, includeOngoing = false)
        val whatsapp = result["com.whatsapp"]!!
        assertEquals(4, whatsapp.count)
        assertEquals(2, whatsapp.previews.size)
        assertEquals("Bob", whatsapp.previews.first().title)
    }

    @Test
    fun aggregate_respectsOngoingToggleAndIgnoredPackages() {
        val records = listOf(
            RawNotificationRecord(
                key = "k1",
                packageName = "com.spotify.music",
                groupKey = "",
                isGroupSummary = false,
                isOngoing = true,
                number = 1,
                title = "Playing",
                text = "Song",
                timestamp = 100L,
                contentIntent = null,
            ),
            RawNotificationRecord(
                key = "k2",
                packageName = "com.nlauncher.app",
                groupKey = "",
                isGroupSummary = false,
                isOngoing = false,
                number = 1,
                title = "Self",
                text = "Internal",
                timestamp = 100L,
                contentIntent = null,
            ),
        )

        val withoutOngoing = NotificationBadgeAggregator.aggregate(
            records = records,
            includeOngoing = false,
            ignoredPackages = setOf("com.nlauncher.app"),
        )
        assertFalse(withoutOngoing.containsKey("com.spotify.music"))
        assertFalse(withoutOngoing.containsKey("com.nlauncher.app"))

        val withOngoing = NotificationBadgeAggregator.aggregate(
            records = records,
            includeOngoing = true,
            ignoredPackages = setOf("com.nlauncher.app"),
        )
        assertTrue(withOngoing.containsKey("com.spotify.music"))
        assertEquals(1, withOngoing["com.spotify.music"]?.count)
    }

    @Test
    fun formatBadgeCount_capsAt99Plus() {
        assertEquals("", NotificationBadgeAggregator.formatBadgeCount(0))
        assertEquals("7", NotificationBadgeAggregator.formatBadgeCount(7))
        assertEquals("99", NotificationBadgeAggregator.formatBadgeCount(99))
        assertEquals("99+", NotificationBadgeAggregator.formatBadgeCount(142))
    }
}

package com.nlauncher.app

import com.nlauncher.app.data.AppCategory
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.ConnectedAppAction
import com.nlauncher.app.data.ConnectedAppType
import com.nlauncher.app.data.ContactMatch
import com.nlauncher.app.data.ContactSearchRepository
import com.nlauncher.app.data.SearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchEngineTest {
    @Test
    fun evaluateMath_computesArithmeticAndPercentages() {
        assertEquals("110", SearchEngine.evaluateMath("25 * 4 + 10"))
        assertEquals("4", SearchEngine.evaluateMath("(12 + 8) / 5"))
        assertEquals("30", SearchEngine.evaluateMath("15% of 200"))
        assertNull(SearchEngine.evaluateMath("youtube"))
    }

    @Test
    fun evaluateUnitConversion_convertsCommonUnits() {
        assertEquals("86 f", SearchEngine.evaluateUnitConversion("30 c to f"))
        assertEquals("6.21371 mi", SearchEngine.evaluateUnitConversion("10 km to mi"))
        assertEquals("2,048 mb", SearchEngine.evaluateUnitConversion("2 gb in mb"))
        assertNull(SearchEngine.evaluateUnitConversion("hello world"))
    }

    @Test
    fun filterAndRankApps_prioritizesExactAndPrefixMatches() {
        val apps = listOf(
            AppEntry("com.example.cam", "A", "My Camera Pro", AppCategory.MEDIA),
            AppEntry("com.google.cam", "B", "Camera", AppCategory.MEDIA),
            AppEntry("com.google.chrome", "C", "Chrome", AppCategory.UTILITIES),
        )
        val ranked = SearchEngine.filterAndRankApps(apps, "cam")
        assertEquals(2, ranked.size)
        assertEquals("Camera", ranked.first().label)
    }

    @Test
    fun matchSettingsJumps_findsRelevantSettings() {
        val jumps = SearchEngine.matchSettingsJumps("wifi")
        assertTrue(jumps.any { it.id == "wifi" })
    }

    @Test
    fun phoneNumberDetection_andNormalization_workCleanly() {
        assertTrue(ContactSearchRepository.isPhoneNumberQuery("+91 98765 43210"))
        assertTrue(ContactSearchRepository.isPhoneNumberQuery("1234"))
        assertFalse(ContactSearchRepository.isPhoneNumberQuery("whatsapp"))
        assertEquals("+919876543210", ContactSearchRepository.normalizePhone("+91 (987) 654-3210"))
    }

    @Test
    fun universalSearchProviders_includesRapidoAndCoreApps() {
        val ids = SearchEngine.universalSearchAppProviders.map { it.id }.toSet()
        assertTrue("rapido" in ids)
        assertTrue("google" in ids)
        assertTrue("maps" in ids)
        assertTrue("youtube" in ids)
    }

    @Test
    fun connectedAppCapabilities_andFavoritesOrder_workCleanly() {
        assertTrue(ConnectedAppType.MEET.supports(ConnectedAppAction.CALL))
        assertTrue(ConnectedAppType.MEET.supports(ConnectedAppAction.VIDEO))
        assertFalse(ConnectedAppType.MEET.supports(ConnectedAppAction.CHAT))

        assertTrue(ConnectedAppType.WHATSAPP.supports(ConnectedAppAction.CHAT))
        assertTrue(ConnectedAppType.WHATSAPP.supports(ConnectedAppAction.CALL))
        assertTrue(ConnectedAppType.WHATSAPP.supports(ConnectedAppAction.VIDEO))

        assertEquals(
            "+919876543210|VIDEO",
            ContactSearchRepository.contactActionKey("+91 98765-43210", ConnectedAppAction.VIDEO),
        )

        val contacts = listOf(
            ContactMatch(1L, "Alice", "+911111111111"),
            ContactMatch(2L, "Bob", "+912222222222"),
            ContactMatch(3L, "Charlie", "+913333333333"),
        )
        val sorted = ContactSearchRepository.sortFavoritesByOrder(
            contacts,
            listOf("+913333333333", "+911111111111"),
        )
        assertEquals(listOf("Charlie", "Alice", "Bob"), sorted.map { it.name })
    }
}

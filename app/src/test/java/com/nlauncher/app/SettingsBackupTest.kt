package com.nlauncher.app

import com.nlauncher.app.data.AppRef
import com.nlauncher.app.data.BadgeStyle
import com.nlauncher.app.data.BottomSearchBarMode
import com.nlauncher.app.data.DrawerLayoutMode
import com.nlauncher.app.data.HomeItem
import com.nlauncher.app.data.IconShape
import com.nlauncher.app.data.LauncherSettings
import com.nlauncher.app.data.LeftFeedMode
import com.nlauncher.app.data.SearchBarAction
import com.nlauncher.app.data.SettingsBackup
import com.nlauncher.app.data.SwipeDownAction
import com.nlauncher.app.data.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class SettingsBackupTest {
    @Test
    fun exportAndImport_roundTripsSettingsHomeAndDock() {
        val settings = LauncherSettings(
            themeMode = ThemeMode.AMOLED,
            dynamicColor = false,
            themedIcons = true,
            iconShape = IconShape.SQUIRCLE,
            iconScale = 1.05f,
            showHomeLabels = false,
            gridColumns = 4,
            gridRows = 6,
            lockHomeLayout = true,
            showBottomSearchBar = true,
            bottomSearchBarMode = BottomSearchBarMode.GOOGLE_NATIVE_WIDGET,
            bottomSearchWidgetId = 77,
            searchBarAction = SearchBarAction.GOOGLE_APP,
            defaultCallApp = "WHATSAPP",
            defaultMessageApp = "TELEGRAM",
            defaultVideoApp = "MEET",
            contactActionApps = mapOf("+919876543210|VIDEO" to "MEET", "+919876543210|CHAT" to "WHATSAPP"),
            showFavoriteContacts = false,
            favoriteContactOrder = listOf("+919876543210", "+911234567890"),
            atAGlanceEnabled = true,
            atAGlanceWeather = true,
            atAGlanceCalendar = false,
            atAGlanceAlarm = true,
            weatherUnitCelsius = false,
            customWeatherCity = "Hyderabad",
            leftFeedMode = LeftFeedMode.GLANCE_FEED,
            feedShowWeather = false,
            feedShowNotifications = true,
            feedShowQuickNotes = true,
            feedShowDeviceControls = false,
            feedShowSystemStorage = true,
            notificationBadgeStyle = BadgeStyle.COUNT,
            countOngoingNotifications = true,
            showNotificationPreviewsInPopup = true,
            drawerSuggestions = false,
            drawerShowLongNames = true,
            drawerOpenKeyboardOnSwipeUp = true,
            drawerLayoutMode = DrawerLayoutMode.CATEGORIZED,
            swipeDownAction = SwipeDownAction.SEARCH,
            doubleTapToLock = false,
            hapticFeedback = false,
            allowHomeRotation = true,
            wallpaperDimScrim = 0.2f,
            hiddenPackages = setOf("com.example.hidden"),
            protectHiddenWithBiometric = false,
        )
        val dock = listOf(
            AppRef("com.android.dialer", "DialerActivity"),
            AppRef("com.android.chrome", "Main"),
        )
        val homeItems = listOf(
            HomeItem.App("id1", 0, 2, 0, AppRef("com.whatsapp", "HomeActivity")),
            HomeItem.Widget("w1", 1, 0, 0, 4, 2, 42, "com.google.android.deskclock", "ClockWidget"),
        )

        val json = SettingsBackup.exportBackupJson(settings, homeItems, dock)
        val restored = SettingsBackup.importBackupJson(json)

        assertNotNull(restored)
        assertEquals(settings, restored!!.settings)
        assertEquals(dock, restored.dockItems)
        assertEquals(homeItems, restored.homeItems)
    }

    @Test
    fun importBackupJson_flattensLegacyFoldersToApps() {
        val json = """
            {
              "settings": {},
              "homeItems": [
                {
                  "id": "f1",
                  "type": "folder",
                  "page": 0,
                  "row": 2,
                  "col": 1,
                  "title": "Social",
                  "items": [
                    { "pkg": "com.instagram.android", "cls": "Main", "serial": 0 },
                    { "pkg": "com.whatsapp", "cls": "HomeActivity", "serial": 0 }
                  ]
                }
              ]
            }
        """.trimIndent()
        val restored = SettingsBackup.importBackupJson(json)
        assertNotNull(restored)
        assertEquals(2, restored!!.homeItems.size)
        val first = restored.homeItems[0] as HomeItem.App
        val second = restored.homeItems[1] as HomeItem.App
        assertEquals("com.instagram.android", first.appRef.packageName)
        assertEquals(0, first.page)
        assertEquals(2, first.row)
        assertEquals(1, first.col)
        assertEquals("com.whatsapp", second.appRef.packageName)
    }

    @Test
    fun importBackupJson_returnsNullOnInvalidJson() {
        assertNull(SettingsBackup.importBackupJson(""))
        assertNull(SettingsBackup.importBackupJson("{not valid json"))
    }
}

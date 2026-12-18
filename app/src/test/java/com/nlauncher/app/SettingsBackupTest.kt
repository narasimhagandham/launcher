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
            dockCount = 4,
            dockSuggestions = false,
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
            enabledSearchApps = setOf("google", "rapido", "maps"),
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
            HomeItem.Folder(
                id = "f1",
                page = 0,
                row = 2,
                col = 1,
                title = "Social",
                items = listOf(AppRef("com.instagram.android", "Main")),
            ),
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
    fun importBackupJson_returnsNullOnInvalidJson() {
        assertNull(SettingsBackup.importBackupJson(""))
        assertNull(SettingsBackup.importBackupJson("{not valid json"))
    }
}

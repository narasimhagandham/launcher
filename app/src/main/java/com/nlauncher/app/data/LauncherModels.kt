package com.nlauncher.app.data

import android.app.PendingIntent
import android.content.ComponentName
import android.os.UserHandle

enum class ThemeMode(val label: String) {
    SYSTEM("System default"),
    LIGHT("Light"),
    DARK("Dark"),
    AMOLED("AMOLED black"),
}

enum class IconShape(val label: String) {
    CIRCLE("Circle"),
    SQUIRCLE("Squircle"),
    ROUNDED_SQUARE("Rounded square"),
    TEARDROP("Teardrop"),
    PEBBLE("Pebble"),
}

enum class BadgeStyle(val label: String) {
    COUNT("Notification count"),
    DOT("Notification dot"),
    NONE("Off"),
}

enum class SearchBarAction(val label: String) {
    UNIVERSAL_SEARCH("N Universal Search"),
    GOOGLE_APP("Google App Search"),
}

enum class ConnectedAppAction(val label: String) {
    CHAT("Chat"),
    CALL("Call"),
    VIDEO("Video"),
}

enum class BottomSearchBarMode(val label: String) {
    MATERIAL_PIXEL("Material 3 Pixel Bar"),
    GOOGLE_NATIVE_WIDGET("Google Native Widget"),
    HIDDEN("Hidden"),
}

enum class LeftFeedMode(val label: String) {
    GLANCE_FEED("N Glance Feed"),
    GOOGLE_DISCOVER("Google Discover"),
    OFF("Off"),
}

enum class DrawerLayoutMode(val label: String) {
    GRID("Alphabetical grid"),
    CATEGORIZED("Categorized tabs"),
}

enum class SwipeDownAction(val label: String) {
    NOTIFICATIONS("Expand notifications"),
    SEARCH("Open search"),
    NONE("Do nothing"),
}

enum class AppCategory(val label: String) {
    COMMUNICATION("Communication"),
    MEDIA("Media & Audio"),
    PRODUCTIVITY("Productivity"),
    GAMES("Games"),
    UTILITIES("Tools & Utilities"),
    OTHER("Other"),
}

data class LauncherSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val dynamicColor: Boolean = true,
    val themedIcons: Boolean = false,
    val iconShape: IconShape = IconShape.CIRCLE,
    val iconScale: Float = 1.0f,
    val showHomeLabels: Boolean = true,
    val gridColumns: Int = 5,
    val gridRows: Int = 5,
    val dockCount: Int = 5,
    val dockSuggestions: Boolean = true,
    val lockHomeLayout: Boolean = false,
    val showBottomSearchBar: Boolean = true,
    val bottomSearchBarMode: BottomSearchBarMode = BottomSearchBarMode.MATERIAL_PIXEL,
    val bottomSearchWidgetId: Int = -1,
    val searchBarAction: SearchBarAction = SearchBarAction.UNIVERSAL_SEARCH,
    val defaultCallApp: String = "",
    val defaultMessageApp: String = "",
    val defaultVideoApp: String = "",
    val contactActionApps: Map<String, String> = emptyMap(),
    val showFavoriteContacts: Boolean = true,
    val favoriteContactOrder: List<String> = emptyList(),
    val enabledSearchApps: Set<String> = DEFAULT_ENABLED_SEARCH_APPS,
    val atAGlanceEnabled: Boolean = true,
    val atAGlanceWeather: Boolean = true,
    val atAGlanceCalendar: Boolean = true,
    val atAGlanceAlarm: Boolean = true,
    val weatherUnitCelsius: Boolean = true,
    val customWeatherCity: String = "",
    val leftFeedMode: LeftFeedMode = LeftFeedMode.GLANCE_FEED,
    val feedShowWeather: Boolean = true,
    val feedShowNotifications: Boolean = true,
    val feedShowQuickNotes: Boolean = true,
    val feedShowDeviceControls: Boolean = true,
    val feedShowSystemStorage: Boolean = true,
    val notificationBadgeStyle: BadgeStyle = BadgeStyle.COUNT,
    val countOngoingNotifications: Boolean = false,
    val showNotificationPreviewsInPopup: Boolean = true,
    val drawerSuggestions: Boolean = true,
    val drawerShowLongNames: Boolean = true,
    val drawerOpenKeyboardOnSwipeUp: Boolean = false,
    val drawerLayoutMode: DrawerLayoutMode = DrawerLayoutMode.GRID,
    val swipeDownAction: SwipeDownAction = SwipeDownAction.NOTIFICATIONS,
    val doubleTapToLock: Boolean = true,
    val hapticFeedback: Boolean = true,
    val allowHomeRotation: Boolean = false,
    val wallpaperDimScrim: Float = 0.08f,
    val hiddenPackages: Set<String> = emptySet(),
    val protectHiddenWithBiometric: Boolean = true,
) {
    fun globalDefaultAppFor(action: ConnectedAppAction): String = when (action) {
        ConnectedAppAction.CALL -> defaultCallApp
        ConnectedAppAction.CHAT -> defaultMessageApp
        ConnectedAppAction.VIDEO -> defaultVideoApp
    }

    companion object {
        val DEFAULT_ENABLED_SEARCH_APPS = setOf(
            "google",
            "rapido",
            "youtube",
            "maps",
            "playstore",
        )
    }
}

data class AppRef(
    val packageName: String,
    val activityName: String,
    val profileSerial: Long = 0L,
) {
    val key: String get() = "$packageName/$activityName#$profileSerial"
}

data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val category: AppCategory,
    val profileSerial: Long = 0L,
    val isWorkProfile: Boolean = false,
    val userHandle: UserHandle? = null,
    val installTime: Long = 0L,
) {
    val ref: AppRef get() = AppRef(packageName, activityName, profileSerial)
    val componentName: ComponentName get() = ComponentName(packageName, activityName)
    val key: String get() = ref.key
}

data class AppShortcutItem(
    val id: String,
    val packageName: String,
    val shortLabel: String,
    val longLabel: String?,
    val isPinned: Boolean = false,
    val profileSerial: Long = 0L,
)

sealed interface HomeItem {
    val id: String
    val page: Int
    val row: Int
    val col: Int

    data class App(
        override val id: String,
        override val page: Int,
        override val row: Int,
        override val col: Int,
        val appRef: AppRef,
    ) : HomeItem

    data class Folder(
        override val id: String,
        override val page: Int,
        override val row: Int,
        override val col: Int,
        val title: String,
        val items: List<AppRef>,
    ) : HomeItem

    data class Widget(
        override val id: String,
        override val page: Int,
        override val row: Int,
        override val col: Int,
        val spanX: Int,
        val spanY: Int,
        val appWidgetId: Int,
        val providerPackage: String,
        val providerClass: String,
    ) : HomeItem
}

data class NotificationPreview(
    val key: String,
    val title: String,
    val text: String,
    val timestamp: Long,
    val isOngoing: Boolean,
    val contentIntent: PendingIntent? = null,
)

data class PackageNotificationInfo(
    val packageName: String,
    val count: Int,
    val previews: List<NotificationPreview>,
    val latestTimestamp: Long,
)

data class AtAGlanceState(
    val dateLine: String = "",
    val weatherTempText: String? = null,
    val weatherCondition: String? = null,
    val weatherCode: Int = -1,
    val weatherCity: String? = null,
    val nextEventTitle: String? = null,
    val nextEventTime: String? = null,
    val nextAlarmTime: String? = null,
    val batteryPercent: Int = -1,
    val isCharging: Boolean = false,
    val bluetoothDeviceName: String? = null,
)

data class WidgetProviderItem(
    val packageName: String,
    val className: String,
    val appName: String,
    val widgetLabel: String,
    val minCellsX: Int,
    val minCellsY: Int,
    val providerComponent: ComponentName,
    val minWidthDp: Int = 0,
    val minHeightDp: Int = 0,
)

data class LauncherBackup(
    val settings: LauncherSettings,
    val homeItems: List<HomeItem>,
    val dockItems: List<AppRef>,
)

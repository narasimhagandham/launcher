package com.nlauncher.app.data

import org.json.JSONArray
import org.json.JSONObject

object SettingsBackup {
    private const val BACKUP_VERSION = 1

    fun exportBackupJson(
        settings: LauncherSettings,
        homeItems: List<HomeItem>,
        dockItems: List<AppRef>,
    ): String {
        val root = JSONObject()
        root.put("version", BACKUP_VERSION)
        root.put("settings", encodeSettings(settings))
        root.put("dock", encodeAppRefArray(dockItems))
        root.put("homeItems", encodeHomeItems(homeItems))
        return root.toString(2)
    }

    fun importBackupJson(json: String): LauncherBackup? = runCatching {
        if (json.isBlank()) return null
        val root = JSONObject(json)
        val settingsObj = root.optJSONObject("settings") ?: return null
        val settings = decodeSettings(settingsObj)
        val dock = decodeAppRefArray(root.optJSONArray("dock"))
        val homeItems = decodeHomeItems(root.optJSONArray("homeItems"))
        LauncherBackup(
            settings = settings,
            homeItems = homeItems,
            dockItems = dock,
        )
    }.getOrNull()

    fun encodeSettings(s: LauncherSettings): JSONObject = JSONObject().apply {
        put("themeMode", s.themeMode.name)
        put("dynamicColor", s.dynamicColor)
        put("themedIcons", s.themedIcons)
        put("iconShape", s.iconShape.name)
        put("iconScale", s.iconScale.toDouble())
        put("showHomeLabels", s.showHomeLabels)
        put("gridColumns", s.gridColumns)
        put("gridRows", s.gridRows)
        put("lockHomeLayout", s.lockHomeLayout)
        put("showBottomSearchBar", s.showBottomSearchBar)
        put("bottomSearchBarMode", s.bottomSearchBarMode.name)
        put("bottomSearchWidgetId", s.bottomSearchWidgetId)
        put("searchBarAction", s.searchBarAction.name)
        put("defaultCallApp", s.defaultCallApp)
        put("defaultMessageApp", s.defaultMessageApp)
        put("defaultVideoApp", s.defaultVideoApp)
        put("contactActionApps", JSONObject().apply { s.contactActionApps.forEach { (k, v) -> put(k, v) } })
        put("showFavoriteContacts", s.showFavoriteContacts)
        put("favoriteContactOrder", JSONArray(s.favoriteContactOrder))
        put("atAGlanceEnabled", s.atAGlanceEnabled)
        put("atAGlanceWeather", s.atAGlanceWeather)
        put("atAGlanceCalendar", s.atAGlanceCalendar)
        put("atAGlanceAlarm", s.atAGlanceAlarm)
        put("weatherUnitCelsius", s.weatherUnitCelsius)
        put("customWeatherCity", s.customWeatherCity)
        put("leftFeedMode", s.leftFeedMode.name)
        put("feedShowWeather", s.feedShowWeather)
        put("feedShowNotifications", s.feedShowNotifications)
        put("feedShowQuickNotes", s.feedShowQuickNotes)
        put("feedShowDeviceControls", s.feedShowDeviceControls)
        put("feedShowSystemStorage", s.feedShowSystemStorage)
        put("notificationBadgeStyle", s.notificationBadgeStyle.name)
        put("countOngoingNotifications", s.countOngoingNotifications)
        put("showNotificationPreviewsInPopup", s.showNotificationPreviewsInPopup)
        put("drawerSuggestions", s.drawerSuggestions)
        put("drawerShowLongNames", s.drawerShowLongNames)
        put("drawerOpenKeyboardOnSwipeUp", s.drawerOpenKeyboardOnSwipeUp)
        put("drawerLayoutMode", s.drawerLayoutMode.name)
        put("swipeDownAction", s.swipeDownAction.name)
        put("doubleTapToLock", s.doubleTapToLock)
        put("hapticFeedback", s.hapticFeedback)
        put("allowHomeRotation", s.allowHomeRotation)
        put("wallpaperDimScrim", s.wallpaperDimScrim.toDouble())
        put("hiddenPackages", JSONArray(s.hiddenPackages.sorted()))
        put("protectHiddenWithBiometric", s.protectHiddenWithBiometric)
    }

    fun decodeSettings(obj: JSONObject): LauncherSettings {
        val defaults = LauncherSettings()
        val hidden = mutableSetOf<String>()
        obj.optJSONArray("hiddenPackages")?.let { arr ->
            for (i in 0 until arr.length()) {
                arr.optString(i).takeIf { it.isNotBlank() }?.let(hidden::add)
            }
        }
        val favOrderArr = obj.optJSONArray("favoriteContactOrder")
        val favoriteContactOrder = if (favOrderArr != null) {
            buildList {
                for (i in 0 until favOrderArr.length()) {
                    favOrderArr.optString(i).takeIf { it.isNotBlank() }?.let(::add)
                }
            }
        } else {
            defaults.favoriteContactOrder
        }
        return LauncherSettings(
            themeMode = enumOrDefault(obj.optString("themeMode"), defaults.themeMode),
            dynamicColor = obj.optBoolean("dynamicColor", defaults.dynamicColor),
            themedIcons = obj.optBoolean("themedIcons", defaults.themedIcons),
            iconShape = enumOrDefault(obj.optString("iconShape"), defaults.iconShape),
            iconScale = obj.optDouble("iconScale", defaults.iconScale.toDouble()).toFloat().coerceIn(0.70f, 1.35f),
            showHomeLabels = obj.optBoolean("showHomeLabels", defaults.showHomeLabels),
            gridColumns = obj.optInt("gridColumns", defaults.gridColumns).coerceIn(4, 6),
            gridRows = obj.optInt("gridRows", defaults.gridRows).coerceIn(4, 7),
            lockHomeLayout = obj.optBoolean("lockHomeLayout", defaults.lockHomeLayout),
            showBottomSearchBar = obj.optBoolean("showBottomSearchBar", defaults.showBottomSearchBar),
            bottomSearchBarMode = enumOrDefault(
                obj.optString("bottomSearchBarMode"),
                if (obj.has("showBottomSearchBar") && !obj.optBoolean("showBottomSearchBar", true)) {
                    BottomSearchBarMode.HIDDEN
                } else {
                    defaults.bottomSearchBarMode
                },
            ),
            bottomSearchWidgetId = obj.optInt("bottomSearchWidgetId", defaults.bottomSearchWidgetId),
            searchBarAction = enumOrDefault(obj.optString("searchBarAction"), defaults.searchBarAction),
            defaultCallApp = obj.optString("defaultCallApp", defaults.defaultCallApp),
            defaultMessageApp = obj.optString("defaultMessageApp", defaults.defaultMessageApp),
            defaultVideoApp = obj.optString("defaultVideoApp", defaults.defaultVideoApp),
            contactActionApps = obj.optJSONObject("contactActionApps")?.let { o ->
                o.keys().asSequence().associateWith { o.optString(it) }.filterValues { it.isNotBlank() }
            } ?: defaults.contactActionApps,
            showFavoriteContacts = obj.optBoolean("showFavoriteContacts", defaults.showFavoriteContacts),
            favoriteContactOrder = favoriteContactOrder,
            atAGlanceEnabled = obj.optBoolean("atAGlanceEnabled", defaults.atAGlanceEnabled),
            atAGlanceWeather = obj.optBoolean("atAGlanceWeather", defaults.atAGlanceWeather),
            atAGlanceCalendar = obj.optBoolean("atAGlanceCalendar", defaults.atAGlanceCalendar),
            atAGlanceAlarm = obj.optBoolean("atAGlanceAlarm", defaults.atAGlanceAlarm),
            weatherUnitCelsius = obj.optBoolean("weatherUnitCelsius", defaults.weatherUnitCelsius),
            customWeatherCity = obj.optString("customWeatherCity", defaults.customWeatherCity),
            leftFeedMode = enumOrDefault(obj.optString("leftFeedMode"), defaults.leftFeedMode),
            feedShowWeather = obj.optBoolean("feedShowWeather", defaults.feedShowWeather),
            feedShowNotifications = obj.optBoolean("feedShowNotifications", defaults.feedShowNotifications),
            feedShowQuickNotes = obj.optBoolean("feedShowQuickNotes", defaults.feedShowQuickNotes),
            feedShowDeviceControls = obj.optBoolean("feedShowDeviceControls", defaults.feedShowDeviceControls),
            feedShowSystemStorage = obj.optBoolean("feedShowSystemStorage", defaults.feedShowSystemStorage),
            notificationBadgeStyle = enumOrDefault(obj.optString("notificationBadgeStyle"), defaults.notificationBadgeStyle),
            countOngoingNotifications = obj.optBoolean("countOngoingNotifications", defaults.countOngoingNotifications),
            showNotificationPreviewsInPopup = obj.optBoolean("showNotificationPreviewsInPopup", defaults.showNotificationPreviewsInPopup),
            drawerSuggestions = obj.optBoolean("drawerSuggestions", defaults.drawerSuggestions),
            drawerShowLongNames = obj.optBoolean("drawerShowLongNames", defaults.drawerShowLongNames),
            drawerOpenKeyboardOnSwipeUp = obj.optBoolean("drawerOpenKeyboardOnSwipeUp", defaults.drawerOpenKeyboardOnSwipeUp),
            drawerLayoutMode = enumOrDefault(obj.optString("drawerLayoutMode"), defaults.drawerLayoutMode),
            swipeDownAction = enumOrDefault(obj.optString("swipeDownAction"), defaults.swipeDownAction),
            doubleTapToLock = obj.optBoolean("doubleTapToLock", defaults.doubleTapToLock),
            hapticFeedback = obj.optBoolean("hapticFeedback", defaults.hapticFeedback),
            allowHomeRotation = obj.optBoolean("allowHomeRotation", defaults.allowHomeRotation),
            wallpaperDimScrim = obj.optDouble("wallpaperDimScrim", defaults.wallpaperDimScrim.toDouble()).toFloat().coerceIn(0f, 0.5f),
            hiddenPackages = hidden,
            protectHiddenWithBiometric = obj.optBoolean("protectHiddenWithBiometric", defaults.protectHiddenWithBiometric),
        )
    }

    fun encodeAppRefArray(items: List<AppRef>): JSONArray = JSONArray().apply {
        items.forEach { ref ->
            put(
                JSONObject()
                    .put("pkg", ref.packageName)
                    .put("cls", ref.activityName)
                    .put("serial", ref.profileSerial),
            )
        }
    }

    fun decodeAppRefArray(arr: JSONArray?): List<AppRef> {
        if (arr == null) return emptyList()
        val result = mutableListOf<AppRef>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val pkg = o.optString("pkg")
            val cls = o.optString("cls")
            if (pkg.isNotBlank() && cls.isNotBlank()) {
                result.add(AppRef(pkg, cls, o.optLong("serial", 0L)))
            }
        }
        return result
    }

    fun encodeHomeItems(items: List<HomeItem>): JSONArray = JSONArray().apply {
        items.forEach { item ->
            val obj = JSONObject()
                .put("id", item.id)
                .put("page", item.page)
                .put("row", item.row)
                .put("col", item.col)
            when (item) {
                is HomeItem.App -> {
                    obj.put("type", "app")
                        .put("pkg", item.appRef.packageName)
                        .put("cls", item.appRef.activityName)
                        .put("serial", item.appRef.profileSerial)
                }
                is HomeItem.Widget -> {
                    obj.put("type", "widget")
                        .put("spanX", item.spanX)
                        .put("spanY", item.spanY)
                        .put("widgetId", item.appWidgetId)
                        .put("providerPkg", item.providerPackage)
                        .put("providerCls", item.providerClass)
                }
            }
            put(obj)
        }
    }

    fun decodeHomeItems(arr: JSONArray?): List<HomeItem> {
        if (arr == null) return emptyList()
        val result = mutableListOf<HomeItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id = o.optString("id").ifBlank { continue }
            val page = o.optInt("page", 0).coerceAtLeast(0)
            val row = o.optInt("row", 0).coerceAtLeast(0)
            val col = o.optInt("col", 0).coerceAtLeast(0)
            when (o.optString("type")) {
                "app" -> {
                    val pkg = o.optString("pkg")
                    val cls = o.optString("cls")
                    if (pkg.isNotBlank() && cls.isNotBlank()) {
                        result.add(
                            HomeItem.App(
                                id = id,
                                page = page,
                                row = row,
                                col = col,
                                appRef = AppRef(pkg, cls, o.optLong("serial", 0L)),
                            ),
                        )
                    }
                }
                "folder" -> {
                    // Folders have been removed; flatten any legacy saved folder into app icons.
                    val items = decodeAppRefArray(o.optJSONArray("items"))
                    items.forEachIndexed { idx, appRef ->
                        val itemId = if (idx == 0) id else "${id}_app_$idx"
                        val (targetPage, targetRow, targetCol) = if (idx == 0) {
                            Triple(page, row, col)
                        } else {
                            findNextOpenCellForMigration(result, page)
                        }
                        result.add(
                            HomeItem.App(
                                id = itemId,
                                page = targetPage,
                                row = targetRow,
                                col = targetCol,
                                appRef = appRef,
                            ),
                        )
                    }
                }
                "widget" -> {
                    val widgetId = o.optInt("widgetId", -1)
                    val pkg = o.optString("providerPkg")
                    val cls = o.optString("providerCls")
                    if (widgetId >= 0 && pkg.isNotBlank() && cls.isNotBlank()) {
                        result.add(
                            HomeItem.Widget(
                                id = id,
                                page = page,
                                row = row,
                                col = col,
                                spanX = o.optInt("spanX", 2).coerceIn(1, 5),
                                spanY = o.optInt("spanY", 2).coerceIn(1, 5),
                                appWidgetId = widgetId,
                                providerPackage = pkg,
                                providerClass = cls,
                            ),
                        )
                    }
                }
            }
        }
        return result
    }

    private fun findNextOpenCellForMigration(existing: List<HomeItem>, preferredPage: Int): Triple<Int, Int, Int> {
        val cols = 4
        val rows = 6
        for (p in preferredPage..(preferredPage + 5)) {
            val startRow = if (p == 0) 1 else 0
            for (r in startRow until rows) {
                for (c in 0 until cols) {
                    val occupied = existing.any { item ->
                        if (item.page != p) {
                            false
                        } else if (item is HomeItem.Widget) {
                            r in item.row until (item.row + item.spanY) && c in item.col until (item.col + item.spanX)
                        } else {
                            item.row == r && item.col == c
                        }
                    }
                    if (!occupied) return Triple(p, r, c)
                }
            }
        }
        return Triple(preferredPage + 1, 0, 0)
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(name: String, default: T): T =
        enumValues<T>().firstOrNull { it.name.equals(name, ignoreCase = true) } ?: default
}

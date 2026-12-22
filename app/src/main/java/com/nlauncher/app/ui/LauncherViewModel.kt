package com.nlauncher.app.ui

import android.app.Application
import android.content.pm.ShortcutInfo
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nlauncher.app.NLauncherApplication
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.AppIconAssets
import com.nlauncher.app.data.AppRef
import com.nlauncher.app.data.AtAGlanceState
import com.nlauncher.app.data.HomeItem
import com.nlauncher.app.data.LauncherSettings
import com.nlauncher.app.data.PackageNotificationInfo
import com.nlauncher.app.data.SettingsBackup
import com.nlauncher.app.data.WidgetProviderItem
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class LauncherViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as NLauncherApplication
    val prefsRepo = app.prefsRepository
    val appRepo = app.appRepository
    val badgeRepo = app.notificationBadgeRepository
    val glanceRepo = app.atAGlanceRepository
    val widgetHost = app.widgetHostController
    val contactSearchRepo = app.contactSearchRepository

    val apps: StateFlow<List<AppEntry>> = appRepo.apps
    val iconCacheVersion: StateFlow<Int> = appRepo.iconCacheVersion
    val settings: StateFlow<LauncherSettings> = prefsRepo.settings
    val homeItems: StateFlow<List<HomeItem>> = prefsRepo.homeItems
    val dockItems: StateFlow<List<AppRef>> = prefsRepo.dockItems
    val launchCounts: StateFlow<Map<String, Int>> = prefsRepo.launchCounts
    val badges: StateFlow<Map<String, PackageNotificationInfo>> = badgeRepo.badges
    val listenerConnected: StateFlow<Boolean> = badgeRepo.listenerConnected
    val atAGlance: StateFlow<AtAGlanceState> = glanceRepo.state
    val quickNote: StateFlow<String> = prefsRepo.quickNote

    val suggestedApps: StateFlow<List<AppEntry>> = combine(
        apps,
        launchCounts,
        settings,
    ) { allApps, counts, s ->
        appRepo.getSuggestedApps(allApps, counts, s.hiddenPackages, limit = 5)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            settings
                .map { it.countOngoingNotifications }
                .distinctUntilChanged()
                .collect { includeOngoing ->
                    badgeRepo.setIncludeOngoing(includeOngoing)
                }
        }
        viewModelScope.launch {
            settings
                .map { s ->
                    listOf(
                        s.atAGlanceEnabled,
                        s.atAGlanceWeather,
                        s.atAGlanceCalendar,
                        s.atAGlanceAlarm,
                        s.weatherUnitCelsius,
                        s.customWeatherCity,
                    )
                }
                .distinctUntilChanged()
                .collect {
                    glanceRepo.refresh(settings.value)
                }
        }
        viewModelScope.launch {
            apps.collect { loaded ->
                if (loaded.isNotEmpty() && !prefsRepo.hasInitializedDefaultLayout) {
                    prefsRepo.setDockItems(emptyList())
                    prefsRepo.setHomeItems(emptyList())
                    prefsRepo.markInitialized()
                }
            }
        }
    }

    fun getIconAssets(entry: AppEntry): AppIconAssets? = appRepo.getIconAssets(entry)

    suspend fun getShortcuts(entry: AppEntry): List<ShortcutInfo> = appRepo.getShortcuts(entry)

    fun launchApp(entry: AppEntry) {
        if (appRepo.launchApp(entry)) {
            prefsRepo.recordLaunch(entry.key)
        }
    }

    fun launchShortcut(shortcut: ShortcutInfo, parentEntry: AppEntry) {
        if (appRepo.launchShortcut(shortcut)) {
            prefsRepo.recordLaunch(parentEntry.key)
        }
    }

    fun openAppInfo(entry: AppEntry) = appRepo.openAppInfo(entry)

    fun uninstallApp(packageName: String) = appRepo.uninstallApp(packageName)

    fun onLauncherResumed() {
        glanceRepo.refresh(settings.value, forceWeather = false)
    }

    fun refreshAll() {
        appRepo.refreshApps()
        glanceRepo.refresh(settings.value, forceWeather = false)
    }

    fun refreshAtAGlance(forceWeather: Boolean = false) {
        glanceRepo.refresh(settings.value, forceWeather = forceWeather)
    }

    fun dismissNotification(key: String) = badgeRepo.dismissNotification(key)

    fun clearPackageNotifications(packageName: String) = badgeRepo.clearPackage(packageName)

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        prefsRepo.updateSettings(transform)
    }

    fun pinToHome(entry: AppEntry, preferredPage: Int = 0) {
        val current = homeItems.value.toMutableList()
        val s = settings.value
        val (page, row, col) = findFirstOpenCell(current, preferredPage, s.gridRows, s.gridColumns, s.atAGlanceEnabled)
        current.add(
            HomeItem.App(
                id = "app_${UUID.randomUUID()}",
                page = page,
                row = row,
                col = col,
                appRef = entry.ref,
            ),
        )
        prefsRepo.setHomeItems(current)
    }

    fun removeHomeItem(id: String) {
        val target = homeItems.value.firstOrNull { it.id == id }
        if (target is HomeItem.Widget) {
            widgetHost.deleteWidgetId(target.appWidgetId)
        }
        prefsRepo.setHomeItems(homeItems.value.filterNot { it.id == id })
    }

    fun deleteHomePage(page: Int) {
        val items = homeItems.value
        items.filter { it.page == page && it is HomeItem.Widget }
            .forEach { widgetHost.deleteWidgetId((it as HomeItem.Widget).appWidgetId) }
        prefsRepo.setHomeItems(
            items.filter { it.page != page }.map { item ->
                if (item.page <= page) {
                    item
                } else {
                    when (item) {
                        is HomeItem.App -> item.copy(page = item.page - 1)
                        is HomeItem.Folder -> item.copy(page = item.page - 1)
                        is HomeItem.Widget -> item.copy(page = item.page - 1)
                    }
                }
            },
        )
    }

    fun moveHomeItem(id: String, targetPage: Int, targetRow: Int, targetCol: Int) {
        val list = homeItems.value.toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx < 0) return
        val item = list[idx]
        val otherItems = list.filter { it.id != id }
        if (item is HomeItem.Widget) {
            val s = settings.value
            val minRow = if (targetPage == 0 && s.atAGlanceEnabled) 1 else 0
            val row = targetRow.coerceIn(minRow, (s.gridRows - item.spanY).coerceAtLeast(minRow))
            val col = targetCol.coerceIn(0, (s.gridColumns - item.spanX).coerceAtLeast(0))
            val blocked = (0 until item.spanY).any { dr ->
                (0 until item.spanX).any { dc ->
                    isCellOccupied(otherItems, targetPage, row + dr, col + dc)
                }
            }
            if (blocked) return
            list[idx] = item.copy(page = targetPage, row = row, col = col)
            prefsRepo.setHomeItems(list)
            return
        }
        val occupant = otherItems.firstOrNull {
            it.page == targetPage && it.row == targetRow && it.col == targetCol
        }
        val occupiedBySpan = isCellOccupied(otherItems, targetPage, targetRow, targetCol)
        if (occupiedBySpan) {
            if (item is HomeItem.App && occupant is HomeItem.App) {
                val folder = HomeItem.Folder(
                    id = "folder_${UUID.randomUUID()}",
                    page = targetPage,
                    row = targetRow,
                    col = targetCol,
                    title = "Folder",
                    items = listOf(occupant.appRef, item.appRef),
                )
                list.removeAll { it.id == item.id || it.id == occupant.id }
                list.add(folder)
                prefsRepo.setHomeItems(list)
                return
            } else if (item is HomeItem.App && occupant is HomeItem.Folder) {
                val updatedFolder = occupant.copy(
                    items = (occupant.items + item.appRef).distinctBy { it.key },
                )
                list.removeAll { it.id == item.id }
                val fIdx = list.indexOfFirst { it.id == occupant.id }
                if (fIdx >= 0) list[fIdx] = updatedFolder
                prefsRepo.setHomeItems(list)
                return
            } else if (item is HomeItem.Folder && (occupant is HomeItem.App || occupant is HomeItem.Folder)) {
                val occIdx = list.indexOfFirst { it.id == occupant.id }
                val oldPage = item.page
                val oldRow = item.row
                val oldCol = item.col
                list[idx] = item.copy(page = occupant.page, row = occupant.row, col = occupant.col)
                if (occIdx >= 0) {
                    list[occIdx] = when (occupant) {
                        is HomeItem.App -> occupant.copy(page = oldPage, row = oldRow, col = oldCol)
                        is HomeItem.Folder -> occupant.copy(page = oldPage, row = oldRow, col = oldCol)
                        is HomeItem.Widget -> occupant
                    }
                }
                prefsRepo.setHomeItems(list)
                return
            }
            return
        }
        list[idx] = when (item) {
            is HomeItem.App -> item.copy(page = targetPage, row = targetRow, col = targetCol)
            is HomeItem.Folder -> item.copy(page = targetPage, row = targetRow, col = targetCol)
            is HomeItem.Widget -> item.copy(page = targetPage, row = targetRow, col = targetCol)
        }
        prefsRepo.setHomeItems(list)
    }

    fun renameFolder(folderId: String, title: String) {
        val clean = title.trim().ifBlank { "Folder" }
        prefsRepo.setHomeItems(
            homeItems.value.map { item ->
                if (item is HomeItem.Folder && item.id == folderId) item.copy(title = clean) else item
            },
        )
    }

    fun addToDock(entry: AppEntry): Boolean {
        val current = dockItems.value
        if (current.any { it.packageName == entry.packageName }) return true
        if (current.size >= MAX_DOCK_ITEMS) return false
        prefsRepo.setDockItems(current + entry.ref)
        return true
    }

    fun removeFromDock(packageName: String) {
        prefsRepo.setDockItems(dockItems.value.filterNot { it.packageName == packageName })
    }

    fun moveDockItem(fromKey: String, toKey: String) {
        val list = dockItems.value.toMutableList()
        if (list.size < 2 || fromKey == toKey) return
        val from = list.indexOfFirst { it.key == fromKey }
        val to = list.indexOfFirst { it.key == toKey }
        if (from < 0 || to < 0 || from == to) return
        list.add(to, list.removeAt(from))
        prefsRepo.setDockItems(list)
    }

    fun removeAppFromFolder(folderId: String, appRef: AppRef) {
        prefsRepo.setHomeItems(homeItemsWithoutFolderApp(homeItems.value, folderId, appRef))
    }

    fun moveAppOutOfFolderToHome(folderId: String, entry: AppEntry) {
        val current = homeItemsWithoutFolderApp(homeItems.value, folderId, entry.ref).toMutableList()
        val s = settings.value
        val folderPage = (homeItems.value.firstOrNull { it.id == folderId })?.page ?: 0
        val (page, row, col) = findFirstOpenCell(current, folderPage, s.gridRows, s.gridColumns, s.atAGlanceEnabled)
        current.add(
            HomeItem.App(
                id = "app_${UUID.randomUUID()}",
                page = page,
                row = row,
                col = col,
                appRef = entry.ref,
            ),
        )
        prefsRepo.setHomeItems(current)
    }

    private fun homeItemsWithoutFolderApp(items: List<HomeItem>, folderId: String, appRef: AppRef): List<HomeItem> =
        items.mapNotNull { item ->
            if (item is HomeItem.Folder && item.id == folderId) {
                val remaining = item.items.filterNot { it.key == appRef.key }
                when {
                    remaining.isEmpty() -> null
                    remaining.size == 1 -> HomeItem.App(
                        id = "app_${UUID.randomUUID()}",
                        page = item.page,
                        row = item.row,
                        col = item.col,
                        appRef = remaining.first(),
                    )
                    else -> item.copy(items = remaining)
                }
            } else {
                item
            }
        }

    fun addWidgetToHome(appWidgetId: Int, provider: WidgetProviderItem, preferredPage: Int) {
        val s = settings.value
        val dm = getApplication<Application>().resources.displayMetrics
        val screenWidthDp = dm.widthPixels / dm.density
        val screenHeightDp = dm.heightPixels / dm.density
        val cellWidthDp = ((screenWidthDp - 28f) / s.gridColumns).coerceAtLeast(40f)
        val visibleRows = (s.gridRows - if (s.atAGlanceEnabled) 1 else 0).coerceAtLeast(3)
        // Reserve room for status bar, At a Glance and search bar
        val cellHeightDp = ((screenHeightDp - 320f) / visibleRows).coerceAtLeast(72f)
        val maxSpanY = (s.gridRows - if (s.atAGlanceEnabled) 1 else 0).coerceAtLeast(1)
        val spanX = if (provider.minWidthDp > 0) {
            kotlin.math.ceil(provider.minWidthDp / cellWidthDp).toInt().coerceIn(1, s.gridColumns)
        } else {
            provider.minCellsX.coerceIn(1, s.gridColumns)
        }
        val spanY = if (provider.minHeightDp > 0) {
            kotlin.math.ceil(provider.minHeightDp / cellHeightDp).toInt().coerceIn(1, maxSpanY)
        } else {
            provider.minCellsY.coerceIn(1, maxSpanY)
        }
        val current = homeItems.value.toMutableList()
        val (page, row, col) = findFirstOpenSpan(
            items = current,
            preferredPage = preferredPage,
            rows = s.gridRows,
            cols = s.gridColumns,
            spanX = spanX,
            spanY = spanY,
            atAGlanceEnabled = s.atAGlanceEnabled,
        )
        current.add(
            HomeItem.Widget(
                id = "widget_${UUID.randomUUID()}",
                page = page,
                row = row,
                col = col,
                spanX = spanX,
                spanY = spanY,
                appWidgetId = appWidgetId,
                providerPackage = provider.packageName,
                providerClass = provider.className,
            ),
        )
        prefsRepo.setHomeItems(current)
    }

    fun resizeWidget(widgetId: String, spanX: Int, spanY: Int) {
        val s = settings.value
        prefsRepo.setHomeItems(
            homeItems.value.map { item ->
                if (item is HomeItem.Widget && item.id == widgetId) {
                    val clampedX = spanX.coerceIn(1, s.gridColumns - item.col)
                    val clampedY = spanY.coerceIn(1, s.gridRows - item.row)
                    item.copy(spanX = clampedX, spanY = clampedY)
                } else {
                    item
                }
            },
        )
    }

    fun hidePackage(packageName: String) {
        updateSettings { it.copy(hiddenPackages = it.hiddenPackages + packageName) }
    }

    fun unhidePackage(packageName: String) {
        updateSettings { it.copy(hiddenPackages = it.hiddenPackages - packageName) }
    }

    fun setQuickNote(note: String) = prefsRepo.setQuickNote(note)

    fun exportBackupJson(): String = SettingsBackup.exportBackupJson(
        settings = settings.value,
        homeItems = homeItems.value,
        dockItems = dockItems.value,
    )

    fun importBackupJson(json: String): Boolean {
        val parsed = SettingsBackup.importBackupJson(json) ?: return false
        prefsRepo.applyBackup(parsed)
        return true
    }

    fun resetLayout() {
        prefsRepo.resetLayout()
        val loaded = apps.value
        if (loaded.isNotEmpty()) {
            prefsRepo.setHomeItems(emptyList())
            prefsRepo.markInitialized()
        }
    }

    private fun isCellOccupied(items: List<HomeItem>, page: Int, row: Int, col: Int): Boolean {
        return items.any { item ->
            if (item.page != page) return@any false
            when (item) {
                is HomeItem.Widget ->
                    row in item.row until (item.row + item.spanY) &&
                        col in item.col until (item.col + item.spanX)
                else -> item.row == row && item.col == col
            }
        }
    }

    private fun findFirstOpenSpan(
        items: List<HomeItem>,
        preferredPage: Int,
        rows: Int,
        cols: Int,
        spanX: Int,
        spanY: Int,
        atAGlanceEnabled: Boolean,
    ): Triple<Int, Int, Int> {
        var page = preferredPage.coerceAtLeast(0)
        repeat(10) {
            val startRow = if (page == 0 && atAGlanceEnabled) 1 else 0
            val maxStartRow = (rows - spanY).coerceAtLeast(startRow)
            val maxStartCol = (cols - spanX).coerceAtLeast(0)
            for (r in startRow..maxStartRow) {
                for (c in 0..maxStartCol) {
                    var free = true
                    for (dr in 0 until spanY) {
                        for (dc in 0 until spanX) {
                            if (isCellOccupied(items, page, r + dr, c + dc)) {
                                free = false
                                break
                            }
                        }
                        if (!free) break
                    }
                    if (free) return Triple(page, r, c)
                }
            }
            page++
        }
        return Triple(page, 0, 0)
    }

    private fun findFirstOpenCell(
        items: List<HomeItem>,
        preferredPage: Int,
        rows: Int,
        cols: Int,
        atAGlanceEnabled: Boolean,
    ): Triple<Int, Int, Int> = findFirstOpenSpan(
        items = items,
        preferredPage = preferredPage,
        rows = rows,
        cols = cols,
        spanX = 1,
        spanY = 1,
        atAGlanceEnabled = atAGlanceEnabled,
    )
}

const val MAX_DOCK_ITEMS = 5

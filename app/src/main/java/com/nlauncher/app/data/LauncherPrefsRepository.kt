package com.nlauncher.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class LauncherPrefsRepository(context: Context) {
    private val prefs = context.getSharedPreferences("nlauncher_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private val _homeItems = MutableStateFlow(loadHomeItems())
    val homeItems: StateFlow<List<HomeItem>> = _homeItems.asStateFlow()

    private val _dockItems = MutableStateFlow(loadDockItems())
    val dockItems: StateFlow<List<AppRef>> = _dockItems.asStateFlow()

    private val _launchCounts = MutableStateFlow(loadLaunchCounts())
    val launchCounts: StateFlow<Map<String, Int>> = _launchCounts.asStateFlow()

    private val _quickNote = MutableStateFlow(prefs.getString(KEY_QUICK_NOTE, "") ?: "")
    val quickNote: StateFlow<String> = _quickNote.asStateFlow()

    val hasInitializedDefaultLayout: Boolean
        get() = prefs.getBoolean(KEY_INITIALIZED, false)

    fun markInitialized() {
        prefs.edit().putBoolean(KEY_INITIALIZED, true).apply()
    }

    fun updateSettings(transform: (LauncherSettings) -> LauncherSettings) {
        val updated = transform(_settings.value)
        _settings.value = updated
        prefs.edit().putString(KEY_SETTINGS, SettingsBackup.encodeSettings(updated).toString()).apply()
    }

    fun setHomeItems(items: List<HomeItem>) {
        _homeItems.value = items
        prefs.edit().putString(KEY_HOME_ITEMS, SettingsBackup.encodeHomeItems(items).toString()).apply()
    }

    fun setDockItems(items: List<AppRef>) {
        _dockItems.value = items
        prefs.edit().putString(KEY_DOCK_ITEMS, SettingsBackup.encodeAppRefArray(items).toString()).apply()
    }

    fun recordLaunch(appKey: String) {
        val next = _launchCounts.value.toMutableMap()
        next[appKey] = (next[appKey] ?: 0) + 1
        _launchCounts.value = next
        val obj = JSONObject()
        next.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString(KEY_LAUNCH_COUNTS, obj.toString()).apply()
    }

    fun setQuickNote(note: String) {
        _quickNote.value = note
        prefs.edit().putString(KEY_QUICK_NOTE, note).apply()
    }

    fun applyBackup(backup: LauncherBackup) {
        _settings.value = backup.settings
        _homeItems.value = backup.homeItems
        _dockItems.value = backup.dockItems
        prefs.edit()
            .putString(KEY_SETTINGS, SettingsBackup.encodeSettings(backup.settings).toString())
            .putString(KEY_HOME_ITEMS, SettingsBackup.encodeHomeItems(backup.homeItems).toString())
            .putString(KEY_DOCK_ITEMS, SettingsBackup.encodeAppRefArray(backup.dockItems).toString())
            .putBoolean(KEY_INITIALIZED, true)
            .apply()
    }

    fun resetLayout() {
        _homeItems.value = emptyList()
        _dockItems.value = emptyList()
        prefs.edit()
            .remove(KEY_HOME_ITEMS)
            .remove(KEY_DOCK_ITEMS)
            .putBoolean(KEY_INITIALIZED, false)
            .apply()
    }

    private fun loadSettings(): LauncherSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return LauncherSettings()
        return runCatching { SettingsBackup.decodeSettings(JSONObject(raw)) }
            .getOrDefault(LauncherSettings())
    }

    private fun loadHomeItems(): List<HomeItem> {
        val raw = prefs.getString(KEY_HOME_ITEMS, null) ?: return emptyList()
        return runCatching { SettingsBackup.decodeHomeItems(JSONArray(raw)) }
            .getOrDefault(emptyList())
    }

    private fun loadDockItems(): List<AppRef> {
        val raw = prefs.getString(KEY_DOCK_ITEMS, null) ?: return emptyList()
        return runCatching { SettingsBackup.decodeAppRefArray(JSONArray(raw)) }
            .getOrDefault(emptyList())
    }

    private fun loadLaunchCounts(): Map<String, Int> {
        val raw = prefs.getString(KEY_LAUNCH_COUNTS, null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k -> put(k, obj.optInt(k, 0)) }
            }
        }.getOrDefault(emptyMap())
    }

    companion object {
        private const val KEY_SETTINGS = "settings_json"
        private const val KEY_HOME_ITEMS = "home_items_json"
        private const val KEY_DOCK_ITEMS = "dock_items_json"
        private const val KEY_LAUNCH_COUNTS = "launch_counts_json"
        private const val KEY_INITIALIZED = "layout_initialized"
        private const val KEY_QUICK_NOTE = "quick_note"
    }
}

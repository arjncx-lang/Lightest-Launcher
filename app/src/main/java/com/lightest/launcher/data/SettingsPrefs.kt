package com.lightest.launcher.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

object SettingsPrefs {
    private const val PREFS_NAME = "launcher_settings"
    private const val KEY_SHOW_WORK_APPS = "show_work_apps"
    private const val KEY_SHARP_EDGES = "sharp_edges"
    private const val KEY_WHITE_THEME = "white_theme"
    private const val KEY_CALENDAR_MONTHS = "calendar_months"
    private const val KEY_HIDDEN_APPS = "hidden_apps"
    private const val KEY_WEB_SHORTCUTS = "web_shortcuts"
    private const val KEY_WEB_SHORTCUTS_SEEDED = "web_shortcuts_seeded"

    private lateinit var prefs: SharedPreferences

    private val _hudSettingsFlow = MutableStateFlow(HudSettings())
    val hudSettingsFlow: StateFlow<HudSettings> = _hudSettingsFlow.asStateFlow()

    private val _showWorkAppsFlow = MutableStateFlow(true)
    val showWorkAppsFlow: StateFlow<Boolean> = _showWorkAppsFlow.asStateFlow()

    private val _sharpEdgesFlow = MutableStateFlow(false)
    val sharpEdgesFlow: StateFlow<Boolean> = _sharpEdgesFlow.asStateFlow()

    private val _whiteThemeFlow = MutableStateFlow(false)
    val whiteThemeFlow: StateFlow<Boolean> = _whiteThemeFlow.asStateFlow()

    // 0 = off, 1 = current month, 2 = current+next
    private val _calendarMonthsFlow = MutableStateFlow(1)
    val calendarMonthsFlow: StateFlow<Int> = _calendarMonthsFlow.asStateFlow()

    private val _hiddenAppsFlow = MutableStateFlow<Set<String>>(emptySet())
    val hiddenAppsFlow: StateFlow<Set<String>> = _hiddenAppsFlow.asStateFlow()

    private val _webShortcutsFlow = MutableStateFlow<List<WebShortcut>>(emptyList())
    val webShortcutsFlow: StateFlow<List<WebShortcut>> = _webShortcutsFlow.asStateFlow()

    fun init(context: Context) {
        prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        _showWorkAppsFlow.value = prefs.getBoolean(KEY_SHOW_WORK_APPS, true)
        _sharpEdgesFlow.value = prefs.getBoolean(KEY_SHARP_EDGES, false)
        _whiteThemeFlow.value = prefs.getBoolean(KEY_WHITE_THEME, false)
        _calendarMonthsFlow.value = prefs.getInt(KEY_CALENDAR_MONTHS, 1)
        _hiddenAppsFlow.value = prefs.getStringSet(KEY_HIDDEN_APPS, emptySet()) ?: emptySet()
        if (!prefs.getBoolean(KEY_WEB_SHORTCUTS_SEEDED, false)) {
            val defaultList = listOf(WebShortcut(id = "web_amazon", label = "Amazon", url = "https://www.amazon.in"))
            saveWebShortcuts(defaultList)
            prefs.edit().putBoolean(KEY_WEB_SHORTCUTS_SEEDED, true).apply()
            _webShortcutsFlow.value = defaultList
        } else {
            _webShortcutsFlow.value = loadWebShortcuts()
        }

        _hudSettingsFlow.value = HudSettings(
            showTime = prefs.getBoolean("show_time", true),
            showDate = prefs.getBoolean("show_date", true),
            showBatteryPercent = prefs.getBoolean("show_battery_percent", false),
            showVoltage = prefs.getBoolean("show_voltage", false),
            showDeviceTemp = prefs.getBoolean("show_device_temp", false),
            showBatteryTemp = prefs.getBoolean("show_battery_temp", false),
            showMemory = prefs.getBoolean("show_memory", false),
            showStorage = prefs.getBoolean("show_storage", false),
            showRefreshRate = prefs.getBoolean("show_refresh", false),
            showMediaVolume = prefs.getBoolean("show_media_volume", true),
            showRingVolume = prefs.getBoolean("show_ring_volume", true),
            showCurrent = prefs.getBoolean("show_current", false)
        )
    }

    fun updateHudSettings(settings: HudSettings) {
        prefs.edit().apply {
            putBoolean("show_time", settings.showTime)
            putBoolean("show_date", settings.showDate)
            putBoolean("show_battery_percent", settings.showBatteryPercent)
            putBoolean("show_voltage", settings.showVoltage)
            putBoolean("show_device_temp", settings.showDeviceTemp)
            putBoolean("show_battery_temp", settings.showBatteryTemp)
            putBoolean("show_memory", settings.showMemory)
            putBoolean("show_storage", settings.showStorage)
            putBoolean("show_refresh", settings.showRefreshRate)
            putBoolean("show_media_volume", settings.showMediaVolume)
            putBoolean("show_ring_volume", settings.showRingVolume)
            putBoolean("show_current", settings.showCurrent)
        }.apply()
        _hudSettingsFlow.value = settings
    }

    fun setShowWorkApps(show: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_WORK_APPS, show).apply()
        _showWorkAppsFlow.value = show
    }

    fun setSharpEdges(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHARP_EDGES, enabled).apply()
        _sharpEdgesFlow.value = enabled
    }

    fun setWhiteTheme(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WHITE_THEME, enabled).apply()
        _whiteThemeFlow.value = enabled
    }

    fun setCalendarMonths(months: Int) {
        prefs.edit().putInt(KEY_CALENDAR_MONTHS, months).apply()
        _calendarMonthsFlow.value = months
    }

    /** Hide an app from the launcher by its stableKey. Persisted immediately. */
    fun hideApp(stableKey: String) {
        val updated = _hiddenAppsFlow.value + stableKey
        prefs.edit().putStringSet(KEY_HIDDEN_APPS, updated).apply()
        _hiddenAppsFlow.value = updated
    }

    /** Restore a previously hidden app. Persisted immediately. */
    fun unhideApp(stableKey: String) {
        val updated = _hiddenAppsFlow.value - stableKey
        prefs.edit().putStringSet(KEY_HIDDEN_APPS, updated).apply()
        _hiddenAppsFlow.value = updated
    }

    fun addWebShortcut(label: String, rawUrl: String) {
        val cleanLabel = label.trim().ifEmpty { return }
        var cleanUrl = rawUrl.trim().ifEmpty { return }
        if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
            !cleanUrl.startsWith("https://", ignoreCase = true)
        ) {
            cleanUrl = "https://$cleanUrl"
        }
        val item = WebShortcut(
            id = "web_${System.currentTimeMillis()}",
            label = cleanLabel,
            url = cleanUrl
        )
        val updated = _webShortcutsFlow.value + item
        saveWebShortcuts(updated)
        _webShortcutsFlow.value = updated
    }

    fun removeWebShortcut(id: String) {
        val updated = _webShortcutsFlow.value.filterNot { it.id == id }
        saveWebShortcuts(updated)
        _webShortcutsFlow.value = updated
    }

    private fun saveWebShortcuts(list: List<WebShortcut>) {
        val arr = JSONArray()
        for (item in list) {
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("label", item.label)
                    put("url", item.url)
                }
            )
        }
        prefs.edit().putString(KEY_WEB_SHORTCUTS, arr.toString()).apply()
    }

    private fun loadWebShortcuts(): List<WebShortcut> {
        val raw = prefs.getString(KEY_WEB_SHORTCUTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val id = obj.optString("id")
                    val label = obj.optString("label")
                    val url = obj.optString("url")
                    if (id.isNotBlank() && label.isNotBlank() && url.isNotBlank()) {
                        add(WebShortcut(id = id, label = label, url = url))
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

data class WebShortcut(
    val id: String,
    val label: String,
    val url: String
)

data class HudSettings(
    val showTime: Boolean = true,
    val showDate: Boolean = true,
    val showBatteryBar: Boolean = false,
    val showBatteryPercent: Boolean = true,
    val showVoltage: Boolean = false,
    val showDeviceTemp: Boolean = false,
    val showBatteryTemp: Boolean = false,
    val showThermal: Boolean = false,
    val showMemory: Boolean = false,
    val showStorage: Boolean = false,
    val showRefreshRate: Boolean = false,
    val showUptime: Boolean = false,
    val showMediaVolume: Boolean = true,
    val showRingVolume: Boolean = true,
    val showHealth: Boolean = false,
    val showCurrent: Boolean = false
)

package com.nlauncher.app.data

import android.Manifest
import android.app.AlarmManager
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.BatteryManager
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AtAGlanceRepository(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(AtAGlanceState(dateLine = formatCurrentDate()))
    val state: StateFlow<AtAGlanceState> = _state.asStateFlow()

    private var lastRefreshMs = 0L
    private var lastWeatherFetchMs = 0L
    private var lastCityQuery = ""
    private var lastCelsius = true

    fun refresh(settings: LauncherSettings, forceWeather: Boolean = false) {
        if (!settings.atAGlanceEnabled && !forceWeather) return
        val now = System.currentTimeMillis()
        if (!forceWeather && now - lastRefreshMs < 60_000L && _state.value.dateLine.isNotEmpty()) {
            return
        }
        lastRefreshMs = now

        scope.launch {
            val dateLine = formatCurrentDate()
            val (batteryPct, isCharging) = readBattery()
            val nextAlarm = if (settings.atAGlanceAlarm) readNextAlarm() else null
            val nextEvent = if (settings.atAGlanceCalendar) readNextCalendarEvent() else null
            val btName = readConnectedBluetoothAudio()

            val current = _state.value
            _state.value = current.copy(
                dateLine = dateLine,
                nextEventTitle = nextEvent?.first,
                nextEventTime = nextEvent?.second,
                nextAlarmTime = nextAlarm,
                batteryPercent = batteryPct,
                isCharging = isCharging,
                bluetoothDeviceName = btName,
            )

            if (!settings.atAGlanceWeather) {
                _state.value = _state.value.copy(weatherTempText = null, weatherCondition = null)
                return@launch
            }

            val reqNow = System.currentTimeMillis()
            val cityChanged = settings.customWeatherCity.trim() != lastCityQuery
            val unitChanged = settings.weatherUnitCelsius != lastCelsius
            if (forceWeather || cityChanged || unitChanged || reqNow - lastWeatherFetchMs > 60 * 60_000L || current.weatherTempText == null) {
                fetchWeather(settings.customWeatherCity.trim(), settings.weatherUnitCelsius)
            }
        }
    }

    private fun formatCurrentDate(): String =
        SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())

    private fun readBattery(): Pair<Int, Boolean> {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        return pct to charging
    }

    private fun readNextAlarm(): String? = runCatching {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return null
        val next = am.nextAlarmClock ?: return null
        val trigger = next.triggerTime
        val diffHours = (trigger - System.currentTimeMillis()) / 3_600_000.0
        if (diffHours > 24.0 || diffHours < 0.0) return null
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(trigger))
    }.getOrNull()

    private fun readNextCalendarEvent(): Pair<String, String>? {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return null

        val now = System.currentTimeMillis()
        val end = now + 18L * 3600_000L
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(now.toString())
            .appendPath(end.toString())
            .build()
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.ALL_DAY,
        )
        return runCatching {
            context.contentResolver.query(
                uri,
                projection,
                null,
                null,
                "${CalendarContract.Instances.BEGIN} ASC",
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    val title = cursor.getString(0)?.takeIf { it.isNotBlank() } ?: continue
                    val begin = cursor.getLong(1)
                    val allDay = cursor.getInt(2) == 1
                    val timeStr = if (allDay) {
                        // All-day events are stored as UTC midnight; compare by calendar date, not instant.
                        val utc = java.util.Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
                            .apply { timeInMillis = begin }
                        val eventDay = java.time.LocalDate.of(
                            utc.get(java.util.Calendar.YEAR),
                            utc.get(java.util.Calendar.MONTH) + 1,
                            utc.get(java.util.Calendar.DAY_OF_MONTH),
                        )
                        val today = java.time.LocalDate.now()
                        if (eventDay.isAfter(today)) continue
                        "Today"
                    } else {
                        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(begin))
                    }
                    return@use title to timeStr
                }
                null
            }
        }.getOrNull()
    }

    private fun readConnectedBluetoothAudio(): String? {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
            if (!granted) return null
        }
        return runCatching {
            val bm = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager ?: return null
            val adapter: BluetoothAdapter = bm.adapter ?: return null
            if (!adapter.isEnabled) return null
            val a2dpState = adapter.getProfileConnectionState(BluetoothProfile.A2DP)
            if (a2dpState != BluetoothProfile.STATE_CONNECTED) return null
            adapter.bondedDevices?.firstOrNull()?.name
        }.getOrNull()
    }

    private fun fetchWeather(cityQuery: String, celsius: Boolean) {
        runCatching {
            var lat: Double? = null
            var lon: Double? = null
            var resolvedCity: String? = null

            if (cityQuery.isNotBlank()) {
                val encoded = URLEncoder.encode(cityQuery, "UTF-8")
                val geoJson = httpGet("https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=1&language=en&format=json")
                val first = JSONObject(geoJson).optJSONArray("results")?.optJSONObject(0)
                if (first != null) {
                    lat = first.optDouble("latitude")
                    lon = first.optDouble("longitude")
                    resolvedCity = first.optString("name")
                }
            } else {
                val loc = getLastKnownLocation()
                if (loc != null) {
                    lat = loc.latitude
                    lon = loc.longitude
                }
            }

            if (lat == null || lon == null) return
            val unitParam = if (celsius) "celsius" else "fahrenheit"
            val url = "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon&current=temperature_2m,weather_code&temperature_unit=$unitParam"
            val body = httpGet(url)
            val current = JSONObject(body).optJSONObject("current") ?: return
            val temp = Math.round(current.optDouble("temperature_2m")).toInt()
            val code = current.optInt("weather_code", -1)
            val unitSymbol = if (celsius) "°C" else "°F"

            lastWeatherFetchMs = System.currentTimeMillis()
            lastCityQuery = cityQuery
            lastCelsius = celsius

            _state.value = _state.value.copy(
                weatherTempText = "$temp$unitSymbol",
                weatherCondition = weatherCodeToLabel(code),
                weatherCode = code,
                weatherCity = resolvedCity,
            )
        }
    }

    private fun getLastKnownLocation(): Location? {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        if (!granted) return null
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
        for (p in providers) {
            val loc = runCatching { lm.getLastKnownLocation(p) }.getOrNull()
            if (loc != null) return loc
        }
        return null
    }

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            connectTimeout = 6000
            readTimeout = 6000
            requestMethod = "GET"
        }
        return conn.inputStream.bufferedReader().use { it.readText() }
    }

    companion object {
        fun weatherCodeToLabel(code: Int): String = when (code) {
            0 -> "Clear"
            1, 2 -> "Partly cloudy"
            3 -> "Cloudy"
            45, 48 -> "Foggy"
            51, 53, 55 -> "Drizzle"
            61, 63, 65 -> "Rain"
            71, 73, 75 -> "Snow"
            80, 81, 82 -> "Showers"
            95, 96, 99 -> "Thunderstorm"
            else -> "Weather"
        }
    }
}

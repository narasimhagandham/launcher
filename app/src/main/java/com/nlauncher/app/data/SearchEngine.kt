package com.nlauncher.app.data

import java.text.DecimalFormat
import kotlin.math.pow

data class SystemSettingJump(
    val id: String,
    val title: String,
    val subtitle: String,
    val action: String,
    val keywords: List<String>,
)

data class UniversalSearchAppProvider(
    val id: String,
    val name: String,
    val packageName: String,
    val subtitle: String,
    val urlTemplate: String?,
)

object SearchEngine {
    val universalSearchAppProviders = listOf(
        UniversalSearchAppProvider(
            id = "google",
            name = "Google",
            packageName = "com.google.android.googlequicksearchbox",
            subtitle = "Search web with Google",
            urlTemplate = "https://www.google.com/search?q={query}",
        ),
        UniversalSearchAppProvider(
            id = "rapido",
            name = "Rapido",
            packageName = "com.rapido.passenger",
            subtitle = "Book ride or search destination in Rapido",
            urlTemplate = null,
        ),
        UniversalSearchAppProvider(
            id = "youtube",
            name = "YouTube",
            packageName = "com.google.android.youtube",
            subtitle = "Search videos on YouTube",
            urlTemplate = "https://www.youtube.com/results?search_query={query}",
        ),
        UniversalSearchAppProvider(
            id = "maps",
            name = "Google Maps",
            packageName = "com.google.android.apps.maps",
            subtitle = "Search places & directions",
            urlTemplate = "https://www.google.com/maps/search/?api=1&query={query}",
        ),
        UniversalSearchAppProvider(
            id = "playstore",
            name = "Play Store",
            packageName = "com.android.vending",
            subtitle = "Search apps & games",
            urlTemplate = "https://play.google.com/store/search?q={query}&c=apps",
        ),
        UniversalSearchAppProvider(
            id = "whatsapp",
            name = "WhatsApp",
            packageName = "com.whatsapp",
            subtitle = "Open WhatsApp",
            urlTemplate = null,
        ),
        UniversalSearchAppProvider(
            id = "amazon",
            name = "Amazon",
            packageName = "in.amazon.mShop.android.shopping",
            subtitle = "Search products on Amazon",
            urlTemplate = "https://www.amazon.in/s?k={query}",
        ),
        UniversalSearchAppProvider(
            id = "flipkart",
            name = "Flipkart",
            packageName = "com.flipkart.android",
            subtitle = "Search products on Flipkart",
            urlTemplate = "https://www.flipkart.com/search?q={query}",
        ),
        UniversalSearchAppProvider(
            id = "swiggy",
            name = "Swiggy",
            packageName = "in.swiggy.android",
            subtitle = "Search food & Instamart on Swiggy",
            urlTemplate = "https://www.swiggy.com/search?query={query}",
        ),
        UniversalSearchAppProvider(
            id = "zomato",
            name = "Zomato",
            packageName = "com.application.zomato",
            subtitle = "Search restaurants on Zomato",
            urlTemplate = "https://www.zomato.com/search?q={query}",
        ),
    )
    val systemSettingsJumps = listOf(
        SystemSettingJump(
            id = "wifi",
            title = "Wi-Fi & Internet",
            subtitle = "System network settings",
            action = android.provider.Settings.ACTION_WIFI_SETTINGS,
            keywords = listOf("wifi", "wi-fi", "internet", "network"),
        ),
        SystemSettingJump(
            id = "bluetooth",
            title = "Bluetooth",
            subtitle = "Connected devices & audio",
            action = android.provider.Settings.ACTION_BLUETOOTH_SETTINGS,
            keywords = listOf("bluetooth", "bt", "earbuds", "headphones"),
        ),
        SystemSettingJump(
            id = "display",
            title = "Display & Brightness",
            subtitle = "Refresh rate, dark theme, brightness",
            action = android.provider.Settings.ACTION_DISPLAY_SETTINGS,
            keywords = listOf("display", "brightness", "screen", "90hz", "dark"),
        ),
        SystemSettingJump(
            id = "sound",
            title = "Sound & Vibration",
            subtitle = "Volumes, ringtone, Dolby",
            action = android.provider.Settings.ACTION_SOUND_SETTINGS,
            keywords = listOf("sound", "volume", "ringtone", "audio", "vibration"),
        ),
        SystemSettingJump(
            id = "battery",
            title = "Battery",
            subtitle = "Usage & battery saver",
            action = android.provider.Settings.ACTION_BATTERY_SAVER_SETTINGS,
            keywords = listOf("battery", "power", "charging", "saver"),
        ),
        SystemSettingJump(
            id = "apps",
            title = "Apps & Notifications",
            subtitle = "Installed apps & permissions",
            action = android.provider.Settings.ACTION_APPLICATION_SETTINGS,
            keywords = listOf("apps", "notifications", "permissions", "default"),
        ),
        SystemSettingJump(
            id = "home_default",
            title = "Default Home App",
            subtitle = "Set N Launcher as default",
            action = android.provider.Settings.ACTION_HOME_SETTINGS,
            keywords = listOf("default", "home", "launcher"),
        ),
    )

    fun filterAndRankApps(
        apps: List<AppEntry>,
        query: String,
        launchCounts: Map<String, Int> = emptyMap(),
    ): List<AppEntry> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return apps
        return apps
            .mapNotNull { app ->
                val label = app.label.lowercase()
                val score = when {
                    label == q -> 1000
                    label.startsWith(q) -> 600
                    label.split(' ', '-', '_').any { it.startsWith(q) } -> 400
                    label.contains(q) -> 250
                    isSubsequence(q, label) -> 100
                    app.packageName.lowercase().contains(q) -> 50
                    else -> return@mapNotNull null
                } + (launchCounts[app.key] ?: 0).coerceAtMost(80)
                app to score
            }
            .sortedWith(compareByDescending<Pair<AppEntry, Int>> { it.second }.thenBy { it.first.label.lowercase() })
            .map { it.first }
    }

    fun matchSettingsJumps(query: String): List<SystemSettingJump> {
        val q = query.trim().lowercase()
        if (q.length < 2) return emptyList()
        return systemSettingsJumps.filter { jump ->
            jump.title.lowercase().contains(q) || jump.keywords.any { it.contains(q) }
        }
    }

    private fun isSubsequence(needle: String, haystack: String): Boolean {
        if (needle.length < 2 || needle.length > haystack.length) return false
        var ni = 0
        for (ch in haystack) {
            if (ch == needle[ni]) {
                ni++
                if (ni == needle.length) return true
            }
        }
        return false
    }

    /**
     * Evaluates arithmetic expressions like "25 * 4 + 10", "(12 + 8) / 5", "15% of 200", "2^10".
     */
    fun evaluateMath(raw: String): String? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return null
        val percentOfMatch = Regex("""^\s*([+-]?\d+(?:\.\d+)?)\s*%\s*of\s*([+-]?\d+(?:\.\d+)?)\s*$""", RegexOption.IGNORE_CASE).matchEntire(trimmed)
        if (percentOfMatch != null) {
            val pct = percentOfMatch.groupValues[1].toDoubleOrNull() ?: return null
            val base = percentOfMatch.groupValues[2].toDoubleOrNull() ?: return null
            return formatNumber((pct / 100.0) * base)
        }
        // Only treat as math if it contains at least one operator and only math characters
        if (!trimmed.any { it in "+-*/^%" }) return null
        val cleaned = trimmed.replace("×", "*").replace("÷", "/").replace(",", "").replace(" ", "")
        if (!cleaned.all { it.isDigit() || it in "+-*/^().%" }) return null
        val result = runCatching { MathParser(cleaned).parse() }.getOrNull() ?: return null
        if (result.isNaN() || result.isInfinite()) return null
        return formatNumber(result)
    }

    /**
     * Converts common units like "10 km to mi", "32 c to f", "5 kg to lb", "100 cm to in".
     */
    fun evaluateUnitConversion(raw: String): String? {
        val match = Regex(
            """^\s*([+-]?\d+(?:\.\d+)?)\s*([a-zA-Z°]+)\s+(?:to|in)\s+([a-zA-Z°]+)\s*$""",
            RegexOption.IGNORE_CASE,
        ).matchEntire(raw.trim()) ?: return null

        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        val from = match.groupValues[2].lowercase().trimEnd('s')
        val to = match.groupValues[3].lowercase().trimEnd('s')

        val converted: Double = when {
            (from == "c" || from == "°c" || from == "celsius") && (to == "f" || to == "°f" || to == "fahrenheit") ->
                value * 9.0 / 5.0 + 32.0
            (from == "f" || from == "°f" || from == "fahrenheit") && (to == "c" || to == "°c" || to == "celsius") ->
                (value - 32.0) * 5.0 / 9.0
            from in listOf("km", "kilometer") && to in listOf("mi", "mile") -> value * 0.621371
            from in listOf("mi", "mile") && to in listOf("km", "kilometer") -> value / 0.621371
            from in listOf("m", "meter") && to in listOf("ft", "foot", "feet") -> value * 3.28084
            from in listOf("ft", "foot", "feet") && to in listOf("m", "meter") -> value / 3.28084
            from in listOf("cm") && to in listOf("in", "inch") -> value / 2.54
            from in listOf("in", "inch") && to in listOf("cm") -> value * 2.54
            from in listOf("kg", "kilogram") && to in listOf("lb", "pound") -> value * 2.20462
            from in listOf("lb", "pound") && to in listOf("kg", "kilogram") -> value / 2.20462
            from in listOf("gb") && to in listOf("mb") -> value * 1024.0
            from in listOf("mb") && to in listOf("gb") -> value / 1024.0
            else -> return null
        }
        return "${formatNumber(converted)} $to"
    }

    private fun formatNumber(value: Double): String {
        val df = DecimalFormat("#,##0.######")
        return df.format(value)
    }

    private class MathParser(private val expr: String) {
        private var pos = -1
        private var ch = 0

        fun parse(): Double {
            nextChar()
            val x = parseExpression()
            if (pos < expr.length) throw IllegalArgumentException("Unexpected char")
            return x
        }

        private fun nextChar() {
            ch = if (++pos < expr.length) expr[pos].code else -1
        }

        private fun eat(charToEat: Int): Boolean {
            if (ch == charToEat) {
                nextChar()
                return true
            }
            return false
        }

        private fun parseExpression(): Double {
            var x = parseTerm()
            while (true) {
                x = when {
                    eat('+'.code) -> x + parseTerm()
                    eat('-'.code) -> x - parseTerm()
                    else -> return x
                }
            }
        }

        private fun parseTerm(): Double {
            var x = parseFactor()
            while (true) {
                x = when {
                    eat('*'.code) -> x * parseFactor()
                    eat('/'.code) -> {
                        val d = parseFactor()
                        if (d == 0.0) throw ArithmeticException("Division by zero")
                        x / d
                    }
                    else -> return x
                }
            }
        }

        private fun parseFactor(): Double {
            if (eat('+'.code)) return parseFactor()
            if (eat('-'.code)) return -parseFactor()
            var x: Double
            val startPos = pos
            if (eat('('.code)) {
                x = parseExpression()
                if (!eat(')'.code)) throw IllegalArgumentException("Missing ')'")
            } else if ((ch in '0'.code..'9'.code) || ch == '.'.code) {
                while ((ch in '0'.code..'9'.code) || ch == '.'.code) nextChar()
                x = expr.substring(startPos, pos).toDouble()
            } else {
                throw IllegalArgumentException("Unexpected char")
            }
            if (eat('%'.code)) x /= 100.0
            if (eat('^'.code)) x = x.pow(parseFactor())
            return x
        }
    }
}

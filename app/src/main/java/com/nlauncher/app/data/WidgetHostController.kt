package com.nlauncher.app.data

import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetHostView
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.Context
import android.content.Intent

class WidgetHostController(private val context: Context) {
    val appWidgetManager: AppWidgetManager = AppWidgetManager.getInstance(context)
    val appWidgetHost: AppWidgetHost = AppWidgetHost(context, HOST_ID)

    fun startListening() {
        runCatching { appWidgetHost.startListening() }
    }

    fun stopListening() {
        runCatching { appWidgetHost.stopListening() }
    }

    fun allocateWidgetId(): Int = appWidgetHost.allocateAppWidgetId()

    fun deleteWidgetId(appWidgetId: Int) {
        runCatching { appWidgetHost.deleteAppWidgetId(appWidgetId) }
    }

    fun getInstalledWidgetProviders(): List<WidgetProviderItem> {
        val pm = context.packageManager
        return runCatching {
            appWidgetManager.installedProviders.mapNotNull { info ->
                val pkg = info.provider.packageName
                val appLabel = runCatching {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
                }.getOrDefault(pkg)
                val widgetLabel = info.loadLabel(pm).orEmpty().ifBlank { appLabel }
                val density = context.resources.displayMetrics.density
                // AppWidgetProviderInfo sizes are reported in pixels, not dp
                val minWidthDp = (info.minWidth / density).toInt()
                val minHeightDp = (info.minHeight / density).toInt()
                val cellsX = ((minWidthDp + 30) / 70).coerceIn(1, 5)
                val cellsY = ((minHeightDp + 30) / 70).coerceIn(1, 4)
                WidgetProviderItem(
                    packageName = pkg,
                    className = info.provider.className,
                    appName = appLabel,
                    widgetLabel = widgetLabel,
                    minCellsX = cellsX,
                    minCellsY = cellsY,
                    providerComponent = info.provider,
                    minWidthDp = minWidthDp,
                    minHeightDp = minHeightDp,
                )
            }.sortedWith(compareBy<WidgetProviderItem> { it.appName.lowercase() }.thenBy { it.widgetLabel.lowercase() })
        }.getOrDefault(emptyList())
    }

    fun tryBindWidget(appWidgetId: Int, provider: WidgetProviderItem): Boolean {
        return runCatching {
            appWidgetManager.bindAppWidgetIdIfAllowed(appWidgetId, provider.providerComponent)
        }.getOrDefault(false)
    }

    fun buildBindIntent(appWidgetId: Int, provider: WidgetProviderItem): Intent =
        Intent(AppWidgetManager.ACTION_APPWIDGET_BIND).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_PROVIDER, provider.providerComponent)
        }

    fun getProviderInfo(appWidgetId: Int): AppWidgetProviderInfo? =
        runCatching { appWidgetManager.getAppWidgetInfo(appWidgetId) }.getOrNull()

    fun findGoogleSearchWidgetProvider(): WidgetProviderItem? {
        val googleProviders = getInstalledWidgetProviders()
            .filter { it.packageName == "com.google.android.googlequicksearchbox" }
        if (googleProviders.isEmpty()) return null
        return googleProviders.firstOrNull {
            it.className.contains("SearchWidget", ignoreCase = true) ||
                it.className.contains("Qsb", ignoreCase = true)
        } ?: googleProviders.firstOrNull {
            it.widgetLabel.contains("Search", ignoreCase = true) && it.minCellsY <= 2
        } ?: googleProviders.minByOrNull { it.minCellsY }
    }

    fun createHostView(hostContext: Context, appWidgetId: Int): AppWidgetHostView? {
        val info = getProviderInfo(appWidgetId) ?: return null
        return runCatching {
            appWidgetHost.createView(hostContext, appWidgetId, info).apply {
                setAppWidget(appWidgetId, info)
            }
        }.getOrNull()
    }

    companion object {
        const val HOST_ID = 1024
    }
}

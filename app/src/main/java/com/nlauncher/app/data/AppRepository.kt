package com.nlauncher.app.data

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

data class AppIconAssets(
    val fullIcon: ImageBitmap,
    val monochromeIcon: ImageBitmap?,
    val isAdaptive: Boolean = false,
)

class AppRepository(private val context: Context) {
    private val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
    private val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
    private val packageManager = context.packageManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _apps = MutableStateFlow<List<AppEntry>>(emptyList())
    val apps: StateFlow<List<AppEntry>> = _apps.asStateFlow()

    private val iconCache = ConcurrentHashMap<String, AppIconAssets>()
    private val loadingIconKeys = ConcurrentHashMap.newKeySet<String>()
    private val _iconCacheVersion = MutableStateFlow(0)
    val iconCacheVersion: StateFlow<Int> = _iconCacheVersion.asStateFlow()
    @Volatile
    private var cachedUsageScores: Map<String, Long> = emptyMap()
    @Volatile
    private var lastUsageQueryMs: Long = 0L

    private val callback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String, user: UserHandle) {
            clearCacheForPackage(packageName)
            refreshApps()
        }

        override fun onPackageAdded(packageName: String, user: UserHandle) {
            clearCacheForPackage(packageName)
            refreshApps()
        }

        override fun onPackageChanged(packageName: String, user: UserHandle) {
            clearCacheForPackage(packageName)
            refreshApps()
        }

        override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            packageNames.forEach(::clearCacheForPackage)
            refreshApps()
        }

        override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) {
            packageNames.forEach(::clearCacheForPackage)
            refreshApps()
        }
    }

    init {
        runCatching { launcherApps.registerCallback(callback) }
        refreshApps()
    }

    fun refreshApps() {
        scope.launch {
            val (loaded, activityInfos) = queryAllLaunchableAppsWithInfo()
            _apps.value = loaded
            warmUpIcons(activityInfos)
        }
    }

    private fun queryAllLaunchableAppsWithInfo(): Pair<List<AppEntry>, List<Pair<AppEntry, LauncherActivityInfo>>> {
        val myPackage = context.packageName
        val myHandle = Process.myUserHandle()
        val profiles = runCatching { userManager.userProfiles }.getOrDefault(listOf(myHandle))
        val pairs = mutableListOf<Pair<AppEntry, LauncherActivityInfo>>()

        for (profile in profiles) {
            val serial = userManager.getSerialNumberForUser(profile)
            val isWork = profile != myHandle
            val activities: List<LauncherActivityInfo> = runCatching {
                launcherApps.getActivityList(null, profile)
            }.getOrDefault(emptyList())

            for (info in activities) {
                val pkg = info.applicationInfo.packageName
                if (pkg == myPackage) continue
                val cls = info.componentName.className
                val label = info.label?.toString()?.trim().takeUnless { it.isNullOrBlank() } ?: pkg
                val category = mapCategory(info.applicationInfo, pkg)

                val entry = AppEntry(
                    packageName = pkg,
                    activityName = cls,
                    label = label,
                    category = category,
                    profileSerial = serial,
                    isWorkProfile = isWork,
                    userHandle = profile,
                    installTime = 0L,
                )
                pairs.add(entry to info)
            }
        }
        val sortedPairs = pairs.sortedWith(
            compareBy<Pair<AppEntry, LauncherActivityInfo>> { it.first.isWorkProfile }
                .thenBy { it.first.label.lowercase() },
        )
        return sortedPairs.map { it.first } to sortedPairs
    }

    private fun warmUpIcons(activityInfos: List<Pair<AppEntry, LauncherActivityInfo>>) {
        var loadedInBatch = 0
        for ((entry, info) in activityInfos) {
            if (iconCache.containsKey(entry.key)) continue
            if (!loadingIconKeys.add(entry.key)) continue
            val loaded = runCatching {
                val drawable = info.getBadgedIcon(0)
                extractIconAssets(drawable)
            }.getOrNull()
            loadingIconKeys.remove(entry.key)
            if (loaded != null) {
                iconCache[entry.key] = loaded
                loadedInBatch++
                if (loadedInBatch >= 16) {
                    loadedInBatch = 0
                    _iconCacheVersion.value++
                }
            }
        }
        if (loadedInBatch > 0) {
            _iconCacheVersion.value++
        }
    }

    fun getIconAssets(entry: AppEntry): AppIconAssets? {
        iconCache[entry.key]?.let { return it }
        if (loadingIconKeys.add(entry.key)) {
            scope.launch {
                val handle = entry.userHandle ?: Process.myUserHandle()
                val loaded = runCatching {
                    val activities = launcherApps.getActivityList(entry.packageName, handle)
                    val match = activities.firstOrNull { it.componentName.className == entry.activityName }
                        ?: activities.firstOrNull()
                    val drawable = match?.getBadgedIcon(0) ?: packageManager.getApplicationIcon(entry.packageName)
                    extractIconAssets(drawable)
                }.getOrNull()
                loadingIconKeys.remove(entry.key)
                if (loaded != null) {
                    iconCache[entry.key] = loaded
                    _iconCacheVersion.value++
                }
            }
        }
        return null
    }

    suspend fun getShortcuts(entry: AppEntry): List<ShortcutInfo> = withContext(Dispatchers.IO) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return@withContext emptyList()
        if (!launcherApps.hasShortcutHostPermission()) return@withContext emptyList()
        val handle = entry.userHandle ?: Process.myUserHandle()
        val query = LauncherApps.ShortcutQuery().apply {
            setPackage(entry.packageName)
            setQueryFlags(
                LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                    LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED,
            )
        }
        runCatching { launcherApps.getShortcuts(query, handle).orEmpty().take(5) }.getOrDefault(emptyList())
    }

    fun launchApp(entry: AppEntry): Boolean {
        val handle = entry.userHandle ?: Process.myUserHandle()
        val launched = runCatching {
            launcherApps.startMainActivity(entry.componentName, handle, null, null)
            true
        }.getOrDefault(false)
        if (launched) return true

        return runCatching {
            val intent = packageManager.getLaunchIntentForPackage(entry.packageName)
                ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (intent != null) {
                context.startActivity(intent)
                true
            } else {
                false
            }
        }.getOrDefault(false)
    }

    fun launchShortcut(shortcut: ShortcutInfo): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return false
        return runCatching {
            launcherApps.startShortcut(shortcut, null, null)
            true
        }.getOrDefault(false)
    }

    fun openAppInfo(entry: AppEntry) {
        val handle = entry.userHandle ?: Process.myUserHandle()
        val started = runCatching {
            launcherApps.startAppDetailsActivity(entry.componentName, handle, null, null)
            true
        }.getOrDefault(false)
        if (!started) {
            runCatching {
                val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", entry.packageName, null)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }
        }
    }

    fun uninstallApp(packageName: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun getSuggestedApps(
        allApps: List<AppEntry>,
        launchCounts: Map<String, Int>,
        hiddenPackages: Set<String>,
        limit: Int = 5,
    ): List<AppEntry> {
        val visible = allApps.filter { !it.isWorkProfile && it.packageName !in hiddenPackages }
        val usageMap = queryRecentUsageScores()
        return visible
            .sortedByDescending { entry ->
                val localScore = (launchCounts[entry.key] ?: 0) * 10L
                val sysScore = usageMap[entry.packageName] ?: 0L
                localScore + sysScore
            }
            .take(limit)
    }

    fun suggestDefaultHomeApps(allApps: List<AppEntry>, dockApps: List<AppRef>): List<HomeItem> {
        val dockPkgs = dockApps.map { it.packageName }.toSet()
        val personal = allApps.filter { !it.isWorkProfile && it.packageName !in dockPkgs }
        val preferred = listOf(
            "com.google.android.gm",
            "com.google.android.apps.maps",
            "com.google.android.youtube",
            "com.google.android.apps.photos",
            "com.google.android.calendar",
            "com.google.android.deskclock",
            "com.android.settings",
            "com.whatsapp",
        )
        val selected = mutableListOf<AppEntry>()
        for (pkg in preferred) {
            personal.firstOrNull { it.packageName == pkg }?.let { selected.add(it) }
        }
        for (app in personal) {
            if (selected.size >= 8) break
            if (selected.none { it.packageName == app.packageName }) selected.add(app)
        }
        // Place neatly at bottom rows of page 0 leaving top space for At a Glance & clean Pixel wallpaper view
        return selected.take(8).mapIndexed { index, entry ->
            val row = 2 + (index / 4)
            val col = index % 4
            HomeItem.App(
                id = "home_${entry.packageName}_$index",
                page = 0,
                row = row,
                col = col,
                appRef = entry.ref,
            )
        }
    }

    private fun queryRecentUsageScores(): Map<String, Long> {
        val now = System.currentTimeMillis()
        if (now - lastUsageQueryMs < 15 * 60_000L && cachedUsageScores.isNotEmpty()) {
            return cachedUsageScores
        }
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return emptyMap()
        val start = now - 7L * 24L * 60L * 60L * 1000L
        val computed = runCatching {
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, now).orEmpty()
            stats.groupBy { it.packageName }.mapValues { (_, list) ->
                list.sumOf { it.totalTimeInForeground / 60_000L }.coerceAtMost(500L)
            }
        }.getOrDefault(emptyMap())
        cachedUsageScores = computed
        lastUsageQueryMs = now
        return computed
    }

    private fun clearCacheForPackage(packageName: String) {
        iconCache.keys.filter { it.startsWith("$packageName/") }.forEach(iconCache::remove)
    }

    private fun extractIconAssets(drawable: Drawable): AppIconAssets {
        val sizePx = 144
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable is AdaptiveIconDrawable) {
            // Render background + foreground unmasked at 1.5x so the 72dp safe zone fills 144x144 edge-to-edge.
            // This lets Compose clip cleanly to Circle, Squircle, Rounded Square, Teardrop, or Pebble.
            val pad = sizePx / 4
            val left = -pad
            val top = -pad
            val right = sizePx + pad
            val bottom = sizePx + pad

            val fullBitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(fullBitmap)
            drawable.background?.let { bg ->
                bg.setBounds(left, top, right, bottom)
                bg.draw(canvas)
            }
            drawable.foreground?.let { fg ->
                fg.setBounds(left, top, right, bottom)
                fg.draw(canvas)
            }

            val monoBitmap: Bitmap? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                drawable.monochrome?.let { mono ->
                    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
                    val mCanvas = Canvas(bmp)
                    mono.setBounds(left, top, right, bottom)
                    mono.draw(mCanvas)
                    bmp
                }
            } else {
                null
            }
            return AppIconAssets(
                fullIcon = fullBitmap.asImageBitmap(),
                monochromeIcon = monoBitmap?.asImageBitmap(),
                isAdaptive = true,
            )
        }

        val fullBitmap = drawable.toBitmap(width = sizePx, height = sizePx, config = Bitmap.Config.ARGB_8888)
        return AppIconAssets(
            fullIcon = fullBitmap.asImageBitmap(),
            monochromeIcon = null,
            isAdaptive = false,
        )
    }

    private fun mapCategory(info: ApplicationInfo, pkg: String): AppCategory {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            return when (info.category) {
                ApplicationInfo.CATEGORY_GAME -> AppCategory.GAMES
                ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_IMAGE -> AppCategory.MEDIA
                ApplicationInfo.CATEGORY_SOCIAL, ApplicationInfo.CATEGORY_NEWS -> AppCategory.COMMUNICATION
                ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
                ApplicationInfo.CATEGORY_MAPS, ApplicationInfo.CATEGORY_ACCESSIBILITY -> AppCategory.UTILITIES
                else -> inferCategoryFromPackage(pkg)
            }
        }
        return inferCategoryFromPackage(pkg)
    }

    private fun inferCategoryFromPackage(pkg: String): AppCategory {
        val lower = pkg.lowercase()
        return when {
            lower.contains("whatsapp") || lower.contains("messaging") || lower.contains("dialer") ||
                lower.contains("telegram") || lower.contains("gm") || lower.contains("mail") -> AppCategory.COMMUNICATION
            lower.contains("music") || lower.contains("youtube") || lower.contains("spotify") ||
                lower.contains("camera") || lower.contains("photos") || lower.contains("gallery") -> AppCategory.MEDIA
            lower.contains("docs") || lower.contains("drive") || lower.contains("calendar") ||
                lower.contains("notes") || lower.contains("keep") || lower.contains("office") -> AppCategory.PRODUCTIVITY
            lower.contains("game") -> AppCategory.GAMES
            lower.contains("settings") || lower.contains("clock") || lower.contains("calculator") ||
                lower.contains("files") || lower.contains("maps") -> AppCategory.UTILITIES
            else -> AppCategory.OTHER
        }
    }
}

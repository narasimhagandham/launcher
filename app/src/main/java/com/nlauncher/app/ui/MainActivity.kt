package com.nlauncher.app.ui

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.ShortcutInfo
import android.database.ContentObserver
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.fragment.app.FragmentActivity
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.BottomSearchBarMode
import com.nlauncher.app.data.HomeItem
import com.nlauncher.app.data.WidgetProviderItem
import com.nlauncher.app.service.NLockAccessibilityService
import com.nlauncher.app.ui.components.AppPopupSheet
import com.nlauncher.app.ui.components.FolderExpandedDialog
import com.nlauncher.app.ui.components.PixelSearchIntents
import com.nlauncher.app.ui.screens.AppDrawerSheet
import com.nlauncher.app.ui.screens.HomeScreen
import com.nlauncher.app.ui.screens.UniversalSearchOverlay
import com.nlauncher.app.ui.screens.WidgetPickerSheet
import com.nlauncher.app.ui.theme.NLauncherTheme

class MainActivity : FragmentActivity() {
    private val vm: LauncherViewModel by viewModels()
    private var homePressSignal by mutableIntStateOf(0)
    private var closeOverlaysSignal by mutableIntStateOf(0)
    private var pendingWidgetConfigure: Triple<Int, WidgetProviderItem, Int>? = null
    private var glanceReceiversRegistered = false

    private val glanceStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            vm.refreshAtAGlance(forceWeather = false)
        }
    }

    private val calendarObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            vm.refreshAtAGlance(forceWeather = false)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        ensureSystemBarsVisible()

        setContent {
            val apps by vm.apps.collectAsState()
            val iconCacheVersion by vm.iconCacheVersion.collectAsState()
            val settings by vm.settings.collectAsState()
            val getIconAssets = remember(iconCacheVersion) { { entry: AppEntry -> vm.getIconAssets(entry) } }
            val homeItems by vm.homeItems.collectAsState()
            val dockItems by vm.dockItems.collectAsState()
            val suggestedApps by vm.suggestedApps.collectAsState()
            val launchCounts by vm.launchCounts.collectAsState()
            val badges by vm.badges.collectAsState()
            val listenerConnected by vm.listenerConnected.collectAsState()
            val atAGlance by vm.atAGlance.collectAsState()
            val quickNote by vm.quickNote.collectAsState()

            val haptics = LocalHapticFeedback.current

            var showAppDrawer by remember { mutableStateOf(false) }
            var showUniversalSearch by remember { mutableStateOf(false) }
            var showWidgetPickerForPage by remember { mutableStateOf<Int?>(null) }
            var activeFolderId by remember { mutableStateOf<String?>(null) }
            var popupTarget by remember { mutableStateOf<Pair<AppEntry, String?>?>(null) }
            var popupShortcuts by remember { mutableStateOf<List<ShortcutInfo>>(emptyList()) }
            var hiddenUnlocked by remember { mutableStateOf(false) }

            var pendingWidgetBind by remember { mutableStateOf<Pair<Int, WidgetProviderItem>?>(null) }
            var pendingWidgetTargetPage by remember { mutableIntStateOf(0) }
            var pendingBottomWidgetId by remember { mutableIntStateOf(-1) }

            fun completeOrConfigureWidget(id: Int, provider: WidgetProviderItem, page: Int) {
                val info = vm.widgetHost.getProviderInfo(id)
                if (info?.configure != null) {
                    pendingWidgetConfigure = Triple(id, provider, page)
                    val launched = runCatching {
                        vm.widgetHost.appWidgetHost.startAppWidgetConfigureActivityForResult(
                            this@MainActivity,
                            id,
                            0,
                            REQUEST_CONFIGURE_WIDGET,
                            null,
                        )
                        true
                    }.getOrDefault(false)
                    if (!launched) {
                        pendingWidgetConfigure = null
                        vm.addWidgetToHome(id, provider, page)
                    }
                } else {
                    vm.addWidgetToHome(id, provider, page)
                }
            }

            val widgetBindLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult(),
            ) { result ->
                val pending = pendingWidgetBind
                pendingWidgetBind = null
                if (pending != null) {
                    if (result.resultCode == RESULT_OK) {
                        completeOrConfigureWidget(pending.first, pending.second, pendingWidgetTargetPage)
                    } else {
                        vm.widgetHost.deleteWidgetId(pending.first)
                    }
                }
            }

            val bottomWidgetBindLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.StartActivityForResult(),
            ) { result ->
                val id = pendingBottomWidgetId
                pendingBottomWidgetId = -1
                if (id >= 0) {
                    if (result.resultCode == RESULT_OK) {
                        vm.updateSettings {
                            it.copy(
                                bottomSearchBarMode = BottomSearchBarMode.GOOGLE_NATIVE_WIDGET,
                                bottomSearchWidgetId = id,
                            )
                        }
                    } else {
                        vm.widgetHost.deleteWidgetId(id)
                    }
                }
            }

            fun bindGoogleSearchWidget() {
                val existingId = settings.bottomSearchWidgetId
                if (existingId >= 0 && vm.widgetHost.getProviderInfo(existingId) != null) {
                    vm.updateSettings { it.copy(bottomSearchBarMode = BottomSearchBarMode.GOOGLE_NATIVE_WIDGET) }
                    return
                }
                val provider = vm.widgetHost.findGoogleSearchWidgetProvider()
                if (provider == null) {
                    Toast.makeText(
                        this@MainActivity,
                        "Google Search widget not found on device",
                        Toast.LENGTH_SHORT,
                    ).show()
                    return
                }
                val newId = vm.widgetHost.allocateWidgetId()
                if (vm.widgetHost.tryBindWidget(newId, provider)) {
                    vm.updateSettings {
                        it.copy(
                            bottomSearchBarMode = BottomSearchBarMode.GOOGLE_NATIVE_WIDGET,
                            bottomSearchWidgetId = newId,
                        )
                    }
                } else {
                    pendingBottomWidgetId = newId
                    bottomWidgetBindLauncher.launch(vm.widgetHost.buildBindIntent(newId, provider))
                }
            }

            LaunchedEffect(settings.allowHomeRotation) {
                requestedOrientation = if (settings.allowHomeRotation) {
                    ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                } else {
                    ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                }
            }

            LaunchedEffect(closeOverlaysSignal) {
                if (closeOverlaysSignal > 0) {
                    showAppDrawer = false
                    showUniversalSearch = false
                    showWidgetPickerForPage = null
                    activeFolderId = null
                    popupTarget = null
                    hiddenUnlocked = false
                }
            }

            LaunchedEffect(popupTarget) {
                val target = popupTarget?.first
                popupShortcuts = if (target != null) vm.getShortcuts(target) else emptyList()
            }

            BackHandler(enabled = showAppDrawer || showUniversalSearch || activeFolderId != null) {
                when {
                    showUniversalSearch -> showUniversalSearch = false
                    showAppDrawer -> {
                        showAppDrawer = false
                        hiddenUnlocked = false
                    }
                    activeFolderId != null -> activeFolderId = null
                }
            }

            fun performHaptic() {
                if (settings.hapticFeedback) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            }

            NLauncherTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    HomeScreen(
                        apps = apps,
                        homeItems = homeItems,
                        dockItems = dockItems,
                        onMoveDockItem = vm::moveDockItem,
                        badges = badges,
                        atAGlance = atAGlance,
                        settings = settings,
                        quickNote = quickNote,
                        listenerConnected = listenerConnected,
                        widgetHost = vm.widgetHost,
                        getAssets = getIconAssets,
                        onLaunchApp = vm::launchApp,
                        onLongPressApp = { entry, homeId ->
                            performHaptic()
                            popupTarget = entry to homeId
                        },
                        onOpenFolder = { folder -> activeFolderId = folder.id },
                        onMoveHomeItem = vm::moveHomeItem,
                        onResizeWidget = vm::resizeWidget,
                        onRemoveHomeItem = vm::removeHomeItem,
                        onDeletePage = vm::deleteHomePage,
                        onToggleLockLayout = {
                            vm.updateSettings { it.copy(lockHomeLayout = !it.lockHomeLayout) }
                        },
                        onOpenAppDrawer = {
                            performHaptic()
                            showAppDrawer = true
                        },
                        onOpenUniversalSearch = { showUniversalSearch = true },
                        onExpandNotifications = { expandStatusBarShade() },
                        onDoubleTapLock = {
                            val svc = NLockAccessibilityService.getInstance()
                            if (svc != null && svc.lockScreenNow()) {
                                performHaptic()
                            } else {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Enable N Launcher Double-Tap Lock in Accessibility Settings",
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                        onOpenWidgetsPicker = { page -> showWidgetPickerForPage = page },
                        onOpenSettings = {
                            startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
                        },
                        onOpenWallpaperPicker = { openWallpaperPicker() },
                        onOpenNotificationAccessSettings = {
                            runCatching {
                                startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            }
                        },
                        onBindGoogleSearchWidget = { bindGoogleSearchWidget() },
                        onSwitchBottomSearchMode = { mode ->
                            vm.updateSettings { it.copy(bottomSearchBarMode = mode) }
                        },
                        onRefreshWeather = { vm.refreshAtAGlance(forceWeather = true) },
                        onQuickNoteChange = vm::setQuickNote,
                        goToHomeSignal = homePressSignal,
                    )

                    // App Drawer Overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showAppDrawer,
                        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
                    ) {
                        AppDrawerSheet(
                            apps = apps,
                            suggestedApps = suggestedApps,
                            badges = badges,
                            settings = settings,
                            launchCounts = launchCounts,
                            getAssets = getIconAssets,
                            openKeyboardImmediately = settings.drawerOpenKeyboardOnSwipeUp,
                            hiddenUnlocked = hiddenUnlocked,
                            onRequestUnlockHidden = {
                                authenticateHiddenApps { hiddenUnlocked = true }
                            },
                            onClose = {
                                showAppDrawer = false
                                hiddenUnlocked = false
                            },
                            onLaunchApp = { entry ->
                                vm.launchApp(entry)
                                showAppDrawer = false
                            },
                            onLongPressApp = { entry ->
                                performHaptic()
                                popupTarget = entry to null
                            },
                            onOpenSettings = {
                                startActivity(Intent(this@MainActivity, SettingsActivity::class.java))
                            },
                            onWebSearch = { q ->
                                PixelSearchIntents.launchGoogleSearchApp(this@MainActivity, q)
                                showAppDrawer = false
                            },
                        )
                    }

                    // Universal Pixel Search Overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showUniversalSearch,
                        enter = fadeIn(),
                        exit = fadeOut(),
                    ) {
                        UniversalSearchOverlay(
                            apps = apps,
                            suggestedApps = suggestedApps,
                            badges = badges,
                            settings = settings,
                            launchCounts = launchCounts,
                            contactSearchRepo = vm.contactSearchRepo,
                            onUpdateSettings = vm::updateSettings,
                            getAssets = getIconAssets,
                            onClose = { showUniversalSearch = false },
                            onLaunchApp = vm::launchApp,
                            onLongPressApp = { entry ->
                                performHaptic()
                                popupTarget = entry to null
                            },
                        )
                    }

                    // Expanded Folder Dialog
                    val openFolder = homeItems.filterIsInstance<HomeItem.Folder>()
                        .firstOrNull { it.id == activeFolderId }
                    if (openFolder != null) {
                        val appMap = apps.associateBy { it.key }
                        val appByPkg = apps.groupBy { it.packageName }.mapValues { it.value.first() }
                        val resolved = openFolder.items.mapNotNull { ref ->
                            appMap[ref.key] ?: appByPkg[ref.packageName]
                        }.filter { it.packageName !in settings.hiddenPackages }

                        FolderExpandedDialog(
                            folder = openFolder,
                            resolvedApps = resolved,
                            getAssets = getIconAssets,
                            badges = badges,
                            badgeStyle = settings.notificationBadgeStyle,
                            iconShape = settings.iconShape,
                            themedIcons = settings.themedIcons,
                            lockLayout = settings.lockHomeLayout,
                            onDismiss = { activeFolderId = null },
                            onRenameFolder = { newTitle -> vm.renameFolder(openFolder.id, newTitle) },
                            onLaunchApp = vm::launchApp,
                            onLongPressApp = { entry ->
                                performHaptic()
                                // Close the Dialog window first so AppPopupSheet is never hidden behind it.
                                activeFolderId = null
                                popupTarget = entry to null
                            },
                            onRemoveApp = { entry ->
                                if (settings.lockHomeLayout) {
                                    Toast.makeText(this@MainActivity, "Home layout is locked", Toast.LENGTH_SHORT).show()
                                } else {
                                    vm.moveAppOutOfFolderToHome(openFolder.id, entry)
                                    activeFolderId = null
                                }
                            },
                        )
                    }

                    // Long-Press App Popup Sheet (Notifications + Shortcuts + Pin/Hide/Uninstall)
                    popupTarget?.let { (entry, homeItemId) ->
                        val isOnHome = homeItemId != null || homeItems.any {
                            it is HomeItem.App && it.appRef.packageName == entry.packageName
                        }
                        AppPopupSheet(
                            app = entry,
                            assets = getIconAssets(entry),
                            iconShape = settings.iconShape,
                            themedIcons = settings.themedIcons,
                            notificationInfo = badges[entry.packageName],
                            showNotificationPreviews = settings.showNotificationPreviewsInPopup,
                            shortcuts = popupShortcuts,
                            isOnHome = isOnHome,
                            onDismiss = { popupTarget = null },
                            onOpenNotification = { pi -> runCatching { pi.send() } },
                            onClearNotifications = { vm.clearPackageNotifications(entry.packageName) },
                            onShortcutClick = { shortcut -> vm.launchShortcut(shortcut, entry) },
                            onMoveOnHome = null,
                            onPinOrRemoveHome = {
                                if (settings.lockHomeLayout) {
                                    Toast.makeText(this@MainActivity, "Home layout is locked", Toast.LENGTH_SHORT).show()
                                } else if (homeItemId != null) {
                                    vm.removeHomeItem(homeItemId)
                                } else {
                                    val existing = homeItems.firstOrNull {
                                        it is HomeItem.App && it.appRef.packageName == entry.packageName
                                    }
                                    if (existing != null) {
                                        vm.removeHomeItem(existing.id)
                                    } else {
                                        vm.pinToHome(entry)
                                    }
                                }
                            },
                            isInDock = dockItems.any { it.packageName == entry.packageName },
                            onToggleDock = {
                                if (dockItems.any { it.packageName == entry.packageName }) {
                                    vm.removeFromDock(entry.packageName)
                                } else if (!vm.addToDock(entry)) {
                                    Toast.makeText(this@MainActivity, "Dock is full", Toast.LENGTH_SHORT).show()
                                }
                            },
                            onAppInfo = { vm.openAppInfo(entry) },
                            onHideApp = { vm.hidePackage(entry.packageName) },
                            onUninstall = { vm.uninstallApp(entry.packageName) },
                        )
                    }

                    // Widget Picker Sheet
                    showWidgetPickerForPage?.let { targetPage ->
                        val providers = remember { vm.widgetHost.getInstalledWidgetProviders() }
                        WidgetPickerSheet(
                            providers = providers,
                            onDismiss = { showWidgetPickerForPage = null },
                            onSelectWidget = { provider ->
                                if (settings.lockHomeLayout) {
                                    Toast.makeText(this@MainActivity, "Unlock Home layout to add widgets", Toast.LENGTH_SHORT).show()
                                    return@WidgetPickerSheet
                                }
                                val id = vm.widgetHost.allocateWidgetId()
                                if (vm.widgetHost.tryBindWidget(id, provider)) {
                                    completeOrConfigureWidget(id, provider, targetPage)
                                } else {
                                    pendingWidgetBind = id to provider
                                    pendingWidgetTargetPage = targetPage
                                    widgetBindLauncher.launch(vm.widgetHost.buildBindIntent(id, provider))
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    @Deprecated("Required by AppWidgetHost.startAppWidgetConfigureActivityForResult")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CONFIGURE_WIDGET) {
            val pending = pendingWidgetConfigure
            pendingWidgetConfigure = null
            if (pending != null) {
                if (resultCode == RESULT_OK) {
                    vm.addWidgetToHome(pending.first, pending.second, pending.third)
                } else {
                    vm.widgetHost.deleteWidgetId(pending.first)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        vm.widgetHost.startListening()
        if (!glanceReceiversRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_POWER_CONNECTED)
                addAction(Intent.ACTION_POWER_DISCONNECTED)
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
            }
            ContextCompat.registerReceiver(this, glanceStateReceiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            runCatching {
                contentResolver.registerContentObserver(CalendarContract.Events.CONTENT_URI, true, calendarObserver)
            }
            glanceReceiversRegistered = true
        }
    }

    override fun onStop() {
        super.onStop()
        vm.widgetHost.stopListening()
        if (glanceReceiversRegistered) {
            runCatching { unregisterReceiver(glanceStateReceiver) }
            runCatching { contentResolver.unregisterContentObserver(calendarObserver) }
            glanceReceiversRegistered = false
        }
    }

    override fun onResume() {
        super.onResume()
        ensureSystemBarsVisible()
        vm.onLauncherResumed()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            closeOverlaysSignal++
            homePressSignal++
        }
    }

    private fun ensureSystemBarsVisible() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.show(WindowInsetsCompat.Type.statusBars() or WindowInsetsCompat.Type.navigationBars())
        controller.isAppearanceLightStatusBars = false
    }

    private fun authenticateHiddenApps(onSuccess: () -> Unit) {
        val manager = BiometricManager.from(this)
        val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
            BiometricManager.Authenticators.DEVICE_CREDENTIAL
        if (manager.canAuthenticate(authenticators) != BiometricManager.BIOMETRIC_SUCCESS) {
            onSuccess()
            return
        }
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(
            this,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }
            },
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock hidden apps")
            .setSubtitle("Confirm your identity to view hidden apps")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    }

    private fun openWallpaperPicker() {
        val intents = listOf(
            Intent("com.motorola.personalize.ACTION_WALLPAPER").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            Intent(Intent.ACTION_SET_WALLPAPER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        for (intent in intents) {
            if (runCatching { startActivity(intent); true }.getOrDefault(false)) return
        }
    }

    @SuppressLint("WrongConstant", "PrivateApi")
    private fun expandStatusBarShade() {
        val expandedByReflection = runCatching {
            val sbService = getSystemService("statusbar") ?: return@runCatching false
            val sbClass = Class.forName("android.app.StatusBarManager")
            val method = sbClass.getMethod("expandNotificationsPanel")
            method.invoke(sbService)
            true
        }.getOrDefault(false)
        if (!expandedByReflection) {
            NLockAccessibilityService.getInstance()?.expandNotifications()
        }
    }

    companion object {
        private const val REQUEST_CONFIGURE_WIDGET = 1099
    }
}

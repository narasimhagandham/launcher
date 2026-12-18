package com.nlauncher.app.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Gesture
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.nlauncher.app.BuildConfig
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.AppIconAssets
import com.nlauncher.app.data.BadgeStyle
import com.nlauncher.app.data.BottomSearchBarMode
import com.nlauncher.app.data.ConnectedAppAction
import com.nlauncher.app.data.ConnectedAppType
import com.nlauncher.app.data.DrawerLayoutMode
import com.nlauncher.app.data.IconShape
import com.nlauncher.app.data.LauncherSettings
import com.nlauncher.app.data.SearchBarAction
import com.nlauncher.app.data.SearchEngine
import com.nlauncher.app.data.SwipeDownAction
import com.nlauncher.app.data.ThemeMode
import com.nlauncher.app.service.NLockAccessibilityService
import com.nlauncher.app.service.NNotificationListenerService
import com.nlauncher.app.ui.components.AppIconTile
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: LauncherSettings,
    apps: List<AppEntry>,
    getAssets: (AppEntry) -> AppIconAssets?,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    onExportBackupJson: () -> String,
    onImportBackupJson: (String) -> Boolean,
    onResetLayout: () -> Unit,
    onUnhidePackage: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    var notifAccessGranted by remember { mutableStateOf(NNotificationListenerService.isNotificationAccessGranted(context)) }
    var accessibilityGranted by remember { mutableStateOf(NLockAccessibilityService.isEnabled(context)) }
    var isDefaultHome by remember { mutableStateOf(isDefaultLauncher(context)) }
    var calendarGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var locationGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var contactsSmsGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notifAccessGranted = NNotificationListenerService.isNotificationAccessGranted(context)
                accessibilityGranted = NLockAccessibilityService.isEnabled(context)
                isDefaultHome = isDefaultLauncher(context)
                calendarGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
                    PackageManager.PERMISSION_GRANTED
                locationGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                    PackageManager.PERMISSION_GRANTED
                contactsSmsGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
                    PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) ==
                    PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { results ->
        calendarGranted = results[Manifest.permission.READ_CALENDAR] ?: calendarGranted
        locationGranted = results[Manifest.permission.ACCESS_COARSE_LOCATION] ?: locationGranted
        val contactsOk = results[Manifest.permission.READ_CONTACTS]
            ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED)
        val smsOk = results[Manifest.permission.READ_SMS]
            ?: (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_SMS) == PackageManager.PERMISSION_GRANTED)
        contactsSmsGranted = contactsOk && smsOk
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(onExportBackupJson().toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                scope.launch { snackbarHostState.showSnackbar("N Launcher backup exported") }
            }.onFailure {
                scope.launch { snackbarHostState.showSnackbar("Failed to export backup") }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val ok = runCatching {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }.orEmpty()
                onImportBackupJson(json)
            }.getOrDefault(false)
            scope.launch {
                snackbarHostState.showSnackbar(if (ok) "Backup restored" else "Invalid backup file")
            }
        }
    }

    var showHiddenDialog by remember { mutableStateOf(false) }
    var showCityDialog by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var expandedSection by remember { mutableStateOf<String?>(null) }
    val installedSearchProviders = remember(apps) {
        val installed = apps.map { it.packageName }.toSet()
        SearchEngine.universalSearchAppProviders.filter { it.packageName in installed }
    }
    val installedConnectedApps = remember(apps) {
        val installed = apps.map { it.packageName }.toSet()
        ConnectedAppType.entries.filter { type ->
            type.packageName in installed || runCatching {
                context.packageManager.getPackageInfo(type.packageName, 0)
                true
            }.getOrDefault(false)
        }
    }
    fun defaultAppOptions(action: ConnectedAppAction): List<String> =
        listOf("") + installedConnectedApps.filter { it.supports(action) }.map { it.name }
    fun defaultAppLabel(typeName: String, defaultText: String): String =
        ConnectedAppType.entries.firstOrNull { it.name == typeName }?.label ?: defaultText

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LargeTopAppBar(
                title = { Text("N Launcher Settings", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 32.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            fun section(icon: ImageVector, title: String, content: @Composable () -> Unit) {
                item(key = title) {
                    CollapsibleSection(
                        icon = icon,
                        title = title,
                        expanded = expandedSection == title,
                        onToggle = { expandedSection = if (expandedSection == title) null else title },
                        content = content,
                    )
                }
            }

            // System Setup & Moto G05 Permissions Card
            section(icon = Icons.Rounded.NotificationsActive, title = "Permissions & Setup") {
                SettingsGroupCard {
                    PermissionActionRow(
                        title = "Default Home app",
                        subtitle = if (isDefaultHome) "N Launcher is active as default" else "Set N Launcher as your Home app",
                        granted = isDefaultHome,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                            }
                        },
                    )
                    HorizontalDivider()
                    PermissionActionRow(
                        title = "Notification counts access",
                        subtitle = if (notifAccessGranted) "Enabled · Live app notification counts active" else "Required to show unread counts on icons",
                        granted = notifAccessGranted,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            }
                        },
                    )
                    HorizontalDivider()
                    PermissionActionRow(
                        title = "Double-tap lock accessibility",
                        subtitle = if (accessibilityGranted) "Enabled · Keeps fingerprint unlock working" else "Enable to lock screen via double-tap",
                        granted = accessibilityGranted,
                        onClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }
                        },
                    )
                    HorizontalDivider()
                    PermissionActionRow(
                        title = "At a Glance Weather & Calendar",
                        subtitle = if (calendarGranted && locationGranted) {
                            "Location & Calendar granted"
                        } else {
                            "Allow coarse location & calendar for live cards"
                        },
                        granted = calendarGranted && locationGranted,
                        onClick = {
                            permLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                    Manifest.permission.READ_CALENDAR,
                                ),
                            )
                        },
                    )
                    HorizontalDivider()
                    PermissionActionRow(
                        title = "Phone & Messages search",
                        subtitle = if (contactsSmsGranted) {
                            "Contacts & SMS search enabled in Universal Search"
                        } else {
                            "Allow Contacts & SMS access to search people & texts"
                        },
                        granted = contactsSmsGranted,
                        onClick = {
                            permLauncher.launch(
                                arrayOf(
                                    Manifest.permission.READ_CONTACTS,
                                    Manifest.permission.READ_SMS,
                                ),
                            )
                        },
                    )
                }
            }

            // Notification Counts & Badges
            section(icon = Icons.Rounded.NotificationsActive, title = "Notification Counts & Badges") {
                SettingsGroupCard {
                    EnumPickerRow(
                        title = "App icon badge style",
                        selected = settings.notificationBadgeStyle,
                        values = BadgeStyle.entries,
                        labelOf = { it.label },
                        onSelect = { style -> onUpdateSettings { it.copy(notificationBadgeStyle = style) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Include ongoing notifications",
                        subtitle = "Count persistent media or background notifications",
                        checked = settings.countOngoingNotifications,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(countOngoingNotifications = v) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Notification previews on long-press",
                        subtitle = "Read and dismiss alerts in the app popup menu",
                        checked = settings.showNotificationPreviewsInPopup,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showNotificationPreviewsInPopup = v) } },
                    )
                }
            }

            // Home Screen & Pixel Search Bar
            section(icon = Icons.Rounded.Home, title = "Home Screen & Google Search Bar") {
                SettingsGroupCard {
                    EnumPickerRow(
                        title = "Bottom search bar style",
                        selected = settings.bottomSearchBarMode,
                        values = BottomSearchBarMode.entries,
                        labelOf = { it.label },
                        onSelect = { mode ->
                            onUpdateSettings {
                                it.copy(
                                    bottomSearchBarMode = mode,
                                    showBottomSearchBar = mode != BottomSearchBarMode.HIDDEN,
                                )
                            }
                        },
                    )
                    HorizontalDivider()
                    EnumPickerRow(
                        title = "Search bar tap action",
                        selected = settings.searchBarAction,
                        values = SearchBarAction.entries,
                        labelOf = { it.label },
                        onSelect = { act -> onUpdateSettings { it.copy(searchBarAction = act) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Show favorite contacts",
                        subtitle = "Display starred favorite contacts in Universal Search",
                        checked = settings.showFavoriteContacts,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showFavoriteContacts = v) } },
                    )
                    HorizontalDivider()
                    EnumPickerRow(
                        title = "Default app for Call",
                        selected = settings.defaultCallApp,
                        values = defaultAppOptions(ConnectedAppAction.CALL),
                        labelOf = { defaultAppLabel(it, "Default (Standard call)") },
                        onSelect = { v -> onUpdateSettings { it.copy(defaultCallApp = v) } },
                    )
                    HorizontalDivider()
                    EnumPickerRow(
                        title = "Default app for Message",
                        selected = settings.defaultMessageApp,
                        values = defaultAppOptions(ConnectedAppAction.CHAT),
                        labelOf = { defaultAppLabel(it, "Default (Standard message)") },
                        onSelect = { v -> onUpdateSettings { it.copy(defaultMessageApp = v) } },
                    )
                    HorizontalDivider()
                    EnumPickerRow(
                        title = "Default app for Video call",
                        selected = settings.defaultVideoApp,
                        values = defaultAppOptions(ConnectedAppAction.VIDEO),
                        labelOf = { defaultAppLabel(it, "Default (Standard video call)") },
                        onSelect = { v -> onUpdateSettings { it.copy(defaultVideoApp = v) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Lock Home screen layout",
                        subtitle = "Prevent dragging, removing, or modifying icons & widgets",
                        checked = settings.lockHomeLayout,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(lockHomeLayout = v) } },
                    )
                    HorizontalDivider()
                    EnumPickerRow(
                        title = "Grid columns",
                        selected = settings.gridColumns,
                        values = listOf(4, 5),
                        labelOf = { "$it columns" },
                        onSelect = { cols -> onUpdateSettings { it.copy(gridColumns = cols) } },
                    )
                    HorizontalDivider()
                    EnumPickerRow(
                        title = "Grid rows",
                        selected = settings.gridRows,
                        values = listOf(5, 6),
                        labelOf = { "$it rows" },
                        onSelect = { rows -> onUpdateSettings { it.copy(gridRows = rows) } },
                    )
                    HorizontalDivider()
                    EnumPickerRow(
                        title = "Dock slots",
                        selected = settings.dockCount,
                        values = listOf(4, 5),
                        labelOf = { "$it apps" },
                        onSelect = { d -> onUpdateSettings { it.copy(dockCount = d) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Dock app suggestions",
                        subtitle = "Auto-fill open dock slots with smart suggestions",
                        checked = settings.dockSuggestions,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(dockSuggestions = v) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "At a Glance",
                        subtitle = "Date, weather, calendar events & alarm on Home",
                        checked = settings.atAGlanceEnabled,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(atAGlanceEnabled = v) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Use Celsius (°C)",
                        subtitle = "Switch off for Fahrenheit (°F)",
                        checked = settings.weatherUnitCelsius,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(weatherUnitCelsius = v) } },
                    )
                    HorizontalDivider()
                    ActionRow(
                        title = "Weather city override",
                        subtitle = settings.customWeatherCity.ifBlank { "Automatic (device location)" },
                        onClick = { showCityDialog = true },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Allow Home screen rotation",
                        subtitle = "Rotate launcher into landscape automatically",
                        checked = settings.allowHomeRotation,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(allowHomeRotation = v) } },
                    )
                }
            }

            // Universal Search Apps (Rapido, Google, Maps, YouTube, etc.)
            section(icon = Icons.Rounded.Search, title = "Universal Search Apps") {
                SettingsGroupCard {
                    if (installedSearchProviders.isEmpty()) {
                        Text(
                            text = "None of the supported search apps are installed on this device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                    installedSearchProviders.forEachIndexed { idx, provider ->
                        if (idx > 0) HorizontalDivider()
                        val checked = provider.id in settings.enabledSearchApps
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateSettings { s ->
                                        val next = if (checked) {
                                            s.enabledSearchApps - provider.id
                                        } else {
                                            s.enabledSearchApps + provider.id
                                        }
                                        s.copy(enabledSearchApps = next)
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = provider.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(text = provider.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { isChecked ->
                                    onUpdateSettings { s ->
                                        val next = if (isChecked) {
                                            s.enabledSearchApps + provider.id
                                        } else {
                                            s.enabledSearchApps - provider.id
                                        }
                                        s.copy(enabledSearchApps = next)
                                    }
                                },
                            )
                        }
                    }
                }
            }

            // App Drawer Settings (Android 15 Pixel features)
            section(icon = Icons.Rounded.Apps, title = "App Drawer") {
                SettingsGroupCard {
                    SwitchRow(
                        title = "Show long app names",
                        subtitle = "Display full 2-line app labels in drawer (Android 15 style)",
                        checked = settings.drawerShowLongNames,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(drawerShowLongNames = v) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "App suggestions row",
                        subtitle = "Show top frequent apps at top of drawer",
                        checked = settings.drawerSuggestions,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(drawerSuggestions = v) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Open keyboard on swipe up",
                        subtitle = "Start searching immediately when opening drawer",
                        checked = settings.drawerOpenKeyboardOnSwipeUp,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(drawerOpenKeyboardOnSwipeUp = v) } },
                    )
                    HorizontalDivider()
                    EnumPickerRow(
                        title = "Drawer layout",
                        selected = settings.drawerLayoutMode,
                        values = DrawerLayoutMode.entries,
                        labelOf = { it.label },
                        onSelect = { mode -> onUpdateSettings { it.copy(drawerLayoutMode = mode) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Protect hidden apps with fingerprint",
                        subtitle = "Require device unlock to open hidden apps vault",
                        checked = settings.protectHiddenWithBiometric,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(protectHiddenWithBiometric = v) } },
                    )
                    HorizontalDivider()
                    ActionRow(
                        title = "Hidden apps (${settings.hiddenPackages.size})",
                        subtitle = "Manage apps hidden from Home & Drawer",
                        onClick = { showHiddenDialog = true },
                    )
                }
            }

            // Material 3 Look & Feel
            section(icon = Icons.Rounded.Palette, title = "Material 3 Look & Feel") {
                SettingsGroupCard {
                    EnumPickerRow(
                        title = "Theme",
                        selected = settings.themeMode,
                        values = ThemeMode.entries,
                        labelOf = { it.label },
                        onSelect = { t -> onUpdateSettings { it.copy(themeMode = t) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Material You dynamic colors",
                        subtitle = "Adapt launcher palette from Moto G05 wallpaper",
                        checked = settings.dynamicColor,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(dynamicColor = v) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Themed icons",
                        subtitle = "Tint supported app icons to match Material You",
                        checked = settings.themedIcons,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(themedIcons = v) } },
                    )
                    HorizontalDivider()
                    EnumPickerRow(
                        title = "Icon shape",
                        selected = settings.iconShape,
                        values = IconShape.entries,
                        labelOf = { it.label },
                        onSelect = { shape -> onUpdateSettings { it.copy(iconShape = shape) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Show labels on Home screen",
                        subtitle = "Display app names under Home icons",
                        checked = settings.showHomeLabels,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(showHomeLabels = v) } },
                    )
                    HorizontalDivider()
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            text = "Icon size (${(settings.iconScale * 100).roundToInt()}%)",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Slider(
                            value = settings.iconScale,
                            onValueChange = { v -> onUpdateSettings { it.copy(iconScale = v) } },
                            valueRange = 0.70f..1.35f,
                        )
                        val previewApps = remember(apps) { apps.filter { !it.isWorkProfile }.take(4) }
                        if (previewApps.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                previewApps.forEach { previewApp ->
                                    AppIconTile(
                                        app = previewApp,
                                        assets = getAssets(previewApp),
                                        notificationCount = if (previewApp == previewApps.first()) 3 else 0,
                                        badgeStyle = settings.notificationBadgeStyle,
                                        iconShape = settings.iconShape,
                                        themedIcons = settings.themedIcons,
                                        iconSize = (54f * settings.iconScale).dp,
                                        showLabel = settings.showHomeLabels,
                                        allowLongNames = false,
                                        onWallpaper = false,
                                        onClick = {},
                                        onLongClick = {},
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider()
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Text(
                            text = "Wallpaper dim (${(settings.wallpaperDimScrim * 100).roundToInt()}%)",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                        )
                        Slider(
                            value = settings.wallpaperDimScrim,
                            onValueChange = { v -> onUpdateSettings { it.copy(wallpaperDimScrim = v) } },
                            valueRange = 0f..0.40f,
                        )
                    }
                }
            }

            // Gestures
            section(icon = Icons.Rounded.Gesture, title = "Gestures") {
                SettingsGroupCard {
                    EnumPickerRow(
                        title = "Swipe down on Home",
                        selected = settings.swipeDownAction,
                        values = SwipeDownAction.entries,
                        labelOf = { it.label },
                        onSelect = { act -> onUpdateSettings { it.copy(swipeDownAction = act) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Double-tap to lock screen",
                        subtitle = "Requires Accessibility service enabled above",
                        checked = settings.doubleTapToLock,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(doubleTapToLock = v) } },
                    )
                    HorizontalDivider()
                    SwitchRow(
                        title = "Haptic feedback",
                        subtitle = "Subtle vibration on gestures and popups",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { v -> onUpdateSettings { it.copy(hapticFeedback = v) } },
                    )
                }
            }

            // Backup & Reset
            section(icon = Icons.Rounded.Backup, title = "Backup & Reset") {
                SettingsGroupCard {
                    ActionRow(
                        title = "Export backup",
                        subtitle = "Save Home layout, dock & settings as JSON",
                        icon = Icons.Rounded.Backup,
                        onClick = { exportLauncher.launch("n-launcher-backup.json") },
                    )
                    HorizontalDivider()
                    ActionRow(
                        title = "Restore backup",
                        subtitle = "Import a saved N Launcher JSON backup",
                        icon = Icons.Rounded.Restore,
                        onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                    )
                    HorizontalDivider()
                    ActionRow(
                        title = "Reset Home layout",
                        subtitle = "Restore default Pixel dock and home icons",
                        icon = Icons.Rounded.RestartAlt,
                        onClick = { showResetConfirm = true },
                    )
                }
            }

            // About N Launcher
            section(icon = Icons.Rounded.Info, title = "About") {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "N Launcher",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Version ${BuildConfig.VERSION_NAME}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Developed by GL Narasimha",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }

    if (showCityDialog) {
        var cityDraft by remember(settings.customWeatherCity) { mutableStateOf(settings.customWeatherCity) }
        AlertDialog(
            onDismissRequest = { showCityDialog = false },
            title = { Text("Weather city") },
            text = {
                OutlinedTextField(
                    value = cityDraft,
                    onValueChange = { cityDraft = it },
                    placeholder = { Text("Leave blank for device location") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateSettings { it.copy(customWeatherCity = cityDraft.trim()) }
                    showCityDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showCityDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (showHiddenDialog) {
        val hiddenList = apps.filter { it.packageName in settings.hiddenPackages }
        AlertDialog(
            onDismissRequest = { showHiddenDialog = false },
            title = { Text("Hidden apps") },
            text = {
                if (hiddenList.isEmpty()) {
                    Text("No hidden apps. Long-press any app icon and tap the hide icon to move it here.")
                } else {
                    LazyColumn(modifier = Modifier.height(240.dp)) {
                        items(hiddenList, key = { it.key }) { app ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                            ) {
                                Icon(Icons.Rounded.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(text = app.label, modifier = Modifier.weight(1f))
                                TextButton(onClick = { onUnhidePackage(app.packageName) }) {
                                    Text("Unhide")
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHiddenDialog = false }) { Text("Done") }
            },
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset Home layout?") },
            text = { Text("This restores the default Pixel dock and Home icons while keeping your settings.") },
            confirmButton = {
                Button(onClick = {
                    onResetLayout()
                    showResetConfirm = false
                    scope.launch { snackbarHostState.showSnackbar("Home layout reset") }
                }) { Text("Reset") }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun CollapsibleSection(
    icon: ImageVector,
    title: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "sectionArrow")
    Column(modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (expanded) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceContainer,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onToggle),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Collapse" else "Expand",
                    modifier = Modifier.rotate(rotation),
                )
            }
        }
        AnimatedVisibility(visible = expanded) {
            Column {
                Spacer(modifier = Modifier.height(8.dp))
                content()
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(icon: ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun SettingsGroupCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun PermissionActionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
            contentDescription = null,
            tint = if (granted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.error,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!granted) {
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalButton(onClick = onClick) { Text("Grant") }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ActionRow(
    title: String,
    subtitle: String,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun <T> EnumPickerRow(
    title: String,
    selected: T,
    values: List<T>,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { open = true }
            .padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(text = labelOf(selected), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(title) },
            text = {
                Column {
                    values.forEach { option ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelect(option)
                                    open = false
                                }
                                .padding(vertical = 8.dp),
                        ) {
                            RadioButton(
                                selected = option == selected,
                                onClick = {
                                    onSelect(option)
                                    open = false
                                },
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = labelOf(option))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) { Text("Close") }
            },
        )
    }
}

private fun isDefaultLauncher(context: Context): Boolean {
    val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
    return resolved?.activityInfo?.packageName == context.packageName
}

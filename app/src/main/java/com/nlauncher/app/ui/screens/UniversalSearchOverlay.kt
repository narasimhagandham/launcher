package com.nlauncher.app.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.height
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.AppIconAssets
import com.nlauncher.app.data.ContactMatch
import com.nlauncher.app.data.ConnectedApp
import com.nlauncher.app.data.ConnectedAppAction
import com.nlauncher.app.data.ConnectedAppType
import com.nlauncher.app.data.ContactSearchRepository
import com.nlauncher.app.data.LauncherSettings
import com.nlauncher.app.data.MessageMatch
import com.nlauncher.app.data.PackageNotificationInfo
import com.nlauncher.app.data.SearchEngine
import com.nlauncher.app.ui.components.AppIconTile
import com.nlauncher.app.ui.components.GoogleGLogo
import com.nlauncher.app.ui.components.PixelSearchIntents
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun UniversalSearchOverlay(
    apps: List<AppEntry>,
    suggestedApps: List<AppEntry>,
    badges: Map<String, PackageNotificationInfo>,
    settings: LauncherSettings,
    launchCounts: Map<String, Int>,
    contactSearchRepo: ContactSearchRepository,
    onUpdateSettings: ((LauncherSettings) -> LauncherSettings) -> Unit,
    getAssets: (AppEntry) -> AppIconAssets?,
    onClose: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var permTrigger by remember { mutableIntStateOf(0) }
    var contactMatches by remember { mutableStateOf<List<ContactMatch>>(emptyList()) }
    var messageMatches by remember { mutableStateOf<List<MessageMatch>>(emptyList()) }
    val focusRequester = remember { FocusRequester() }

    val hasContactsPerm = remember(permTrigger) { contactSearchRepo.hasContactsPermission() }
    val hasSmsPerm = remember(permTrigger) { contactSearchRepo.hasSmsPermission() }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        permTrigger++
    }

    var pendingCallNumber by remember { mutableStateOf<String?>(null) }
    val callPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        // dialNumber dials directly if granted, otherwise opens the dialer
        pendingCallNumber?.let { ContactSearchRepository.dialNumber(context, it) }
        pendingCallNumber = null
        onClose()
    }
    val placeCall: (String) -> Unit = { number ->
        if (ContactSearchRepository.hasCallPermission(context)) {
            ContactSearchRepository.dialNumber(context, number)
            onClose()
        } else {
            pendingCallNumber = number
            callPermLauncher.launch(Manifest.permission.CALL_PHONE)
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(query, permTrigger) {
        if (query.trim().length >= 2) {
            contactMatches = contactSearchRepo.searchContacts(query)
            messageMatches = contactSearchRepo.searchMessages(query)
        } else if (query.isBlank()) {
            contactMatches = contactSearchRepo.frequentContacts()
            messageMatches = emptyList()
        } else {
            contactMatches = emptyList()
            messageMatches = emptyList()
        }
    }

    val visibleApps = remember(apps, settings.hiddenPackages) {
        apps.filter { it.packageName !in settings.hiddenPackages }
    }
    val matchedApps = remember(visibleApps, query, launchCounts) {
        if (query.isBlank()) suggestedApps else SearchEngine.filterAndRankApps(visibleApps, query, launchCounts).take(12)
    }
    val mathResult = remember(query) { SearchEngine.evaluateMath(query) }
    val unitResult = remember(query) { SearchEngine.evaluateUnitConversion(query) }
    val settingsJumps = remember(query) { SearchEngine.matchSettingsJumps(query) }
    val isPhoneQuery = remember(query) { ContactSearchRepository.isPhoneNumberQuery(query) }
    val installedPackages = remember(apps) { apps.map { it.packageName }.toSet() }
    val whatsappInstalled = remember(installedPackages) { "com.whatsapp" in installedPackages }
    val activeProviders = remember(settings.enabledSearchApps, installedPackages) {
        SearchEngine.universalSearchAppProviders.filter { provider ->
            provider.id in settings.enabledSearchApps && provider.packageName in installedPackages
        }
    }
    val notificationMatches = remember(badges, query, apps) {
        val q = query.trim().lowercase()
        if (q.length < 2) {
            emptyList()
        } else {
            val appNames = apps.associate { it.packageName to it.label }
            badges.values.flatMap { info ->
                val appLabel = appNames[info.packageName] ?: info.packageName
                info.previews.filter { p ->
                    p.title.lowercase().contains(q) ||
                        p.text.lowercase().contains(q) ||
                        appLabel.lowercase().contains(q)
                }.map { p -> Triple(appLabel, info.packageName, p) }
            }.sortedByDescending { it.third.timestamp }.take(6)
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
        modifier = modifier.fillMaxSize(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                TextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search apps, phone, messages, math, web...") },
                    singleLine = true,
                    leadingIcon = {
                        IconButton(onClick = onClose) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(Icons.Rounded.Clear, contentDescription = "Clear")
                            }
                        } else {
                            GoogleGLogo(
                                modifier = Modifier
                                    .padding(end = 14.dp)
                                    .size(20.dp),
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (query.isNotBlank()) {
                                PixelSearchIntents.launchGoogleSearchApp(context, query)
                                onClose()
                            }
                        },
                    ),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
            }

            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                // Permission helper card for Contacts & Messages search
                if (!hasContactsPerm || !hasSmsPerm) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Contacts,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Search Phone & Messages",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    Text(
                                        text = "Allow Contacts & SMS access to find people and texts here",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                    )
                                }
                                FilledTonalButton(
                                    onClick = {
                                        permLauncher.launch(
                                            arrayOf(
                                                Manifest.permission.READ_CONTACTS,
                                                Manifest.permission.READ_SMS,
                                            ),
                                        )
                                    },
                                ) {
                                    Text("Allow")
                                }
                            }
                        }
                    }
                }

                // Direct Phone Number Quick Actions
                if (isPhoneQuery) {
                    val number = query.trim()
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = number,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = "Phone quick action",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        placeCall(number)
                                    },
                                ) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call $number")
                                }
                                IconButton(
                                    onClick = {
                                        ContactSearchRepository.sendSms(context, number)
                                        onClose()
                                    },
                                ) {
                                    Icon(Icons.Rounded.Message, contentDescription = "Message $number")
                                }
                                if (whatsappInstalled) {
                                    IconButton(
                                        onClick = {
                                            ContactSearchRepository.openWhatsAppChat(context, number)
                                            onClose()
                                        },
                                    ) {
                                        Icon(
                                            Icons.Rounded.Sms,
                                            contentDescription = "WhatsApp $number",
                                            tint = Color(0xFF25D366),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Instant Calculator Result
                if (mathResult != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            ) {
                                Icon(Icons.Rounded.Calculate, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(text = query.trim(), style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        text = "= $mathResult",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                            }
                        }
                    }
                }

                // Instant Unit Converter Result
                if (unitResult != null) {
                    item {
                        Card(
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            ) {
                                Icon(Icons.Rounded.SwapHoriz, contentDescription = null)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "= $unitResult",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }

                // Apps Strip
                if (matchedApps.isNotEmpty()) {
                    item {
                        Text(
                            text = if (query.isBlank()) "Suggested apps" else "Apps",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(matchedApps, key = { it.key }) { app ->
                                AppIconTile(
                                    app = app,
                                    assets = getAssets(app),
                                    notificationCount = badges[app.packageName]?.count ?: 0,
                                    badgeStyle = settings.notificationBadgeStyle,
                                    iconShape = settings.iconShape,
                                    themedIcons = settings.themedIcons,
                                    iconSize = 52.dp,
                                    showLabel = true,
                                    allowLongNames = false,
                                    onWallpaper = false,
                                    onClick = {
                                        onLaunchApp(app)
                                        onClose()
                                    },
                                    onLongClick = { onLongPressApp(app) },
                                    modifier = Modifier.width(72.dp),
                                )
                            }
                        }
                    }
                }

                // Phone & Contacts Matches
                if (contactMatches.isNotEmpty()) {
                    item {
                        Text(
                            text = if (query.isBlank()) "Favorites & frequent" else "Phone & Contacts",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    items(contactMatches, key = { "${it.id}_${it.phoneNumber}" }) { contact ->
                        val contactKey = ContactSearchRepository.normalizePhone(contact.phoneNumber)
                        val defaultType = settings.contactDefaultApps[contactKey]
                        val orderedApps = contact.apps.sortedByDescending { it.type.name == defaultType }
                        val openApp: (ConnectedApp, ConnectedAppAction) -> Unit = { app, action ->
                            ContactSearchRepository.openConnectedApp(context, app, action, contact.phoneNumber)
                            onClose()
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val defaultApp = orderedApps.firstOrNull { it.type.name == defaultType }
                                    if (settings.contactTapOpensDefaultApp && defaultApp != null) {
                                        openApp(defaultApp, settings.connectedAppAction)
                                    } else {
                                        placeCall(contact.phoneNumber)
                                    }
                                },
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                ) {
                                    Icon(
                                        Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = contact.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = contact.phoneNumber,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                IconButton(
                                    onClick = {
                                        placeCall(contact.phoneNumber)
                                    },
                                ) {
                                    Icon(
                                        Icons.Rounded.Call,
                                        contentDescription = "Call",
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        ContactSearchRepository.sendSms(context, contact.phoneNumber)
                                        onClose()
                                    },
                                ) {
                                    Icon(
                                        Icons.Rounded.Message,
                                        contentDescription = "Message",
                                        tint = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                orderedApps.forEach { app ->
                                    ConnectedAppButton(
                                        app = app,
                                        contactName = contact.name,
                                        defaultAction = settings.connectedAppAction,
                                        isContactDefault = app.type.name == defaultType,
                                        onOpen = { action -> openApp(app, action) },
                                        onSetContactDefault = { set ->
                                            onUpdateSettings {
                                                val map = it.contactDefaultApps
                                                it.copy(
                                                    contactDefaultApps = if (set) map + (contactKey to app.type.name) else map - contactKey,
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                            }
                        }
                    }
                }

                // Active App Notification Messages (WhatsApp, Telegram, etc.)
                if (notificationMatches.isNotEmpty()) {
                    item {
                        Text(
                            text = "Recent app messages",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    items(notificationMatches, key = { it.third.key }) { (appLabel, _, preview) ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    preview.contentIntent?.let { runCatching { it.send() } }
                                    onClose()
                                },
                        ) {
                            ListItem(
                                leadingContent = {
                                    Icon(
                                        Icons.Rounded.Message,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                    )
                                },
                                headlineContent = {
                                    Text(
                                        text = "${preview.title} · $appLabel",
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                supportingContent = {
                                    if (preview.text.isNotBlank()) {
                                        Text(
                                            text = preview.text,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                },
                            )
                        }
                    }
                }

                // SMS Messages Matches
                if (messageMatches.isNotEmpty()) {
                    item {
                        Text(
                            text = "Messages",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    items(messageMatches, key = { it.id }) { msg ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    ContactSearchRepository.sendSms(context, msg.address)
                                    onClose()
                                },
                        ) {
                            ListItem(
                                leadingContent = {
                                    Icon(
                                        Icons.Rounded.Sms,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                headlineContent = {
                                    Row(
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = msg.senderName ?: msg.address,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(msg.timestamp)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                },
                                supportingContent = {
                                    Text(
                                        text = msg.body,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }

                // System Settings Jumps
                if (settingsJumps.isNotEmpty()) {
                    item {
                        Text(
                            text = "Device settings",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    items(settingsJumps, key = { it.id }) { jump ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(jump.action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                    onClose()
                                },
                        ) {
                            ListItem(
                                leadingContent = { Icon(Icons.Rounded.Settings, contentDescription = null) },
                                headlineContent = { Text(jump.title, fontWeight = FontWeight.Medium) },
                                supportingContent = { Text(jump.subtitle) },
                            )
                        }
                    }
                }

                // Configured Quick-Search Apps (Rapido, Google, YouTube, Maps, Play Store, etc.)
                if (query.isNotBlank() && activeProviders.isNotEmpty()) {
                    item {
                        Text(
                            text = "Search in apps",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                        )
                    }
                    val encoded = Uri.encode(query)
                    items(activeProviders, key = { it.id }) { provider ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    launchAppSearch(context, provider, query, encoded, provider.packageName in installedPackages)
                                    onClose()
                                },
                        ) {
                            ListItem(
                                leadingContent = {
                                    Icon(
                                        Icons.Rounded.Public,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                headlineContent = {
                                    Text(
                                        text = "Search \"${query.trim()}\" in ${provider.name}",
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                supportingContent = {
                                    Text(
                                        text = provider.subtitle,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConnectedAppButton(
    app: ConnectedApp,
    contactName: String,
    defaultAction: ConnectedAppAction,
    isContactDefault: Boolean,
    onOpen: (ConnectedAppAction) -> Unit,
    onSetContactDefault: (Boolean) -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val (icon, tint) = when (app.type) {
        ConnectedAppType.WHATSAPP -> Icons.Rounded.Sms to Color(0xFF25D366)
        ConnectedAppType.TELEGRAM -> Icons.Rounded.Send to Color(0xFF229ED9)
        ConnectedAppType.MEET -> Icons.Rounded.Videocam to Color(0xFF00897B)
    }
    Box {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp)
                .combinedClickable(
                    onClick = { onOpen(app.resolve(defaultAction)) },
                    onLongClick = { menuOpen = true },
                    onLongClickLabel = "More actions",
                ),
        ) {
            Icon(icon, contentDescription = app.type.label, tint = tint)
        }
        if (isContactDefault) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 8.dp)
                    .size(8.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape),
            )
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            app.actions.forEach { action ->
                DropdownMenuItem(
                    text = { Text("${app.type.label} ${action.label.lowercase()}") },
                    onClick = {
                        menuOpen = false
                        onOpen(action)
                    },
                )
            }
            DropdownMenuItem(
                text = {
                    Text(
                        if (isContactDefault) "Clear default for $contactName"
                        else "Always use ${app.type.label} for $contactName",
                    )
                },
                onClick = {
                    menuOpen = false
                    onSetContactDefault(!isContactDefault)
                },
            )
        }
    }
}

private fun launchAppSearch(
    context: Context,
    provider: com.nlauncher.app.data.UniversalSearchAppProvider,
    rawQuery: String,
    encodedQuery: String,
    isInstalled: Boolean,
) {
    val template = provider.urlTemplate
    if (template != null) {
        val url = template.replace("{query}", encodedQuery)
        if (isInstalled) {
            val pkgIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                setPackage(provider.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (runCatching { context.startActivity(pkgIntent); true }.getOrDefault(false)) return
        }
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(browserIntent) }
        return
    }

    // For apps without a public URL search scheme (e.g. Rapido, WhatsApp): copy query and open the app
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        cm?.setPrimaryClip(ClipData.newPlainText("search", rawQuery.trim()))
    }
    val pm = context.packageManager
    val launchIntent = (
        pm.getLaunchIntentForPackage(provider.packageName)
            ?: pm.queryIntentActivities(
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(provider.packageName),
                0,
            ).firstOrNull()?.activityInfo?.let { ai ->
                Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                    .setClassName(ai.packageName, ai.name)
            }
        )?.apply {
        putExtra(Intent.EXTRA_TEXT, rawQuery.trim())
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (launchIntent != null && runCatching { context.startActivity(launchIntent); true }.getOrDefault(false)) {
        Toast.makeText(context, "Copied \"$rawQuery\" · opening ${provider.name}", Toast.LENGTH_SHORT).show()
    } else {
        Toast.makeText(context, "${provider.name} is not installed", Toast.LENGTH_SHORT).show()
    }
}

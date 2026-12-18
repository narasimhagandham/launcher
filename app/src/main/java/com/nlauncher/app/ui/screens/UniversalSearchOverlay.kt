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
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Message
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.AppIconAssets
import com.nlauncher.app.data.ConnectedApp
import com.nlauncher.app.data.ConnectedAppAction
import com.nlauncher.app.data.ConnectedAppType
import com.nlauncher.app.data.ContactMatch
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

    var pendingCallRequest by remember { mutableStateOf<Pair<String, Boolean>?>(null) }
    val callPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        pendingCallRequest?.let { (number, isVideo) ->
            if (isVideo) {
                ContactSearchRepository.placeVideoCall(context, number)
            } else {
                ContactSearchRepository.dialNumber(context, number)
            }
        }
        pendingCallRequest = null
        onClose()
    }

    val placeCall: (String) -> Unit = { number ->
        if (ContactSearchRepository.hasCallPermission(context)) {
            ContactSearchRepository.dialNumber(context, number)
            onClose()
        } else {
            pendingCallRequest = number to false
            callPermLauncher.launch(Manifest.permission.CALL_PHONE)
        }
    }

    val placeVideoCall: (String) -> Unit = { number ->
        if (ContactSearchRepository.hasCallPermission(context)) {
            ContactSearchRepository.placeVideoCall(context, number)
            onClose()
        } else {
            pendingCallRequest = number to true
            callPermLauncher.launch(Manifest.permission.CALL_PHONE)
        }
    }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(query, permTrigger, settings.showFavoriteContacts, settings.favoriteContactOrder) {
        if (query.trim().length >= 2) {
            contactMatches = contactSearchRepo.searchContacts(query)
            messageMatches = contactSearchRepo.searchMessages(query)
        } else if (query.isBlank() && settings.showFavoriteContacts) {
            contactMatches = contactSearchRepo.favoriteContacts(settings.favoriteContactOrder)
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
                    val runPhoneAction: (ConnectedAppAction) -> Unit = { action ->
                        val typeName = settings.globalDefaultAppFor(action)
                        val type = ConnectedAppType.entries.firstOrNull {
                            it.name == typeName && it.supports(action) && it.packageName in installedPackages
                        }
                        if (type != null) {
                            ContactSearchRepository.openConnectedApp(context, ConnectedApp(type, emptyMap()), action, number)
                            onClose()
                        } else {
                            when (action) {
                                ConnectedAppAction.CALL -> placeCall(number)
                                ConnectedAppAction.CHAT -> {
                                    ContactSearchRepository.sendSms(context, number)
                                    onClose()
                                }
                                ConnectedAppAction.VIDEO -> placeVideoCall(number)
                            }
                        }
                    }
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
                                IconButton(onClick = { runPhoneAction(ConnectedAppAction.CALL) }) {
                                    Icon(Icons.Rounded.Call, contentDescription = "Call $number")
                                }
                                IconButton(onClick = { runPhoneAction(ConnectedAppAction.CHAT) }) {
                                    Icon(Icons.Rounded.Message, contentDescription = "Message $number")
                                }
                                IconButton(onClick = { runPhoneAction(ConnectedAppAction.VIDEO) }) {
                                    Icon(Icons.Rounded.Videocam, contentDescription = "Video call $number")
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

                // Favorites (when query is blank) or Phone & Contacts Search Results
                if (contactMatches.isNotEmpty()) {
                    val isFavoritesMode = query.isBlank()
                    item {
                        Text(
                            text = if (isFavoritesMode) "Favorites" else "Phone & Contacts",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }

                    if (isFavoritesMode) {
                        item {
                            FavoritesReorderColumn(
                                contacts = contactMatches,
                                settings = settings,
                                onReorder = { reordered ->
                                    contactMatches = reordered
                                    val newOrder = reordered.map { ContactSearchRepository.normalizePhone(it.phoneNumber) }
                                    onUpdateSettings { it.copy(favoriteContactOrder = newOrder) }
                                },
                                onTapContact = { contact -> placeCall(contact.phoneNumber) },
                                onRunAction = { contact, action, linkedApp ->
                                    if (linkedApp != null) {
                                        ContactSearchRepository.openConnectedApp(context, linkedApp, action, contact.phoneNumber)
                                        onClose()
                                    } else {
                                        when (action) {
                                            ConnectedAppAction.CALL -> placeCall(contact.phoneNumber)
                                            ConnectedAppAction.CHAT -> {
                                                ContactSearchRepository.sendSms(context, contact.phoneNumber)
                                                onClose()
                                            }
                                            ConnectedAppAction.VIDEO -> placeVideoCall(contact.phoneNumber)
                                        }
                                    }
                                },
                                onLinkApp = { phoneNumber, action, type ->
                                    val key = ContactSearchRepository.contactActionKey(phoneNumber, action)
                                    onUpdateSettings { s ->
                                        val next = if (type == null) {
                                            s.contactActionApps - key
                                        } else {
                                            s.contactActionApps + (key to type.name)
                                        }
                                        s.copy(contactActionApps = next)
                                    }
                                },
                            )
                        }
                    } else {
                        items(contactMatches, key = { "${it.id}_${it.phoneNumber}" }) { contact ->
                            ContactActionCard(
                                contact = contact,
                                settings = settings,
                                showDragHandle = false,
                                onTapContact = { placeCall(contact.phoneNumber) },
                                onRunAction = { action, linkedApp ->
                                    if (linkedApp != null) {
                                        ContactSearchRepository.openConnectedApp(context, linkedApp, action, contact.phoneNumber)
                                        onClose()
                                    } else {
                                        when (action) {
                                            ConnectedAppAction.CALL -> placeCall(contact.phoneNumber)
                                            ConnectedAppAction.CHAT -> {
                                                ContactSearchRepository.sendSms(context, contact.phoneNumber)
                                                onClose()
                                            }
                                            ConnectedAppAction.VIDEO -> placeVideoCall(contact.phoneNumber)
                                        }
                                    }
                                },
                                onLinkApp = { action, type ->
                                    val key = ContactSearchRepository.contactActionKey(contact.phoneNumber, action)
                                    onUpdateSettings { s ->
                                        val next = if (type == null) {
                                            s.contactActionApps - key
                                        } else {
                                            s.contactActionApps + (key to type.name)
                                        }
                                        s.copy(contactActionApps = next)
                                    }
                                },
                            )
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

@Composable
private fun FavoritesReorderColumn(
    contacts: List<ContactMatch>,
    settings: LauncherSettings,
    onReorder: (List<ContactMatch>) -> Unit,
    onTapContact: (ContactMatch) -> Unit,
    onRunAction: (ContactMatch, ConnectedAppAction, ConnectedApp?) -> Unit,
    onLinkApp: (String, ConnectedAppAction, ConnectedAppType?) -> Unit,
) {
    val density = LocalDensity.current
    val spacingPx = remember(density) { with(density) { 10.dp.toPx() } }

    var localList by remember { mutableStateOf(contacts) }
    var draggingKey by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var itemHeightPx by remember { mutableIntStateOf(1) }

    LaunchedEffect(contacts, draggingKey) {
        if (draggingKey == null) {
            localList = contacts
        }
    }

    val currentListState by rememberUpdatedState(localList)
    val currentOnReorder by rememberUpdatedState(onReorder)

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        localList.forEach { contact ->
            val contactKey = ContactSearchRepository.normalizePhone(contact.phoneNumber)
                .ifBlank { "${contact.id}_${contact.phoneNumber}" }
            key(contactKey) {
                val isDragging = draggingKey == contactKey
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 10f else 0f)
                        .onSizeChanged { sz ->
                            if (sz.height > 0) itemHeightPx = sz.height
                        }
                        .graphicsLayer {
                            if (isDragging) {
                                translationY = dragOffsetY
                                scaleX = 1.03f
                                scaleY = 1.03f
                            }
                        },
                ) {
                    ContactActionCard(
                        contact = contact,
                        settings = settings,
                        showDragHandle = true,
                        isDragging = isDragging,
                        dragHandleModifier = Modifier
                            .size(44.dp)
                            .pointerInput(contactKey) {
                                detectVerticalDragGestures(
                                    onDragStart = {
                                        draggingKey = contactKey
                                        dragOffsetY = 0f
                                    },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        dragOffsetY += dragAmount
                                        val list = currentListState
                                        val curIdx = list.indexOfFirst {
                                            ContactSearchRepository.normalizePhone(it.phoneNumber)
                                                .ifBlank { "${it.id}_${it.phoneNumber}" } == contactKey
                                        }
                                        val step = itemHeightPx.toFloat() + spacingPx
                                        if (curIdx >= 0 && step > 1f) {
                                            if (dragOffsetY > step * 0.5f && curIdx < list.lastIndex) {
                                                val mutable = list.toMutableList()
                                                val moved = mutable.removeAt(curIdx)
                                                mutable.add(curIdx + 1, moved)
                                                localList = mutable
                                                dragOffsetY -= step
                                            } else if (dragOffsetY < -step * 0.5f && curIdx > 0) {
                                                val mutable = list.toMutableList()
                                                val moved = mutable.removeAt(curIdx)
                                                mutable.add(curIdx - 1, moved)
                                                localList = mutable
                                                dragOffsetY += step
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        draggingKey = null
                                        dragOffsetY = 0f
                                        currentOnReorder(currentListState)
                                    },
                                    onDragCancel = {
                                        draggingKey = null
                                        dragOffsetY = 0f
                                        currentOnReorder(currentListState)
                                    },
                                )
                            },
                        onTapContact = { onTapContact(contact) },
                        onRunAction = { action, linked -> onRunAction(contact, action, linked) },
                        onLinkApp = { action, type -> onLinkApp(contact.phoneNumber, action, type) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ContactActionCard(
    contact: ContactMatch,
    settings: LauncherSettings,
    showDragHandle: Boolean,
    isDragging: Boolean = false,
    dragHandleModifier: Modifier = Modifier,
    onTapContact: () -> Unit,
    onRunAction: (ConnectedAppAction, ConnectedApp?) -> Unit,
    onLinkApp: (ConnectedAppAction, ConnectedAppType?) -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isDragging) MaterialTheme.colorScheme.surfaceContainerHighest else MaterialTheme.colorScheme.surfaceContainer,
        shadowElevation = if (isDragging) 8.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onTapContact),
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
                if (showDragHandle) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = dragHandleModifier.clip(CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragHandle,
                            contentDescription = "Reorder favorite",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // 3 Action Buttons: Call, Message, Video — each supports long-press to link/clear a connected app
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                listOf(
                    Triple(ConnectedAppAction.CALL, Icons.Rounded.Call, "Call"),
                    Triple(ConnectedAppAction.CHAT, Icons.Rounded.Message, "Message"),
                    Triple(ConnectedAppAction.VIDEO, Icons.Rounded.Videocam, "Video"),
                ).forEach { (action, icon, label) ->
                    val key = ContactSearchRepository.contactActionKey(contact.phoneNumber, action)
                    val perContactTypeName = settings.contactActionApps[key]
                    val effectiveTypeName = perContactTypeName ?: settings.globalDefaultAppFor(action)
                    val effectiveApp = contact.apps.firstOrNull {
                        it.type.name == effectiveTypeName && it.supports(action)
                    }
                    val supportedApps = contact.apps.filter { it.supports(action) }

                    ContactActionButton(
                        action = action,
                        icon = icon,
                        defaultLabel = label,
                        linkedApp = effectiveApp,
                        hasPerContactLink = perContactTypeName != null && effectiveApp != null,
                        supportedApps = supportedApps,
                        onExecute = { onRunAction(action, effectiveApp) },
                        onSelectApp = { type -> onLinkApp(action, type) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ContactActionButton(
    action: ConnectedAppAction,
    icon: ImageVector,
    defaultLabel: String,
    linkedApp: ConnectedApp?,
    hasPerContactLink: Boolean,
    supportedApps: List<ConnectedApp>,
    onExecute: () -> Unit,
    onSelectApp: (ConnectedAppType?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }

    val accentColor = when (linkedApp?.type) {
        ConnectedAppType.WHATSAPP -> Color(0xFF25D366)
        ConnectedAppType.TELEGRAM -> Color(0xFF229ED9)
        ConnectedAppType.MEET -> Color(0xFF00897B)
        null -> when (action) {
            ConnectedAppAction.CALL -> MaterialTheme.colorScheme.primary
            ConnectedAppAction.CHAT -> MaterialTheme.colorScheme.secondary
            ConnectedAppAction.VIDEO -> MaterialTheme.colorScheme.tertiary
        }
    }

    val containerColor = if (linkedApp != null) {
        accentColor.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    Box(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(containerColor)
                .combinedClickable(
                    onClick = onExecute,
                    onLongClick = {
                        if (supportedApps.isNotEmpty() || hasPerContactLink) {
                            menuOpen = true
                        }
                    },
                    onLongClickLabel = "Choose connected app for $defaultLabel",
                )
                .padding(horizontal = 8.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = defaultLabel,
                tint = accentColor,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = linkedApp?.type?.label ?: defaultLabel,
                color = if (linkedApp != null) accentColor else MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp,
                fontWeight = if (linkedApp != null) FontWeight.SemiBold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        DropdownMenu(
            expanded = menuOpen,
            onDismissRequest = { menuOpen = false },
        ) {
            supportedApps.forEach { app ->
                val isSelected = hasPerContactLink && linkedApp?.type == app.type
                DropdownMenuItem(
                    text = { Text("${app.type.label} ${action.label.lowercase()}") },
                    trailingIcon = if (isSelected) {
                        { Icon(Icons.Rounded.Check, contentDescription = "Linked", tint = MaterialTheme.colorScheme.primary) }
                    } else {
                        null
                    },
                    onClick = {
                        menuOpen = false
                        onSelectApp(app.type)
                    },
                )
            }
            if (hasPerContactLink) {
                HorizontalDivider()
                DropdownMenuItem(
                    text = { Text("Clear connected app", color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Rounded.Clear,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    onClick = {
                        menuOpen = false
                        onSelectApp(null)
                    },
                )
            }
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

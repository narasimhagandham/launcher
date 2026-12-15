package com.nlauncher.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.unit.dp
import com.nlauncher.app.data.AppEntry
import com.nlauncher.app.data.AppIconAssets
import com.nlauncher.app.data.LauncherSettings
import com.nlauncher.app.data.PackageNotificationInfo
import com.nlauncher.app.data.SearchEngine
import com.nlauncher.app.ui.components.AppIconTile
import com.nlauncher.app.ui.components.GoogleGLogo
import com.nlauncher.app.ui.components.PixelSearchIntents

@Composable
fun UniversalSearchOverlay(
    apps: List<AppEntry>,
    suggestedApps: List<AppEntry>,
    badges: Map<String, PackageNotificationInfo>,
    settings: LauncherSettings,
    launchCounts: Map<String, Int>,
    getAssets: (AppEntry) -> AppIconAssets?,
    onClose: () -> Unit,
    onLaunchApp: (AppEntry) -> Unit,
    onLongPressApp: (AppEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        runCatching { focusRequester.requestFocus() }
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
                    placeholder = { Text("Search apps, math, settings, web...") },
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

                // Web Search Actions
                if (query.isNotBlank()) {
                    item {
                        Text(
                            text = "Search the web",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                        )
                    }
                    val encoded = Uri.encode(query)
                    val webTargets = listOf(
                        "Search Google for \"$query\"" to "https://www.google.com/search?q=$encoded",
                        "Search YouTube for \"$query\"" to "https://www.youtube.com/results?search_query=$encoded",
                        "Search Play Store for \"$query\"" to "https://play.google.com/store/search?q=$encoded&c=apps",
                        "Search Maps for \"$query\"" to "https://www.google.com/maps/search/?api=1&query=$encoded",
                    )
                    items(webTargets) { (label, url) ->
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                    onClose()
                                },
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.Public,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(text = label, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
        }
    }
}

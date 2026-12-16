package com.nlauncher.app.ui.components

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PixelGoogleSearchBar(
    onGoogleLogoClick: () -> Unit,
    onBarClick: () -> Unit,
    onBarLongClick: () -> Unit,
    onAiSearchClick: () -> Unit,
    onVoiceClick: () -> Unit,
    onLensClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgBrush = Brush.horizontalGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
            MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.94f),
        ),
    )
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)

    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(CircleShape)
            .background(bgBrush, CircleShape)
            .border(1.dp, borderColor, CircleShape),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Google "G" button — opens Google Search directly
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onGoogleLogoClick),
            ) {
                GoogleGLogo(modifier = Modifier.size(22.dp))
            }

            // Center search trigger area
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .combinedClickable(
                        onClick = onBarClick,
                        onLongClick = onBarLongClick,
                    )
                    .padding(horizontal = 6.dp),
            ) {
                Text(
                    text = "Search",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                )
            }

            // Distinct non-overlapping AI Search, Voice, and Google Lens action pills
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SearchActionCircle(
                    icon = Icons.Rounded.AutoAwesome,
                    contentDescription = "Google AI Search",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                    iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                    onClick = onAiSearchClick,
                )
                SearchActionCircle(
                    icon = Icons.Rounded.Mic,
                    contentDescription = "Voice search",
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                    iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                    onClick = onVoiceClick,
                )
                SearchActionCircle(
                    icon = Icons.Rounded.CenterFocusStrong,
                    contentDescription = "Google Lens",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
                    iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
                    onClick = onLensClick,
                )
            }
        }
    }
}

@Composable
private fun SearchActionCircle(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(containerColor, CircleShape)
            .clickable(onClick = onClick),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
fun GoogleGLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.20f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)
        val stroke = Stroke(width = strokeWidth, cap = StrokeCap.Butt)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 215f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 145f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 100f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -5f,
            sweepAngle = 52f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = stroke,
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width - inset, size.height * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt,
        )
    }
}

object PixelSearchIntents {
    fun launchGoogleSearchApp(context: Context, query: String? = null) {
        val googlePkg = "com.google.android.googlequicksearchbox"
        if (!query.isNullOrBlank()) {
            val webSearch = Intent(Intent.ACTION_WEB_SEARCH).apply {
                putExtra("query", query)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (tryStart(context, webSearch)) return
            val browserIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("https://www.google.com/search?q=${Uri.encode(query)}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            tryStart(context, browserIntent)
            return
        }

        val googleSearchWidgetTarget = Intent("android.intent.action.ASSIST").apply {
            setPackage(googlePkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStart(context, googleSearchWidgetTarget)) return

        val googleIntent = context.packageManager.getLaunchIntentForPackage(googlePkg)?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (googleIntent != null && tryStart(context, googleIntent)) return
        tryStart(context, Intent(Intent.ACTION_WEB_SEARCH).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun launchGoogleDiscover(context: Context): Boolean {
        val googlePkg = "com.google.android.googlequicksearchbox"
        val candidates = listOfNotNull(
            context.packageManager.getLaunchIntentForPackage(googlePkg),
            Intent(Intent.ACTION_VIEW, Uri.parse("googleapp://feed")),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")).setPackage(googlePkg),
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (tryStart(context, intent)) return true
        }
        return false
    }

    fun launchGoogleAiSearch(context: Context) {
        val geminiIntent = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.bard")?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (geminiIntent != null && tryStart(context, geminiIntent)) return

        // Open Google AI Mode search directly
        val aiUrl = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?udm=50")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStart(context, aiUrl)) return
        launchGoogleSearchApp(context)
    }

    fun launchVoiceSearch(context: Context) {
        val candidates = listOf(
            Intent(RecognizerIntent.ACTION_WEB_SEARCH),
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
            ),
            Intent("android.intent.action.VOICE_COMMAND"),
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (tryStart(context, intent)) return
        }
        Toast.makeText(context, "Voice search app not found", Toast.LENGTH_SHORT).show()
    }

    fun launchGoogleLens(context: Context) {
        val pm = context.packageManager
        val dynamicLensCandidates = buildList {
            for (pkg in listOf("com.google.ar.lens", "com.google.android.googlequicksearchbox")) {
                runCatching {
                    @Suppress("DEPRECATION")
                    val info = pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES)
                    info.activities?.filter {
                        it.exported && it.name.contains("lens", ignoreCase = true)
                    }?.forEach { act ->
                        add(Intent(Intent.ACTION_VIEW).setComponent(ComponentName(pkg, act.name)))
                        add(Intent(Intent.ACTION_MAIN).setComponent(ComponentName(pkg, act.name)))
                    }
                }
            }
        }

        val staticCandidates = listOfNotNull(
            pm.getLaunchIntentForPackage("com.google.ar.lens"),
            Intent(Intent.ACTION_VIEW, Uri.parse("googleapp://lens")),
            Intent(Intent.ACTION_VIEW, Uri.parse("google://lens")),
            Intent("com.google.android.googlequicksearchbox.LENS"),
            Intent(Intent.ACTION_VIEW).setComponent(
                ComponentName(
                    "com.google.android.googlequicksearchbox",
                    "com.google.android.apps.search.lens.LensActivity",
                ),
            ),
            Intent(Intent.ACTION_VIEW).setComponent(
                ComponentName(
                    "com.google.android.googlequicksearchbox",
                    "com.google.android.apps.search.lens.LensExportedActivity",
                ),
            ),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://lens.google.com/")),
        )

        for (intent in (dynamicLensCandidates + staticCandidates)) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (tryStartExported(context, intent)) return
        }
        Toast.makeText(context, "Google Lens is not available on this device", Toast.LENGTH_SHORT).show()
    }

    private fun tryStartExported(context: Context, intent: Intent): Boolean = runCatching {
        val comp = intent.component
        if (comp != null) {
            @Suppress("DEPRECATION")
            val actInfo = context.packageManager.getActivityInfo(comp, 0)
            if (!actInfo.exported) return false
        } else if (intent.resolveActivity(context.packageManager) == null) {
            return false
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    private fun tryStart(context: Context, intent: Intent): Boolean = runCatching {
        if (intent.component == null && intent.resolveActivity(context.packageManager) == null) {
            return false
        }
        context.startActivity(intent)
        true
    }.getOrDefault(false)
}

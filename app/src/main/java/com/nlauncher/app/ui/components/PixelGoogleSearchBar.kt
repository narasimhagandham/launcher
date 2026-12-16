package com.nlauncher.app.ui.components

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
    val dark = isSystemInDarkTheme()
    val barColor = if (dark) Color(0xFF303134) else Color(0xFFF1F3F4)
    val iconTint = if (dark) Color.White else Color(0xFF202124)
    val textColor = if (dark) Color(0xFF9AA0A6) else Color(0xFF5F6368)

    Surface(
        shape = CircleShape,
        color = barColor,
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(54.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            // Google "G" button â€” opens Google Search directly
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
                    color = textColor,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Normal,
                    maxLines = 1,
                )
            }

            // AI Mode, Voice and Google Lens â€” Google-style multicolor glyphs
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                SearchActionButton(contentDescription = "Google AI Mode", onClick = onAiSearchClick) {
                    GoogleAiSparkIcon(modifier = Modifier.size(24.dp), tint = iconTint)
                }
                SearchActionButton(contentDescription = "Voice search", onClick = onVoiceClick) {
                    GoogleMicIcon(modifier = Modifier.size(24.dp), tint = iconTint)
                }
                SearchActionButton(contentDescription = "Google Lens", onClick = onLensClick) {
                    GoogleLensIcon(modifier = Modifier.size(24.dp), tint = iconTint)
                }
            }
        }
    }
}

@Composable
private fun SearchActionButton(
    contentDescription: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .semantics { this.contentDescription = contentDescription }
            .clickable(onClick = onClick),
    ) {
        content()
    }
}

private val GoogleBlue = Color(0xFF4285F4)
private val GoogleRed = Color(0xFFEA4335)
private val GoogleYellow = Color(0xFFFBBC05)
private val GoogleGreen = Color(0xFF34A853)

@Composable
fun GoogleMicIcon(modifier: Modifier = Modifier, tint: Color? = null) {
    val GoogleBlue = tint ?: Color(0xFF4285F4)
    val GoogleRed = tint ?: Color(0xFFEA4335)
    val GoogleYellow = tint ?: Color(0xFFFBBC05)
    val GoogleGreen = tint ?: Color(0xFF34A853)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val capW = w * 0.34f
        val capLeft = (w - capW) / 2f
        val capTop = h * 0.08f
        val capH = h * 0.52f
        val corner = CornerRadius(capW / 2f, capW / 2f)
        drawRoundRect(
            brush = Brush.verticalGradient(
                0f to GoogleBlue,
                0.5f to GoogleRed,
                1f to GoogleYellow,
                startY = capTop,
                endY = capTop + capH,
            ),
            topLeft = Offset(capLeft, capTop),
            size = Size(capW, capH),
            cornerRadius = corner,
        )
        val stroke = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
        drawArc(
            color = GoogleGreen,
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(w * 0.20f, h * 0.30f),
            size = Size(w * 0.60f, h * 0.50f),
            style = stroke,
        )
        drawLine(GoogleGreen, Offset(w / 2f, h * 0.80f), Offset(w / 2f, h * 0.93f), strokeWidth = w * 0.09f, cap = StrokeCap.Round)
    }
}

@Composable
fun GoogleLensIcon(modifier: Modifier = Modifier, tint: Color? = null) {
    val GoogleBlue = tint ?: Color(0xFF4285F4)
    val GoogleRed = tint ?: Color(0xFFEA4335)
    val GoogleYellow = tint ?: Color(0xFFFBBC05)
    val GoogleGreen = tint ?: Color(0xFF34A853)
    Canvas(modifier = modifier) {
        val w = size.width
        val inset = w * 0.08f
        val len = w * 0.26f
        val sw = w * 0.10f
        val stroke = Stroke(width = sw, cap = StrokeCap.Round)
        val r = w * 0.16f
        val arcSize = Size(r * 2, r * 2)
        // Four rounded corner brackets in Google colors
        drawArc(GoogleRed, 180f, 90f, false, Offset(inset, inset), arcSize, style = stroke)
        drawArc(GoogleBlue, 270f, 90f, false, Offset(w - inset - arcSize.width, inset), arcSize, style = stroke)
        drawArc(GoogleGreen, 0f, 90f, false, Offset(w - inset - arcSize.width, w - inset - arcSize.height), arcSize, style = stroke)
        drawArc(GoogleYellow, 90f, 90f, false, Offset(inset, w - inset - arcSize.height), arcSize, style = stroke)
        drawLine(GoogleRed, Offset(inset, inset + r), Offset(inset, inset + len), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(GoogleRed, Offset(inset + r, inset), Offset(inset + len, inset), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(GoogleBlue, Offset(w - inset, inset + r), Offset(w - inset, inset + len), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(GoogleBlue, Offset(w - inset - r, inset), Offset(w - inset - len, inset), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(GoogleGreen, Offset(w - inset, w - inset - r), Offset(w - inset, w - inset - len), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(GoogleGreen, Offset(w - inset - r, w - inset), Offset(w - inset - len, w - inset), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(GoogleYellow, Offset(inset, w - inset - r), Offset(inset, w - inset - len), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(GoogleYellow, Offset(inset + r, w - inset), Offset(inset + len, w - inset), strokeWidth = sw, cap = StrokeCap.Round)
        // Center lens ring
        drawCircle(
            brush = Brush.sweepGradient(listOf(GoogleBlue, GoogleGreen, GoogleYellow, GoogleRed, GoogleBlue)),
            radius = w * 0.17f,
            center = Offset(w / 2f, w / 2f),
            style = Stroke(width = sw),
        )
    }
}

@Composable
fun GoogleAiSparkIcon(modifier: Modifier = Modifier, tint: Color? = null) {
    val GoogleBlue = tint ?: Color(0xFF4285F4)
    val GoogleRed = tint ?: Color(0xFFEA4335)
    val GoogleYellow = tint ?: Color(0xFFFBBC05)
    val GoogleGreen = tint ?: Color(0xFF34A853)
    Canvas(modifier = modifier) {
        val w = size.width
        val c = w / 2f
        // Four-point sparkle
        val big = Path().apply {
            moveTo(c, w * 0.04f)
            quadraticBezierTo(c + w * 0.04f, c - w * 0.04f, w * 0.96f, c)
            quadraticBezierTo(c + w * 0.04f, c + w * 0.04f, c, w * 0.96f)
            quadraticBezierTo(c - w * 0.04f, c + w * 0.04f, w * 0.04f, c)
            quadraticBezierTo(c - w * 0.04f, c - w * 0.04f, c, w * 0.04f)
            close()
        }
        drawPath(
            path = big,
            brush = Brush.linearGradient(
                colors = if (tint != null) listOf(tint, tint) else listOf(GoogleBlue, Color(0xFF9B72CB), GoogleRed),
                start = Offset(0f, 0f),
                end = Offset(w, w),
            ),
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
        val googlePkg = "com.google.android.googlequicksearchbox"
        // Target the Google app explicitly so AI Mode doesn't open in the browser
        val aiInGoogleApp = Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?udm=50")).apply {
            setPackage(googlePkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (tryStart(context, aiInGoogleApp)) return

        val geminiIntent = context.packageManager.getLaunchIntentForPackage("com.google.android.apps.bard")?.apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (geminiIntent != null && tryStart(context, geminiIntent)) return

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

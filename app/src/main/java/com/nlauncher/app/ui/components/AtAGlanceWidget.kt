package com.nlauncher.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nlauncher.app.data.AtAGlanceState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AtAGlanceWidget(
    state: AtAGlanceState,
    onDateClick: () -> Unit,
    onWeatherClick: () -> Unit,
    onAlarmClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shadowStyle = TextStyle(
        shadow = Shadow(
            color = Color.Black.copy(alpha = 0.55f),
            offset = Offset(0f, 1.5f),
            blurRadius = 6f,
        ),
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        // Main Pixel At a Glance headline: Date + Weather
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onDateClick)
                .padding(vertical = 4.dp, horizontal = 4.dp),
        ) {
            Text(
                text = state.dateLine,
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                style = shadowStyle,
            )

            if (state.weatherTempText != null) {
                Spacer(modifier = Modifier.width(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onWeatherClick)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Icon(
                        imageVector = weatherIconForCode(state.weatherCode),
                        contentDescription = state.weatherCondition,
                        tint = Color(0xFFFFD54F),
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = state.weatherTempText,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Normal,
                        style = shadowStyle,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Contextual Pixel chips (Next event, Next alarm, Charging, Bluetooth audio)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!state.nextEventTitle.isNullOrBlank()) {
                GlanceChip(
                    icon = Icons.Rounded.CalendarToday,
                    text = listOfNotNull(state.nextEventTitle, state.nextEventTime).joinToString(" · "),
                    onClick = onDateClick,
                )
            }
            if (!state.nextAlarmTime.isNullOrBlank()) {
                GlanceChip(
                    icon = Icons.Rounded.Alarm,
                    text = state.nextAlarmTime,
                    onClick = onAlarmClick,
                )
            }
            if (state.isCharging && state.batteryPercent >= 0) {
                GlanceChip(
                    icon = Icons.Rounded.BatteryChargingFull,
                    text = "Charging · ${state.batteryPercent}%",
                    onClick = {},
                )
            }
            if (!state.bluetoothDeviceName.isNullOrBlank()) {
                GlanceChip(
                    icon = Icons.Rounded.BluetoothAudio,
                    text = state.bluetoothDeviceName,
                    onClick = {},
                )
            }
        }
    }
}

@Composable
private fun GlanceChip(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f), CircleShape)
            .border(1.dp, Color.White.copy(alpha = 0.16f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

fun weatherIconForCode(code: Int): ImageVector = when (code) {
    0 -> Icons.Rounded.WbSunny
    1, 2, 3, 45, 48 -> Icons.Rounded.Cloud
    51, 53, 55, 61, 63, 65, 80, 81, 82 -> Icons.Rounded.WaterDrop
    95, 96, 99 -> Icons.Rounded.Thunderstorm
    else -> Icons.Rounded.NightsStay
}

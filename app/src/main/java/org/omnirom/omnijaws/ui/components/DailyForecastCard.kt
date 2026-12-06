/*
 * Copyright 2025-2026 AxionOS Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.omnirom.omnijaws.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.android.internal.util.android.OmniJawsClient
import org.omnirom.omnijaws.R
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun DailyForecastCard(
    forecasts: List<OmniJawsClient.DayForecast>,
    currentTemp: String?,
    iconPack: String,
    iconTheme: Int,
    getConditionIcon: (Int) -> Drawable?,
) {
    var expanded by remember { mutableStateOf(false) }
    val initialCount = 3.coerceAtMost(forecasts.size)

    val allLows = forecasts.mapNotNull { it.low?.toFloatOrNull() }
    val allHighs = forecasts.mapNotNull { it.high?.toFloatOrNull() }
    val globalMin = allLows.minOrNull() ?: 0f
    val globalMax = allHighs.maxOrNull() ?: 100f
    val currentTempFloat = currentTemp?.toFloatOrNull()

    WeatherGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = Color.White.copy(alpha = 0.72f),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.weather_daily_forecast_title, forecasts.size),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            forecasts.take(initialCount).forEachIndexed { index, forecast ->
                DailyForecastRow(
                    forecast = forecast,
                    index = index,
                    globalMin = globalMin,
                    globalMax = globalMax,
                    currentTemp = if (index == 0) currentTempFloat else null,
                    iconPack = iconPack,
                    iconTheme = iconTheme,
                    getConditionIcon = getConditionIcon,
                )
                if (index < initialCount - 1 || (expanded && forecasts.size > initialCount)) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        color = Color.White.copy(alpha = 0.08f),
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                Column {
                    val remaining = forecasts.drop(initialCount)
                    remaining.forEachIndexed { offset, forecast ->
                        DailyForecastRow(
                            forecast = forecast,
                            index = initialCount + offset,
                            globalMin = globalMin,
                            globalMax = globalMax,
                            currentTemp = null,
                            iconPack = iconPack,
                            iconTheme = iconTheme,
                            getConditionIcon = getConditionIcon,
                        )
                        if (offset < remaining.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                color = Color.White.copy(alpha = 0.08f),
                            )
                        }
                    }
                }
            }

            if (forecasts.size > initialCount) {
                Spacer(modifier = Modifier.height(8.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.White.copy(alpha = 0.14f))
                        .clickable { expanded = !expanded }
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (expanded) {
                            stringResource(R.string.weather_daily_show_less)
                        } else {
                            stringResource(R.string.weather_daily_show_more, forecasts.size)
                        },
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyForecastRow(
    forecast: OmniJawsClient.DayForecast,
    index: Int,
    globalMin: Float,
    globalMax: Float,
    currentTemp: Float?,
    iconPack: String,
    iconTheme: Int,
    getConditionIcon: (Int) -> Drawable?,
) {
    val icon = remember(forecast.conditionCode, iconPack, iconTheme) {
        getConditionIcon(forecast.conditionCode)
    }
    val todayLabel = stringResource(R.string.weather_today)
    val tomorrowLabel = stringResource(R.string.weather_tomorrow)
    val dayName = remember(forecast.date, index, todayLabel, tomorrowLabel) {
        when (index) {
            0 -> todayLabel
            1 -> tomorrowLabel
            else -> formatDayName(forecast.date)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = dayName,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (index == 0) FontWeight.SemiBold else FontWeight.Normal,
            color = Color.White,
            modifier = Modifier.width(88.dp),
        )

        if (icon != null) {
            Image(
                painter = DrawablePainter(icon),
                contentDescription = forecast.condition,
                modifier = Modifier.size(24.dp),
            )
        } else {
            Spacer(modifier = Modifier.size(24.dp))
        }

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = "${forecast.low}°",
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.72f),
            textAlign = TextAlign.End,
            modifier = Modifier.width(34.dp),
        )

        ThermalRangeBar(
            low = forecast.low?.toFloatOrNull() ?: 0f,
            high = forecast.high?.toFloatOrNull() ?: 0f,
            globalMin = globalMin,
            globalMax = globalMax,
            currentTemp = currentTemp,
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
                .padding(horizontal = 10.dp),
        )

        Text(
            text = "${forecast.high}°",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            textAlign = TextAlign.End,
            modifier = Modifier.width(34.dp),
        )
    }
}

@Composable
private fun ThermalRangeBar(
    low: Float,
    high: Float,
    globalMin: Float,
    globalMax: Float,
    currentTemp: Float?,
    modifier: Modifier = Modifier,
) {
    val range = (globalMax - globalMin).coerceAtLeast(1f)
    val startFraction = ((low - globalMin) / range).coerceIn(0f, 1f)
    val endFraction = ((high - globalMin) / range).coerceIn(0f, 1f)

    Canvas(modifier = modifier) {
        val corner = CornerRadius(size.height / 2f, size.height / 2f)

        drawRoundRect(
            color = Color.White.copy(alpha = 0.16f),
            topLeft = Offset.Zero,
            size = size,
            cornerRadius = corner,
        )

        val minBarWidth = size.height.coerceAtMost(size.width)
        val barStart = (size.width * startFraction).coerceIn(0f, (size.width - minBarWidth).coerceAtLeast(0f))
        val barEnd = (size.width * endFraction).coerceIn(barStart + minBarWidth, size.width)

        clipRect(left = barStart, top = 0f, right = barEnd, bottom = size.height) {
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF4FC3F7),
                        Color(0xFF81C784),
                        Color(0xFFFFD54F),
                        Color(0xFFFF7043),
                    )
                ),
                topLeft = Offset.Zero,
                size = size,
                cornerRadius = corner,
            )
        }

        if (currentTemp != null) {
            val currentFraction = ((currentTemp - globalMin) / range).coerceIn(0f, 1f)
            val cx = (size.width * currentFraction).coerceIn(size.height / 2f, size.width - size.height / 2f)
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = size.height * 0.9f,
                center = Offset(cx, size.height / 2f),
                style = Stroke(width = 1.5.dp.toPx()),
            )
            drawCircle(
                color = Color.White,
                radius = size.height * 0.52f,
                center = Offset(cx, size.height / 2f),
            )
        }
    }
}

private fun formatDayName(dateStr: String?): String {
    if (dateStr == null) return ""
    return try {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val date = sdf.parse(dateStr) ?: return dateStr
        SimpleDateFormat("EEE", Locale.getDefault()).format(date)
    } catch (e: Exception) {
        dateStr
    }
}

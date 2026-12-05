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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.android.internal.util.android.OmniJawsClient
import org.omnirom.omnijaws.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HourlyForecastCard(
    hourlyForecasts: List<OmniJawsClient.HourlyForecast>,
    tempUnits: String,
    iconPack: String,
    iconTheme: Int,
    getConditionIcon: (Int) -> Drawable?,
) {
    val items = hourlyForecasts.take(24)

    WeatherGlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(top = 16.dp, bottom = 14.dp)) {
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = Color.White.copy(alpha = 0.72f),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.weather_hourly_forecast),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (items.size > 1) {
                SmoothTemperatureCurve(
                    temps = items.map { it.temperature },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .padding(horizontal = 24.dp),
                )
                Spacer(modifier = Modifier.height(4.dp))
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(items) { index, hourly ->
                    HourlyItem(
                        hourly = hourly,
                        isNow = index == 0,
                        iconPack = iconPack,
                        iconTheme = iconTheme,
                        getConditionIcon = getConditionIcon,
                    )
                }
            }
        }
    }
}

@Composable
private fun HourlyItem(
    hourly: OmniJawsClient.HourlyForecast,
    isNow: Boolean,
    iconPack: String,
    iconTheme: Int,
    getConditionIcon: (Int) -> Drawable?,
) {
    val timeFormat = remember { SimpleDateFormat("HH:00", Locale.getDefault()) }
    val nowLabel = stringResource(R.string.weather_now)
    val timeText = remember(hourly.timestamp, isNow, nowLabel) {
        when {
            isNow -> nowLabel
            hourly.timestamp <= 0 -> "--"
            else -> timeFormat.format(Date(hourly.timestamp))
        }
    }
    val icon = remember(hourly.conditionCode, iconPack, iconTheme) {
        getConditionIcon(hourly.conditionCode)
    }
    val tempText = remember(hourly.temperature) { "${hourly.temperature.toInt()}°" }

    Column(
        modifier = Modifier
            .width(62.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (isNow) Color.White.copy(alpha = 0.18f) else Color.Transparent)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = tempText,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (isNow) FontWeight.Bold else FontWeight.SemiBold,
            color = Color.White,
        )
        Spacer(modifier = Modifier.height(8.dp))
        if (icon != null) {
            Image(
                painter = DrawablePainter(icon),
                contentDescription = hourly.condition,
                modifier = Modifier.size(28.dp),
            )
        } else {
            Spacer(modifier = Modifier.size(28.dp))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = timeText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (isNow) FontWeight.Bold else FontWeight.Medium,
            color = if (isNow) Color.White else Color.White.copy(alpha = 0.72f),
        )
    }
}

@Composable
private fun SmoothTemperatureCurve(
    temps: List<Float>,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        if (temps.size < 2) return@Canvas

        val minTemp = temps.min()
        val maxTemp = temps.max()
        val range = (maxTemp - minTemp).coerceAtLeast(1f)
        val stepX = size.width / (temps.size - 1)
        val topPad = 8.dp.toPx()
        val bottomPad = 6.dp.toPx()
        val usableH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

        val points = temps.mapIndexed { index, temp ->
            val x = index * stepX
            val y = topPad + (1f - (temp - minTemp) / range) * usableH
            Offset(x, y)
        }

        val strokePath = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 0 until points.size - 1) {
                val p0 = points[i]
                val p1 = points[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(strokePath)
            lineTo(points.last().x, size.height)
            lineTo(points.first().x, size.height)
            close()
        }

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0x30A5D6A7),
                    Color.Transparent,
                )
            ),
        )

        drawPath(
            path = strokePath,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFA5D6A7),
                    Color(0xFFE6EE9C),
                    Color(0xFFFFD54F),
                )
            ),
            style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        drawCircle(
            color = Color(0x55FFFFFF),
            radius = 5.5.dp.toPx(),
            center = points.first(),
        )
        drawCircle(
            color = Color.White,
            radius = 3.2.dp.toPx(),
            center = points.first(),
        )
    }
}

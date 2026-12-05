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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.internal.util.android.OmniJawsClient
import org.omnirom.omnijaws.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DetailCardsGrid(weather: OmniJawsClient.WeatherInfo) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        maxItemsInEachRow = 2,
    ) {
        val cardModifier = Modifier.weight(1f)

        if (!weather.uvi.isNaN()) {
            UvIndexCard(uvi = weather.uvi, modifier = cardModifier)
        }

        HumidityCard(humidity = weather.humidity ?: "", modifier = cardModifier)

        if (!weather.feelsLike.isNaN()) {
            FeelsLikeCard(
                feelsLike = weather.feelsLike,
                tempUnits = weather.tempUnits ?: "",
                modifier = cardModifier,
            )
        }

        WindCard(
            speed = weather.windSpeed ?: "",
            direction = weather.pinWheel ?: "",
            windUnits = weather.windUnits ?: "",
            windDeg = weather.windDirection?.replace("°", "")?.toIntOrNull() ?: 0,
            modifier = cardModifier,
        )

        if (weather.sunrise > 0 && weather.sunset > 0) {
            SunriseSunsetCard(
                sunrise = weather.sunrise,
                sunset = weather.sunset,
                modifier = cardModifier,
            )
        }

        if (!weather.pressure.isNaN()) {
            PressureCard(pressure = weather.pressure, modifier = cardModifier)
        }

        if (!weather.visibility.isNaN()) {
            VisibilityCard(visibility = weather.visibility, modifier = cardModifier)
        }

        if (!weather.dewPoint.isNaN()) {
            DewPointCard(
                dewPoint = weather.dewPoint,
                tempUnits = weather.tempUnits ?: "",
                modifier = cardModifier,
            )
        }
    }
}

@Composable
private fun BentoDetailCard(
    title: String,
    primaryValue: String,
    modifier: Modifier = Modifier,
    gauge: @Composable () -> Unit = {},
) {
    WeatherGlassCard(modifier = modifier.heightIn(min = 166.dp)) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 166.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.72f),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = primaryValue,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White,
                )
            }
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.BottomEnd,
            ) {
                gauge()
            }
        }
    }
}

@Composable
private fun CircularArcGauge(
    progress: Float,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    showDot: Boolean = true,
    centerContent: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.size(72.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeW = 6.dp.toPx()
            val pad = strokeW / 2f + 2.dp.toPx()
            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
            val topLeft = Offset(pad, pad)
            val startAngle = 135f
            val sweepTotal = 270f

            drawArc(
                color = Color.White.copy(alpha = 0.16f),
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )

            val clamped = progress.coerceIn(0.02f, 1f)
            val sweep = sweepTotal * clamped
            val brush = if (colors.size >= 2) {
                Brush.sweepGradient(
                    colors = colors,
                    center = Offset(size.width / 2f, size.height / 2f),
                )
            } else {
                Brush.linearGradient(listOf(colors.first(), colors.first()))
            }

            drawArc(
                brush = brush,
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
            )

            if (showDot) {
                val angleRad = ((startAngle + sweep) * PI / 180.0).toFloat()
                val r = arcSize.width / 2f
                val cx = size.width / 2f + cos(angleRad) * r
                val cy = size.height / 2f + sin(angleRad) * r
                drawCircle(
                    color = Color.White,
                    radius = 4.dp.toPx(),
                    center = Offset(cx, cy),
                )
            }
        }
        centerContent()
    }
}

@Composable
private fun UvIndexCard(uvi: Float, modifier: Modifier) {
    val levelText = when {
        uvi < 3f -> stringResource(R.string.weather_uv_low)
        uvi < 6f -> stringResource(R.string.weather_uv_moderate)
        uvi < 8f -> stringResource(R.string.weather_uv_high)
        uvi < 11f -> stringResource(R.string.weather_uv_very_high)
        else -> stringResource(R.string.weather_uv_extreme)
    }
    val fraction = (uvi / 11f).coerceIn(0f, 1f)

    BentoDetailCard(
        title = stringResource(R.string.weather_uv_title),
        primaryValue = levelText,
        modifier = modifier,
    ) {
        CircularArcGauge(
            progress = fraction.coerceAtLeast(0.08f),
            colors = listOf(
                Color(0xFF4CAF50),
                Color(0xFFFFEB3B),
                Color(0xFFFF9800),
                Color(0xFFF44336),
                Color(0xFF9C27B0),
            ),
        ) {
            Text(
                text = "${uvi.toInt()}",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Medium,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun HumidityCard(humidity: String, modifier: Modifier) {
    val pct = humidity.replace("%", "").trim().toFloatOrNull()?.coerceIn(0f, 100f) ?: 0f

    BentoDetailCard(
        title = stringResource(R.string.weather_humidity_title),
        primaryValue = humidity,
        modifier = modifier,
    ) {
        CircularArcGauge(
            progress = pct / 100f,
            colors = listOf(Color(0xFF29B6F6), Color(0xFF0288D1)),
            showDot = false,
        ) {
            Icon(
                imageVector = Icons.Outlined.WaterDrop,
                contentDescription = null,
                modifier = Modifier.size(22.dp),
                tint = Color(0xFF29B6F6),
            )
        }
    }
}

@Composable
private fun FeelsLikeCard(feelsLike: Float, tempUnits: String, modifier: Modifier) {
    val fraction = ((feelsLike + 10f) / 50f).coerceIn(0.05f, 1f)

    BentoDetailCard(
        title = stringResource(R.string.weather_feels_like_title),
        primaryValue = "${feelsLike.toInt()}°",
        modifier = modifier,
    ) {
        CircularArcGauge(
            progress = fraction,
            colors = listOf(
                Color(0xFF29B6F6),
                Color(0xFF66BB6A),
                Color(0xFFFFA726),
            ),
            showDot = false,
        ) {
            Canvas(modifier = Modifier.size(26.dp)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val angleRad = ((135f + 270f * fraction) * PI / 180.0).toFloat()
                val tip = Offset(
                    c.x + cos(angleRad) * (size.minDimension * 0.42f),
                    c.y + sin(angleRad) * (size.minDimension * 0.42f),
                )
                drawLine(
                    color = Color.White,
                    start = c,
                    end = tip,
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(color = Color.White, radius = 4.dp.toPx(), center = c)
            }
        }
    }
}

@Composable
private fun WindCard(
    speed: String,
    direction: String,
    windUnits: String,
    windDeg: Int,
    modifier: Modifier,
) {
    val title = if (direction.isNotEmpty()) direction else stringResource(R.string.weather_wind_title)

    BentoDetailCard(
        title = title,
        primaryValue = speed,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier.size(76.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Offset(size.width / 2f, size.height / 2f)
                val r = size.minDimension / 2f - 4.dp.toPx()
                for (i in 0 until 36) {
                    val a = (i * 10.0 * PI / 180.0).toFloat()
                    val inner = if (i % 9 == 0) r - 7.dp.toPx() else r - 4.dp.toPx()
                    drawLine(
                        color = Color.White.copy(alpha = if (i % 9 == 0) 0.55f else 0.25f),
                        start = Offset(c.x + cos(a) * inner, c.y + sin(a) * inner),
                        end = Offset(c.x + cos(a) * r, c.y + sin(a) * r),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                val rad = ((windDeg - 90.0) * PI / 180.0).toFloat()
                val tip = Offset(c.x + cos(rad) * (r - 2.dp.toPx()), c.y + sin(rad) * (r - 2.dp.toPx()))
                val tail = Offset(c.x - cos(rad) * (r - 6.dp.toPx()), c.y - sin(rad) * (r - 6.dp.toPx()))
                drawLine(
                    color = Color(0xFF4FC3F7),
                    start = tail,
                    end = tip,
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = tip)
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2196F3)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = windUnits.ifEmpty { "km/h" },
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun PressureCard(pressure: Float, modifier: Modifier) {
    val fraction = ((pressure - 970f) / 80f).coerceIn(0f, 1f)

    BentoDetailCard(
        title = stringResource(R.string.weather_pressure_title),
        primaryValue = "${pressure.toInt()}",
        modifier = modifier,
    ) {
        CircularArcGauge(
            progress = fraction,
            colors = listOf(Color(0xFF29B6F6), Color(0xFF0288D1)),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Outlined.ArrowUpward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = Color.White,
                )
                Text(
                    text = "hPa",
                    fontSize = 10.sp,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@Composable
private fun VisibilityCard(visibility: Float, modifier: Modifier) {
    val km = visibility / 1000f
    val desc = when {
        km >= 10f -> stringResource(R.string.weather_visibility_clear)
        km >= 5f -> stringResource(R.string.weather_visibility_good)
        else -> stringResource(R.string.weather_visibility_reduced)
    }
    BentoDetailCard(
        title = stringResource(R.string.weather_visibility_title),
        primaryValue = String.format(Locale.getDefault(), "%.1f km", km),
        modifier = modifier,
    ) {
        Text(
            text = desc,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.72f),
        )
    }
}

@Composable
private fun SunriseSunsetCard(sunrise: Long, sunset: Long, modifier: Modifier) {
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val sunriseStr = remember(sunrise) { timeFormat.format(Date(sunrise)) }
    val sunsetStr = remember(sunset) { timeFormat.format(Date(sunset)) }
    val now = System.currentTimeMillis()
    val isBeforeSunrise = now < sunrise
    val headerTitle = if (isBeforeSunrise) {
        stringResource(R.string.weather_sunrise_title)
    } else {
        stringResource(R.string.weather_sunset_title)
    }
    val headerTime = if (isBeforeSunrise) sunriseStr else sunsetStr
    val sunProgress = ((now - sunrise).toFloat() / (sunset - sunrise).coerceAtLeast(1L)).coerceIn(0f, 1f)

    BentoDetailCard(
        title = headerTitle,
        primaryValue = headerTime,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.End,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                val w = size.width
                val h = size.height
                val horizonY = h - 6.dp.toPx()

                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(0f, horizonY),
                    end = Offset(w, horizonY),
                    strokeWidth = 1.dp.toPx(),
                )

                val arcPath = Path().apply {
                    moveTo(6.dp.toPx(), horizonY)
                    quadraticTo(w / 2f, -h * 0.45f, w - 6.dp.toPx(), horizonY)
                }
                drawPath(
                    path = arcPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color(0xFFFFB74D), Color(0xFFFFEE58), Color(0xFFFF8A65))
                    ),
                    style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round),
                )

                val t = sunProgress
                val p0x = 6.dp.toPx()
                val p1x = w / 2f
                val p2x = w - 6.dp.toPx()
                val p0y = horizonY
                val p1y = -h * 0.45f
                val p2y = horizonY
                val omt = 1f - t
                val sx = omt * omt * p0x + 2 * omt * t * p1x + t * t * p2x
                val sy = omt * omt * p0y + 2 * omt * t * p1y + t * t * p2y

                drawCircle(color = Color(0x55FFEE58), radius = 7.dp.toPx(), center = Offset(sx, sy))
                drawCircle(color = Color(0xFFFFEE58), radius = 4.dp.toPx(), center = Offset(sx, sy))
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = sunriseStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
                Text(
                    text = sunsetStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
            }
        }
    }
}

@Composable
private fun DewPointCard(dewPoint: Float, tempUnits: String, modifier: Modifier) {
    BentoDetailCard(
        title = stringResource(R.string.weather_dew_point_title),
        primaryValue = "${dewPoint.toInt()}${tempUnits}",
        modifier = modifier,
    ) {
        Text(
            text = stringResource(R.string.weather_dew_point_desc),
            style = MaterialTheme.typography.bodySmall,
            color = Color.White.copy(alpha = 0.72f),
        )
    }
}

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

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class SkyMood {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY_DAY,
    CLOUDY,
    RAIN,
    THUNDER,
    SNOW,
    FOG,
}

/**
 * Resolves the sky mood from OmniJaws Yahoo-style condition codes (0..47)
 * with condition text fallback and day/night awareness.
 */
fun resolveSkyMood(
    conditionCode: Int,
    conditionText: String?,
    sunrise: Long,
    sunset: Long,
): SkyMood {
    val now = System.currentTimeMillis()
    val isNight =
        if (sunrise > 0 && sunset > 0) {
            now < sunrise || now > sunset
        } else {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            hour < 6 || hour >= 19
        }

    // Yahoo / OmniJaws standard condition codes (0..47)
    when (conditionCode) {
        0, 1, 2, 3, 4, 37, 38, 39, 45, 47 -> return SkyMood.THUNDER
        5, 6, 8, 9, 10, 11, 12, 35, 40 -> return SkyMood.RAIN
        7, 13, 14, 15, 16, 17, 18, 25, 41, 42, 43, 46 -> return SkyMood.SNOW
        19, 20, 21, 22 -> return SkyMood.FOG
        23, 24, 26, 27, 29, 30 -> return SkyMood.CLOUDY
        28, 33, 34, 44 -> return if (isNight) SkyMood.CLEAR_NIGHT else SkyMood.PARTLY_CLOUDY_DAY
        31 -> return SkyMood.CLEAR_NIGHT
        32, 36 -> return if (isNight) SkyMood.CLEAR_NIGHT else SkyMood.CLEAR_DAY
    }

    val text = conditionText?.lowercase(Locale.US).orEmpty()
    return when {
        "thunder" in text || "storm" in text -> SkyMood.THUNDER
        "rain" in text || "drizzle" in text || "shower" in text -> SkyMood.RAIN
        "snow" in text || "sleet" in text || "hail" in text -> SkyMood.SNOW
        "fog" in text || "mist" in text || "haze" in text -> SkyMood.FOG
        "overcast" in text || "cloudy" in text -> SkyMood.CLOUDY
        "cloud" in text -> if (isNight) SkyMood.CLEAR_NIGHT else SkyMood.PARTLY_CLOUDY_DAY
        else -> if (isNight) SkyMood.CLEAR_NIGHT else SkyMood.CLEAR_DAY
    }
}

private data class SkyPalette(
    val top: Color,
    val mid: Color,
    val bottom: Color,
    val accentGlow: Color,
)

private fun paletteFor(mood: SkyMood): SkyPalette =
    when (mood) {
        SkyMood.CLEAR_DAY ->
            SkyPalette(
                top = Color(0xFF145BC7),
                mid = Color(0xFF2B82E6),
                bottom = Color(0xFF63B4F5),
                accentGlow = Color(0x66FFE082),
            )
        SkyMood.CLEAR_NIGHT ->
            SkyPalette(
                top = Color(0xFF060B1A),
                mid = Color(0xFF101B38),
                bottom = Color(0xFF1B2E59),
                accentGlow = Color(0x4090CAF9),
            )
        SkyMood.PARTLY_CLOUDY_DAY ->
            SkyPalette(
                top = Color(0xFF265FA3),
                mid = Color(0xFF4A86C4),
                bottom = Color(0xFF7EB0DC),
                accentGlow = Color(0x45FFF59D),
            )
        SkyMood.CLOUDY ->
            SkyPalette(
                top = Color(0xFF33485E),
                mid = Color(0xFF4F6780),
                bottom = Color(0xFF6E879E),
                accentGlow = Color(0x28CFD8DC),
            )
        SkyMood.RAIN ->
            SkyPalette(
                top = Color(0xFF121F30),
                mid = Color(0xFF1E344D),
                bottom = Color(0xFF2E4B69),
                accentGlow = Color(0x2A78909C),
            )
        SkyMood.THUNDER ->
            SkyPalette(
                top = Color(0xFF0E1324),
                mid = Color(0xFF1B233D),
                bottom = Color(0xFF2C3554),
                accentGlow = Color(0x389575CD),
            )
        SkyMood.SNOW ->
            SkyPalette(
                top = Color(0xFF3A5773),
                mid = Color(0xFF5B7C9C),
                bottom = Color(0xFF82A1BD),
                accentGlow = Color(0x44FFFFFF),
            )
        SkyMood.FOG ->
            SkyPalette(
                top = Color(0xFF4A5E6E),
                mid = Color(0xFF697D8E),
                bottom = Color(0xFF8B9EAD),
                accentGlow = Color(0x35ECEFF1),
            )
    }

@Composable
fun WeatherAtmosphereBackground(
    conditionCode: Int,
    conditionText: String? = null,
    sunrise: Long,
    sunset: Long,
    modifier: Modifier = Modifier,
) {
    val mood = remember(conditionCode, conditionText, sunrise, sunset) {
        resolveSkyMood(conditionCode, conditionText, sunrise, sunset)
    }
    val target = paletteFor(mood)

    val topColor by animateColorAsState(target.top, tween(900), label = "skyTop")
    val midColor by animateColorAsState(target.mid, tween(900), label = "skyMid")
    val bottomColor by animateColorAsState(target.bottom, tween(900), label = "skyBottom")
    val glowColor by animateColorAsState(target.accentGlow, tween(900), label = "skyGlow")

    val infiniteTransition = rememberInfiniteTransition(label = "skyMotion")
    val drift by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "skyDrift",
    )
    val rainPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "rainPhase",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(topColor, midColor, bottomColor)
                )
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            val orbOffsetX = w * (0.76f + 0.05f * cos(drift * 2f * PI).toFloat())
            val orbOffsetY = h * (0.14f + 0.03f * sin(drift * 2f * PI).toFloat())
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, Color.Transparent),
                    center = Offset(orbOffsetX, orbOffsetY),
                    radius = w * 0.72f,
                ),
                radius = w * 0.72f,
                center = Offset(orbOffsetX, orbOffsetY),
            )

            // Volumetric drifting cloud banks for cloudy/rainy/thunder/partly cloudy skies
            if (mood == SkyMood.CLOUDY || mood == SkyMood.PARTLY_CLOUDY_DAY ||
                mood == SkyMood.RAIN || mood == SkyMood.THUNDER
            ) {
                val cloudAlpha = if (mood == SkyMood.RAIN || mood == SkyMood.THUNDER) 0.10f else 0.16f
                val shift = sin(drift * 2f * PI).toFloat() * w * 0.08f
                val cloudCenters = listOf(
                    Offset(w * 0.2f + shift, h * 0.08f) to w * 0.55f,
                    Offset(w * 0.65f - shift, h * 0.14f) to w * 0.60f,
                    Offset(w * 0.92f + shift * 0.6f, h * 0.06f) to w * 0.48f,
                )
                cloudCenters.forEach { (center, radius) ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = cloudAlpha), Color.Transparent),
                            center = center,
                            radius = radius,
                        ),
                        radius = radius,
                        center = center,
                    )
                }
            }

            when (mood) {
                SkyMood.CLEAR_NIGHT -> {
                    for (i in 0 until 32) {
                        val sx = ((i * 73 + 19) % 100) / 100f * w
                        val sy = ((i * 41 + 7) % 45) / 100f * h
                        val twinkle = 0.25f + 0.55f * ((sin((drift * 2 * PI + i).toDouble()) + 1.0) / 2.0).toFloat()
                        drawCircle(
                            color = Color.White.copy(alpha = twinkle),
                            radius = if (i % 4 == 0) 2.2.dp.toPx() else 1.2.dp.toPx(),
                            center = Offset(sx, sy),
                        )
                    }
                }
                SkyMood.RAIN, SkyMood.THUNDER -> {
                    val count = if (mood == SkyMood.THUNDER) 42 else 34
                    for (i in 0 until count) {
                        val baseX = ((i * 53 + 11) % 100) / 100f * w
                        val speedMult = if (i % 3 == 0) 1.35f else 1f
                        val progress = (rainPhase * speedMult + (i * 0.13f)) % 1f
                        val startY = progress * (h * 0.78f) - 60f
                        val len = 34.dp.toPx() + (i % 4) * 14.dp.toPx()
                        val alpha = if (i % 3 == 0) 0.24f else 0.14f
                        drawLine(
                            color = Color.White.copy(alpha = alpha),
                            start = Offset(baseX, startY),
                            end = Offset(baseX - len * 0.20f, startY + len),
                            strokeWidth = if (i % 3 == 0) 1.5.dp.toPx() else 1.0.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                    if (mood == SkyMood.THUNDER) {
                        val flash = if ((rainPhase * 3f) % 1f < 0.08f) 0.10f else 0f
                        if (flash > 0f) {
                            drawRect(color = Color.White.copy(alpha = flash))
                        }
                    }
                }
                SkyMood.SNOW -> {
                    for (i in 0 until 26) {
                        val baseX = ((i * 67 + 13) % 100) / 100f * w
                        val progress = (drift * 2f + (i * 0.17f)) % 1f
                        val sy = progress * (h * 0.7f)
                        val sway = sin((progress * 4 * PI + i).toDouble()).toFloat() * 14.dp.toPx()
                        drawCircle(
                            color = Color.White.copy(alpha = 0.42f),
                            radius = (2 + (i % 3)).dp.toPx(),
                            center = Offset(baseX + sway, sy),
                        )
                    }
                }
                SkyMood.FOG -> {
                    for (i in 0 until 4) {
                        val y = h * (0.12f + i * 0.14f)
                        val shift = sin((drift * 2 * PI + i).toDouble()).toFloat() * w * 0.1f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.White.copy(alpha = 0.14f), Color.Transparent),
                                center = Offset(w * 0.5f + shift, y),
                                radius = w * 0.8f,
                            ),
                            radius = w * 0.8f,
                            center = Offset(w * 0.5f + shift, y),
                        )
                    }
                }
                else -> Unit
            }
        }
    }
}

@Composable
fun WeatherGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    alpha: Float = 0.14f,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color.White.copy(alpha = alpha))
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.28f),
                        Color.White.copy(alpha = 0.08f),
                    )
                ),
                shape = shape,
            ),
        content = content,
    )
}

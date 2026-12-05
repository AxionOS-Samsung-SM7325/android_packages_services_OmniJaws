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
package org.omnirom.omnijaws.ui

import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.internal.util.android.OmniJawsClient
import kotlinx.coroutines.launch
import org.omnirom.omnijaws.R
import org.omnirom.omnijaws.ui.components.DailyForecastCard
import org.omnirom.omnijaws.ui.components.DetailCardsGrid
import org.omnirom.omnijaws.ui.components.HourlyForecastCard
import org.omnirom.omnijaws.ui.components.WeatherAtmosphereBackground

@Composable
fun WeatherDashboardScreen(
    uiState: WeatherUiState,
    onRefresh: () -> Unit,
    onSettingsClick: () -> Unit,
    onLocationClick: () -> Unit,
    onRemoveLocation: (String) -> Unit = {},
    iconPack: String,
    iconTheme: Int,
    getConditionIcon: (Int) -> Drawable?,
) {
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val pages = remember(uiState.pages, uiState.weatherInfo) {
        if (uiState.pages.isNotEmpty()) {
            uiState.pages
        } else {
            val info = uiState.weatherInfo
            if (info != null) {
                listOf(WeatherPage(id = "primary", title = info.city ?: "", weatherInfo = info, isPrimary = true))
            } else {
                emptyList()
            }
        }
    }
    val pagerState = rememberPagerState(pageCount = { maxOf(pages.size, 1) })
    val activePage = pages.getOrNull(pagerState.currentPage)
    val weather = activePage?.weatherInfo ?: uiState.weatherInfo
    var showStickyCity by remember { mutableStateOf(false) }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            DrawerContent(
                pages = pages,
                currentPageIndex = pagerState.currentPage,
                onSelectPage = { index ->
                    scope.launch {
                        drawerState.close()
                        pagerState.animateScrollToPage(index)
                    }
                },
                onRemoveLocation = onRemoveLocation,
                onSettingsClick = {
                    scope.launch { drawerState.close() }
                    onSettingsClick()
                },
                onLocationClick = {
                    scope.launch { drawerState.close() }
                    onLocationClick()
                },
            )
        },
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            WeatherAtmosphereBackground(
                conditionCode = weather?.conditionCode ?: 800,
                conditionText = weather?.condition,
                sunrise = weather?.sunrise ?: 0L,
                sunset = weather?.sunset ?: 0L,
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                TopBar(
                    city = weather?.city ?: activePage?.title ?: stringResource(R.string.activity_title),
                    showStickyCity = showStickyCity && weather != null,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    onLocationClick = onLocationClick,
                    onRefreshClick = onRefresh,
                    onSettingsClick = onSettingsClick,
                )

                when {
                    uiState.isLoading && pages.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = Color.White)
                        }
                    }
                    pages.isEmpty() && weather == null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 32.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.weather_unavailable),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White,
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = stringResource(R.string.weather_unavailable_hint),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = Color.White.copy(alpha = 0.72f),
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(modifier = Modifier.height(24.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    FilledTonalButton(
                                        onClick = onRefresh,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color.White.copy(alpha = 0.22f),
                                            contentColor = Color.White,
                                        ),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.weather_refresh))
                                    }
                                    FilledTonalButton(
                                        onClick = onSettingsClick,
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = Color.White.copy(alpha = 0.22f),
                                            contentColor = Color.White,
                                        ),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Settings,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.settings_title))
                                    }
                                }
                            }
                        }
                    }
                    else -> {
                        HorizontalPager(
                            state = pagerState,
                            key = { idx -> pages.getOrNull(idx)?.id ?: idx },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                        ) { pageIndex ->
                            val page = pages.getOrNull(pageIndex)
                            val pageWeather = page?.weatherInfo
                            val listState = rememberLazyListState()
                            val isCurrentPage = pagerState.currentPage == pageIndex
                            val pageScrolled by remember {
                                derivedStateOf {
                                    listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 140
                                }
                            }
                            LaunchedEffect(isCurrentPage, pageScrolled) {
                                if (isCurrentPage) {
                                    showStickyCity = pageScrolled
                                }
                            }

                            if (pageWeather == null) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = Color.White)
                                }
                            } else {
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .windowInsetsPadding(WindowInsets.navigationBars),
                                    contentPadding = PaddingValues(
                                        start = 16.dp,
                                        end = 16.dp,
                                        bottom = 28.dp,
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(14.dp),
                                ) {
                                    item {
                                        LeftAlignedHeroSection(
                                            weather = pageWeather,
                                            pageCount = pages.size,
                                            currentPageIndex = pageIndex,
                                            onLocationClick = onLocationClick,
                                        )
                                    }

                                    if (!pageWeather.forecasts.isNullOrEmpty()) {
                                        item {
                                            DailyForecastCard(
                                                forecasts = pageWeather.forecasts,
                                                currentTemp = pageWeather.temp,
                                                iconPack = iconPack,
                                                iconTheme = iconTheme,
                                                getConditionIcon = getConditionIcon,
                                            )
                                        }
                                    }

                                    if (!pageWeather.hourlyForecasts.isNullOrEmpty()) {
                                        item {
                                            HourlyForecastCard(
                                                hourlyForecasts = pageWeather.hourlyForecasts,
                                                tempUnits = pageWeather.tempUnits ?: "",
                                                iconPack = iconPack,
                                                iconTheme = iconTheme,
                                                getConditionIcon = getConditionIcon,
                                            )
                                        }
                                    }

                                    item {
                                        DetailCardsGrid(weather = pageWeather)
                                    }

                                    item {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = stringResource(
                                                R.string.weather_provider_credit,
                                                pageWeather.provider ?: "OmniJaws",
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.62f),
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerContent(
    pages: List<WeatherPage>,
    currentPageIndex: Int,
    onSelectPage: (Int) -> Unit,
    onRemoveLocation: (String) -> Unit,
    onSettingsClick: () -> Unit,
    onLocationClick: () -> Unit,
) {
    ModalDrawerSheet(windowInsets = WindowInsets.statusBars) {
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.activity_title),
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(horizontal = 28.dp, vertical = 16.dp),
        )
        pages.forEachIndexed { index, page ->
            val cityTitle = page.weatherInfo?.city?.takeIf { it.isNotBlank() } ?: page.title
            val tempLabel = page.weatherInfo?.temp?.let { "$it°" } ?: ""
            NavigationDrawerItem(
                icon = {
                    Icon(
                        imageVector = if (page.isPrimary) Icons.Outlined.MyLocation else Icons.Outlined.NearMe,
                        contentDescription = null,
                    )
                },
                label = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(text = cityTitle, modifier = Modifier.weight(1f))
                        if (tempLabel.isNotEmpty()) {
                            Text(
                                text = tempLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                },
                badge = if (!page.isPrimary) {
                    {
                        IconButton(
                            onClick = { onRemoveLocation(page.id) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                } else null,
                selected = index == currentPageIndex,
                onClick = { onSelectPage(index) },
                modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(modifier = Modifier.padding(horizontal = 28.dp))
        Spacer(modifier = Modifier.height(8.dp))

        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
            label = { Text(stringResource(R.string.weather_select_location)) },
            selected = false,
            onClick = onLocationClick,
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        )
        NavigationDrawerItem(
            icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
            label = { Text(stringResource(R.string.settings_title)) },
            selected = false,
            onClick = onSettingsClick,
            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding),
        )
    }
}

@Composable
private fun TopBar(
    city: String,
    showStickyCity: Boolean,
    onMenuClick: () -> Unit,
    onLocationClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onSettingsClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMenuClick) {
            Icon(
                imageVector = Icons.Outlined.Menu,
                contentDescription = stringResource(R.string.weather_menu),
                tint = Color.White,
            )
        }

        AnimatedVisibility(
            visible = showStickyCity,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.weight(1f),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable(onClick = onLocationClick)
                    .padding(horizontal = 4.dp),
            ) {
                Text(
                    text = city,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Outlined.NearMe,
                    contentDescription = null,
                    modifier = Modifier.size(15.dp),
                    tint = Color.White.copy(alpha = 0.85f),
                )
            }
        }
        if (!showStickyCity) {
            Spacer(modifier = Modifier.weight(1f))
        }

        IconButton(onClick = onLocationClick) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.weather_select_location),
                tint = Color.White,
            )
        }
        IconButton(onClick = onRefreshClick) {
            Icon(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = stringResource(R.string.weather_refresh),
                tint = Color.White,
            )
        }
        IconButton(onClick = onSettingsClick) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.settings_title),
                tint = Color.White,
            )
        }
    }
}

@Composable
private fun LeftAlignedHeroSection(
    weather: OmniJawsClient.WeatherInfo,
    pageCount: Int,
    currentPageIndex: Int,
    onLocationClick: () -> Unit,
) {
    val today = weather.forecasts?.firstOrNull()
    val hasFeelsLike = !weather.feelsLike.isNaN()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, top = 16.dp, bottom = 108.dp),
        horizontalAlignment = Alignment.Start,
    ) {
        Column(
            modifier = Modifier.clickable(onClick = onLocationClick)
        ) {
            Text(
                text = weather.city ?: "",
                fontSize = 26.sp,
                fontWeight = FontWeight.Medium,
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.NearMe,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = Color.White.copy(alpha = 0.85f),
                )
                if (pageCount > 1) {
                    repeat(pageCount) { index ->
                        val active = index == currentPageIndex
                        Box(
                            modifier = Modifier
                                .size(if (active) 6.dp else 5.dp)
                                .clip(CircleShape)
                                .background(
                                    Color.White.copy(alpha = if (active) 0.95f else 0.38f)
                                ),
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(verticalAlignment = Alignment.Top) {
            Text(
                text = weather.temp ?: "--",
                fontSize = 112.sp,
                lineHeight = 112.sp,
                fontWeight = FontWeight.Thin,
                letterSpacing = (-4).sp,
                color = Color.White,
            )
            Text(
                text = "°",
                fontSize = 48.sp,
                fontWeight = FontWeight.ExtraLight,
                color = Color.White,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = weather.condition ?: "",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = Color.White,
            )
            if (today != null) {
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "${today.high}°/${today.low}°",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Normal,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
        }

        if (hasFeelsLike) {
            Spacer(modifier = Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.16f))
                    .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 5.dp),
            ) {
                Text(
                    text = stringResource(R.string.weather_feels_like_inline, weather.feelsLike.toInt()),
                    style = MaterialTheme.typography.labelLarge,
                    color = Color.White.copy(alpha = 0.92f),
                )
            }
        }
    }
}

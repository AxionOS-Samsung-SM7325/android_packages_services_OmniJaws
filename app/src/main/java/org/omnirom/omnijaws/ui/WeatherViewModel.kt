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

import android.app.Application
import android.content.ContentValues
import android.graphics.drawable.Drawable
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.preference.PreferenceManager
import com.android.internal.util.android.OmniJawsClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.omnirom.omnijaws.Config
import org.omnirom.omnijaws.WeatherInfo
import org.omnirom.omnijaws.icon.IconProvider
import java.util.Locale

data class SavedLocation(
    val id: String,
    val name: String,
    val lat: String,
    val lon: String,
)

data class WeatherPage(
    val id: String,
    val title: String,
    val weatherInfo: OmniJawsClient.WeatherInfo?,
    val isPrimary: Boolean = false,
)

data class WeatherUiState(
    val weatherInfo: OmniJawsClient.WeatherInfo? = null,
    val pages: List<WeatherPage> = emptyList(),
    val isLoading: Boolean = true,
    val iconPack: String = "",
    val iconTheme: Int = IconProvider.ICON_THEME_DEFAULT,
)

class WeatherViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(WeatherUiState())
    private companion object {
        const val TAG = "WeatherDashboard"
        const val PREF_SAVED_LOCATIONS = "saved_locations_json"
    }
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    private val client = OmniJawsClient.get()

    fun queryWeather() {
        val context = getApplication<Application>()
        client.queryWeather(context)
        val primaryInfo = client.getWeatherInfo()
        val saved = loadSavedLocations()
        val existingPages = _uiState.value.pages.associateBy { it.id }

        val initialPages = buildList {
            add(
                WeatherPage(
                    id = "primary",
                    title = primaryInfo?.city ?: "",
                    weatherInfo = primaryInfo,
                    isPrimary = true,
                )
            )
            saved.forEach { loc ->
                add(
                    WeatherPage(
                        id = loc.id,
                        title = loc.name,
                        weatherInfo = existingPages[loc.id]?.weatherInfo,
                        isPrimary = false,
                    )
                )
            }
        }

        _uiState.value = WeatherUiState(
            weatherInfo = primaryInfo,
            pages = initialPages,
            isLoading = false,
            iconPack = Config.getIconPack(context) ?: "",
            iconTheme = Config.getIconTheme(context),
        )

        if (saved.isNotEmpty()) {
            refreshSavedLocations(saved)
        }
    }

    fun forceRefresh() {
        _uiState.value = _uiState.value.copy(isLoading = true)
        val context = getApplication<Application>()
        val values = ContentValues()
        values.put("update", true)
        context.contentResolver.update(
            Uri.parse("content://org.omnirom.omnijaws.provider/control"),
            values,
            null,
            null,
        )
        queryWeather()
    }

    fun addLocation(name: String, lat: String, lon: String) {
        val coordId = "lat=$lat&lon=$lon"
        val current = loadSavedLocations().toMutableList()
        if (current.none { it.id == coordId }) {
            current.add(SavedLocation(id = coordId, name = name, lat = lat, lon = lon))
            saveLocations(current)
        }
        queryWeather()
    }

    fun removeLocation(id: String) {
        val current = loadSavedLocations().filterNot { it.id == id }
        saveLocations(current)
        _uiState.value = _uiState.value.copy(
            pages = _uiState.value.pages.filterNot { it.id == id }
        )
    }

    fun getConditionIcon(conditionCode: Int): Drawable? {
        return IconProvider.getConditionDrawable(getApplication(), conditionCode)
    }

    private fun refreshSavedLocations(saved: List<SavedLocation>) {
        val context = getApplication<Application>()
        viewModelScope.launch {
            val metric = Config.isMetric(context)
            val provider = Config.getProvider(context)
            val providerName = Config.getProviderId(context)

            val fetched = withContext(Dispatchers.IO) {
                saved.associate { loc ->
                    val raw = try {
                        provider.getCustomWeather(loc.id, metric)
                    } catch (e: Exception) {
                        Log.w(TAG, "Failed to fetch weather for ${loc.name}", e)
                        null
                    }
                    loc.id to raw?.let { toClientWeatherInfo(it, loc.name, providerName, metric) }
                }
            }

            val updatedPages = _uiState.value.pages.map { page ->
                if (!page.isPrimary && fetched.containsKey(page.id)) {
                    page.copy(weatherInfo = fetched[page.id] ?: page.weatherInfo)
                } else {
                    page
                }
            }
            _uiState.value = _uiState.value.copy(pages = updatedPages)
        }
    }

    private fun loadSavedLocations(): List<SavedLocation> {
        val prefs = PreferenceManager.getDefaultSharedPreferences(getApplication())
        val raw = prefs.getString(PREF_SAVED_LOCATIONS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        SavedLocation(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            lat = obj.getString("lat"),
                            lon = obj.getString("lon"),
                        )
                    )
                }
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun saveLocations(list: List<SavedLocation>) {
        val arr = JSONArray()
        list.forEach { loc ->
            arr.put(
                JSONObject().apply {
                    put("id", loc.id)
                    put("name", loc.name)
                    put("lat", loc.lat)
                    put("lon", loc.lon)
                }
            )
        }
        PreferenceManager.getDefaultSharedPreferences(getApplication())
            .edit()
            .putString(PREF_SAVED_LOCATIONS, arr.toString())
            .apply()
    }

    private fun toClientWeatherInfo(
        src: WeatherInfo,
        cityName: String,
        providerName: String,
        metric: Boolean,
    ): OmniJawsClient.WeatherInfo {
        val ctx = getApplication<Application>()
        return OmniJawsClient.WeatherInfo().apply {
            city = cityName.ifEmpty { src.city }
            temp = String.format(Locale.US, "%.0f", src.temperature)
            tempUnits = if (metric) "\u00b0C" else "\u00b0F"
            condition = src.condition
            conditionCode = src.conditionCode
            humidity = src.formattedHumidity
            windSpeed = String.format(Locale.US, "%.0f", src.windSpeed)
            windUnits = if (metric) "km/h" else "mph"
            windDirection = "${src.windDirection}\u00b0"
            pinWheel = src.pinWheel
            feelsLike = src.feelsLike
            pressure = src.pressure
            uvi = src.uvi
            visibility = src.visibility
            dewPoint = src.dewPoint
            sunrise = src.sunrise
            sunset = src.sunset
            provider = providerName
            forecasts = src.forecasts?.map { d ->
                OmniJawsClient.DayForecast().apply {
                    low = String.format(Locale.US, "%.0f", d.low)
                    high = String.format(Locale.US, "%.0f", d.high)
                    conditionCode = d.conditionCode
                    condition = d.getCondition(ctx)
                    date = d.date
                }
            } ?: emptyList()
            hourlyForecasts = src.hourlyForecasts?.map { h ->
                OmniJawsClient.HourlyForecast().apply {
                    timestamp = h.timestamp
                    temperature = h.temperature
                    conditionCode = h.conditionCode
                    condition = h.condition
                }
            } ?: emptyList()
        }
    }
}

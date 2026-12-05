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

import android.app.Activity
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.android.axion.compose.theme.AxionTheme

class WeatherDashboardActivity : ComponentActivity() {

    private val viewModel: WeatherViewModel by viewModels()

    private val locationPickerLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                val data = result.data ?: return@registerForActivityResult
                val name = data.getStringExtra(LocationPickerActivity.DATA_LOCATION_NAME) ?: return@registerForActivityResult
                val lat = data.getDoubleExtra(LocationPickerActivity.DATA_LOCATION_LAT, Double.NaN)
                val lon = data.getDoubleExtra(LocationPickerActivity.DATA_LOCATION_LON, Double.NaN)
                if (lat.isNaN() || lon.isNaN()) return@registerForActivityResult
                viewModel.addLocation(name, lat.toString(), lon.toString())
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        setContent {
            AxionTheme {
                val uiState by viewModel.uiState.collectAsState()
                WeatherDashboardScreen(
                    uiState = uiState,
                    onRefresh = { viewModel.forceRefresh() },
                    onSettingsClick = { openSettings() },
                    onLocationClick = { openLocationPicker() },
                    onRemoveLocation = { id -> viewModel.removeLocation(id) },
                    iconPack = uiState.iconPack,
                    iconTheme = uiState.iconTheme,
                    getConditionIcon = { viewModel.getConditionIcon(it) },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.queryWeather()
    }

    private fun openSettings() {
        startActivity(Intent(this, WeatherSettingsActivity::class.java))
    }

    private fun openLocationPicker() {
        locationPickerLauncher.launch(Intent(this, LocationPickerActivity::class.java))
    }
}

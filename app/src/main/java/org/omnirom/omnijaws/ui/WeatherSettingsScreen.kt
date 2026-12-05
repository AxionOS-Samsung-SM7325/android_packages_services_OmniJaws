/*
 * Copyright 2025 AxionOS Project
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

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Update
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.android.axion.compose.preferences.ClickablePreference
import com.android.axion.compose.preferences.ListPreference
import com.android.axion.compose.preferences.PreferenceGroup
import com.android.axion.compose.preferences.SwitchPreference
import com.android.axion.compose.scaffold.AxionScaffold
import org.omnirom.omnijaws.R
import org.omnirom.omnijaws.icon.IconProvider

@Composable
fun WeatherSettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onEnableChanged: (Boolean) -> Unit,
    onProviderChanged: (String) -> Unit,
    onUnitsChanged: (String) -> Unit,
    onIntervalChanged: (String) -> Unit,
    onCustomLocationChanged: (Boolean) -> Unit,
    onLocationPickerClick: () -> Unit,
    onIconPackChanged: (String) -> Unit,
    onIconThemeChanged: (String) -> Unit,
    onOwmKeyChanged: (String) -> Unit,
    onRequestLocationPermission: () -> Unit
) {
    val unitsOptions = listOf(
        "0" to stringResource(R.string.unit_metric),
        "1" to stringResource(R.string.unit_imperial)
    )
    val intervalOptions = listOf(
        "1" to stringResource(R.string.interval_1_hour),
        "2" to stringResource(R.string.interval_2_hour),
        "4" to stringResource(R.string.interval_4_hour),
        "6" to stringResource(R.string.interval_6_hour),
        "12" to stringResource(R.string.interval_12_hour)
    )
    val iconThemeOptions = listOf(
        IconProvider.ICON_THEME_SYSTEM.toString() to stringResource(R.string.theme_system),
        IconProvider.ICON_THEME_LIGHT.toString() to stringResource(R.string.theme_light),
        IconProvider.ICON_THEME_DARK.toString() to stringResource(R.string.theme_dark)
    )

    AxionScaffold(
        title = stringResource(R.string.weather_settings_title),
        onBackClick = onBack
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            PreferenceGroup {
                item {
                    SwitchPreference(
                        title = stringResource(R.string.weather_enable_service),
                        checked = state.enabled,
                        onCheckedChange = onEnableChanged,
                        icon = Icons.Outlined.Cloud
                    )
                }
            }

            if (state.enabled) {
                PreferenceGroup(title = stringResource(R.string.weather_settings_general)) {
                    item {
                        ListPreference(
                            title = stringResource(R.string.provider_title),
                            summary = state.providerLabel,
                            options = listOf("0" to "OpenWeatherMap", "1" to "MET Norway"),
                            value = state.provider,
                            onValueChange = onProviderChanged
                        )
                    }
                    item {
                        ListPreference(
                            title = stringResource(R.string.units_title),
                            summary = unitsOptions.firstOrNull { it.first == state.units }?.second ?: state.units,
                            options = unitsOptions,
                            value = state.units,
                            onValueChange = onUnitsChanged
                        )
                    }
                    item {
                        ListPreference(
                            title = stringResource(R.string.update_interval_title),
                            summary = intervalOptions.firstOrNull { it.first == state.updateInterval }?.second ?: state.updateInterval,
                            options = intervalOptions,
                            value = state.updateInterval,
                            onValueChange = onIntervalChanged
                        )
                    }
                    item {
                        ClickablePreference(
                            title = stringResource(R.string.last_update_time),
                            summary = state.lastUpdateTime.ifEmpty { stringResource(R.string.weather_never) },
                            icon = Icons.Outlined.Update,
                            onClick = {}
                        )
                    }
                }

                PreferenceGroup(title = stringResource(R.string.weather_settings_location_section)) {
                    item {
                        SwitchPreference(
                            title = stringResource(R.string.custom_location_title),
                            summary = stringResource(R.string.weather_custom_location_summary),
                            checked = state.customLocation,
                            onCheckedChange = onCustomLocationChanged,
                            icon = Icons.Outlined.MyLocation
                        )
                    }
                    if (state.customLocation) {
                        item {
                            ClickablePreference(
                                title = stringResource(R.string.weather_custom_location_title),
                                summary = state.locationName.ifEmpty { stringResource(R.string.weather_not_set) },
                                icon = Icons.Outlined.LocationOn,
                                onClick = onLocationPickerClick
                            )
                        }
                    }
                    if (!state.customLocation && !state.hasLocationPermission) {
                        item {
                            ClickablePreference(
                                title = stringResource(R.string.weather_grant_location_title),
                                summary = stringResource(R.string.weather_grant_location_summary),
                                icon = Icons.Outlined.Security,
                                onClick = onRequestLocationPermission
                            )
                        }
                    }
                }

                if (state.iconPacks.isNotEmpty()) {
                    PreferenceGroup(title = stringResource(R.string.weather_settings_appearance)) {
                        item {
                            ListPreference(
                                title = stringResource(R.string.weather_icon_pack_title),
                                summary = state.iconPacks.firstOrNull { it.value == state.iconPack }?.label,
                                options = state.iconPacks.map { it.value to it.label },
                                value = state.iconPack,
                                onValueChange = onIconPackChanged
                            )
                        }
                        if (state.iconPackSupportsTheming) {
                            item {
                                ListPreference(
                                    title = stringResource(R.string.icon_theme_title),
                                    summary = iconThemeOptions.firstOrNull { it.first == state.iconTheme }?.second ?: state.iconTheme,
                                    options = iconThemeOptions,
                                    value = state.iconTheme,
                                    onValueChange = onIconThemeChanged
                                )
                            }
                        }
                    }
                }

                if (state.provider == "0") {
                    PreferenceGroup(title = stringResource(R.string.weather_settings_api)) {
                        item {
                            EditTextPreference(
                                title = stringResource(R.string.owm_key),
                                value = state.owmKey,
                                onValueChange = onOwmKeyChanged
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditTextPreference(
    title: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var textValue by remember(value) { mutableStateOf(value) }

    ClickablePreference(
        title = title,
        summary = value.ifEmpty { stringResource(R.string.weather_not_set) },
        icon = Icons.Outlined.Key,
        onClick = { showDialog = true }
    )

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(title) },
            text = {
                OutlinedTextField(
                    value = textValue,
                    onValueChange = { textValue = it },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onValueChange(textValue)
                    showDialog = false
                }) {
                    Text(stringResource(R.string.weather_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text(stringResource(R.string.weather_cancel))
                }
            }
        )
    }
}

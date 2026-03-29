package com.waqeup.app.ui.settings

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.waqeup.app.data.AppDataStore
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class SettingsUiState(
    val language: String     = "en",
    val useCelsius: Boolean  = true,
    val locationMode: String = "gps",
    val manualLat: Float     = 0f,
    val manualLon: Float     = 0f,
    val manualCity: String   = "",
)

class SettingsViewModel(app: Application) : AndroidViewModel(app) {

    private val dataStore = AppDataStore(app)

    val uiState: StateFlow<SettingsUiState> = combine(
        dataStore.language,
        dataStore.useCelsius,
        dataStore.locationMode,
        dataStore.manualLat,
        dataStore.manualLon,
        dataStore.manualCity,
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        SettingsUiState(
            language     = values[0] as String,
            useCelsius   = values[1] as Boolean,
            locationMode = values[2] as String,
            manualLat    = values[3] as Float,
            manualLon    = values[4] as Float,
            manualCity   = values[5] as String,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setLanguage(lang: String) = viewModelScope.launch { dataStore.setLanguage(lang) }

    fun setUseCelsius(celsius: Boolean) = viewModelScope.launch { dataStore.setUseCelsius(celsius) }

    fun setLocationMode(mode: String) = viewModelScope.launch { dataStore.setLocationMode(mode) }

    fun setManualLocation(lat: Float, lon: Float, city: String) = viewModelScope.launch {
        dataStore.setManualLocation(lat, lon, city)
    }
}

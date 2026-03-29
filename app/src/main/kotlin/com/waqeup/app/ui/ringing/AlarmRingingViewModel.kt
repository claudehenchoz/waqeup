package com.waqeup.app.ui.ringing

import androidx.lifecycle.ViewModel
import com.waqeup.app.data.model.WeatherOutlook
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class RingingUiState(
    val outlook: WeatherOutlook? = null,
    val maxTempC: Float?         = null,
)

class AlarmRingingViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(RingingUiState())
    val uiState = _uiState.asStateFlow()

    fun onWeatherReceived(outlook: WeatherOutlook?, maxTempC: Float?) {
        _uiState.update { it.copy(outlook = outlook, maxTempC = maxTempC) }
    }
}

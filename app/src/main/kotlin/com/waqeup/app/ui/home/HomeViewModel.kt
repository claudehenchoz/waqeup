package com.waqeup.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.waqeup.app.WaqeupApp
import com.waqeup.app.alarm.AlarmScheduler
import com.waqeup.app.data.AppDataStore
import com.waqeup.app.util.formatTimeUntilAlarm
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class HomeUiState(
    val hour: Int           = 7,
    val minute: Int         = 0,
    val alarmEnabled: Boolean = false,
    val timeUntilAlarm: String = "",
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val dataStore = AppDataStore(app)
    private val scheduler = AlarmScheduler(app)

    val uiState: StateFlow<HomeUiState> = combine(
        dataStore.alarmHour,
        dataStore.alarmMinute,
        dataStore.alarmEnabled,
    ) { hour, minute, enabled ->
        HomeUiState(
            hour          = hour,
            minute        = minute,
            alarmEnabled  = enabled,
            timeUntilAlarm = if (enabled) formatTimeUntilAlarm(hour, minute) else "",
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun setAlarmTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            dataStore.setAlarm(hour, minute)
            if (uiState.value.alarmEnabled) scheduler.schedule(hour, minute)
        }
    }

    fun setAlarmEnabled(enabled: Boolean) {
        viewModelScope.launch {
            dataStore.setAlarmEnabled(enabled)
            val state = uiState.value
            if (enabled) scheduler.schedule(state.hour, state.minute)
            else         scheduler.cancel()
        }
    }
}

package com.waqeup.app.ui.ringing

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.waqeup.app.alarm.AlarmRingingService
import com.waqeup.app.data.AppDataStore
import com.waqeup.app.data.model.WeatherOutlook
import com.waqeup.app.ui.theme.WaqeupTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class AlarmRingingActivity : ComponentActivity() {

    private val vm: AlarmRingingViewModel by viewModels()

    private val weatherReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val outlookName = intent.getStringExtra(AlarmRingingService.EXTRA_OUTLOOK)
            val tempC       = intent.getFloatExtra(AlarmRingingService.EXTRA_MAX_TEMP_C, Float.NaN)
            val outlook     = outlookName?.let { runCatching { WeatherOutlook.valueOf(it) }.getOrNull() }
            vm.onWeatherReceived(outlook, if (tempC.isNaN()) null else tempC)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableShowOverLockScreen()

        LocalBroadcastManager.getInstance(this)
            .registerReceiver(weatherReceiver, IntentFilter(AlarmRingingService.ACTION_WEATHER_RESULT))

        val dataStore = AppDataStore(this)
        val useCelsius = runBlocking { dataStore.useCelsius.first() }
        val language   = runBlocking { dataStore.language.first() }

        setContent {
            WaqeupTheme {
                val state by vm.uiState.collectAsStateWithLifecycle()
                AlarmRingingScreen(
                    outlook    = state.outlook,
                    maxTempC   = state.maxTempC,
                    useCelsius = useCelsius,
                    language   = language,
                    onStop     = ::stopAlarm,
                    onSnooze   = ::snoozeAlarm,
                )
            }
        }
    }

    override fun onDestroy() {
        LocalBroadcastManager.getInstance(this).unregisterReceiver(weatherReceiver)
        super.onDestroy()
    }

    private fun stopAlarm() {
        sendServiceIntent(AlarmRingingService.ACTION_STOP)
        finish()
    }

    private fun snoozeAlarm() {
        sendServiceIntent(AlarmRingingService.ACTION_SNOOZE)
        finish()
    }

    private fun sendServiceIntent(action: String) {
        startService(Intent(this, AlarmRingingService::class.java).setAction(action))
    }

    @Suppress("DEPRECATION")
    private fun enableShowOverLockScreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }
}

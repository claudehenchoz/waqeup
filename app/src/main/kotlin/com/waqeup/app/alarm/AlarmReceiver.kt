package com.waqeup.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.waqeup.app.data.AppDataStore
import kotlinx.coroutines.runBlocking

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AlarmScheduler.ACTION_ALARM_FIRE -> startRingingService(context)
            Intent.ACTION_BOOT_COMPLETED    -> rescheduleIfEnabled(context)
        }
    }

    private fun startRingingService(context: Context) {
        val serviceIntent = Intent(context, AlarmRingingService::class.java)
            .setAction(AlarmRingingService.ACTION_START)
        ContextCompat.startForegroundService(context, serviceIntent)
    }

    private fun rescheduleIfEnabled(context: Context) {
        val dataStore = AppDataStore(context)
        runBlocking {
            val snap = dataStore.snapshot()
            if (snap.alarmEnabled) {
                AlarmScheduler(context).schedule(snap.alarmHour, snap.alarmMinute)
            }
        }
    }
}

package com.waqeup.app.alarm

import android.app.*
import android.content.Intent
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import com.waqeup.app.R
import com.waqeup.app.audio.AlarmAudioPlayer
import com.waqeup.app.data.AppDataStore
import com.waqeup.app.data.WeatherRepository
import com.waqeup.app.data.model.WeatherResult
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

class AlarmRingingService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var wakeLock: PowerManager.WakeLock
    private lateinit var dataStore: AppDataStore
    private lateinit var audioPlayer: AlarmAudioPlayer

    override fun onCreate() {
        super.onCreate()
        dataStore = AppDataStore(this)
        audioPlayer = AlarmAudioPlayer(this)
        wakeLock = getSystemService<PowerManager>()!!
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "waqeup:alarm")
            .also { it.acquire(30 * 60 * 1000L) }  // max 30 min
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START  -> handleStart()
            ACTION_STOP   -> handleStop()
            ACTION_SNOOZE -> handleSnooze()
        }
        return START_NOT_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scope.cancel()
        audioPlayer.release()
        if (wakeLock.isHeld) wakeLock.release()
        super.onDestroy()
    }

    // ── Intent handlers ───────────────────────────────────────────────────────

    private fun handleStart() {
        startForeground(NOTIFICATION_ID, buildNotification())
        scope.launch {
            val snap = dataStore.snapshot()
            val weatherRepo = WeatherRepository(dataStore, (application as com.waqeup.app.WaqeupApp).httpClient)
            val (lat, lon) = resolveLocation(snap)
            val result = weatherRepo.getWeather(lat, lon).getOrNull()
            broadcastWeather(result)
            audioPlayer.play(result?.outlook ?: com.waqeup.app.data.model.WeatherOutlook.SUNNY, snap.language)
        }
    }

    private fun handleStop() {
        audioPlayer.stop()
        stopSelf()
    }

    private fun handleSnooze() {
        audioPlayer.stop()
        scope.launch {
            val snap = dataStore.snapshot()
            val snoozeMinute = snap.alarmMinute + 10
            val snoozeHour = snap.alarmHour + snoozeMinute / 60
            AlarmScheduler(this@AlarmRingingService).schedule(snoozeHour % 24, snoozeMinute % 60)
        }
        stopSelf()
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private suspend fun resolveLocation(snap: AppDataStore.Snapshot): Pair<Float, Float> {
        if (snap.locationMode == "gps") {
            // GPS location fetch is best-effort; fall back to manual or a default
            val gpsResult = fetchGpsLocation()
            if (gpsResult != null) return gpsResult
        }
        return if (snap.manualLat != 0f || snap.manualLon != 0f) {
            snap.manualLat to snap.manualLon
        } else {
            DEFAULT_LAT to DEFAULT_LON  // Tokyo as fallback
        }
    }

    private suspend fun fetchGpsLocation(): Pair<Float, Float>? = withContext(Dispatchers.IO) {
        runCatching {
            val lm = getSystemService<android.location.LocationManager>() ?: return@runCatching null
            val hasPermission = checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!hasPermission) return@runCatching null
            val location = lm.getLastKnownLocation(android.location.LocationManager.NETWORK_PROVIDER)
                ?: lm.getLastKnownLocation(android.location.LocationManager.GPS_PROVIDER)
            location?.let { it.latitude.toFloat() to it.longitude.toFloat() }
        }.getOrNull()
    }

    private fun broadcastWeather(result: WeatherResult?) {
        val intent = Intent(ACTION_WEATHER_RESULT).apply {
            result?.let {
                putExtra(EXTRA_OUTLOOK, it.outlook.name)
                putExtra(EXTRA_MAX_TEMP_C, it.maxTempC)
            }
        }
        LocalBroadcastManager.getInstance(this).sendBroadcast(intent)
    }

    // ── Notification ──────────────────────────────────────────────────────────

    private fun buildNotification(): Notification {
        val fullScreenIntent = PendingIntent.getActivity(
            this, 0,
            Intent(this, Class.forName("com.waqeup.app.ui.ringing.AlarmRingingActivity"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_HISTORY),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, AlarmRingingService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_alarm)
            .setContentTitle("Wake up")
            .setContentText("Your alarm is ringing")
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setFullScreenIntent(fullScreenIntent, true)
            .addAction(0, "Stop", stopIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    private fun createNotificationChannel() {
        val channel = NotificationChannel(CHANNEL_ID, "Alarm", NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null, null)
            enableVibration(false)
        }
        getSystemService<NotificationManager>()!!.createNotificationChannel(channel)
    }

    companion object {
        const val ACTION_START         = "com.waqeup.START"
        const val ACTION_STOP          = "com.waqeup.STOP"
        const val ACTION_SNOOZE        = "com.waqeup.SNOOZE"
        const val ACTION_WEATHER_RESULT = "com.waqeup.WEATHER_RESULT"
        const val EXTRA_OUTLOOK        = "outlook"
        const val EXTRA_MAX_TEMP_C     = "max_temp_c"
        private const val NOTIFICATION_ID = 1
        private const val CHANNEL_ID = "waqeup_alarm"
        private const val DEFAULT_LAT = 35.6762f  // Tokyo
        private const val DEFAULT_LON = 139.6503f
    }
}

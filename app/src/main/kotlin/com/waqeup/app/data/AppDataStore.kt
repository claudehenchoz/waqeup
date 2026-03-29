package com.waqeup.app.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.waqeup.app.data.model.WeatherOutlook
import com.waqeup.app.data.model.WeatherResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "waqeup_prefs")

class AppDataStore(private val context: Context) {

    private val store get() = context.dataStore

    // ── Keys ─────────────────────────────────────────────────────────────────

    private object Keys {
        val ALARM_HOUR          = intPreferencesKey("alarm_hour")
        val ALARM_MINUTE        = intPreferencesKey("alarm_minute")
        val ALARM_ENABLED       = booleanPreferencesKey("alarm_enabled")
        val LANGUAGE            = stringPreferencesKey("language")
        val USE_CELSIUS         = booleanPreferencesKey("use_celsius")
        val LOCATION_MODE       = stringPreferencesKey("location_mode")
        val MANUAL_LAT          = floatPreferencesKey("manual_lat")
        val MANUAL_LON          = floatPreferencesKey("manual_lon")
        val MANUAL_CITY         = stringPreferencesKey("manual_city")
        val CACHED_OUTLOOK      = stringPreferencesKey("cached_outlook")
        val CACHED_MAX_TEMP_C   = floatPreferencesKey("cached_max_temp_c")
        val CACHE_FETCHED_AT_MS = longPreferencesKey("cache_fetched_at_ms")
    }

    // ── Reads (Flows) ─────────────────────────────────────────────────────────

    val alarmHour: Flow<Int>          = store.data.map { it[Keys.ALARM_HOUR] ?: 7 }
    val alarmMinute: Flow<Int>        = store.data.map { it[Keys.ALARM_MINUTE] ?: 0 }
    val alarmEnabled: Flow<Boolean>   = store.data.map { it[Keys.ALARM_ENABLED] ?: false }
    val language: Flow<String>        = store.data.map { it[Keys.LANGUAGE] ?: "en" }
    val useCelsius: Flow<Boolean>     = store.data.map { it[Keys.USE_CELSIUS] ?: true }
    val locationMode: Flow<String>    = store.data.map { it[Keys.LOCATION_MODE] ?: "gps" }
    val manualLat: Flow<Float>        = store.data.map { it[Keys.MANUAL_LAT] ?: 0f }
    val manualLon: Flow<Float>        = store.data.map { it[Keys.MANUAL_LON] ?: 0f }
    val manualCity: Flow<String>      = store.data.map { it[Keys.MANUAL_CITY] ?: "" }

    val cachedWeather: Flow<WeatherResult?> = store.data.map { prefs ->
        val name = prefs[Keys.CACHED_OUTLOOK] ?: return@map null
        val outlook = runCatching { WeatherOutlook.valueOf(name) }.getOrNull() ?: return@map null
        WeatherResult(
            outlook      = outlook,
            maxTempC     = prefs[Keys.CACHED_MAX_TEMP_C] ?: 0f,
            fetchedAtMs  = prefs[Keys.CACHE_FETCHED_AT_MS] ?: 0L,
        )
    }

    // ── Synchronous snapshot (for use in BroadcastReceiver) ──────────────────

    suspend fun snapshot(): Snapshot {
        var snap = Snapshot()
        store.data.collect { prefs ->
            snap = Snapshot(
                alarmHour    = prefs[Keys.ALARM_HOUR] ?: 7,
                alarmMinute  = prefs[Keys.ALARM_MINUTE] ?: 0,
                alarmEnabled = prefs[Keys.ALARM_ENABLED] ?: false,
                language     = prefs[Keys.LANGUAGE] ?: "en",
                useCelsius   = prefs[Keys.USE_CELSIUS] ?: true,
                locationMode = prefs[Keys.LOCATION_MODE] ?: "gps",
                manualLat    = prefs[Keys.MANUAL_LAT] ?: 0f,
                manualLon    = prefs[Keys.MANUAL_LON] ?: 0f,
            )
            return@collect
        }
        return snap
    }

    data class Snapshot(
        val alarmHour: Int    = 7,
        val alarmMinute: Int  = 0,
        val alarmEnabled: Boolean = false,
        val language: String  = "en",
        val useCelsius: Boolean = true,
        val locationMode: String = "gps",
        val manualLat: Float  = 0f,
        val manualLon: Float  = 0f,
    )

    // ── Writes ────────────────────────────────────────────────────────────────

    suspend fun setAlarm(hour: Int, minute: Int) = store.edit {
        it[Keys.ALARM_HOUR]   = hour
        it[Keys.ALARM_MINUTE] = minute
    }

    suspend fun setAlarmEnabled(enabled: Boolean) = store.edit {
        it[Keys.ALARM_ENABLED] = enabled
    }

    suspend fun setLanguage(lang: String) = store.edit {
        it[Keys.LANGUAGE] = lang
    }

    suspend fun setUseCelsius(celsius: Boolean) = store.edit {
        it[Keys.USE_CELSIUS] = celsius
    }

    suspend fun setLocationMode(mode: String) = store.edit {
        it[Keys.LOCATION_MODE] = mode
    }

    suspend fun setManualLocation(lat: Float, lon: Float, city: String) = store.edit {
        it[Keys.MANUAL_LAT]  = lat
        it[Keys.MANUAL_LON]  = lon
        it[Keys.MANUAL_CITY] = city
    }

    suspend fun cacheWeather(result: WeatherResult) = store.edit {
        it[Keys.CACHED_OUTLOOK]      = result.outlook.name
        it[Keys.CACHED_MAX_TEMP_C]   = result.maxTempC
        it[Keys.CACHE_FETCHED_AT_MS] = result.fetchedAtMs
    }
}

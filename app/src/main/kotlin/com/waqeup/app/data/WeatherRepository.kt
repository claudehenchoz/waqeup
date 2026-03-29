package com.waqeup.app.data

import com.waqeup.app.data.model.WeatherOutlook
import com.waqeup.app.data.model.WeatherResult
import com.waqeup.app.util.toOutlook
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request

private const val CACHE_TTL_MS = 12 * 60 * 60 * 1000L  // 12 hours

class WeatherRepository(
    private val dataStore: AppDataStore,
    private val httpClient: OkHttpClient,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getWeather(lat: Float, lon: Float): Result<WeatherResult> {
        val cached = dataStore.cachedWeather.first()
        if (cached != null && System.currentTimeMillis() - cached.fetchedAtMs < CACHE_TTL_MS) {
            return Result.success(cached)
        }
        return fetchAndCache(lat, lon)
    }

    private suspend fun fetchAndCache(lat: Float, lon: Float): Result<WeatherResult> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = buildUrl(lat, lon)
                val response = httpClient.newCall(Request.Builder().url(url).build()).execute()
                val body = response.body?.string() ?: error("Empty response body")
                val parsed = json.decodeFromString<OpenMeteoResponse>(body)
                val result = WeatherResult(
                    outlook     = parsed.daily.weatherCode.firstOrNull()?.toOutlook() ?: WeatherOutlook.CLOUDY,
                    maxTempC    = parsed.daily.tempMax.firstOrNull()?.toFloat() ?: 0f,
                    fetchedAtMs = System.currentTimeMillis(),
                )
                dataStore.cacheWeather(result)
                result
            }
        }

    private fun buildUrl(lat: Float, lon: Float) =
        "https://api.open-meteo.com/v1/forecast" +
        "?latitude=$lat&longitude=$lon" +
        "&daily=temperature_2m_max,weathercode" +
        "&timezone=auto&forecast_days=1"

    // ── API response models ───────────────────────────────────────────────────

    @Serializable
    private data class OpenMeteoResponse(val daily: DailyData)

    @Serializable
    private data class DailyData(
        @SerialName("weathercode")        val weatherCode: List<Int>,
        @SerialName("temperature_2m_max") val tempMax: List<Double>,
    )
}

package com.waqeup.app.util

import com.waqeup.app.data.model.WeatherOutlook
import java.util.Calendar

fun formatDisplayTime(hour: Int, minute: Int): String =
    "%02d:%02d".format(hour, minute)

fun formatTimeUntilAlarm(alarmHour: Int, alarmMinute: Int): String {
    val now = Calendar.getInstance()
    val nowMinutes = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE)
    val alarmMinutes = alarmHour * 60 + alarmMinute
    var diff = alarmMinutes - nowMinutes
    if (diff <= 0) diff += 24 * 60
    val hours = diff / 60
    val minutes = diff % 60
    return when {
        hours > 0 && minutes > 0 -> "in ${hours}h ${minutes}m"
        hours > 0                -> "in ${hours}h"
        else                     -> "in ${minutes}m"
    }
}

fun formatTemp(tempC: Float, useCelsius: Boolean): String =
    if (useCelsius) "${tempC.toInt()}°C"
    else "${celsiusToFahrenheit(tempC).toInt()}°F"

fun WeatherOutlook.displayName(language: String): String = when (language) {
    "zh" -> when (this) {
        WeatherOutlook.SUNNY         -> "晴天"
        WeatherOutlook.PARTLY_CLOUDY -> "多云"
        WeatherOutlook.CLOUDY        -> "阴天"
        WeatherOutlook.FOGGY         -> "有雾"
        WeatherOutlook.RAINY         -> "雨天"
        WeatherOutlook.SNOWY         -> "雪天"
        WeatherOutlook.STORMY        -> "暴风雨"
    }
    else -> when (this) {
        WeatherOutlook.SUNNY         -> "Sunny"
        WeatherOutlook.PARTLY_CLOUDY -> "Partly Cloudy"
        WeatherOutlook.CLOUDY        -> "Cloudy"
        WeatherOutlook.FOGGY         -> "Foggy"
        WeatherOutlook.RAINY         -> "Rainy"
        WeatherOutlook.SNOWY         -> "Snowy"
        WeatherOutlook.STORMY        -> "Stormy"
    }
}

private fun celsiusToFahrenheit(c: Float) = c * 9f / 5f + 32f

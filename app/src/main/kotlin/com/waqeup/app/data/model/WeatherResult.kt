package com.waqeup.app.data.model

data class WeatherResult(
    val outlook: WeatherOutlook,
    val maxTempC: Float,
    val fetchedAtMs: Long,
)

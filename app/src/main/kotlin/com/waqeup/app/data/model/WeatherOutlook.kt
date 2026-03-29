package com.waqeup.app.data.model

enum class WeatherOutlook {
    SUNNY, PARTLY_CLOUDY, CLOUDY, FOGGY, RAINY, SNOWY, STORMY;

    // Matches original app's weatherNum ordering (used to index sound/music files)
    val weatherNum: Int get() = when (this) {
        SUNNY         -> 0
        PARTLY_CLOUDY -> 1
        CLOUDY        -> 2
        RAINY         -> 3
        STORMY        -> 4
        SNOWY         -> 5
        FOGGY         -> 6
    }
}

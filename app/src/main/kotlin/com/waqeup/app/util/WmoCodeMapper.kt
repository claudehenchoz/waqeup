package com.waqeup.app.util

import com.waqeup.app.data.model.WeatherOutlook
import com.waqeup.app.data.model.WeatherOutlook.*

/** Maps WMO weather interpretation codes to a simplified [WeatherOutlook]. */
fun Int.toOutlook(): WeatherOutlook = when (this) {
    0, 1          -> SUNNY
    2             -> PARTLY_CLOUDY
    3             -> CLOUDY
    45, 48        -> FOGGY
    in 51..67     -> RAINY
    in 71..77     -> SNOWY
    in 80..82     -> RAINY
    in 85..86     -> SNOWY
    in 95..99     -> STORMY
    else          -> CLOUDY
}

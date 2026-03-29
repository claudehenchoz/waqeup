package com.waqeup.app.ui.ringing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.waqeup.app.data.model.WeatherOutlook
import com.waqeup.app.data.model.WeatherOutlook.*
import com.waqeup.app.util.displayName
import com.waqeup.app.util.formatTemp
import java.util.Calendar

@Composable
fun AlarmRingingScreen(
    outlook: WeatherOutlook?,
    maxTempC: Float?,
    useCelsius: Boolean,
    language: String,
    onStop: () -> Unit,
    onSnooze: () -> Unit,
) {
    val gradient = outlook?.backgroundGradient() ?: defaultGradient()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradient)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier            = Modifier.padding(32.dp),
        ) {
            Spacer(Modifier.weight(1f))

            // Current time
            val cal   = remember { Calendar.getInstance() }
            var hour  by remember { mutableIntStateOf(cal.get(Calendar.HOUR_OF_DAY)) }
            var minute by remember { mutableIntStateOf(cal.get(Calendar.MINUTE)) }
            LaunchedEffect(Unit) {
                while (true) {
                    kotlinx.coroutines.delay(10_000)
                    val now = Calendar.getInstance()
                    hour   = now.get(Calendar.HOUR_OF_DAY)
                    minute = now.get(Calendar.MINUTE)
                }
            }
            Text(
                text  = "%02d:%02d".format(hour, minute),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 80.sp,
                    color    = Color.White,
                ),
                textAlign = TextAlign.Center,
            )

            Spacer(Modifier.height(8.dp))

            // Weather info
            if (outlook != null) {
                Icon(
                    imageVector         = outlook.icon(),
                    contentDescription  = null,
                    tint                = Color.White,
                    modifier            = Modifier.size(48.dp),
                )
                Text(
                    text  = outlook.displayName(language),
                    style = MaterialTheme.typography.headlineMedium.copy(color = Color.White),
                )
            }

            if (maxTempC != null) {
                Text(
                    text  = "High: ${formatTemp(maxTempC, useCelsius)}",
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = Color.White.copy(alpha = 0.85f),
                    ),
                )
            }

            Spacer(Modifier.weight(1f))

            // Action buttons
            Column(
                modifier            = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    onClick  = onStop,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors   = ButtonDefaults.buttonColors(containerColor = Color.White),
                ) {
                    Text(
                        text  = if (language == "zh") "停止" else "Stop",
                        color = Color.Black,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                OutlinedButton(
                    onClick  = onSnooze,
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors   = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                ) {
                    Text(
                        text  = if (language == "zh") "再响 10 分钟" else "Snooze 10 min",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

private fun WeatherOutlook.backgroundGradient(): List<Color> = when (this) {
    SUNNY         -> listOf(Color(0xFFFFB347), Color(0xFFFFF8E1))
    PARTLY_CLOUDY -> listOf(Color(0xFF90A4AE), Color(0xFFECEFF1))
    CLOUDY        -> listOf(Color(0xFF78909C), Color(0xFFB0BEC5))
    FOGGY         -> listOf(Color(0xFF9E9E9E), Color(0xFFE0E0E0))
    RAINY         -> listOf(Color(0xFF1565C0), Color(0xFF42A5F5))
    SNOWY         -> listOf(Color(0xFFB3E5FC), Color(0xFFE3F2FD))
    STORMY        -> listOf(Color(0xFF212121), Color(0xFF455A64))
}

private fun defaultGradient() = listOf(Color(0xFF37474F), Color(0xFF78909C))

private fun WeatherOutlook.icon(): ImageVector = when (this) {
    SUNNY         -> Icons.Default.WbSunny
    PARTLY_CLOUDY -> Icons.Default.WbCloudy
    CLOUDY        -> Icons.Default.Cloud
    FOGGY         -> Icons.Default.FilterDrama
    RAINY         -> Icons.Default.Umbrella
    SNOWY         -> Icons.Default.AcUnit
    STORMY        -> Icons.Default.Thunderstorm
}

package com.waqeup.app.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    vm: SettingsViewModel = viewModel(),
) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(32.dp),
        ) {
            Spacer(Modifier.height(8.dp))

            // Language
            SettingSection(title = "Language") {
                SegmentedControl(
                    options  = listOf("EN" to "en", "中文" to "zh"),
                    selected = state.language,
                    onSelect = vm::setLanguage,
                )
            }

            // Temperature unit
            SettingSection(title = "Temperature") {
                SegmentedControl(
                    options  = listOf("°C" to "celsius", "°F" to "fahrenheit"),
                    selected = if (state.useCelsius) "celsius" else "fahrenheit",
                    onSelect = { vm.setUseCelsius(it == "celsius") },
                )
            }

            // Location
            SettingSection(title = "Location") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LocationRadio("GPS", "gps", state.locationMode, vm::setLocationMode)
                    LocationRadio("Manual", "manual", state.locationMode, vm::setLocationMode)

                    if (state.locationMode == "manual") {
                        ManualLocationFields(
                            city    = state.manualCity,
                            lat     = state.manualLat,
                            lon     = state.manualLon,
                            onSave  = vm::setManualLocation,
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SettingSection(title: String, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        content()
    }
}

@Composable
private fun SegmentedControl(
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    SingleChoiceSegmentedButtonRow {
        options.forEachIndexed { index, (label, value) ->
            SegmentedButton(
                selected = selected == value,
                onClick  = { onSelect(value) },
                shape    = SegmentedButtonDefaults.itemShape(index, options.size),
                label    = { Text(label) },
            )
        }
    }
}

@Composable
private fun LocationRadio(label: String, value: String, selected: String, onSelect: (String) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier          = Modifier.fillMaxWidth(),
    ) {
        RadioButton(selected = selected == value, onClick = { onSelect(value) })
        Spacer(Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun ManualLocationFields(
    city: String, lat: Float, lon: Float,
    onSave: (Float, Float, String) -> Unit,
) {
    var cityText by remember(city) { mutableStateOf(city) }
    var latText  by remember(lat)  { mutableStateOf(if (lat != 0f) lat.toString() else "") }
    var lonText  by remember(lon)  { mutableStateOf(if (lon != 0f) lon.toString() else "") }

    Column(
        modifier = Modifier.padding(start = 40.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value         = cityText,
            onValueChange = { cityText = it },
            label         = { Text("City name") },
            singleLine    = true,
            modifier      = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value         = latText,
                onValueChange = { latText = it },
                label         = { Text("Latitude") },
                singleLine    = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier      = Modifier.weight(1f),
            )
            OutlinedTextField(
                value         = lonText,
                onValueChange = { lonText = it },
                label         = { Text("Longitude") },
                singleLine    = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier      = Modifier.weight(1f),
            )
        }
        Button(
            onClick = {
                val latF = latText.toFloatOrNull() ?: 0f
                val lonF = lonText.toFloatOrNull() ?: 0f
                onSave(latF, lonF, cityText)
            },
            modifier = Modifier.align(Alignment.End),
        ) { Text("Save") }
    }
}

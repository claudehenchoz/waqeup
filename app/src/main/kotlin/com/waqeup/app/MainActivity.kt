package com.waqeup.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.waqeup.app.ui.home.HomeScreen
import com.waqeup.app.ui.settings.SettingsScreen
import com.waqeup.app.ui.theme.WaqeupTheme

class MainActivity : ComponentActivity() {

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* permission result — alarm still works without notification on older API */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent {
            WaqeupTheme { AppNavGraph() }
        }
    }
}

@Composable
private fun AppNavGraph(nav: NavHostController = rememberNavController()) {
    NavHost(navController = nav, startDestination = "home") {
        composable("home") {
            HomeScreen(onNavigateToSettings = { nav.navigate("settings") })
        }
        composable("settings") {
            SettingsScreen(onBack = { nav.popBackStack() })
        }
    }
}

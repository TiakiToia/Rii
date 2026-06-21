package com.remotehub.android.presentation

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.remotehub.android.presentation.devicelist.DeviceListScreen
import com.remotehub.android.presentation.remote.RemoteControlScreen
import com.remotehub.android.presentation.theme.RemoteHubTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            RemoteHubTheme {
                RemoteHubNavHost()
            }
        }
    }
}

/**
 * NOTE: foldable-aware layout (multi-pane device list + remote shown together
 * on unfolded screens) should be added here via WindowSizeClass once there's
 * more than this one screen pair to lay out side by side — see
 * ARCHITECTURE.md §7, foldable layouts.
 */
@Composable
private fun RemoteHubNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "deviceList") {
        composable("deviceList") {
            DeviceListScreen(
                onDeviceSelected = { device -> navController.navigate("remote/${device.id}") }
            )
        }
        composable(
            route = "remote/{deviceId}",
            arguments = listOf(navArgument("deviceId") { type = NavType.StringType }),
        ) {
            RemoteControlScreen()
        }
    }
}

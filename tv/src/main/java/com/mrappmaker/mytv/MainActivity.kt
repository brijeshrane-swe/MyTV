package com.mrappmaker.mytv

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.mrappmaker.mytv.mouse.UdpCommandService
import com.mrappmaker.mytv.ui.BrowserScreen
import com.mrappmaker.mytv.ui.HomeScreen
import com.mrappmaker.mytv.ui.HomeViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * TV MainActivity — the main entry point for the Fire TV app.
 *
 * Mouse cursor is handled natively by Fire TV via Bluetooth HID.
 * No custom cursor overlay or MotionEvent injection needed.
 * Only starts the UdpCommandService for receiving ADD_LINK commands.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Start the UDP command service (for ADD_LINK from mobile)
        startService(Intent(this, UdpCommandService::class.java))
        enableEdgeToEdge()
        setContent {
            MainNavigation()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        stopService(Intent(this, UdpCommandService::class.java))
    }
}

@Composable
fun MainNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home",
        modifier = Modifier.fillMaxSize().safeDrawingPadding()
    ) {
        composable("home") {
            val viewModel: HomeViewModel = hiltViewModel()
            HomeScreen(
                viewModel = viewModel,
                onWebsiteClick = { url ->
                    val encodedUrl = URLEncoder.encode(url, StandardCharsets.UTF_8.toString())
                    navController.navigate("browser/$encodedUrl")
                }
            )
        }
        composable(
            route = "browser/{url}",
            arguments = listOf(navArgument("url") { type = NavType.StringType })
        ) { backStackEntry ->
            val url = backStackEntry.arguments?.getString("url") ?: ""
            BrowserScreen(url = url)
        }
    }
}

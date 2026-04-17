package com.cloneapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.cloneapp.ui.screens.AppPickerScreen
import com.cloneapp.ui.screens.HomeScreen
import com.cloneapp.ui.screens.PermissionsScreen
import com.cloneapp.ui.screens.hasLocationPermission
import com.cloneapp.ui.theme.CloneAppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CloneAppTheme {
                val context = LocalContext.current
                var permissionsGranted by rememberSaveable {
                    mutableStateOf(hasLocationPermission(context))
                }

                if (!permissionsGranted) {
                    PermissionsScreen(
                        onPermissionsGranted = { permissionsGranted = true }
                    )
                } else {
                    val navController = rememberNavController()
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                    ) {
                        composable("home") {
                            HomeScreen(
                                onNavigateToAppPicker = {
                                    navController.navigate("picker")
                                },
                            )
                        }
                        composable("picker") {
                            AppPickerScreen(
                                onNavigateBack = { navController.popBackStack() },
                            )
                        }
                    }
                }
            }
        }
    }
}

package com.has.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.compose.*
import com.has.android.theme.*
import com.has.android.ui.admin.AdminScreen
import com.has.android.ui.main.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            HasTheme {
                HASApp()
            }
        }
    }
}

@Composable
fun HASApp() {
    val navController = rememberNavController()
    val currentEntry  by navController.currentBackStackEntryAsState()
    val currentRoute  = currentEntry?.destination?.route ?: "main"

    Scaffold(
        containerColor = Surface,
        bottomBar = {
            NavigationBar(
                containerColor = Surface2,
                tonalElevation = 0.dp,
            ) {
                NavigationBarItem(
                    selected = currentRoute == "main",
                    onClick  = { navController.navigate("main") { launchSingleTop = true } },
                    icon     = { Icon(Icons.Default.DirectionsBus, null) },
                    label    = {
                        Text("Departures", fontSize = 10.sp, letterSpacing = 1.sp)
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor       = Amber,
                        selectedTextColor       = Amber,
                        unselectedIconColor     = TextDim,
                        unselectedTextColor     = TextDim,
                        indicatorColor          = Surface3,
                    ),
                )
                NavigationBarItem(
                    selected = currentRoute == "admin",
                    onClick  = { navController.navigate("admin") { launchSingleTop = true } },
                    icon     = { Icon(Icons.Default.Settings, null) },
                    label    = {
                        Text("Routes", fontSize = 10.sp, letterSpacing = 1.sp)
                    },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor       = Amber,
                        selectedTextColor       = Amber,
                        unselectedIconColor     = TextDim,
                        unselectedTextColor     = TextDim,
                        indicatorColor          = Surface3,
                    ),
                )
            }
        },
    ) { innerPadding ->
        NavHost(
            navController    = navController,
            startDestination = "main",
            modifier         = Modifier.padding(innerPadding),
        ) {
            composable("main")  { MainScreen() }
            composable("admin") { AdminScreen() }
        }
    }
}

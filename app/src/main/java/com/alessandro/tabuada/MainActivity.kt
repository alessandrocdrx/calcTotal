package com.alessandro.tabuada

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.alessandro.tabuada.ui.screens.HomeScreen
import com.alessandro.tabuada.ui.screens.ResultScreen
import com.alessandro.tabuada.ui.screens.SettingsScreen
import com.alessandro.tabuada.ui.screens.SetupScreen
import com.alessandro.tabuada.ui.screens.StatsScreen
import com.alessandro.tabuada.ui.screens.TrainingScreen
import com.alessandro.tabuada.ui.theme.TabuadaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { TabuadaTheme { AppNav() } }
    }
}

@Composable
fun AppNav() {
    val nav = rememberNavController()
    NavHost(nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                onTrain = { nav.navigate("setup") },
                onStartDirect = { nav.navigate("training") },
                onStats = { nav.navigate("stats") },
                onSettings = { nav.navigate("settings") },
            )
        }
        composable("setup") {
            SetupScreen(onBack = { nav.popBackStack() }, onStart = { nav.navigate("training") })
        }
        composable("training") {
            TrainingScreen(
                onFinished = { id ->
                    if (id > 0) nav.navigate("result/$id") { popUpTo("training") { inclusive = true } }
                    else nav.popBackStack()
                },
            )
        }
        composable("result/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            ResultScreen(
                sessionId = entry.arguments?.getLong("id") ?: 0,
                onBack = { nav.popBackStack() },
                onTrainAgain = { nav.navigate("training") { popUpTo("result/{id}") { inclusive = true } } },
                onStats = { nav.navigate("stats") },
            )
        }
        composable("stats") {
            StatsScreen(onBack = { nav.popBackStack() }, onOpenSession = { nav.navigate("result/$it") })
        }
        composable("settings") {
            SettingsScreen(onBack = { nav.popBackStack() })
        }
    }
}

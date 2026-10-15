package com.alessandro.tabuada

import androidx.navigation.NavOptionsBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavController
import androidx.lifecycle.Lifecycle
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

/** Navega só se a tela atual estiver ativa: evita abrir a mesma tela duas vezes com toque duplo. */
private fun NavController.go(route: String, builder: NavOptionsBuilder.() -> Unit = {}) {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) navigate(route, builder)
}

/** Volta só se a tela atual estiver ativa (toque duplo no "voltar" não pode fechar duas telas). */
private fun NavController.back() {
    if (currentBackStackEntry?.lifecycle?.currentState == Lifecycle.State.RESUMED) popBackStack()
}

@Composable
fun AppNav(nav: NavHostController = rememberNavController()) {
    NavHost(nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                onTrain = { nav.go("setup") },
                onStartDirect = { nav.go("training") },
                onStats = { nav.go("stats") },
                onSettings = { nav.go("settings") },
            )
        }
        composable("setup") {
            // Ao começar, a escolha sai da pilha: terminar ou sair do treino volta para o início.
            SetupScreen(onBack = { nav.back() }, onStart = { nav.go("training") { popUpTo("home") } })
        }
        composable("training") {
            TrainingScreen(
                onFinished = { id ->
                    if (id > 0) nav.navigate("result/$id") { popUpTo("training") { inclusive = true } }
                    else nav.popBackStack("home", inclusive = false)
                },
            )
        }
        composable("result/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { entry ->
            ResultScreen(
                sessionId = entry.arguments?.getLong("id") ?: 0,
                onBack = { nav.back() },
                onTrainAgain = { nav.go("training") { popUpTo("result/{id}") { inclusive = true } } },
                onStats = { nav.go("stats") },
            )
        }
        composable("stats") {
            StatsScreen(onBack = { nav.back() }, onOpenSession = { nav.go("result/$it") })
        }
        composable("settings") {
            SettingsScreen(onBack = { nav.back() })
        }
    }
}

package io.github.alessandrocdrx.calctotal

import androidx.navigation.NavOptionsBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavController
import androidx.lifecycle.Lifecycle
import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.LaunchedEffect
import io.github.alessandrocdrx.calctotal.domain.ThemeMode
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import io.github.alessandrocdrx.calctotal.ui.screens.HomeScreen
import io.github.alessandrocdrx.calctotal.ui.screens.ResultScreen
import io.github.alessandrocdrx.calctotal.ui.screens.SettingsScreen
import io.github.alessandrocdrx.calctotal.ui.screens.SetupScreen
import io.github.alessandrocdrx.calctotal.ui.screens.StatsScreen
import io.github.alessandrocdrx.calctotal.ui.screens.TrainingScreen
import io.github.alessandrocdrx.calctotal.ui.theme.CalcTotalTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as CalcTotalApp
        setContent {
            val theme = app.theme.value
            val dark = when (theme) { ThemeMode.AUTO -> isSystemInDarkTheme(); ThemeMode.CLARO -> false; ThemeMode.ESCURO -> true }
            // Ícones da barra de status acompanham o tema escolhido, não só o do celular.
            LaunchedEffect(dark) {
                val style = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(style, style)
            }
            CalcTotalTheme(theme) { AppNav() }
        }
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
                onGame = { mode ->
                    val app = nav.context.applicationContext as CalcTotalApp
                    app.settings.config = app.settings.config.copy(mode = mode)
                    nav.go("setup?jogo=true")
                },
                onStartDirect = { nav.go("training") },
                onStats = { nav.go("stats") },
                onSettings = { nav.go("settings") },
            )
        }
        composable(
            "setup?jogo={jogo}",
            arguments = listOf(navArgument("jogo") { type = NavType.BoolType; defaultValue = false }),
        ) { entry ->
            // Ao começar, a escolha sai da pilha: terminar ou sair do treino volta para o início.
            // Vindo de um jogo do Início, o modo já está escolhido e a escolha começa nas tabuadas.
            SetupScreen(
                onBack = { nav.back() }, onStart = { nav.go("training") { popUpTo("home") } },
                fromGame = entry.arguments?.getBoolean("jogo") ?: false,
            )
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
                onHome = { nav.popBackStack("home", inclusive = false) },
            )
        }
        composable("stats") {
            StatsScreen(
                onHome = { nav.popBackStack("home", inclusive = false) },
                onTrain = { nav.go("setup") { popUpTo("home") } },
                onOpenSession = { nav.go("result/$it") },
                onTrainFact = { nav.go("training") { popUpTo("home") } },
            )
        }
        composable("settings") {
            SettingsScreen(onBack = { nav.back() })
        }
    }
}

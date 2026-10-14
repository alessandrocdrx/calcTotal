package com.alessandro.tabuada.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext

val Good = Color(0xFF2E9E5B)
val Bad = Color(0xFFD64545)
val Mid = Color(0xFFE5A823)
val Untrained = Color(0x33888888)

/** Vermelho (0) -> amarelo (0.5) -> verde (1). */
fun scoreColor(score: Double): Color {
    val v = score.toFloat().coerceIn(0f, 1f)
    return if (v < 0.5f) lerp(Bad, Mid, v * 2) else lerp(Mid, Good, (v - 0.5f) * 2)
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF3D5AFE),
    secondary = Color(0xFF00897B),
    tertiary = Color(0xFFFF7043),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFF9FA8FF),
    secondary = Color(0xFF4DB6AC),
    tertiary = Color(0xFFFFAB91),
)

@Composable
fun TabuadaTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val colors = when {
        Build.VERSION.SDK_INT >= 31 -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    MaterialTheme(colorScheme = colors, content = content)
}

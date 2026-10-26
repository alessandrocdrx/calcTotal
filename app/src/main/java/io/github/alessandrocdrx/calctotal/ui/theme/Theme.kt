package io.github.alessandrocdrx.calctotal.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import io.github.alessandrocdrx.calctotal.domain.ThemeMode

val Good = Color(0xFF2F9E6E)
val Bad = Color(0xFFD9534F)
val Mid = Color(0xFFE5A823)
val Untrained = Color(0x33888888)

/** Vermelho (0) -> amarelo (0.5) -> verde (1). */
fun scoreColor(score: Double): Color {
    val v = score.toFloat().coerceIn(0f, 1f)
    return if (v < 0.5f) lerp(Bad, Mid, v * 2) else lerp(Mid, Good, (v - 0.5f) * 2)
}

/** Cores da marca, as mesmas do ícone: roxo do raio + laranja/rosa do fundo. */
val BrandOrange = Color(0xFFFFA21C)
val BrandPink = Color(0xFFFF4F7B)

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B2BE0),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9E1FF),
    onPrimaryContainer = Color(0xFF1E0063),
    secondary = Color(0xFFE8642C),
    secondaryContainer = Color(0xFFFFE3D3),
    onSecondaryContainer = Color(0xFF3A1300),
    tertiary = Color(0xFFD63A66),
    background = Color(0xFFFAF8FF),
    surface = Color(0xFFFAF8FF),
    surfaceVariant = Color(0xFFF0ECF8),
    onSurfaceVariant = Color(0xFF5E5A6B),
)
private val DarkColors = darkColorScheme(
    primary = Color(0xFFC3B1FF),
    onPrimary = Color(0xFF2A0A86),
    primaryContainer = Color(0xFF4220B0),
    onPrimaryContainer = Color(0xFFE9E1FF),
    secondary = Color(0xFFFFB68F),
    secondaryContainer = Color(0xFF6B2E0E),
    onSecondaryContainer = Color(0xFFFFE3D3),
    tertiary = Color(0xFFFF9EB6),
    background = Color(0xFF14121A),
    surface = Color(0xFF14121A),
    surfaceVariant = Color(0xFF26232F),
    onSurfaceVariant = Color(0xFFCAC4D6),
)

@Composable
fun CalcTotalTheme(theme: ThemeMode = ThemeMode.AUTO, content: @Composable () -> Unit) {
    val dark = when (theme) { ThemeMode.AUTO -> isSystemInDarkTheme(); ThemeMode.CLARO -> false; ThemeMode.ESCURO -> true }
    // Cores fixas da marca (não as do papel de parede), para o app ter identidade própria.
    val colors = if (dark) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp),
            large = RoundedCornerShape(24.dp),
        ),
        content = content,
    )
}

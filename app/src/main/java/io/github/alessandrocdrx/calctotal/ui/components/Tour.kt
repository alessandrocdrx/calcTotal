@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package io.github.alessandrocdrx.calctotal.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/** As partes do Início que o tour acende, na ordem em que aparecem. */
enum class TourSpot(val text: String) {
    PROGRESSO("⭐ Seu progresso: quantas das 100 contas você já domina, os dias seguidos 🔥, seu nível e a meta de hoje."),
    TREINO_DO_DIA("▶ A ação principal: o Treino do dia. Poucos minutos, com cada conta na hora certa de revisar. Na primeira vez, começa pelo Diagnóstico."),
    JOGOS("🎮 Jogos para treinar do seu jeito: misturado, em ordem, pontos fracos ou contra o relógio."),
    MONTAR("🛠️ Montar meu treino: escolha o treino, as tabuadas e se vai responder digitando ou falando."),
    ABAS("👇 Embaixo: Início, Treinar e Progresso. No Progresso ficam o mapa 10×10, as contas mais difíceis e as conquistas."),
    MENU("☰ No Menu: claro ou escuro, ajustes, como funciona e este tour de novo."),
}

/**
 * Tour guiado do Início, como o do geoTotal: escurece a tela, deixa só a parte da vez acesa e
 * explica em uma frase. "Próximo" avança, "Pular" fecha.
 */
@Stable
class TourState {
    var step by mutableIntStateOf(-1)
    val bounds = mutableStateMapOf<TourSpot, Rect>()
    val requesters = TourSpot.entries.associateWith { BringIntoViewRequester() }
    val running get() = step >= 0
    fun start() { step = 0 }
}

@Composable
fun rememberTourState() = remember { TourState() }

/** Marca uma parte da tela como parada do tour. */
fun Modifier.tourSpot(tour: TourState, spot: TourSpot): Modifier =
    this.bringIntoViewRequester(tour.requesters.getValue(spot))
        .onGloballyPositioned { tour.bounds[spot] = it.boundsInRoot() }

@Composable
fun TourOverlay(tour: TourState, onFinish: () -> Unit) {
    if (!tour.running) return
    val spot = TourSpot.entries[tour.step]
    val last = tour.step == TourSpot.entries.lastIndex
    // traz a parte da vez para a tela antes de acender
    LaunchedEffect(spot) { tour.requesters.getValue(spot).bringIntoView() }
    val hole = tour.bounds[spot] ?: return
    val finish = { tour.step = -1; onFinish() }
    val density = LocalDensity.current
    BoxWithConstraints(
        Modifier.fillMaxSize()
            // a tela embaixo fica parada enquanto o tour mostra
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
    ) {
        val m = with(density) { 6.dp.toPx() }
        val accent = MaterialTheme.colorScheme.primary
        Canvas(Modifier.fillMaxSize().graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)) {
            drawRect(Color.Black.copy(alpha = 0.66f))
            drawRoundRect(
                Color.Transparent, Offset(hole.left - m, hole.top - m), Size(hole.width + 2 * m, hole.height + 2 * m),
                CornerRadius(16.dp.toPx()), blendMode = BlendMode.Clear,
            )
            // contorno na cor da marca: no modo escuro só o escurecido não destaca
            drawRoundRect(
                accent, Offset(hole.left - m, hole.top - m), Size(hole.width + 2 * m, hole.height + 2 * m),
                CornerRadius(16.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()),
            )
        }
        val screenH = with(density) { maxHeight.toPx() }
        val below = hole.center.y < screenH / 2
        val balloon = @Composable {
            Card(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(18.dp),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(spot.text, style = MaterialTheme.typography.bodyLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${tour.step + 1} de ${TourSpot.entries.size}", Modifier.weight(1f),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!last) TextButton(onClick = finish) { Text("Pular") }
                        Button(onClick = { if (last) finish() else tour.step += 1 }) { Text(if (last) "Começar! 🚀" else "Próximo →") }
                    }
                }
            }
        }
        if (below) {
            Column(Modifier.fillMaxSize()) {
                Spacer(Modifier.height(with(density) { (hole.bottom + m).toDp() } + 12.dp))
                balloon()
            }
        } else {
            Box(Modifier.fillMaxSize().padding(bottom = with(density) { (screenH - hole.top + m).toDp() } + 12.dp), contentAlignment = Alignment.BottomCenter) {
                balloon()
            }
        }
    }
}

/** Boas-vindas da primeira vez: começar pelo diagnóstico, só olhar o app ou fazer o tour. */
@Composable
fun WelcomeDialog(onDiagnosis: () -> Unit, onExplore: () -> Unit, onTour: () -> Unit) {
    Dialog(onDismissRequest = onExplore) {
        Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(
                Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                CalcLogo(64.dp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Bem-vindo ao ", fontSize = 20.sp, fontWeight = FontWeight.Black)
                    BrandName(20)
                    Text("!", fontSize = 20.sp, fontWeight = FontWeight.Black)
                }
                Text("Como você quer começar?", color = MaterialTheme.colorScheme.onSurfaceVariant)
                WelcomeChoice("🩺 Diagnóstico", "Recomendado. As 55 contas uma vez cada (~4 min) para ver o que você já sabe.", onDiagnosis)
                WelcomeChoice("🎮 Olhar o app", "Veja o Início e os jogos com calma.", onExplore)
                OutlinedButton(onClick = onTour, modifier = Modifier.fillMaxWidth()) { Text("👀 Fazer um tour rápido (30 segundos)", textAlign = TextAlign.Center) }
            }
        }
    }
}

@Composable
private fun WelcomeChoice(title: String, sub: String, onClick: () -> Unit) {
    Card(
        onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
            Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
        }
    }
}

package io.github.alessandrocdrx.calctotal.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Opção escolhida em roxo, a cor da marca (o padrão do Material puxaria o laranja, marrom no escuro). */
@Composable
fun brandChipColors() = androidx.compose.material3.FilterChipDefaults.filterChipColors(
    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
)

/** Ícone de cada modo, usado no menu e na escolha do treino. */
val io.github.alessandrocdrx.calctotal.domain.Mode.icon: String
    get() = when (this) {
        io.github.alessandrocdrx.calctotal.domain.Mode.TREINO_DO_DIA -> "🌱"
        io.github.alessandrocdrx.calctotal.domain.Mode.DIAGNOSTICO -> "🩺"
        io.github.alessandrocdrx.calctotal.domain.Mode.CRESCENTE -> "📈"
        io.github.alessandrocdrx.calctotal.domain.Mode.DECRESCENTE -> "📉"
        io.github.alessandrocdrx.calctotal.domain.Mode.CADA_TABUADA_ALEATORIA -> "🎲"
        io.github.alessandrocdrx.calctotal.domain.Mode.TODAS_ALEATORIAS -> "🌀"
        io.github.alessandrocdrx.calctotal.domain.Mode.SO_ERROS_EM_ORDEM -> "🩹"
        io.github.alessandrocdrx.calctotal.domain.Mode.MAIS_ERRADOS_ALEATORIO -> "🎯"
        io.github.alessandrocdrx.calctotal.domain.Mode.MAIS_LENTOS -> "🐢"
        io.github.alessandrocdrx.calctotal.domain.Mode.TREINO_INTELIGENTE -> "🧠"
        io.github.alessandrocdrx.calctotal.domain.Mode.CONTRA_O_RELOGIO -> "⏱️"
        io.github.alessandrocdrx.calctotal.domain.Mode.PERSONALIZADO -> "✏️"
    }

@Composable
fun StatTile(label: String, value: String, modifier: Modifier = Modifier, sub: String? = null) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FitText(value, MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold))
            if (sub != null) Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

/** Texto de uma linha que diminui a fonte até caber (números grandes em telas pequenas ou fonte grande). */
@Composable
fun FitText(text: String, style: androidx.compose.ui.text.TextStyle, modifier: Modifier = Modifier) {
    var scale by androidx.compose.runtime.remember(text) { androidx.compose.runtime.mutableFloatStateOf(1f) }
    Text(
        text, modifier, style = style.copy(fontSize = style.fontSize * scale), maxLines = 1, softWrap = false,
        onTextLayout = { if (it.didOverflowWidth && scale > 0.5f) scale *= 0.9f },
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text, modifier = modifier.padding(top = 16.dp, bottom = 8.dp),
        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
    )
}

/** Linha "rótulo | barra | valor". */
@Composable
fun BarRow(label: String, fraction: Float, value: String, color: Color, modifier: Modifier = Modifier, labelWidth: Int = 56) {
    Row(modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.width(labelWidth.dp), style = MaterialTheme.typography.bodyMedium, maxLines = 1, softWrap = false)
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
        )
        Text(value, Modifier.width(112.dp).padding(start = 8.dp), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End)
    }
}

/** Gráfico de linha simples. [values] com null = sem dado. */
@Composable
fun LineChart(
    values: List<Float?>,
    labels: List<String>,
    color: Color,
    modifier: Modifier = Modifier,
    minY: Float? = null,
    maxY: Float? = null,
    format: (Float) -> String,
) {
    val present = values.filterNotNull()
    if (present.isEmpty()) {
        Text("Sem dados ainda", modifier.padding(8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        return
    }
    val lo = minY ?: present.min()
    val hi = (maxY ?: present.max()).let { if (it - lo < 1e-3f) lo + 1f else it }
    val grid = MaterialTheme.colorScheme.outlineVariant
    Column(modifier) {
        Row {
            Column(Modifier.height(140.dp).width(44.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Text(format(hi), style = MaterialTheme.typography.labelSmall)
                Text(format(lo), style = MaterialTheme.typography.labelSmall)
            }
            Canvas(Modifier.weight(1f).height(140.dp)) {
                val n = values.size
                val stepX = if (n <= 1) 0f else size.width / (n - 1)
                fun y(v: Float) = size.height - (v - lo) / (hi - lo) * size.height
                drawLine(grid, Offset(0f, 0f), Offset(size.width, 0f))
                drawLine(grid, Offset(0f, size.height), Offset(size.width, size.height))
                val path = Path()
                var started = false
                values.forEachIndexed { i, v ->
                    if (v == null) return@forEachIndexed
                    val p = Offset(if (n <= 1) size.width / 2 else i * stepX, y(v))
                    if (!started) { path.moveTo(p.x, p.y); started = true } else path.lineTo(p.x, p.y)
                    drawCircle(color, 4.dp.toPx(), p)
                }
                drawPath(path, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        if (labels.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(start = 44.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(labels.first(), style = MaterialTheme.typography.labelSmall)
                if (labels.size > 1) Text(labels.last(), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** Colunas verticais simples (ex.: perguntas por dia, por hora). */
@Composable
fun ColumnChart(values: List<Float>, labels: List<String>, color: Color, modifier: Modifier = Modifier) {
    val max = values.maxOrNull()?.takeIf { it > 0 } ?: 1f
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().height(100.dp)) {
            val n = values.size
            if (n == 0) return@Canvas
            val slot = size.width / n
            val w = slot * 0.7f
            values.forEachIndexed { i, v ->
                val h = v / max * size.height
                drawRoundRect(
                    color, topLeft = Offset(i * slot + (slot - w) / 2, size.height - h),
                    size = androidx.compose.ui.geometry.Size(w, h),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()),
                )
            }
        }
        Row(Modifier.fillMaxWidth()) {
            labels.forEach {
                Text(
                    it, Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center,
                    fontSize = 9.sp, maxLines = 1, softWrap = false, overflow = androidx.compose.ui.text.style.TextOverflow.Visible,
                )
            }
        }
    }
}

/** Bolinhas verdes/vermelhas com o histórico de tentativas. */
@Composable
fun HistoryDots(history: List<Boolean>, good: Color, bad: Color, max: Int = 20) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        history.takeLast(max).forEach {
            Box(Modifier.size(10.dp).clip(CircleShape).background(if (it) good else bad))
        }
    }
}

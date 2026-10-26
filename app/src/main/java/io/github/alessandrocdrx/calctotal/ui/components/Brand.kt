package io.github.alessandrocdrx.calctotal.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.IconButton
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.alessandrocdrx.calctotal.domain.ThemeMode

/**
 * Logo do calcTotal, o mesmo do ícone: um C branco abraçando uma carinha feita com os quatro sinais
 * (olhos + e ×, boca é o − sorrindo, bochechas são os pontinhos do ÷). Desenhado num quadro de 512.
 */
@Composable
fun CalcLogo(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size).semantics { contentDescription = "calcTotal" }) {
        val k = this.size.width / 512f
        fun p(x: Float, y: Float) = Offset(x * k, y * k)
        drawRoundRect(
            Brush.linearGradient(listOf(Color(0xFF6A35F0), Color(0xFF4A1FC4), Color(0xFF2A0F7A)), Offset.Zero, p(512f, 512f)),
            size = this.size, cornerRadius = CornerRadius(112f * k),
        )
        // C: arco de raio 160 aberto 40° para cada lado da direita
        drawArc(Color.White, 40f, 280f, false, p(96f, 96f), Size(320f * k, 320f * k), style = Stroke(64f * k, cap = StrokeCap.Round))
        val s = Stroke(24f * k, cap = StrokeCap.Round)
        val green = Color(0xFF5EE69A)
        drawLine(green, p(208f, 186f), p(208f, 242f), s.width, StrokeCap.Round)
        drawLine(green, p(180f, 214f), p(236f, 214f), s.width, StrokeCap.Round)
        val gold = Brush.linearGradient(listOf(Color(0xFFFFE08A), Color(0xFFFFB703), Color(0xFFFB8500)), p(274f, 193f), p(314f, 233f))
        drawLine(gold, p(274f, 193f), p(314f, 233f), s.width, StrokeCap.Round)
        drawLine(gold, p(314f, 193f), p(274f, 233f), s.width, StrokeCap.Round)
        val smile = Path().apply { moveTo(200f * k, 282f * k); quadraticTo(252f * k, 338f * k, 304f * k, 282f * k) }
        drawPath(smile, Color(0xFFFF7A8A), style = s)
        drawCircle(Color(0xFFFFB3D1), 14f * k, p(178f, 270f))
        drawCircle(Color(0xFFFFB3D1), 14f * k, p(330f, 270f))
    }
}

/** "calc" na cor do texto e "Total" na cor da marca, como o geoTotal. */
@Composable
fun BrandName(fontSize: Int = 22) {
    Text(
        buildAnnotatedString {
            append("calc")
            withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append("Total") }
        },
        fontSize = fontSize.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp, maxLines = 1,
    )
}

@Composable
fun BrandTitle() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        CalcLogo(30.dp)
        Spacer(Modifier.width(8.dp))
        BrandName()
    }
}

/**
 * Barra de topo das telas internas, com a mesma letra do "calcTotal" do Início: título grosso e
 * "←" que volta. Assim todas as telas parecem do mesmo app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenTopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable RowScope.() -> Unit = {}) {
    TopAppBar(
        title = { Text(title, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp, maxLines = 1) },
        navigationIcon = { if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
        actions = actions,
    )
}

/** Botão "☰ Menu" do topo: com a palavra escrita, para ninguém ficar em dúvida. */
@Composable
fun MenuButton(modifier: Modifier = Modifier, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.padding(end = 8.dp).then(modifier).heightIn(min = 40.dp)) {
        Icon(Icons.Default.Menu, null, Modifier.size(20.dp))
        Spacer(Modifier.width(6.dp))
        Text("Menu", fontWeight = FontWeight.Bold)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeChooser(current: ThemeMode, onChange: (ThemeMode) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        ThemeMode.entries.forEachIndexed { i, t ->
            SegmentedButton(
                selected = current == t, onClick = { onChange(t) },
                shape = SegmentedButtonDefaults.itemShape(i, ThemeMode.entries.size),
                icon = {},
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                    activeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ),
            ) { Text(when (t) { ThemeMode.AUTO -> "◐ Auto"; ThemeMode.CLARO -> "☀ Claro"; ThemeMode.ESCURO -> "☾ Escuro" }, maxLines = 1) }
        }
    }
}

/** Gaveta do Menu: aparência, ajustes, como funciona e sobre. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuSheet(
    theme: ThemeMode,
    onTheme: (ThemeMode) -> Unit,
    onSettings: () -> Unit,
    onHow: () -> Unit,
    onTour: () -> Unit,
    onAbout: () -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Menu", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text("APARÊNCIA", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            ThemeChooser(theme, onTheme)
            Spacer(Modifier.height(2.dp))
            MenuRow("⚙️", "Ajustes", "Meta do dia, sons, voz e lembrete", onSettings)
            MenuRow("💡", "Como funciona", "Por que o treino do dia ajuda a decorar", onHow)
            MenuRow("👀", "Tour rápido", "Passeio de 30 segundos pelos botões", onTour)
            MenuRow("ℹ️", "Sobre o calcTotal", "Versão, autor e créditos", onAbout)
        }
    }
}

@Composable
fun MenuRow(icon: String, title: String, sub: String, onClick: () -> Unit) {
    Card(
        onClick = onClick, modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(18.dp),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(icon, fontSize = 22.sp)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(sub, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("›", fontSize = 26.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
fun HowItWorksDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Como funciona") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Primeiro, o Diagnóstico passa por todas as contas uma vez para ver o que você já sabe.")
                Text("Depois, o Treino do dia traz as contas na hora certa: a que você erra volta logo, a que você acerta rápido volta dias depois. Revisar pouco antes de esquecer é o que faz a conta ficar na memória.")
                Text("Os Jogos são para treinar do seu jeito, quando quiser.")
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Entendi") } },
    )
}

@Composable
fun AboutDialog(version: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CalcLogo(72.dp)
                BrandName(26)
                // Mesmo padrão do "Sobre" do geoTotal: subtítulo e versão, autor, o que o app promete e créditos.
                Text("Tabuada e Cálculo · versão $version", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(buildAnnotatedString { append("Criado por "); withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append("alessandrocdrx") }; append(".") })
                Text("Sem anúncios, sem cadastro e funciona sem internet.", textAlign = TextAlign.Center)
                Text(
                    "Créditos: reconhecimento de voz e leitura em voz alta do próprio Android.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
                )
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Fechar") } },
    )
}

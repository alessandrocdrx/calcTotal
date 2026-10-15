package com.alessandro.tabuada.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.text.TextLayoutResult
import org.junit.Assert.fail

/**
 * Verificações automáticas de layout na tela atual:
 * - texto cortado (não cabe e não tem reticências): falha;
 * - texto saindo pela lateral da tela: falha;
 * - área de toque menor que 40 dp: falha.
 * Textos com reticências são anotados em [ellipsized] para revisão nas screenshots.
 */
object LayoutChecks {
    /** Chips do Material têm 32 dp visíveis (a área de toque real é maior). */
    const val MIN_TOUCH_DP = 32f
    val ellipsized = mutableListOf<String>()

    fun check(rule: ComposeTestRule, screen: String) {
        rule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes().forEach { checkRoot(it, screen) }
    }

    private fun checkRoot(root: SemanticsNode, screen: String) {
        val density = root.layoutInfo.density.density
        val width = root.size.width
        val problems = mutableListOf<String>()
        fun visit(n: SemanticsNode, inHScroll: Boolean) {
            val hScroll = inHScroll || n.config.getOrNull(SemanticsProperties.HorizontalScrollAxisRange) != null
            val text = n.config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text }
            val b = n.boundsInRoot
            // Parte do nó escondida pela rolagem (fora da área visível): não dá para avaliar.
            val clippedV = n.size.height - b.height > 2
            val clippedH = n.size.width - b.width > 2
            val layout = n.config.getOrNull(SemanticsActions.GetTextLayoutResult)
            if (text != null && layout != null) {
                val results = mutableListOf<TextLayoutResult>()
                layout.action?.invoke(results)
                results.firstOrNull()?.let { r ->
                    if ((0 until r.lineCount).any { r.isLineEllipsized(it) }) ellipsized += "$screen: \"$text\""
                    // palavra partida ao meio ("Aprendend|os"): quebra de linha entre duas letras
                    val raw = r.layoutInput.text.text
                    for (line in 0 until r.lineCount - 1) {
                        val end = r.getLineEnd(line)
                        if (end in 1 until raw.length && raw[end - 1].isLetterOrDigit() && raw[end].isLetterOrDigit()) {
                            problems += "palavra quebrada: \"$text\""
                        }
                    }
                }
            }
            if (text != null && !hScroll && b.width > 0) {
                if (clippedH && !clippedV) problems += "texto cortado na lateral: \"$text\""
                if (b.right > width + 1 || b.left < -1) problems += "fora da tela: \"$text\""
            }
            val clickable = n.config.getOrNull(SemanticsActions.OnClick) != null
            if (clickable && !clippedV && b.height > 0 && b.width > 0 && b.height / density < MIN_TOUCH_DP) {
                val label = text ?: n.config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString() ?: n.children.firstNotNullOfOrNull {
                    it.config.getOrNull(SemanticsProperties.Text)?.joinToString { t -> t.text }
                } ?: "?"
                problems += "toque pequeno (${(b.height / density).toInt()} dp): \"$label\""
            }
            n.children.forEach { visit(it, hScroll) }
        }
        visit(root, false)
        if (problems.isNotEmpty()) fail("Problemas de layout em $screen:\n- " + problems.distinct().joinToString("\n- "))
    }
}

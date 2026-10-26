package com.alessandro.tabuada.domain

import java.text.Normalizer

/** Interpreta números falados em português ("cinquenta e quatro", "54", "cem"). */
object NumberParser {

    sealed interface Result {
        data class Number(val value: Int) : Result
        data object Skip : Result
        data object Nothing : Result
    }

    private val units = mapOf(
        "zero" to 0, "um" to 1, "uma" to 1, "dois" to 2, "duas" to 2, "tres" to 3, "treis" to 3, "quatro" to 4,
        "cinco" to 5, "seis" to 6, "meia" to 6, "sete" to 7, "oito" to 8, "nove" to 9, "dez" to 10, "des" to 10,
        "onze" to 11, "doze" to 12, "treze" to 13, "catorze" to 14, "quatorze" to 14, "quinze" to 15,
        "dezesseis" to 16, "dezasseis" to 16, "dezessete" to 17, "dezassete" to 17, "dezoito" to 18,
        "dezenove" to 19, "dezanove" to 19,
    )
    private val tens = mapOf(
        "vinte" to 20, "trinta" to 30, "quarenta" to 40, "cinquenta" to 50, "sessenta" to 60,
        "setenta" to 70, "oitenta" to 80, "noventa" to 90,
    )
    private val hundreds = mapOf("cem" to 100, "sem" to 100, "cento" to 100)

    private val skipPhrases = listOf("nao sei", "pular", "pula", "passo", "proxima", "sei la")

    private fun normalize(text: String): String =
        Normalizer.normalize(text.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("(\\d)[.,](\\d)"), "$1$2") // "1.000" -> "1000"
            .replace(Regex("[^a-z0-9]+"), " ")
            .replace(Regex("(\\d)([a-z])"), "$1 $2")
            .replace(Regex("([a-z])(\\d)"), "$1 $2")
            .trim()

    /** Todos os números encontrados, na ordem em que foram falados. */
    fun numbers(text: String): List<Int> {
        val tokens = normalize(text).split(" ").filter { it.isNotBlank() }
        val out = mutableListOf<Int>()
        var current: Int? = null
        // nível do último componente: 3 = centena, 2 = dezena, 1 = unidade (0..19)
        var lastLevel = 0

        fun flush() {
            current?.let { out += it }
            current = null
            lastLevel = 0
        }

        for (t in tokens) {
            when {
                t.all { it.isDigit() } -> {
                    val d = t.toIntOrNull()
                    // "cinquenta e 6": o reconhecedor às vezes mistura palavra e dígito
                    if (d != null && d in 1..9 && current != null && lastLevel == 2) {
                        current = current!! + d; lastLevel = 1
                    } else {
                        flush()
                        d?.let { out += it }
                    }
                }
                t in hundreds -> {
                    flush(); current = 100; lastLevel = 3
                }
                t in tens -> {
                    val v = tens.getValue(t)
                    if (current != null && lastLevel == 3) { current = current!! + v; lastLevel = 2 }
                    else { flush(); current = v; lastLevel = 2 }
                }
                t in units -> {
                    val v = units.getValue(t)
                    if (current != null && (lastLevel == 3 || (lastLevel == 2 && v in 1..9))) {
                        current = current!! + v; lastLevel = 1
                    } else {
                        flush(); current = v; lastLevel = 1
                    }
                }
                t == "e" -> Unit // conector ("cinquenta e quatro")
                else -> flush()
            }
        }
        flush()
        return out
    }

    /**
     * A resposta é o último número dito — assim "sete vezes oito, cinquenta e seis" vira 56.
     */
    /**
     * Confere contra a resposta esperada: vale se for o último número ou se ela aparecer no meio
     * de outras palavras ("isso, cinquenta e seis, isso") — exceto quando coincide com um fator
     * da conta, que pode ter sido só a pergunta repetida.
     */
    fun matches(text: String, expected: Int, a: Int, b: Int): Boolean {
        val nums = numbers(text)
        if (nums.isEmpty()) return false
        return nums.last() == expected || (expected in nums && expected != a && expected != b)
    }

    /**
     * Resposta errada que já dá para cravar no meio da fala (sem esperar o microfone terminar),
     * como no teclado. Não crava quando o número ainda pode virar a resposta certa ("vinte" →
     * "vinte e um", "cento" → "cento e…") nem quando é um fator (pode ser a pergunta repetida).
     */
    fun wrongSoFar(text: String, expected: Int, a: Int, b: Int): Int? {
        val n = numbers(text).lastOrNull() ?: return null
        if (n == expected || n == a || n == b) return null
        val canGrow = (n % 10 == 0 && expected in (n + 1)..(n + 9)) || (n == 100 && expected > 100)
        return if (canGrow) null else n
    }

    /**
     * No teclado a resposta vai sozinha, sem "OK": quando chega na quantidade de dígitos da resposta
     * ou quando o que foi digitado já não tem como virar a resposta (erro na hora, como na voz).
     */
    fun typedReady(typed: String, expected: Int): Boolean {
        if (typed.isEmpty()) return false
        val e = expected.toString()
        return typed.length >= e.length || !e.startsWith(typed)
    }

    fun parse(text: String): Result {
        val norm = normalize(text)
        val nums = numbers(text)
        if (nums.isNotEmpty()) return Result.Number(nums.last())
        if (skipPhrases.any { norm.contains(it) }) return Result.Skip
        return Result.Nothing
    }
}

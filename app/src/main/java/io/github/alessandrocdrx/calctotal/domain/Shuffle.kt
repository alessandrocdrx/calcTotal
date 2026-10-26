package io.github.alessandrocdrx.calctotal.domain

import kotlin.random.Random

/**
 * Embaralhamento que *parece* aleatório. Um sorteio puro às vezes junta 7 × 3 e 7 × 4, repete a
 * tabuada ou o resultado em seguida, e ao jogar de novo pode começar igual. Aqui cada sorteio tenta
 * várias ordens e fica com a que menos tem esses "padrões" — continua imprevisível, mas bem misturado.
 */
object Shuffle {
    private const val TRIES = 40
    /** Ao jogar de novo, as primeiras contas da última vez ficam fora do começo. */
    const val OPENING = 5

    /** Custo de colocar [y] logo depois de [x] (distância 1) ou duas posições depois (distância 2). */
    fun cost(x: Fact, y: Fact, distance: Int = 1): Int {
        if (distance == 2) return if (x == y || x == Learning.partner(y)) 6 else if (shares(x, y)) 2 else 0
        var c = 0
        if (x == y || x == Learning.partner(y)) c += 100
        if (shares(x, y)) {
            c += 10
            // 7 × 3 e depois 7 × 4: parece em ordem
            if (abs(x.a - y.a) + abs(x.b - y.b) == 1 || abs(x.a - y.b) + abs(x.b - y.a) == 1) c += 4
        }
        if (x.answer == y.answer) c += 5
        return c
    }

    private fun shares(x: Fact, y: Fact) = x.a == y.a || x.a == y.b || x.b == y.a || x.b == y.b
    private fun abs(v: Int) = kotlin.math.abs(v)

    /**
     * Mistura [items]. [before] são as últimas contas já perguntadas (para emendar sem repetir) e
     * [avoidOpening] são contas que não devem aparecer nas [OPENING] primeiras posições.
     */
    fun <T> mix(
        items: List<T>,
        random: Random,
        before: List<Fact> = emptyList(),
        avoidOpening: Set<Fact> = emptySet(),
        fact: (T) -> Fact,
    ): List<T> {
        if (items.size <= 1) return items.toList()
        // A primeira conta é sorteada à parte: senão a conta "mais difícil de encaixar" (que divide
        // fator com quase todas) sempre iria para o começo, onde não tem vizinha.
        val okFirst = items.filter { fact(it).let { f -> f !in avoidOpening && Learning.partner(f) !in avoidOpening } }
        val first = (okFirst.ifEmpty { items }).let { c ->
            val p = before.lastOrNull() ?: return@let c.random(random)
            val low = c.minOf { cost(p, fact(it)) }
            c.filter { cost(p, fact(it)) == low }.random(random)
        }
        val rest = items.toMutableList().apply { remove(first) }
        var best: List<T> = listOf(first) + rest
        var bestCost = Int.MAX_VALUE
        repeat(TRIES) {
            val pool = rest.shuffled(random).toMutableList()
            val out = ArrayList<T>(items.size).apply { add(first) }
            var total = 0
            while (pool.isNotEmpty()) {
                val prev1 = fact(out.last())
                val prev2 = if (out.size >= 2) fact(out[out.size - 2]) else before.lastOrNull()
                val pos = out.size
                var min = Int.MAX_VALUE
                var pick = 0
                pool.forEachIndexed { i, it ->
                    val f = fact(it)
                    var c = cost(prev1, f) + (prev2?.let { p -> cost(p, f, 2) } ?: 0)
                    if (pos < OPENING && (f in avoidOpening || Learning.partner(f) in avoidOpening)) c += 20
                    if (c < min) { min = c; pick = i }
                }
                total += min
                out += pool.removeAt(pick)
            }
            if (total < bestCost) { bestCost = total; best = out }
            if (bestCost == 0) return best
        }
        return best
    }

    fun facts(items: List<Fact>, random: Random, before: List<Fact> = emptyList(), avoidOpening: Set<Fact> = emptySet()) =
        mix(items, random, before, avoidOpening) { it }

    /**
     * Escolhe [count] contas de [items] sem viciar: as que ficaram de fora da última vez ([recent])
     * têm prioridade, para que jogar de novo traga contas diferentes.
     */
    fun pick(items: List<Fact>, count: Int, random: Random, recent: Set<Fact>): List<Fact> {
        if (count <= 0 || count >= items.size) return items
        return items.shuffled(random).sortedBy { if (it in recent) 1 else 0 }.take(count)
    }

    /** Posição para uma conta errada voltar: no meio do que falta, nunca logo em seguida. */
    fun retryIndex(queueSize: Int, random: Random): Int =
        if (queueSize <= 2) queueSize else random.nextInt(queueSize / 2 + 1, queueSize + 1).coerceAtLeast(2)
}

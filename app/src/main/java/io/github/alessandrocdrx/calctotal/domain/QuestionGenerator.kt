package io.github.alessandrocdrx.calctotal.domain

import java.time.LocalDate
import kotlin.random.Random

object QuestionGenerator {

    /** Tamanho da fila no modo contra o relógio (nunca deve acabar antes do tempo). */
    private const val SPRINT_POOL = 400

    fun generate(
        config: TrainingConfig,
        stats: Map<Fact, FactStats>,
        now: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
        memory: Map<Fact, Memory> = emptyMap(),
        today: LocalDate = LocalDate.now(),
        recent: List<Fact> = emptyList(),
    ): List<Fact> = plan(config, stats, now, random, memory, today, recent).map { it.fact }

    /**
     * Como [generate], mas diz quais contas são novas (apresentadas com dica antes de perguntar).
     * [recent] são as contas da última sessão no mesmo modo, na ordem em que vieram: jogar de novo
     * não começa igual e, quando há limite de perguntas, traz primeiro as que ficaram de fora.
     */
    fun plan(
        config: TrainingConfig,
        stats: Map<Fact, FactStats>,
        now: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
        memory: Map<Fact, Memory> = emptyMap(),
        today: LocalDate = LocalDate.now(),
        recent: List<Fact> = emptyList(),
    ): List<PlanItem> {
        val opening = recent.take(Shuffle.OPENING).toSet()
        when (config.mode) {
            Mode.TREINO_DO_DIA -> {
                val mem = Fact.ALL.associateWith { memory[it] ?: Memory(it) }
                return Learning.dailyPlan(mem, today, random = random, avoidOpening = opening).items
            }
            Mode.DIAGNOSTICO -> return Shuffle.mix(
                Learning.UNIQUE.map { f ->
                    // sorteia a ordem dos fatores para não viciar em "a × b"
                    PlanItem(if (random.nextBoolean()) f else Learning.partner(f), PlanKind.REVISAO)
                },
                random, avoidOpening = opening + opening.map(Learning::partner),
            ) { it.fact }
            else -> Unit
        }
        return facts(config, stats, now, random, recent).map { PlanItem(it, PlanKind.REVISAO) }
    }

    private fun facts(config: TrainingConfig, stats: Map<Fact, FactStats>, now: Long, random: Random, recent: List<Fact>): List<Fact> {
        val selected = config.selectedFacts()
        val selectedSet = selected.toSet()
        val recentSet = recent.toSet()
        val opening = recent.take(Shuffle.OPENING).toSet()
        val limit = { list: List<Fact> ->
            if (config.questionCount > 0) list.take(config.questionCount) else list
        }
        val mix = { list: List<Fact> -> Shuffle.facts(list, random, avoidOpening = opening) }
        return when (config.mode) {
            Mode.CRESCENTE -> selected

            Mode.DECRESCENTE -> config.tables.sortedDescending().flatMap { a ->
                (config.maxMultiplier downTo config.minMultiplier).map { b -> Fact(a, b) }
            }

            Mode.CADA_TABUADA_ALEATORIA -> {
                // a tabuada que abriu a última vez não abre de novo
                var order = config.tables.shuffled(random)
                val lastFirst = recent.firstOrNull()?.a
                if (order.size > 1 && order.first() == lastFirst) order = order.drop(1) + order.first()
                val out = mutableListOf<Fact>()
                order.forEach { a ->
                    out += Shuffle.facts((config.minMultiplier..config.maxMultiplier).map { b -> Fact(a, b) }, random, before = out.takeLast(2), avoidOpening = opening)
                }
                out
            }

            Mode.TODAS_ALEATORIAS -> mix(Shuffle.pick(selected, config.questionCount, random, recentSet))

            Mode.SO_ERROS_EM_ORDEM -> selected.filter { f ->
                val s = stats[f] ?: return@filter false
                s.wrong > 0 && s.currentStreak < 3
            }

            Mode.MAIS_ERRADOS_ALEATORIO -> {
                val candidates = selected.mapNotNull { stats[it] }.filter { it.wrong > 0 }
                    .sortedWith(compareByDescending<FactStats> { it.wrong }.thenBy { it.accuracy })
                mix(limit(candidates.map { it.fact }))
            }

            Mode.MAIS_LENTOS -> {
                val candidates = selected.mapNotNull { stats[it] }.filter { it.avgTimeMs > 0 }
                    .sortedByDescending { it.avgTimeMs }
                mix(limit(candidates.map { it.fact }))
            }

            Mode.TREINO_INTELIGENTE -> {
                val reference = stats.values.map { it.avgTimeMs }.filter { it > 0 }.median()
                val weights = selected.associateWith { f -> smartWeight(stats[f], reference, now) }
                val count = if (config.questionCount > 0) config.questionCount else selected.size
                // quem saiu da última vez pesa menos, para variar ao jogar de novo
                val w = if (count < selected.size) weights.mapValues { (f, v) -> if (f in recentSet) v * 0.5 else v } else weights
                mix(weightedSample(w, count.coerceAtMost(selected.size), random))
            }

            Mode.CONTRA_O_RELOGIO -> buildList {
                if (selected.isEmpty()) return@buildList
                while (size < SPRINT_POOL) {
                    // cada lote tem todas as contas uma vez, emendado sem repetir com o anterior
                    addAll(Shuffle.facts(selected, random, before = takeLast(2), avoidOpening = if (isEmpty()) opening else emptySet()))
                }
            }

            Mode.TREINO_DO_DIA, Mode.DIAGNOSTICO -> emptyList() // tratados em plan()

            Mode.PERSONALIZADO -> config.customFacts.filter { it in selectedSet || config.tables.isEmpty() }
                .ifEmpty { config.customFacts }
                .let(mix)
        }
    }

    /** Peso para o sorteio do treino inteligente. */
    fun smartWeight(s: FactStats?, referenceTimeMs: Long, now: Long): Double {
        if (s == null || s.attempts == 0) return 3.0
        val daysAway = ((now - s.lastSeen) / 86_400_000.0).coerceIn(0.0, 14.0)
        val slowness = if (s.avgTimeMs > 0 && referenceTimeMs > 0)
            (s.avgTimeMs.toDouble() / referenceTimeMs).coerceIn(0.5, 3.0) else 1.5
        val masteredPenalty = if (s.mastery == Mastery.DOMINADO) 0.4 else 1.0
        return (0.5 + (1 - s.recentAccuracy) * 4 + (1 - s.accuracy) * 2 + slowness + daysAway / 7) * masteredPenalty
    }

    /** Sorteio ponderado sem reposição. */
    fun <T> weightedSample(weights: Map<T, Double>, count: Int, random: Random): List<T> {
        val pool = weights.filterValues { it > 0 }.toMutableMap()
        val out = mutableListOf<T>()
        repeat(count) {
            if (pool.isEmpty()) return out
            val total = pool.values.sum()
            var r = random.nextDouble() * total
            var chosen: T = pool.keys.first()
            for ((k, w) in pool) {
                r -= w
                if (r <= 0) { chosen = k; break }
            }
            out += chosen
            pool.remove(chosen)
        }
        return out
    }
}

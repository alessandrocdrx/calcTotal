package com.alessandro.tabuada.domain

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
    ): List<Fact> = plan(config, stats, now, random, memory, today).map { it.fact }

    /** Como [generate], mas diz quais contas são novas (apresentadas com dica antes de perguntar). */
    fun plan(
        config: TrainingConfig,
        stats: Map<Fact, FactStats>,
        now: Long = System.currentTimeMillis(),
        random: Random = Random.Default,
        memory: Map<Fact, Memory> = emptyMap(),
        today: LocalDate = LocalDate.now(),
    ): List<PlanItem> {
        when (config.mode) {
            Mode.TREINO_DO_DIA -> {
                val mem = Fact.ALL.associateWith { memory[it] ?: Memory(it) }
                return Learning.dailyPlan(mem, today, random = random).items
            }
            Mode.DIAGNOSTICO -> return Learning.interleave(
                Learning.UNIQUE.shuffled(random).map { f ->
                    // sorteia a ordem dos fatores para não viciar em "a × b"
                    PlanItem(if (random.nextBoolean()) f else Learning.partner(f), PlanKind.REVISAO)
                },
            )
            else -> Unit
        }
        return facts(config, stats, now, random).map { PlanItem(it, PlanKind.REVISAO) }
    }

    private fun facts(config: TrainingConfig, stats: Map<Fact, FactStats>, now: Long, random: Random): List<Fact> {
        val selected = config.selectedFacts()
        val selectedSet = selected.toSet()
        val limit = { list: List<Fact> ->
            if (config.questionCount > 0) list.take(config.questionCount) else list
        }
        return when (config.mode) {
            Mode.CRESCENTE -> selected

            Mode.DECRESCENTE -> config.tables.sortedDescending().flatMap { a ->
                (config.maxMultiplier downTo config.minMultiplier).map { b -> Fact(a, b) }
            }

            Mode.CADA_TABUADA_ALEATORIA -> config.tables.shuffled(random).flatMap { a ->
                (config.minMultiplier..config.maxMultiplier).map { b -> Fact(a, b) }.shuffled(random)
            }

            Mode.TODAS_ALEATORIAS -> limit(selected.shuffled(random))

            Mode.SO_ERROS_EM_ORDEM -> selected.filter { f ->
                val s = stats[f] ?: return@filter false
                s.wrong > 0 && s.currentStreak < 3
            }

            Mode.MAIS_ERRADOS_ALEATORIO -> {
                val candidates = selected.mapNotNull { stats[it] }.filter { it.wrong > 0 }
                    .sortedWith(compareByDescending<FactStats> { it.wrong }.thenBy { it.accuracy })
                limit(candidates.map { it.fact }).shuffled(random)
            }

            Mode.MAIS_LENTOS -> {
                val candidates = selected.mapNotNull { stats[it] }.filter { it.avgTimeMs > 0 }
                    .sortedByDescending { it.avgTimeMs }
                limit(candidates.map { it.fact }).shuffled(random)
            }

            Mode.TREINO_INTELIGENTE -> {
                val reference = stats.values.map { it.avgTimeMs }.filter { it > 0 }.median()
                val weights = selected.associateWith { f -> smartWeight(stats[f], reference, now) }
                val count = if (config.questionCount > 0) config.questionCount else selected.size
                weightedSample(weights, count.coerceAtMost(selected.size), random)
            }

            Mode.CONTRA_O_RELOGIO -> buildList {
                if (selected.isEmpty()) return@buildList
                while (size < SPRINT_POOL) {
                    var batch = selected.shuffled(random)
                    // evita repetir a mesma conta em sequência entre um lote e outro
                    if (isNotEmpty() && batch.size > 1 && batch.first() == last()) batch = batch.drop(1) + batch.first()
                    addAll(batch)
                }
            }

            Mode.TREINO_DO_DIA, Mode.DIAGNOSTICO -> emptyList() // tratados em plan()

            Mode.PERSONALIZADO -> config.customFacts.filter { it in selectedSet || config.tables.isEmpty() }
                .ifEmpty { config.customFacts }
                .shuffled(random)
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

package io.github.alessandrocdrx.calctotal.domain

import io.github.alessandrocdrx.calctotal.data.AnswerEntity
import io.github.alessandrocdrx.calctotal.data.SessionEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.max
import kotlin.math.roundToInt

enum class Mastery(val label: String) {
    NAO_TREINADO("Não treinado"),
    FRACO("Fraco"),
    APRENDENDO("Aprendendo"),
    BOM("Bom"),
    DOMINADO("Dominado"),
}

data class FactStats(
    val fact: Fact,
    val attempts: Int = 0,
    val correct: Int = 0,
    /** Média do tempo nas respostas certas (ms). */
    val avgTimeMs: Long = 0,
    val medianTimeMs: Long = 0,
    val bestTimeMs: Long = 0,
    val lastTimeMs: Long = 0,
    val lastSeen: Long = 0,
    /** Acertos seguidos mais recentes. */
    val currentStreak: Int = 0,
    /** Acerto nas últimas 10 tentativas. */
    val recentAccuracy: Double = 0.0,
    /** Respostas erradas mais comuns: valor -> vezes. */
    val wrongAnswers: Map<Int, Int> = emptyMap(),
    /** Histórico (mais antigo -> mais novo) de acertos, para "bolinhas". */
    val history: List<Boolean> = emptyList(),
    val timeouts: Int = 0,
) {
    val wrong: Int get() = attempts - correct
    val accuracy: Double get() = if (attempts == 0) 0.0 else correct.toDouble() / attempts

    val mastery: Mastery
        get() = when {
            attempts == 0 -> Mastery.NAO_TREINADO
            attempts >= 3 && recentAccuracy >= 0.9 && avgTimeMs in 1..3000 -> Mastery.DOMINADO
            recentAccuracy >= 0.8 -> Mastery.BOM
            recentAccuracy >= 0.5 -> Mastery.APRENDENDO
            else -> Mastery.FRACO
        }

    /**
     * Quanto maior, mais fraco. Combina erro recente, erro total e lentidão.
     * [referenceTimeMs] normalmente é a mediana dos tempos médios de todas as contas.
     */
    fun weakness(referenceTimeMs: Long): Double {
        if (attempts == 0) return 0.0
        val slowness = if (avgTimeMs == 0L || referenceTimeMs == 0L) 1.0
        else (avgTimeMs.toDouble() / referenceTimeMs).coerceIn(0.0, 3.0) / 3.0
        return (1 - recentAccuracy) * 0.5 + (1 - accuracy) * 0.25 + slowness * 0.25
    }
}

data class GroupStats(
    val key: Int,
    val attempts: Int,
    val correct: Int,
    val avgTimeMs: Long,
    val mastered: Int = 0,
    /** Tempo típico (mediana) das respostas certas: não é distorcido por uma resposta muito demorada. */
    val medianTimeMs: Long = 0,
) {
    /** Com poucas respostas, a porcentagem engana: use para avisar "poucos dados". */
    val reliable: Boolean get() = attempts >= StatsCalculator.MIN_SAMPLE
    val accuracy: Double get() = if (attempts == 0) 0.0 else correct.toDouble() / attempts
}

data class DayStats(val date: LocalDate, val attempts: Int, val correct: Int, val avgTimeMs: Long) {
    val accuracy: Double get() = if (attempts == 0) 0.0 else correct.toDouble() / attempts
}

data class Confusion(val fact: Fact, val given: Int, val count: Int)

data class Overview(
    val attempts: Int = 0,
    val correct: Int = 0,
    val avgTimeMs: Long = 0,
    val medianTimeMs: Long = 0,
    val sessions: Int = 0,
    val trainingMs: Long = 0,
    val daysTrained: Int = 0,
    val currentDayStreak: Int = 0,
    val bestDayStreak: Int = 0,
    val bestAnswerStreak: Int = 0,
    val todayAttempts: Int = 0,
    val todayCorrect: Int = 0,
    val mastered: Int = 0,
) {
    val accuracy: Double get() = if (attempts == 0) 0.0 else correct.toDouble() / attempts
}

data class AllStats(
    val overview: Overview,
    val facts: Map<Fact, FactStats>,
    val tables: List<GroupStats>,
    val multipliers: List<GroupStats>,
    val days: List<DayStats>,
    val byHour: List<GroupStats>,
    val byInput: Map<String, GroupStats>,
    /** Acerto por posição na sessão (fadiga): chave = início da faixa (0, 10, 20, 30). */
    val byPosition: List<GroupStats>,
    val confusions: List<Confusion>,
    val strongest: List<FactStats>,
    val weakest: List<FactStats>,
    val referenceTimeMs: Long,
    val insights: List<String>,
    /** Acerto por modo de treino (chave = Mode.name). */
    val byMode: Map<String, GroupStats> = emptyMap(),
    /** Seg (1) a Dom (7). */
    val byWeekday: List<GroupStats> = emptyList(),
    /** Últimos 7 dias × 7 dias anteriores. */
    val lastWeek: GroupStats = GroupStats(0, 0, 0, 0),
    val prevWeek: GroupStats = GroupStats(0, 0, 0, 0),
    val fastest: AnswerEntity? = null,
    val bestSessionAccuracy: Double = 0.0,
    val longestSession: Int = 0,
    /** Estado de memória (repetição espaçada) de cada conta. */
    val memory: Map<Fact, Memory> = emptyMap(),
    val xp: Int = 0,
    val achievements: List<Achievement> = emptyList(),
    /** Contas dominadas ao fim de cada dia treinado (a curva que mostra o progresso de verdade). */
    val masteredByDay: List<Pair<LocalDate, Int>> = emptyList(),
    /** Revisões espaçadas feitas no dia certo: a taxa de acerto é quanto foi lembrado. */
    val retention: GroupStats = GroupStats(0, 0, 0, 0),
    /** Dias até dominar as 100 no ritmo das últimas 2 semanas; null se não dá para estimar. */
    val daysToMasterAll: Int? = null,
)

object StatsCalculator {
    /** Mínimo de respostas para uma porcentagem entrar em rankings e análises. */
    const val MIN_SAMPLE = 10

    fun valid(answers: List<AnswerEntity>) = answers.filter { !it.recognitionIssue }

    fun factStats(answers: List<AnswerEntity>): Map<Fact, FactStats> {
        val grouped = valid(answers).groupBy { Fact(it.a, it.b) }
        return Fact.ALL.associateWith { fact ->
            val list = grouped[fact].orEmpty().sortedBy { it.timestamp }
            if (list.isEmpty()) return@associateWith FactStats(fact)
            val correctTimes = list.filter { it.correct }.map { it.timeMs }
            val recent = list.takeLast(10)
            FactStats(
                fact = fact,
                attempts = list.size,
                correct = list.count { it.correct },
                avgTimeMs = correctTimes.averageOrZero(),
                medianTimeMs = correctTimes.median(),
                bestTimeMs = correctTimes.minOrNull() ?: 0,
                lastTimeMs = list.last().timeMs,
                lastSeen = list.last().timestamp,
                currentStreak = list.reversed().takeWhile { it.correct }.size,
                recentAccuracy = recent.count { it.correct }.toDouble() / recent.size,
                wrongAnswers = list.filter { !it.correct && it.given != null }
                    .groupingBy { it.given!! }.eachCount(),
                history = list.map { it.correct },
                timeouts = list.count { it.timedOut },
            )
        }
    }

    fun compute(
        answersAll: List<AnswerEntity>,
        sessions: List<SessionEntity>,
        zone: ZoneId = ZoneId.systemDefault(),
        today: LocalDate = LocalDate.now(zone),
    ): AllStats {
        val answers = valid(answersAll)
        val facts = factStats(answers)
        val log = ReplayLog()
        val memory = Learning.replay(answers, zone, log)
        val trained = facts.values.filter { it.attempts > 0 }
        val referenceTime = trained.map { it.avgTimeMs }.filter { it > 0 }.median()

        fun group(list: List<AnswerEntity>, key: Int, mastered: Int = 0) = GroupStats(
            key = key,
            attempts = list.size,
            correct = list.count { it.correct },
            avgTimeMs = list.filter { it.correct }.map { it.timeMs }.averageOrZero(),
            mastered = mastered,
            medianTimeMs = list.filter { it.correct }.map { it.timeMs }.median(),
        )

        val tables = (1..10).map { t ->
            group(answers.filter { it.a == t }, t, memory.values.count { it.fact.a == t && it.stage == Stage.DOMINADA })
        }
        val multipliers = (1..10).map { m ->
            group(answers.filter { it.b == m }, m, memory.values.count { it.fact.b == m && it.stage == Stage.DOMINADA })
        }

        val dateOf = { ts: Long -> Instant.ofEpochMilli(ts).atZone(zone).toLocalDate() }
        val byDate = answers.groupBy { dateOf(it.timestamp) }
        val days = byDate.toSortedMap().map { (d, l) ->
            DayStats(d, l.size, l.count { it.correct }, l.filter { it.correct }.map { it.timeMs }.averageOrZero())
        }
        val byHour = answers.groupBy { Instant.ofEpochMilli(it.timestamp).atZone(zone).hour }
            .let { m -> (0..23).map { h -> group(m[h].orEmpty(), h) } }
        val byInput = answers.groupBy { it.inputMethod }.mapValues { (_, l) -> group(l, 0) }
        val byPosition = answers.filter { !it.isRetry }
            .groupBy { (it.questionIndex / 10).coerceAtMost(3) * 10 }
            .toSortedMap().map { (k, l) -> group(l, k) }

        val confusions = answers.filter { !it.correct && it.given != null }
            .groupingBy { Triple(it.a, it.b, it.given!!) }.eachCount()
            .map { (k, c) -> Confusion(Fact(k.first, k.second), k.third, c) }
            .sortedByDescending { it.count }
            .take(10)

        val ranked = trained.sortedByDescending { it.weakness(referenceTime) }
        val weakest = ranked.filter { it.weakness(referenceTime) > 0.0 }.take(8)
        val strongest = trained.filter { it.attempts >= 2 }
            .sortedWith(compareBy<FactStats> { it.weakness(referenceTime) }.thenByDescending { it.attempts })
            .take(8)

        val trainedDates = byDate.keys.toSortedSet()
        val (currentStreak, bestStreak) = dayStreaks(trainedDates, today)
        val todays = byDate[today].orEmpty()

        val overview = Overview(
            attempts = answers.size,
            correct = answers.count { it.correct },
            avgTimeMs = answers.filter { it.correct }.map { it.timeMs }.averageOrZero(),
            medianTimeMs = answers.filter { it.correct }.map { it.timeMs }.median(),
            sessions = sessions.count { it.answered > 0 },
            trainingMs = sessions.sumOf { it.activeMs },
            daysTrained = trainedDates.size,
            currentDayStreak = currentStreak,
            bestDayStreak = bestStreak,
            bestAnswerStreak = sessions.maxOfOrNull { it.bestStreak } ?: 0,
            todayAttempts = todays.size,
            todayCorrect = todays.count { it.correct },
            mastered = memory.values.count { it.stage == Stage.DOMINADA },
        )

        val week = { from: Long, to: Long -> answers.filter { a -> dateOf(a.timestamp).let { it.isAfter(today.minusDays(from)) && !it.isAfter(today.minusDays(to)) } } }
        val stats = AllStats(
            overview, facts, tables, multipliers, days, byHour, byInput, byPosition,
            confusions, strongest, weakest, referenceTime, emptyList(),
            byMode = answers.groupBy { it.mode }.mapValues { (_, l) -> group(l, 0) },
            byWeekday = answers.groupBy { dateOf(it.timestamp).dayOfWeek.value }
                .let { m -> (1..7).map { d -> group(m[d].orEmpty(), d) } },
            lastWeek = group(week(7, 0), 0),
            prevWeek = group(week(14, 7), 0),
            fastest = answers.filter { it.correct && it.timeMs > 0 }.minByOrNull { it.timeMs },
            bestSessionAccuracy = sessions.filter { it.answered >= 10 }.maxOfOrNull { it.correctCount.toDouble() / it.answered } ?: 0.0,
            longestSession = sessions.maxOfOrNull { it.answered } ?: 0,
            memory = memory,
            xp = Gamification.xp(answers),
            achievements = Gamification.achievements(answers, sessions, memory, overview.bestDayStreak),
            masteredByDay = log.masteredByDay.toList(),
            retention = GroupStats(0, log.reviews, log.reviewsCorrect, 0),
            daysToMasterAll = daysToMasterAll(log.masteredByDay.toList(), today),
        )
        return stats.copy(insights = insights(stats))
    }

    /**
     * Projeção simples: contas dominadas ganhas nas últimas 2 semanas ÷ dias, aplicada ao que falta.
     * Sem ganho no período (ou com menos de 3 dias de histórico) não há estimativa honesta.
     */
    fun daysToMasterAll(masteredByDay: List<Pair<LocalDate, Int>>, today: LocalDate, window: Long = 14): Int? {
        if (masteredByDay.isEmpty()) return null
        val now = masteredByDay.last().second
        if (now >= 100) return 0
        val from = today.minusDays(window)
        val first = masteredByDay.first().first
        // ponto de partida: o último dia até o começo da janela; se o histórico é mais novo, parte do zero
        val base = masteredByDay.lastOrNull { !it.first.isAfter(from) }?.second ?: 0
        val span = if (first.isAfter(from)) java.time.temporal.ChronoUnit.DAYS.between(first, today) + 1 else window
        val gain = now - base
        if (span < 3 || gain <= 0) return null
        return kotlin.math.ceil((100 - now) * span.toDouble() / gain).toInt()
    }

    /** Retorna (sequência atual de dias, melhor sequência de dias). */
    fun dayStreaks(dates: Set<LocalDate>, today: LocalDate): Pair<Int, Int> {
        if (dates.isEmpty()) return 0 to 0
        val sorted = dates.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            run = if (sorted[i - 1].plusDays(1) == sorted[i]) run + 1 else 1
            best = max(best, run)
        }
        var current = 0
        var d = if (today in dates) today else today.minusDays(1)
        while (d in dates) {
            current++
            d = d.minusDays(1)
        }
        return current to best
    }

    private fun insights(s: AllStats): List<String> {
        val out = mutableListOf<String>()
        if (s.overview.attempts < 10) {
            out += "Responda pelo menos algumas dezenas de contas para as análises ficarem confiáveis."
            if (s.overview.attempts == 0) return out
        }
        val playedTables = s.tables.filter { it.reliable }
        if (playedTables.size >= 2) {
            val best = playedTables.maxWith(compareBy<GroupStats> { it.accuracy }.thenBy { -it.avgTimeMs })
            val worst = playedTables.minWith(compareBy<GroupStats> { it.accuracy }.thenBy { -it.avgTimeMs })
            out += "Sua tabuada mais forte é a do ${best.key} (${pct(best.accuracy)} de acerto, ${secs(best.medianTimeMs)} por conta)."
            if (worst.key != best.key) {
                out += "Sua tabuada mais fraca é a do ${worst.key} (${pct(worst.accuracy)} de acerto, ${secs(worst.medianTimeMs)} por conta)."
            }
            val slowest = playedTables.filter { it.avgTimeMs > 0 }.maxByOrNull { it.avgTimeMs }
            if (slowest != null && slowest.key != worst.key) {
                out += "A tabuada em que você mais demora é a do ${slowest.key} (${secs(slowest.avgTimeMs)})."
            }
        }
        val playedMult = s.multipliers.filter { it.reliable }
        if (playedMult.size >= 2) {
            val worst = playedMult.minBy { it.accuracy }
            if (worst.accuracy < 0.9) {
                out += "Multiplicar por ${worst.key} é um ponto de atenção em todas as tabuadas (${pct(worst.accuracy)} de acerto)."
            }
        }
        s.confusions.firstOrNull()?.let {
            out += "Seu erro mais comum: ${it.fact.label} = ${it.fact.answer}, mas você respondeu ${it.given} (${it.count}×)."
        }
        // Comutativas: 7×8 vs 8×7
        val asym = s.facts.values.filter { it.fact.a < it.fact.b && it.attempts >= 3 }
            .mapNotNull { f ->
                val inv = s.facts[Fact(f.fact.b, f.fact.a)] ?: return@mapNotNull null
                if (inv.attempts < 3) null else Triple(f, inv, f.accuracy - inv.accuracy)
            }
            .maxByOrNull { kotlin.math.abs(it.third) }
        if (asym != null && kotlin.math.abs(asym.third) >= 0.25) {
            val (better, worse) = if (asym.third > 0) asym.first to asym.second else asym.second to asym.first
            out += "Você acerta ${better.fact.label} (${pct(better.accuracy)}) mas erra mais ${worse.fact.label} (${pct(worse.accuracy)}) — é a mesma conta!"
        }
        val voice = s.byInput[InputMethod.VOZ.name]
        val keys = s.byInput[InputMethod.TECLADO.name]
        if (voice != null && keys != null && voice.attempts >= 10 && keys.attempts >= 10 &&
            voice.avgTimeMs > 0 && keys.avgTimeMs > 0
        ) {
            val faster = if (voice.avgTimeMs < keys.avgTimeMs) "por voz" else "digitando"
            out += "Você responde mais rápido $faster (voz ${secs(voice.avgTimeMs)} × teclado ${secs(keys.avgTimeMs)}); " +
                "acerto: voz ${pct(voice.accuracy)}, teclado ${pct(keys.accuracy)}."
        }
        val first = s.byPosition.firstOrNull { it.key == 0 }
        val late = s.byPosition.lastOrNull { it.key >= 20 && it.attempts >= 10 }
        if (first != null && late != null && first.attempts >= 10 && first.accuracy - late.accuracy >= 0.08) {
            out += "Seu acerto cai no fim das sessões (${pct(first.accuracy)} no começo × ${pct(late.accuracy)} depois da ${late.key}ª pergunta). Sessões mais curtas podem render mais."
        }
        val hours = s.byHour.filter { it.attempts >= 15 }
        if (hours.size >= 2) {
            val best = hours.maxBy { it.accuracy }
            out += "Seu melhor horário de treino tem sido por volta das ${best.key}h (${pct(best.accuracy)} de acerto)."
        }
        if (s.days.size >= 4) {
            val half = s.days.size / 2
            val old = s.days.take(half)
            val new = s.days.drop(half)
            val oldAcc = old.sumOf { it.correct }.toDouble() / max(1, old.sumOf { it.attempts })
            val newAcc = new.sumOf { it.correct }.toDouble() / max(1, new.sumOf { it.attempts })
            val oldT = old.filter { it.avgTimeMs > 0 }.map { it.avgTimeMs }.averageOrZero()
            val newT = new.filter { it.avgTimeMs > 0 }.map { it.avgTimeMs }.averageOrZero()
            if (oldT > 0 && newT > 0) {
                val delta = ((oldT - newT) * 100.0 / oldT).roundToInt()
                out += "Evolução: acerto foi de ${pct(oldAcc)} para ${pct(newAcc)} e você está " +
                    (if (delta >= 0) "$delta% mais rápido." else "${-delta}% mais lento.")
            }
        }
        val untrained = s.facts.values.count { it.attempts == 0 }
        if (untrained in 1..99) out += "Ainda há $untrained contas que você nunca respondeu."
        if (s.retention.attempts >= MIN_SAMPLE) {
            out += "Nas revisões espaçadas você lembrou ${pct(s.retention.accuracy)} das contas (${s.retention.correct} de ${s.retention.attempts}). " +
                (if (s.retention.accuracy >= 0.85) "A memória está segurando bem." else "Vale manter o treino do dia em dia para fixar.")
        }
        out += "Você já domina ${s.overview.mastered} das 100 contas (acerto rápido, até 3 s, em revisões com dias de intervalo)."
        s.daysToMasterAll?.takeIf { it > 0 }?.let {
            out += "No ritmo das últimas 2 semanas, você domina as 100 em cerca de $it ${if (it == 1) "dia" else "dias"}."
        }
        return out
    }
}

fun List<Long>.averageOrZero(): Long = if (isEmpty()) 0 else (sum() / size)

fun List<Long>.median(): Long {
    if (isEmpty()) return 0
    val s = sorted()
    return if (s.size % 2 == 1) s[s.size / 2] else (s[s.size / 2 - 1] + s[s.size / 2]) / 2
}

fun pct(v: Double): String = "${(v * 100).roundToInt()}%"

fun secs(ms: Long): String {
    if (ms <= 0) return "–"
    val tenths = ((ms + 50) / 100)
    return "${tenths / 10},${tenths % 10}s"
}

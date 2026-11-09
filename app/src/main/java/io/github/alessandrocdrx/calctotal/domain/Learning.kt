package io.github.alessandrocdrx.calctotal.domain

import io.github.alessandrocdrx.calctotal.data.AnswerEntity
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

/**
 * Método de aprendizagem, baseado no que a pesquisa sobre memória mostra que funciona:
 *
 * - **Recuperação ativa**: lembrar a resposta (e não reler) é o que fixa. Toda conta é perguntada.
 * - **Repetição espaçada** (caixas de Leitner): cada acerto rápido empurra a próxima revisão para
 *   mais longe (hoje → 1 → 3 → 7 → 14 → 30 dias); um erro volta a conta para o começo.
 * - **Fluência**: dominar é responder certo *sem calcular* — em até [FLUENT_MS]. Acerto lento
 *   não leva a conta além da caixa 3.
 * - **Poucas novidades por vez**: no máximo [MAX_NEW] contas novas por treino, apresentadas com uma
 *   dica (codificação elaborativa) e perguntadas de novo com intervalos crescentes na mesma sessão.
 * - **Intercalação**: tabuadas misturadas, evitando a mesma tabuada em sequência.
 * - **Comutatividade**: 7 × 3 e 3 × 7 são apresentadas juntas — são só 55 fatos para aprender.
 * - **Dificuldade desejável**: o treino mistura revisões difíceis com algumas fáceis (≈85% de acerto).
 */
enum class Stage(val label: String) {
    NOVA("Nova"),
    APRENDENDO("Aprendendo"),
    REVISANDO("Revisando"),
    DOMINADA("Dominada"),
}

data class Memory(
    val fact: Fact,
    /** 0 = nunca vista; 1..[Learning.MAX_BOX]. */
    val box: Int = 0,
    val due: LocalDate? = null,
    val seen: Int = 0,
    val lapses: Int = 0,
    val lastSeen: LocalDate? = null,
    val lastTimeMs: Long = 0,
    /** Última resposta errada que é resultado de outra conta (ex.: 54 para 7 × 8): a "vizinha". */
    val confusedWith: Fact? = null,
) {
    val stage: Stage
        get() = when {
            box == 0 -> Stage.NOVA
            box <= 2 -> Stage.APRENDENDO
            box < Learning.MASTERED_BOX -> Stage.REVISANDO
            else -> Stage.DOMINADA
        }

    fun isDue(today: LocalDate) = box > 0 && due != null && !due.isAfter(today)
}

/** O que o replay do histórico registra além do estado final (para as estatísticas). */
class ReplayLog {
    /** Contas dominadas ao fim de cada dia treinado. */
    val masteredByDay = sortedMapOf<LocalDate, Int>()
    /** Revisões no dia certo (ou depois) de contas já aprendidas, e quantas foram lembradas. */
    var reviews = 0
    var reviewsCorrect = 0
}

enum class PlanKind { NOVA, REVISAO, REFORCO, CONTRASTE }

data class PlanItem(val fact: Fact, val kind: PlanKind, val intro: Boolean = false)

data class DailyPlan(val items: List<PlanItem>, val due: Int, val new: Int) {
    val minutes: Int get() = ((items.size * 6) / 60).coerceAtLeast(1)
}

object Learning {
    const val FLUENT_MS = 3000L
    const val MAX_BOX = 6
    const val MASTERED_BOX = 5
    const val MAX_NEW = 4
    const val SESSION_SIZE = 24
    const val MAX_CONTRAST = 3

    /** Dias até a próxima revisão para cada caixa. */
    private val INTERVAL = intArrayOf(0, 0, 1, 3, 7, 14, 30)

    fun interval(box: Int): Int = INTERVAL[box.coerceIn(0, MAX_BOX)]

    /**
     * Ordem para apresentar contas novas: das tabuadas mais fáceis para as mais difíceis.
     * Uma conta pertence à tabuada mais fácil entre os seus dois fatores (7 × 2 é "do 2").
     */
    val FAMILY_ORDER = listOf(1, 10, 2, 5, 9, 4, 3, 6, 8, 7)

    fun family(f: Fact): Int = FAMILY_ORDER.first { it == f.a || it == f.b }

    val LEARNING_ORDER: List<Fact> = Fact.ALL
        .filter { it.a <= it.b }
        .sortedWith(compareBy<Fact> { FAMILY_ORDER.indexOf(family(it)) }.thenBy { if (it.a == family(it)) it.b else it.a })

    /** As 55 contas distintas (a ≤ b), para o diagnóstico. */
    val UNIQUE: List<Fact> = Fact.ALL.filter { it.a <= it.b }

    fun partner(f: Fact) = Fact(f.b, f.a)

    /**
     * Reconstrói o estado de memória de cada conta a partir de todo o histórico.
     * Assim não há dado extra a salvar, e qualquer ajuste nas regras vale para o passado.
     */
    fun replay(answersAll: List<AnswerEntity>, zone: ZoneId = ZoneId.systemDefault(), log: ReplayLog? = null): Map<Fact, Memory> {
        val mem = Fact.ALL.associateWith { Memory(it) }.toMutableMap()
        val answers = answersAll.filter { !it.recognitionIssue }.sortedBy { it.timestamp }
        var lastDay: LocalDate? = null
        for (a in answers) {
            val fact = Fact(a.a, a.b)
            val day = Instant.ofEpochMilli(a.timestamp).atZone(zone).toLocalDate()
            if (log != null) {
                // fecha o dia anterior: quantas contas estavam dominadas ao fim dele
                if (lastDay != null && day != lastDay) log.masteredByDay[lastDay] = mem.values.count { it.stage == Stage.DOMINADA }
                lastDay = day
                // revisão de verdade: conta já aprendida, vencida, vista pela última vez em outro dia
                val before = mem.getValue(fact)
                if (before.box >= 2 && before.due != null && !day.isBefore(before.due) && before.lastSeen != day) {
                    log.reviews++
                    if (a.correct) log.reviewsCorrect++
                }
            }
            val stepped = step(mem.getValue(fact), a.correct, a.timeMs, day, a.mode)
            val updated = stepped.copy(confusedWith = if (a.correct) null else a.given?.let { neighbor(fact, it) } ?: stepped.confusedWith)
            mem[fact] = updated
            // No diagnóstico só uma das ordens é perguntada: a outra herda o resultado.
            if (a.mode == Mode.DIAGNOSTICO.name && fact.a != fact.b) {
                val p = partner(fact)
                if (mem.getValue(p).box == 0) mem[p] = updated.copy(fact = p)
            }
        }
        if (log != null && lastDay != null) log.masteredByDay[lastDay] = mem.values.count { it.stage == Stage.DOMINADA }
        return mem
    }

    /** Aplica uma resposta ao estado de memória de uma conta. */
    fun step(m: Memory, correct: Boolean, timeMs: Long, day: LocalDate, mode: String = ""): Memory {
        val fluent = correct && timeMs in 0..FLUENT_MS
        val onTime = m.due == null || !day.isBefore(m.due)
        val box = when {
            !correct -> 1
            // Conta nova recém-apresentada no treino do dia: acertar logo depois de ver não prova memória.
            m.box == 0 && mode == Mode.TREINO_DO_DIA.name -> 1
            // Diagnóstico: rápido = já sabe de cor; lento = sabe calculando.
            m.box == 0 && mode == Mode.DIAGNOSTICO.name -> if (fluent) 4 else 2
            m.box == 0 -> if (fluent) 3 else 2
            !onTime -> if (m.box <= 1) 2 else m.box // repetição no mesmo dia não pula etapas
            fluent -> (m.box + 1).coerceAtMost(MAX_BOX)
            else -> if (m.box < 3) m.box + 1 else m.box.coerceAtMost(4) // lento: não chega a dominar
        }
        val due = if (!correct || box != m.box || onTime) day.plusDays(interval(box).toLong()) else m.due
        return m.copy(
            box = box,
            due = due,
            seen = m.seen + 1,
            lapses = m.lapses + if (!correct && m.box > 0) 1 else 0,
            lastSeen = day,
            lastTimeMs = timeMs,
        )
    }

    /**
     * Conta cujo resultado é [given], a mais parecida com [f] (ex.: 7 × 8 respondido 54 → 6 × 9).
     * Treinar as duas juntas ajuda a separar as respostas que o cérebro mistura.
     */
    fun neighbor(f: Fact, given: Int): Fact? {
        if (given == f.answer) return null
        return Fact.ALL.filter { it.answer == given && it.a <= it.b && it != f && it != partner(f) }
            .minByOrNull { minOf(kotlin.math.abs(it.a - f.a) + kotlin.math.abs(it.b - f.b), kotlin.math.abs(it.a - f.b) + kotlin.math.abs(it.b - f.a)) }
    }

    fun diagnosed(mem: Map<Fact, Memory>): Boolean = mem.values.count { it.box > 0 } >= 20

    /**
     * Monta o treino do dia: revisões vencidas primeiro (as mais frágeis antes), até [MAX_NEW]
     * contas novas (com o par comutativo) e um pouco de reforço do que já está indo bem.
     */
    fun dailyPlan(
        mem: Map<Fact, Memory>,
        today: LocalDate,
        size: Int = SESSION_SIZE,
        random: Random = Random.Default,
        avoidOpening: Set<Fact> = emptySet(),
    ): DailyPlan {
        // embaralha antes de ordenar: empates (mesma caixa e data) não saem sempre na mesma ordem
        val due = mem.values.shuffled(random).filter { it.isDue(today) }
            .sortedWith(compareBy<Memory> { it.box }.thenBy { it.due }.thenByDescending { it.lapses })
        val reviews = due.take(size).map { PlanItem(it.fact, PlanKind.REVISAO) }

        // Novas só quando as revisões estão em dia (evita sobrecarga).
        val newSlots = if (due.size > size / 2) 0 else MAX_NEW
        val newFacts = LEARNING_ORDER.filter { mem.getValue(it).box == 0 }.take(newSlots)

        val reinforcements = if (reviews.size + newFacts.size * 3 >= size) emptyList()
        else mem.values.filter { it.box >= 3 && !it.isDue(today) }
            .sortedBy { it.due }
            .take((size - reviews.size - newFacts.size * 3).coerceAtMost(size / 4))
            .map { PlanItem(it.fact, PlanKind.REFORCO) }

        var seq = Shuffle.mix(reviews + reinforcements, random, avoidOpening = avoidOpening) { it.fact }
        // Cada conta nova: apresentação + 3 perguntas espaçadas (logo depois, +2, +5).
        // A primeira entra entre a 1ª e a 3ª posição, para o treino não começar sempre igual.
        val offset = if (seq.isEmpty()) 0 else random.nextInt(0, minOf(3, seq.size + 1))
        newFacts.forEachIndexed { i, f ->
            val p = partner(f)
            val start = (i * 3 + offset).coerceAtMost(seq.size)
            val list = seq.toMutableList()
            list.add(start, PlanItem(f, PlanKind.NOVA, intro = true))
            list.add((start + 2).coerceAtMost(list.size), PlanItem(if (f.a != f.b) p else f, PlanKind.NOVA))
            list.add((start + 5).coerceAtMost(list.size), PlanItem(f, PlanKind.NOVA))
            seq = list
        }
        // Contraste: logo depois de uma conta que costuma ser trocada, a "vizinha" que causa a troca.
        val inPlan = seq.map { it.fact }.toMutableSet()
        var added = 0
        seq.filter { it.kind == PlanKind.REVISAO }.mapNotNull { r -> mem.getValue(r.fact).confusedWith?.let { r to it } }
            .forEach { (r, n) ->
                if (added >= MAX_CONTRAST || n in inPlan || partner(n) in inPlan) return@forEach
                added++
                val list = seq.toMutableList()
                list.add(list.indexOf(r) + 1, PlanItem(n, PlanKind.CONTRASTE))
                inPlan += n
                seq = list
            }
        return DailyPlan(seq, due = due.size, new = newFacts.size)
    }

    /** Contas a revisar em cada um dos próximos [days] dias (índice 0 = hoje, inclui atrasadas). */
    fun forecast(mem: Map<Fact, Memory>, today: LocalDate, days: Int = 7): List<Int> =
        (0 until days).map { d ->
            val day = today.plusDays(d.toLong())
            mem.values.count { m -> m.box > 0 && m.due != null && if (d == 0) !m.due.isAfter(day) else m.due == day }
        }

    fun stageCounts(mem: Map<Fact, Memory>): Map<Stage, Int> =
        Stage.entries.associateWith { s -> mem.values.count { it.stage == s } }
}

/** Dica para lembrar cada conta (mostrada ao apresentar uma conta nova e depois de um erro). */
object Tips {
    /** Dica depois de um erro: se a resposta dada é de outra conta, aponta a troca. */
    fun afterMistake(f: Fact, given: Int?): String {
        val n = given?.let { Learning.neighbor(f, it) }
        val warn = if (n != null) "Cuidado: $given é ${n.a} × ${n.b}. " else ""
        return warn + forFact(f)
    }

    fun forFact(f: Fact): String {
        val (a, b) = f.a to f.b
        val ans = f.answer
        if ((a == 7 && b == 8) || (a == 8 && b == 7)) return "5, 6, 7, 8: 56 = 7 × 8."
        if ((a == 6 && b == 8) || (a == 8 && b == 6)) return "6 × 8 = 48: \"seis oito, quarenta e oito\" — rima!"
        val k = Learning.family(f)
        val x = if (a == k) b else a
        val base = when (k) {
            1 -> "Qualquer número × 1 é ele mesmo: $ans."
            10 -> "× 10 é só colocar um zero no final: $x → $ans."
            2 -> "× 2 é o dobro: $x + $x = $ans."
            5 -> "× 5 é a metade de × 10: $x × 10 = ${x * 10}, metade = $ans."
            9 -> "× 9 é × 10 menos uma vez: ${x * 10} − $x = $ans. Os algarismos somam 9!"
            4 -> "× 4 é o dobro do dobro: $x → ${2 * x} → $ans."
            3 -> "× 3 é o dobro mais uma vez: ${2 * x} + $x = $ans."
            6 -> "× 6 é × 5 mais uma vez: ${5 * x} + $x = $ans."
            8 -> "× 8 é dobrar três vezes: $x → ${2 * x} → ${4 * x} → $ans."
            else -> "× 7 é × 5 mais × 2: ${5 * x} + ${2 * x} = $ans."
        }
        val square = if (a == b && a > 2) " Quadrado: guarde $a × $a = $ans." else ""
        val swap = if (a != b) " E $b × $a dá o mesmo." else ""
        return base + square + swap
    }
}

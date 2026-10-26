package io.github.alessandrocdrx.calctotal.domain

import io.github.alessandrocdrx.calctotal.data.AnswerEntity
import io.github.alessandrocdrx.calctotal.data.SessionEntity
import kotlin.math.sqrt

data class Achievement(val icon: String, val title: String, val description: String, val unlocked: Boolean)

/** Pontos, nível e conquistas: recompensas pelo esforço certo (constância, fluência, domínio). */
object Gamification {
    fun xp(answers: List<AnswerEntity>): Int = answers.sumOf { a: AnswerEntity ->
        val p: Int = if (!a.correct) 0 else if (a.timeMs in 0..Learning.FLUENT_MS) 15 else 10
        p
    }

    /** Nível n começa em 50·(n−1)² XP: sobe rápido no começo e vai ficando mais difícil. */
    fun level(xp: Int): Int = sqrt(xp / 50.0).toInt() + 1
    fun levelStart(level: Int): Int = 50 * (level - 1) * (level - 1)

    fun achievements(
        answers: List<AnswerEntity>,
        sessions: List<SessionEntity>,
        memory: Map<Fact, Memory>,
        bestDayStreak: Int,
    ): List<Achievement> {
        val mastered = memory.values.count { it.stage == Stage.DOMINADA }
        val fullTable = (1..10).firstOrNull { t -> (1..10).all { memory[Fact(t, it)]?.stage == Stage.DOMINADA } }
        val perfect = sessions.any { it.answered >= 10 && it.correctCount == it.answered }
        return listOf(
            Achievement("👣", "Primeiro passo", "Termine um treino", sessions.any { it.answered > 0 }),
            Achievement("🩺", "Raio-X", "Faça o diagnóstico", answers.any { it.mode == Mode.DIAGNOSTICO.name }),
            Achievement("🌱", "Brotando", "10 contas dominadas", mastered >= 10),
            Achievement("🌿", "Crescendo", "25 contas dominadas", mastered >= 25),
            Achievement("🌳", "Metade do caminho", "50 contas dominadas", mastered >= 50),
            Achievement("🏆", "Mestre da tabuada", "Todas as 100 dominadas", mastered >= 100),
            Achievement("📗", "Tabuada completa", fullTable?.let { "Dominou a do $it" } ?: "Domine uma tabuada inteira", fullTable != null),
            Achievement("🔥", "Constância", "3 dias seguidos treinando", bestDayStreak >= 3),
            Achievement("📅", "Hábito", "7 dias seguidos treinando", bestDayStreak >= 7),
            Achievement("💯", "Perfeito", "Treino de 10+ contas sem errar", perfect),
            Achievement("⚡", "Relâmpago", "Acerte em menos de 1 segundo", answers.any { it.correct && it.timeMs in 1..999 }),
            Achievement("🧮", "Mil contas", "Responda 1.000 contas", answers.size >= 1000),
        )
    }
}

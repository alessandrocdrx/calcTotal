package io.github.alessandrocdrx.calctotal.domain

import java.time.LocalDate

/** Texto do lembrete diário, ou null quando não há nada para fazer hoje. */
object ReminderText {
    data class Message(val title: String, val body: String)

    fun forToday(mem: Map<Fact, Memory>, today: LocalDate, trainedToday: Boolean): Message? {
        if (mem.values.none { it.box > 0 }) {
            return Message("Descubra o que você já sabe 🩺", "O diagnóstico leva uns 4 minutos e monta o seu treino do dia.")
        }
        val plan = Learning.dailyPlan(mem, today)
        return when {
            plan.due > 0 -> Message(
                "${plan.due} ${if (plan.due == 1) "conta para revisar" else "contas para revisar"} hoje 🌱",
                "Uns ${plan.minutes} min. Revisar agora, quando está quase esquecendo, é o que fixa na memória.",
            )
            plan.new > 0 && !trainedToday -> Message(
                "${plan.new} ${if (plan.new == 1) "conta nova" else "contas novas"} te esperando ✨",
                "Uns ${plan.minutes} min, cada uma com um truque para lembrar.",
            )
            else -> null
        }
    }
}

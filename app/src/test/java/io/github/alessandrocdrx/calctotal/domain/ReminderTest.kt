package io.github.alessandrocdrx.calctotal.domain

import io.github.alessandrocdrx.calctotal.reminder.Reminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ReminderTest {
    private val d0 = LocalDate.of(2026, 1, 10)

    @Test fun `sem historico convida para o diagnostico`() {
        val msg = ReminderText.forToday(Fact.ALL.associateWith { Memory(it) }, d0, trainedToday = false)
        assertTrue(msg!!.title.contains("Descubra"))
    }

    @Test fun `com revisoes vencidas avisa quantas`() {
        val mem = Fact.ALL.associateWith { Memory(it, box = 4, due = d0.plusDays(5)) }.toMutableMap()
        mem[Fact(7, 8)] = Memory(Fact(7, 8), box = 2, due = d0)
        mem[Fact(6, 7)] = Memory(Fact(6, 7), box = 3, due = d0.minusDays(1))
        assertEquals("2 contas para revisar hoje 🌱", ReminderText.forToday(mem, d0, trainedToday = true)!!.title)
    }

    @Test fun `tudo em dia e ja treinou nao incomoda`() {
        val mem = Fact.ALL.associateWith { Memory(it, box = 4, due = d0.plusDays(5)) }
        assertNull(ReminderText.forToday(mem, d0, trainedToday = true))
    }

    @Test fun `contas novas so lembram se ainda nao treinou hoje`() {
        val mem = Fact.ALL.associateWith { Memory(it, box = if (it.a == 7 || it.b == 7) 0 else 4, due = d0.plusDays(5)) }
        assertNotNull(ReminderText.forToday(mem, d0, trainedToday = false))
        assertNull(ReminderText.forToday(mem, d0, trainedToday = true))
    }

    @Test fun `proximo disparo e hoje se ainda nao passou, senao amanha`() {
        assertEquals(LocalDateTime.of(2026, 1, 10, 19, 0), Reminder.nextTrigger(LocalDateTime.of(2026, 1, 10, 18, 59), 19))
        assertEquals(LocalDateTime.of(2026, 1, 11, 19, 0), Reminder.nextTrigger(LocalDateTime.of(2026, 1, 10, 19, 0), 19))
    }
}

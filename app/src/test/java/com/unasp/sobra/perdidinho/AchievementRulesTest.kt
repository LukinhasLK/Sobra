package com.unasp.sobra.perdidinho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class AchievementRulesTest {

    @Test
    fun `historico busca os tres meses fechados, do mais recente para o mais antigo`() {
        assertEquals(
            listOf(YearMonth.of(2026, 11), YearMonth.of(2026, 10), YearMonth.of(2026, 9)),
            historyMonths(YearMonth.of(2026, 12)),
        )
    }

    @Test
    fun `historico atravessa a virada do ano`() {
        assertEquals(
            listOf(YearMonth.of(2026, 12), YearMonth.of(2026, 11)),
            historyMonths(YearMonth.of(2027, 1), count = 2),
        )
    }

    @Test
    fun `conquistas novas sao as valendo que ainda nao ganharam festa, na ordem do enum`() {
        val unlocked = setOf(Achievement.FirstSimulation, Achievement.FirstExpense, Achievement.FirstGoal)
        val celebrated = setOf(Achievement.FirstGoal, Achievement.GoalCompleted)
        assertEquals(
            listOf(Achievement.FirstExpense, Achievement.FirstSimulation),
            newAchievements(unlocked, celebrated),
        )
    }

    @Test
    fun `nada novo quando tudo ja foi comemorado`() {
        val all = Achievement.entries.toSet()
        assertTrue(newAchievements(setOf(Achievement.FirstExpense), all).isEmpty())
    }
}

package com.unasp.sobra.perdidinho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PerdidinhoIdleLifeTest {

    private fun planner(seed: Int = 1) = IdleLifePlanner(Random(seed))

    // ---------- sorteio ----------

    @Test fun intervalos_ficamNasFaixas() {
        val p = planner()
        repeat(500) {
            assertTrue(p.blinkDelayMs() in IdleLifePlanner.BLINK_MIN_MS until IdleLifePlanner.BLINK_MAX_MS)
            assertTrue(p.glanceDelayMs() in IdleLifePlanner.GLANCE_MIN_MS until IdleLifePlanner.GLANCE_MAX_MS)
            assertTrue(p.stretchDelayMs() in IdleLifePlanner.STRETCH_MIN_MS until IdleLifePlanner.STRETCH_MAX_MS)
        }
    }

    @Test fun intervalos_saoAleatorios_naoFixos() {
        val p = planner()
        assertTrue((1..50).map { p.blinkDelayMs() }.toSet().size > 10)
    }

    @Test fun espreguicarEhMaisRaroQueOlharQueEhMaisRaroQuePiscar() {
        assertTrue(IdleLifePlanner.STRETCH_MIN_MS > IdleLifePlanner.GLANCE_MAX_MS)
        assertTrue(IdleLifePlanner.GLANCE_MIN_MS > IdleLifePlanner.BLINK_MAX_MS)
    }

    @Test fun variacoes_acontecemMasNaProporcaoCerta() {
        val p = planner(7)
        val blinks = List(2000) { p.blinkAction() }
        val doubles = blinks.count { it == IdleAction.DoubleBlink }
        assertTrue("duplas: $doubles", doubles in 250..550) // ~20%
        assertTrue(blinks.all { it == IdleAction.Blink || it == IdleAction.DoubleBlink })
        val glances = List(2000) { p.glanceAction() }
        val around = glances.count { it == IdleAction.LookAround }
        assertTrue("olhar em volta: $around", around in 1350..1650) // ~75%
        assertTrue(glances.all { it == IdleAction.LookAround || it == IdleAction.Peek })
    }

    // ---------- agenda ----------

    @Test fun agenda_naoDisparaAntesDoPrazo() {
        val s = IdleScheduler(planner(), nowMs = 0)
        assertNull(s.due(nowMs = 100))
        assertTrue(s.nextWaitMs(0) >= IdleLifePlanner.BLINK_MIN_MS)
    }

    @Test fun agenda_esperaNuncaEhNegativa() {
        val s = IdleScheduler(planner(), nowMs = 0)
        assertEquals(0L, s.nextWaitMs(nowMs = 1_000_000))
    }

    @Test fun agenda_primeiraAcaoEhUmaPiscada() {
        val s = IdleScheduler(planner(), nowMs = 0)
        val action = s.due(nowMs = IdleLifePlanner.BLINK_MAX_MS) // já passou o prazo de piscar, mas não o de olhar
        assertTrue(action == IdleAction.Blink || action == IdleAction.DoubleBlink)
    }

    @Test fun agenda_depoisDeDisparar_reagendaParaDepois() {
        val s = IdleScheduler(planner(), nowMs = 0)
        val t = IdleLifePlanner.BLINK_MAX_MS
        assertNotNull(s.due(t))
        assertNull("não pode disparar de novo no mesmo instante", s.due(t))
        assertTrue(s.nextWaitMs(t) >= IdleScheduler.MIN_GAP_MS)
    }

    @Test fun agenda_variasVencidasJuntas_umaPorVez_espreguicarPrimeiro() {
        val s = IdleScheduler(planner(), nowMs = 0)
        val late = IdleLifePlanner.STRETCH_MAX_MS + 1
        assertEquals(IdleAction.Stretch, s.due(late))
        // As outras ficam empurradas: nada dispara logo depois, para dois gestos não se atropelarem.
        assertNull(s.due(late))
        assertNull(s.due(late + IdleScheduler.MIN_GAP_MS - 1))
        assertTrue(s.nextWaitMs(late) >= IdleScheduler.MIN_GAP_MS)
    }

    @Test fun agenda_rodandoPorUmaHora_pisca_olha_eEspreguica() {
        val s = IdleScheduler(planner(3), nowMs = 0)
        var now = 0L
        val seen = mutableListOf<IdleAction>()
        while (now < 3_600_000L) {
            now += s.nextWaitMs(now)
            s.due(now)?.let { seen += it }
        }
        assertTrue(seen.any { it == IdleAction.Blink })
        assertTrue(seen.any { it == IdleAction.LookAround })
        assertTrue(seen.any { it == IdleAction.Stretch })
        // Em uma hora: piscadas bem mais frequentes que espreguiçadas.
        assertTrue(seen.count { it == IdleAction.Blink || it == IdleAction.DoubleBlink } > 5 * seen.count { it == IdleAction.Stretch })
    }

    // ---------- digitando ----------

    @Test fun digitando_terminaEmCercaDeUmSegundo_sejaQualForOTamanho() {
        for (length in listOf(1, 10, 45, 100, 140, 400)) {
            var shown = 0
            var frames = 0
            while (shown < length) {
                shown = TypingPlan.next(shown, length)
                frames++
            }
            assertEquals(length, shown)
            assertTrue("$length letras levaram $frames quadros", frames <= 45)
            assertTrue(frames * TypingPlan.FRAME_MS <= 1000)
        }
    }

    @Test fun digitando_avancaSempreAoMenosUmaLetra_eNuncaPassaDoFim() {
        assertEquals(1, TypingPlan.step(0))
        assertEquals(1, TypingPlan.step(30))
        assertEquals(3, TypingPlan.step(130))
        assertEquals(10, TypingPlan.next(9, 10))
        assertEquals(10, TypingPlan.next(10, 10))
    }
}

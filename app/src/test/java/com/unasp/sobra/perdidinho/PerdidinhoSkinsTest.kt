package com.unasp.sobra.perdidinho

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class PerdidinhoSkinsTest {

    private fun skin(id: String) = PerdidinhoSkins.byId(id)
    private fun day(y: Int, m: Int, d: Int = 10) = LocalDate.of(y, m, d)

    // ---------- catálogo ----------

    @Test fun catalogo_temFantasiasSuficientes_eIdsUnicos() {
        val all = PerdidinhoSkins.all
        assertTrue("esperava pelo menos 15 fantasias, tem ${all.size}", all.size >= 15)
        assertEquals(all.size, all.map { it.id }.toSet().size)
        assertEquals(PerdidinhoSkins.DEFAULT, all.first().id)
    }

    @Test fun catalogo_contratoDasPecas() {
        for (s in PerdidinhoSkins.all) {
            assertTrue("${s.id}: no máximo 3 peças", s.parts.size <= 3)
            val slots = s.parts.map { PerdidinhoSkins.partSlots[it] ?: error("${s.id}: peça desconhecida $it") }
            assertEquals("${s.id}: encaixe repetido", slots.size, slots.toSet().size)
            // A versão mini também só usa peças conhecidas e não repete encaixe.
            val mini = s.mini.map { PerdidinhoSkins.partSlots[it] ?: error("${s.id}: peça mini desconhecida $it") }
            assertEquals("${s.id}: encaixe repetido no mini", mini.size, mini.toSet().size)
            assertTrue("${s.id}: mini maior que a fantasia", s.mini.size <= maxOf(1, s.parts.size))
            s.season?.months?.forEach { assertTrue("${s.id}: mês $it", it in 1..12) }
        }
    }

    @Test fun catalogo_temGruposDeClassicasFinancasDivertidasEDatas() {
        val groups = PerdidinhoSkins.all.groupBy { it.group }
        assertTrue(groups.getValue(SkinGroup.Classic).size >= 4)
        assertTrue(groups.getValue(SkinGroup.Finance).size >= 2)
        assertTrue(groups.getValue(SkinGroup.Fun).size >= 5)
        assertTrue(groups.getValue(SkinGroup.Dates).size >= 3)
    }

    @Test fun catalogo_semFantasiasDeProgramacao() {
        val ids = PerdidinhoSkins.all.map { it.id }
        listOf("java", "python", "csharp", "kotlin", "devops", "cacador", "hackathon").forEach { assertFalse(it, it in ids) }
    }

    @Test fun mini_padraoEhAPrimeiraPeca_eMiniExplicitoValeParaAstronauta() {
        assertEquals(listOf("cartola"), skin("cavalheiro").mini)
        assertEquals(listOf("fun-capacete-mini"), skin("astronauta").mini)
        assertEquals(skin("cavalheiro").parts, PerdidinhoSkins.partsFor(skin("cavalheiro"), mini = false))
        assertEquals(listOf("cartola"), PerdidinhoSkins.partsFor(skin("cavalheiro"), mini = true))
        assertTrue(skin(PerdidinhoSkins.DEFAULT).mini.isEmpty())
    }

    // ---------- escolha e validação ----------

    @Test fun idDesconhecidoOuNulo_caiNoClassico() {
        assertEquals(PerdidinhoSkins.DEFAULT, PerdidinhoSkins.byId(null).id)
        assertEquals(PerdidinhoSkins.DEFAULT, PerdidinhoSkins.byId("lixo").id)
    }

    @Test fun escolhaValida_aceitaIdsDoCatalogoEAuto() {
        assertTrue(PerdidinhoSkins.isValidChoice("cofrinho"))
        assertTrue(PerdidinhoSkins.isValidChoice(PerdidinhoSkins.AUTO))
        assertFalse(PerdidinhoSkins.isValidChoice("lixo"))
        assertFalse(PerdidinhoSkins.isValidChoice(null))
    }

    // ---------- fantasia por data ----------

    @Test fun natalSoEmDezembro() {
        assertTrue(PerdidinhoSkins.isAvailable(skin("natal"), day(2026, 12, 2)))
        assertFalse(PerdidinhoSkins.isAvailable(skin("natal"), day(2026, 11, 30)))
        assertFalse(PerdidinhoSkins.isAvailable(skin("natal"), day(2027, 1, 1)))
    }

    @Test fun halloweenSoEmOutubro_juninaEmJunhoEJulho() {
        assertTrue(PerdidinhoSkins.isAvailable(skin("halloween"), day(2026, 10, 31)))
        assertFalse(PerdidinhoSkins.isAvailable(skin("halloween"), day(2026, 11, 1)))
        assertTrue(PerdidinhoSkins.isAvailable(skin("junina"), day(2026, 6, 24)))
        assertTrue(PerdidinhoSkins.isAvailable(skin("junina"), day(2026, 7, 1)))
        assertFalse(PerdidinhoSkins.isAvailable(skin("junina"), day(2026, 8, 1)))
    }

    @Test fun copaSoEmAnoDeCopa() {
        assertTrue(PerdidinhoSkins.isAvailable(skin("copa"), day(2026, 6)))
        assertTrue(PerdidinhoSkins.isAvailable(skin("copa"), day(2030, 7)))
        assertFalse("2027 não é ano de Copa", PerdidinhoSkins.isAvailable(skin("copa"), day(2027, 6)))
        assertFalse("2022 é anterior ao início do ciclo", PerdidinhoSkins.isAvailable(skin("copa"), day(2022, 6)))
        assertFalse("mês errado em ano de Copa", PerdidinhoSkins.isAvailable(skin("copa"), day(2026, 9)))
    }

    @Test fun fantasiasSemTemporada_estaoSempreLiberadas() {
        for (s in PerdidinhoSkins.all.filter { it.season == null }) {
            assertTrue(s.id, PerdidinhoSkins.isAvailable(s, day(2026, 3)))
        }
    }

    @Test fun resolve_fantasiaDeDataForaDaEpoca_voltaAoClassico() {
        assertEquals("natal", PerdidinhoSkins.resolve("natal", day(2026, 12)).id)
        assertEquals(PerdidinhoSkins.DEFAULT, PerdidinhoSkins.resolve("natal", day(2026, 5)).id)
    }

    @Test fun resolve_escolhaComum_valeEmQualquerData() {
        assertEquals("cofrinho", PerdidinhoSkins.resolve("cofrinho", day(2026, 12)).id)
        assertEquals("cofrinho", PerdidinhoSkins.resolve("cofrinho", day(2026, 4)).id)
    }

    @Test fun resolve_lixoOuNulo_caiNoClassico() {
        assertEquals(PerdidinhoSkins.DEFAULT, PerdidinhoSkins.resolve("lixo", day(2026, 12)).id)
        assertEquals(PerdidinhoSkins.DEFAULT, PerdidinhoSkins.resolve(null, day(2026, 12)).id)
    }

    @Test fun automatica_vesteAFantasiaDaData() {
        assertEquals("natal", PerdidinhoSkins.resolve(PerdidinhoSkins.AUTO, day(2026, 12, 25)).id)
        assertEquals("halloween", PerdidinhoSkins.resolve(PerdidinhoSkins.AUTO, day(2026, 10, 31)).id)
        assertEquals("junina", PerdidinhoSkins.resolve(PerdidinhoSkins.AUTO, day(2027, 6, 13)).id)
    }

    @Test fun automatica_foraDeDatas_ehClassico() {
        assertEquals(PerdidinhoSkins.DEFAULT, PerdidinhoSkins.resolve(PerdidinhoSkins.AUTO, day(2026, 3, 5)).id)
        assertNull(PerdidinhoSkins.seasonalFor(day(2026, 3, 5)))
        assertNotNull(PerdidinhoSkins.seasonalFor(day(2026, 12, 1)))
    }

    // ---------- persistência (ids guardados no aparelho) ----------

    @Test fun idGuardado_volta_igualDepoisDeLer() {
        for (s in PerdidinhoSkins.all) assertEquals(s, PerdidinhoSkins.byId(s.id))
        assertTrue(PerdidinhoSkins.isValidChoice(PerdidinhoSkins.AUTO))
    }
}

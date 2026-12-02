package com.unasp.sobra.perdidinho

import java.math.BigDecimal
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Conversões puras do PerdidinhoStore (desafio em campos e aportes em texto). */
class PerdidinhoStoreCodecTest {

    private val today = LocalDate.of(2026, 11, 20)

    private val challenge = Challenge(
        id = "desafio:CategoryCap:2026-11-20",
        type = ChallengeType.CategoryCap,
        title = "Semana leve em Alimentação; \"já!\"",
        description = "Gaste no máximo R$\u00A0180,00\naté 26/11.",
        start = today,
        end = today.plusDays(6),
        categoryCode = "ALIMENTACAO",
        target = BigDecimal("180.00"),
    )

    @Test
    fun desafio_vaiEVoltaIgualComCaracteresEspeciais() {
        val fields = challengeToFields(challenge)
        assertEquals(challenge, challengeFromFields { fields[it] })
    }

    @Test
    fun desafio_semCategoriaVoltaNula() {
        val noCategory = challenge.copy(type = ChallengeType.NoSpendDays, categoryCode = null, target = BigDecimal("2"))
        val fields = challengeToFields(noCategory)
        assertEquals(false, fields.containsKey("categoria"))
        assertEquals(noCategory, challengeFromFields { fields[it] })
    }

    @Test
    fun desafio_estragadoViraNulo() {
        assertNull(challengeFromFields { null })
        val fields = challengeToFields(challenge).toMutableMap()
        fields["tipo"] = "TipoQueNaoExiste"
        assertNull(challengeFromFields { fields[it] })
        fields["tipo"] = ChallengeType.SaveAmount.name
        fields["fim"] = "amanhã"
        assertNull(challengeFromFields { fields[it] })
    }

    @Test
    fun desafio_camposGravadosEstaoNaListaApagada() {
        assertEquals(true, CHALLENGE_FIELDS.containsAll(challengeToFields(challenge).keys))
    }

    @Test
    fun aportes_vaoEVoltamIguaisInclusiveRepetidos() {
        val list = listOf(
            ContributionLog(7, today, BigDecimal("2.60")),
            ContributionLog(7, today, BigDecimal("2.60")),
            ContributionLog(3, today.minusDays(1), BigDecimal("150")),
        )
        assertEquals(list, decodeContributions(encodeContributions(list)))
    }

    @Test
    fun aportes_linhasEstragadasSaoIgnoradas() {
        assertEquals(emptyList<ContributionLog>(), decodeContributions(""))
        val decoded = decodeContributions("lixo\n7;2026-11-20;2.60\n8;ontem;3\n9;2026-11-20")
        assertEquals(listOf(ContributionLog(7, today, BigDecimal("2.60"))), decoded)
    }

    @Test
    fun aportes_podaMantem60DiasContandoHoje() {
        val oldestKept = today.minusDays(CONTRIBUTION_KEEP_DAYS - 1)
        val list = listOf(
            ContributionLog(1, oldestKept.minusDays(1), BigDecimal.ONE),
            ContributionLog(2, oldestKept, BigDecimal.ONE),
            ContributionLog(3, today, BigDecimal.ONE),
        )
        assertEquals(list.drop(1), pruneContributions(list, today))
    }
}

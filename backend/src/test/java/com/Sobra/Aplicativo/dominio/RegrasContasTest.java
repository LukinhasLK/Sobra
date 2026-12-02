package com.Sobra.Aplicativo.dominio;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Vencimento em mês curto e status por data (regras puras, sem banco). */
class RegrasContasTest {

    private static final LocalDate HOJE = LocalDate.of(2026, 9, 18);

    @Test
    void dia31CaiNoUltimoDiaDoMesCurto() {
        assertEquals(LocalDate.of(2026, 2, 28), RegrasContas.vencimento(YearMonth.of(2026, 2), 31));
        assertEquals(LocalDate.of(2028, 2, 29), RegrasContas.vencimento(YearMonth.of(2028, 2), 30));   // bissexto
        assertEquals(LocalDate.of(2026, 4, 30), RegrasContas.vencimento(YearMonth.of(2026, 4), 31));
        assertEquals(LocalDate.of(2026, 1, 31), RegrasContas.vencimento(YearMonth.of(2026, 1), 31));
        assertEquals(LocalDate.of(2026, 2, 10), RegrasContas.vencimento(YearMonth.of(2026, 2), 10));
    }

    @Test
    void statusPorData() {
        assertEquals("ATRASADA", RegrasContas.status(false, LocalDate.of(2026, 9, 17), HOJE));
        assertEquals("VENCE_HOJE", RegrasContas.status(false, LocalDate.of(2026, 9, 18), HOJE));
        assertEquals("A_VENCER", RegrasContas.status(false, LocalDate.of(2026, 9, 19), HOJE));
        assertEquals("PAGA", RegrasContas.status(true, LocalDate.of(2026, 9, 1), HOJE));   // paga vence qualquer data
    }
}

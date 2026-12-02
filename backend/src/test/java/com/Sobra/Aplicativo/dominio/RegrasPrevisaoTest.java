package com.Sobra.Aplicativo.dominio;

import com.Sobra.Aplicativo.dominio.RegrasPrevisao.Previsao;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Previsão do mês: fórmula, exclusão das contas pagas da média e dias instáveis (regras puras). */
class RegrasPrevisaoTest {

    private static BigDecimal v(String s) {
        return new BigDecimal(s);
    }

    @Test
    void formulaComContasPagasForaDaMedia() {
        // Dia 18 de setembro (30 dias): 12 restantes. Gastos 1180 = 1000 de conta paga + 180 variáveis.
        Previsao p = RegrasPrevisao.calcular(v("5000.00"), v("1180.00"), v("1000.00"), v("200.00"),
                LocalDate.of(2026, 9, 18));
        assertTrue(p.estavel());
        assertEquals(12, p.diasRestantes());
        assertEquals(0, v("10.00").compareTo(p.mediaDiaria()));
        assertEquals(0, v("120.00").compareTo(p.projecaoVariaveis()));
        // 5000 − 1180 − 120 − 200
        assertEquals(0, v("3500.00").compareTo(p.sobra()));
    }

    @Test
    void sobraNegativaQuandoORitmoEstouraARenda() {
        Previsao p = RegrasPrevisao.calcular(v("1000.00"), v("900.00"), v("0.00"), v("300.00"),
                LocalDate.of(2026, 9, 10));
        assertEquals(0, v("-2000.00").compareTo(p.sobra()));   // 1000 − 900 − 1800 − 300
    }

    @Test
    void ultimoDiaDoMesNaoTemProjecao() {
        Previsao p = RegrasPrevisao.calcular(v("2000.00"), v("500.00"), v("0.00"), v("0.00"),
                LocalDate.of(2026, 9, 30));
        assertEquals(0, p.diasRestantes());
        assertEquals(0, v("1500.00").compareTo(p.sobra()));
    }

    @Test
    void ateODia3ADiariaEInstavel() {
        for (int dia = 1; dia <= RegrasPrevisao.DIAS_MINIMOS; dia++) {
            Previsao p = RegrasPrevisao.calcular(v("2000.00"), v("100.00"), v("0.00"), v("50.00"),
                    LocalDate.of(2026, 9, dia));
            assertFalse(p.estavel());
            assertNull(p.sobra());
            assertNull(p.projecaoVariaveis());
            assertEquals(0, v("50.00").compareTo(p.contasAPagar()));
        }
        assertTrue(RegrasPrevisao.calcular(v("2000.00"), v("100.00"), v("0.00"), v("0.00"),
                LocalDate.of(2026, 9, 4)).estavel());
    }

    @Test
    void parcelasEntramComoGastoComDataMarcadaForaDaMedia() {
        // Mesma conta das contas pagas: 1180 de gasto, sendo 1000 de parcelas (gastosDeContas) e 180 variáveis.
        Previsao p = RegrasPrevisao.calcular(v("5000.00"), v("1180.00"), v("1000.00"), v("0.00"),
                LocalDate.of(2026, 9, 18));
        assertEquals(0, v("120.00").compareTo(p.projecaoVariaveis()));
        assertEquals(0, v("3700.00").compareTo(p.sobra()));   // 5000 − 1180 − 120
    }
}

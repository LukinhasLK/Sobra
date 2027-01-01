package com.Sobra.Aplicativo.dominio;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Divisão em centavos e datas das parcelas (regras puras). */
class RegrasParcelasTest {

    private static BigDecimal v(String s) {
        return new BigDecimal(s);
    }

    private static BigDecimal soma(List<BigDecimal> l) {
        return l.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @Test
    void diferencaDeArredondamentoVaiNaPrimeiraParcela() {
        List<BigDecimal> p = RegrasParcelas.dividir(v("100.00"), 3);
        assertEquals(List.of(v("33.34"), v("33.33"), v("33.33")), p);
        assertEquals(0, v("100.00").compareTo(soma(p)));
    }

    @Test
    void divisaoExataNaoTemDiferenca() {
        assertEquals(List.of(v("50.00"), v("50.00")), RegrasParcelas.dividir(v("100.00"), 2));
    }

    @Test
    void somaSempreDaOTotalExato() {
        for (int n = 2; n <= 24; n++) {
            for (String total : List.of("0.24", "1.00", "999.99", "1234.57", "99999999.99")) {
                List<BigDecimal> p = RegrasParcelas.dividir(v(total), n);
                assertEquals(n, p.size());
                assertEquals(0, v(total).compareTo(soma(p)), total + " em " + n);
                // a primeira nunca é menor que as outras
                assertEquals(true, p.get(0).compareTo(p.get(1)) >= 0);
            }
        }
    }

    @Test
    void parcelaMinimaDeUmCentavo() {
        List<BigDecimal> p = RegrasParcelas.dividir(v("0.05"), 3);
        assertEquals(List.of(v("0.03"), v("0.01"), v("0.01")), p);
    }

    @Test
    void datasUmaPorMesComDia31Preservado() {
        LocalDate primeira = LocalDate.of(2026, 1, 31);
        assertEquals(LocalDate.of(2026, 1, 31), RegrasParcelas.dataDaParcela(primeira, 1));
        assertEquals(LocalDate.of(2026, 2, 28), RegrasParcelas.dataDaParcela(primeira, 2));
        assertEquals(LocalDate.of(2026, 3, 31), RegrasParcelas.dataDaParcela(primeira, 3));   // volta ao 31
        assertEquals(LocalDate.of(2027, 1, 31), RegrasParcelas.dataDaParcela(primeira, 13));
    }

    @Test
    void descricaoComNumeroDaParcela() {
        assertEquals("Geladeira (2/10)", RegrasParcelas.descricao("Geladeira", 2, 10));
    }
}

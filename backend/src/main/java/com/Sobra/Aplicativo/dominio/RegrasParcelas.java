package com.Sobra.Aplicativo.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Regras puras de compra parcelada (sem banco): divisão em centavos e datas das parcelas. */
public final class RegrasParcelas {

    public static final int MIN_PARCELAS = 2;
    public static final int MAX_PARCELAS = 24;

    private RegrasParcelas() {
    }

    /**
     * Divide o total em n parcelas com centavos certos: as demais valem total/n truncado em centavos e a
     * diferença do arredondamento vai na primeira. Sempre soma exatamente o total.
     * Ex.: 100,00 em 3 → [33,34; 33,33; 33,33].
     */
    public static List<BigDecimal> dividir(BigDecimal total, int n) {
        BigDecimal base = total.divide(BigDecimal.valueOf(n), 2, RoundingMode.DOWN);   // DOWN = trunca
        BigDecimal primeira = total.subtract(base.multiply(BigDecimal.valueOf(n - 1)));
        List<BigDecimal> parcelas = new ArrayList<>();
        parcelas.add(Dinheiro.arredondar(primeira));
        for (int i = 1; i < n; i++) {
            parcelas.add(Dinheiro.arredondar(base));
        }
        return parcelas;
    }

    /** Data da parcela k (1..n): mesma data da compra k-1 meses depois; dia 31 vira o último dia do mês curto. */
    public static LocalDate dataDaParcela(LocalDate primeira, int k) {
        return primeira.plusMonths(k - 1L);   // sempre a partir da 1ª, para o dia 31 voltar em meses longos
    }

    /** "Geladeira (2/10)". */
    public static String descricao(String base, int k, int n) {
        return base + " (" + k + "/" + n + ")";
    }
}

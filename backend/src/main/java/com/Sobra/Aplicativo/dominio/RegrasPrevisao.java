package com.Sobra.Aplicativo.dominio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;

/**
 * Previsão do mês (regra pura, sem banco).
 * sobra = renda − gastos até hoje − projeção dos variáveis − contas fixas ainda não pagas, onde
 * projeção = (gastos − despesas geradas por pagamento de conta) / dia do mês × dias restantes.
 * As despesas de conta paga e as parcelas de compras parceladas ("gastosDeContas" = gastos com data marcada)
 * ficam fora da média porque já entram, uma vez só, nos gastos; não são ritmo diário.
 */
public final class RegrasPrevisao {

    /** Até o dia 3 a média diária é instável (poucos dias de dados): não se prevê. */
    public static final int DIAS_MINIMOS = 3;

    private RegrasPrevisao() {
    }

    /** Em dia instável só diaDoMes/diasRestantes/contasAPagar vêm preenchidos; o resto é nulo. */
    public record Previsao(boolean estavel, int diaDoMes, int diasRestantes, BigDecimal mediaDiaria,
                           BigDecimal projecaoVariaveis, BigDecimal contasAPagar, BigDecimal sobra) {
    }

    /** `record` = classe imutável com construtor e getters prontos (como um DTO em Java 16+). */
    public static Previsao calcular(BigDecimal renda, BigDecimal gastos, BigDecimal gastosDeContas,
                                    BigDecimal contasAPagar, LocalDate hoje) {
        int dia = hoje.getDayOfMonth();
        int restantes = YearMonth.from(hoje).lengthOfMonth() - dia;
        if (dia <= DIAS_MINIMOS) {
            return new Previsao(false, dia, restantes, null, null, Dinheiro.arredondar(contasAPagar), null);
        }
        BigDecimal variaveis = gastos.subtract(gastosDeContas);
        BigDecimal media = variaveis.divide(BigDecimal.valueOf(dia), 2, RoundingMode.HALF_UP);
        // Multiplica antes de dividir: arredonda uma vez só (a média exibida é só informativa).
        BigDecimal projecao = variaveis.multiply(BigDecimal.valueOf(restantes))
                .divide(BigDecimal.valueOf(dia), 2, RoundingMode.HALF_UP);
        BigDecimal sobra = renda.subtract(gastos).subtract(projecao).subtract(contasAPagar);
        return new Previsao(true, dia, restantes, media, projecao, Dinheiro.arredondar(contasAPagar),
                Dinheiro.arredondar(sobra));
    }
}

package com.Sobra.Aplicativo.dominio;

import java.time.LocalDate;
import java.time.YearMonth;

/** Regras puras das contas do mês (sem banco), fáceis de testar. */
public final class RegrasContas {

    public static final String PAGA = "PAGA";
    public static final String A_VENCER = "A_VENCER";
    public static final String VENCE_HOJE = "VENCE_HOJE";
    public static final String ATRASADA = "ATRASADA";

    private RegrasContas() {
    }

    /** Dia 31 em fevereiro (ou em abril) cai no último dia do mês. */
    public static LocalDate vencimento(YearMonth mes, int diaVencimento) {
        return mes.atDay(Math.min(diaVencimento, mes.lengthOfMonth()));
    }

    /** Paga vence qualquer outra regra; senão compara o vencimento com hoje. */
    public static String status(boolean paga, LocalDate vencimento, LocalDate hoje) {
        if (paga) {
            return PAGA;
        }
        if (vencimento.isBefore(hoje)) {
            return ATRASADA;
        }
        return vencimento.isEqual(hoje) ? VENCE_HOJE : A_VENCER;
    }
}

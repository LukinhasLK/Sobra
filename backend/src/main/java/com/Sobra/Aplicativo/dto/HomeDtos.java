package com.Sobra.Aplicativo.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** OP-10: resumo da Home. renda e disponivel são nulos quando o mês não tem renda; previsao só existe no mês corrente com renda. */
public final class HomeDtos {

    private HomeDtos() {
    }

    public record UsuarioHome(
            @JsonProperty("primeiro_nome") String primeiroNome,
            @JsonProperty("avatar_url") String avatarUrl) {
    }

    public record GastoCategoria(
            @JsonProperty("codigo") String codigo,
            @JsonProperty("nome") String nome,
            @JsonProperty("valor") String valor) {
    }

    /**
     * Previsão do mês corrente (só vem com renda). estavel=false nos primeiros dias: os campos
     * de valor vêm nulos, exceto contas_a_pagar.
     */
    public record Previsao(
            @JsonProperty("estavel") boolean estavel,
            @JsonProperty("dia_do_mes") int diaDoMes,
            @JsonProperty("dias_restantes") int diasRestantes,
            @JsonProperty("media_diaria") String mediaDiaria,
            @JsonProperty("projecao_variaveis") String projecaoVariaveis,
            @JsonProperty("contas_a_pagar") String contasAPagar,
            @JsonProperty("sobra_prevista") String sobraPrevista) {
    }

    public record HomeResposta(
            @JsonProperty("mes") String mes,
            @JsonProperty("usuario") UsuarioHome usuario,
            @JsonProperty("renda") String renda,
            @JsonProperty("gastos") String gastos,
            @JsonProperty("disponivel") String disponivel,
            @JsonProperty("categorias") List<GastoCategoria> categorias,
            @JsonProperty("previsao") Previsao previsao) {
    }
}

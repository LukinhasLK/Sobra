package com.Sobra.Aplicativo.dto;

import com.Sobra.Aplicativo.dto.ConfiguracaoDtos.CategoriaRef;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** Contas do mês: /api/v1/contas. ContaRequest é o corpo do POST e do PUT. */
public final class ContaDtos {

    private ContaDtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ContaRequest(
            @JsonProperty("descricao") Object descricao,
            @JsonProperty("valor") Object valor,
            @JsonProperty("categoria_codigo") Object categoriaCodigo,
            @JsonProperty("dia_vencimento") Object diaVencimento) {
    }

    /** Corpo opcional do pagamento: "data" em que foi paga (padrão: hoje). */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PagamentoRequest(@JsonProperty("data") Object data) {
    }

    /** Conta num mês: status, vencimento real e, se paga, quando e a despesa gerada. */
    public record ContaResposta(
            @JsonProperty("id") Long id,
            @JsonProperty("descricao") String descricao,
            @JsonProperty("valor") String valor,
            @JsonProperty("categoria") CategoriaRef categoria,
            @JsonProperty("dia_vencimento") Integer diaVencimento,
            @JsonProperty("vencimento") String vencimento,
            @JsonProperty("status") String status,
            @JsonProperty("pago_em") String pagoEm,
            @JsonProperty("despesa_id") Long despesaId) {
    }

    public record ContasMesResposta(
            @JsonProperty("mes") String mes,
            @JsonProperty("total_a_pagar") String totalAPagar,
            @JsonProperty("total_pago") String totalPago,
            @JsonProperty("contas") List<ContaResposta> contas) {
    }
}

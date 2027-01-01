package com.Sobra.Aplicativo.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.Sobra.Aplicativo.dto.ConfiguracaoDtos.CategoriaRef;

import java.util.List;

/** OP-11 e OP-12; DespesaRequest também é o corpo do PUT /despesas/{id} (editar). */
public final class DespesaDtos {

    private DespesaDtos() {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DespesaRequest(
            @JsonProperty("descricao") Object descricao,
            @JsonProperty("categoria_codigo") Object categoriaCodigo,
            @JsonProperty("data") Object data,
            @JsonProperty("valor") Object valor,
            @JsonProperty("divisao") DivisaoRequest divisao) {
    }

    /** "Dividi com alguém": nome e quanto a pessoa deve (opcional; ausente = sem divisão). */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DivisaoRequest(
            @JsonProperty("pessoa") Object pessoa,
            @JsonProperty("valor") Object valor) {
    }

    /** Corpo do POST /despesas/parceladas. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CompraParceladaRequest(
            @JsonProperty("descricao") Object descricao,
            @JsonProperty("categoria_codigo") Object categoriaCodigo,
            @JsonProperty("data") Object data,
            @JsonProperty("valor_total") Object valorTotal,
            @JsonProperty("parcelas") Object parcelas) {
    }

    /** Presente só nas despesas que são parcela de uma compra. */
    public record ParcelaInfo(
            @JsonProperty("compra_id") Long compraId,
            @JsonProperty("numero") int numero,
            @JsonProperty("total_parcelas") int totalParcelas,
            @JsonProperty("valor_total") String valorTotal) {
    }

    /** Presente só nas despesas divididas com alguém. */
    public record DivisaoInfo(
            @JsonProperty("pessoa") String pessoa,
            @JsonProperty("valor") String valor,
            @JsonProperty("recebido") boolean recebido) {
    }

    public record CompraParceladaResposta(
            @JsonProperty("compra_id") Long compraId,
            @JsonProperty("parcelas") List<DespesaResposta> parcelas) {
    }

    public record AReceberItem(
            @JsonProperty("despesa_id") Long despesaId,
            @JsonProperty("descricao") String descricao,
            @JsonProperty("data") String data,
            @JsonProperty("pessoa") String pessoa,
            @JsonProperty("valor") String valor) {
    }

    public record AReceberResposta(
            @JsonProperty("total") String total,
            @JsonProperty("itens") List<AReceberItem> itens) {
    }

    public record DespesaResposta(
            @JsonProperty("id") Long id,
            @JsonProperty("descricao") String descricao,
            @JsonProperty("categoria") CategoriaRef categoria,
            @JsonProperty("data") String data,
            @JsonProperty("valor") String valor,
            @JsonProperty("parcela") ParcelaInfo parcela,
            @JsonProperty("divisao") DivisaoInfo divisao) {
    }

    /** total = soma dos gastos pagos; total_recebido = parte já devolvida por quem dividiu (informativo). */
    public record DespesasMesResposta(
            @JsonProperty("mes") String mes,
            @JsonProperty("total") String total,
            @JsonProperty("despesas") List<DespesaResposta> despesas,
            @JsonProperty("total_recebido") String totalRecebido) {
    }
}

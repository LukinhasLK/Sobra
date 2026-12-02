package com.Sobra.Aplicativo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Compra parcelada: guarda o total e o plano; cada parcela é uma Despesa com compraId apontando para cá. */
@Entity
@Table(name = "compra_parcelada")
public class CompraParcelada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "categoria_id", nullable = false)
    private Short categoriaId;

    @Column(name = "descricao", nullable = false, length = 120)
    private String descricao;

    @Column(name = "valor_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorTotal;

    @Column(name = "parcelas", nullable = false)
    private Short parcelas;

    @Column(name = "data_primeira", nullable = false)
    private LocalDate dataPrimeira;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @PrePersist
    void antesDeInserir() {
        if (criadoEm == null) {
            criadoEm = Instant.now();
        }
    }

    public Long getId() { return id; }
    public Long getUsuarioId() { return usuarioId; }
    public void setUsuarioId(Long usuarioId) { this.usuarioId = usuarioId; }
    public Short getCategoriaId() { return categoriaId; }
    public void setCategoriaId(Short categoriaId) { this.categoriaId = categoriaId; }
    public String getDescricao() { return descricao; }
    public void setDescricao(String descricao) { this.descricao = descricao; }
    public BigDecimal getValorTotal() { return valorTotal; }
    public void setValorTotal(BigDecimal valorTotal) { this.valorTotal = valorTotal; }
    public Short getParcelas() { return parcelas; }
    public void setParcelas(Short parcelas) { this.parcelas = parcelas; }
    public LocalDate getDataPrimeira() { return dataPrimeira; }
    public void setDataPrimeira(LocalDate dataPrimeira) { this.dataPrimeira = dataPrimeira; }
    public Instant getCriadoEm() { return criadoEm; }
    public void setCriadoEm(Instant criadoEm) { this.criadoEm = criadoEm; }
}

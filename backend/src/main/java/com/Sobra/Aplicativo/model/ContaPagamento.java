package com.Sobra.Aplicativo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.LocalDate;

/** Pagamento de uma conta num mês de referência; aponta para a despesa que ele gerou. */
@Entity
@Table(name = "conta_pagamento")
public class ContaPagamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "conta_id", nullable = false)
    private Long contaId;

    @Column(name = "mes_referencia", nullable = false)
    private LocalDate mesReferencia;

    @Column(name = "pago_em", nullable = false)
    private LocalDate pagoEm;

    @Column(name = "despesa_id", nullable = false)
    private Long despesaId;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    public Long getId() { return id; }
    public Long getContaId() { return contaId; }
    public void setContaId(Long contaId) { this.contaId = contaId; }
    public LocalDate getMesReferencia() { return mesReferencia; }
    public void setMesReferencia(LocalDate mesReferencia) { this.mesReferencia = mesReferencia; }
    public LocalDate getPagoEm() { return pagoEm; }
    public void setPagoEm(LocalDate pagoEm) { this.pagoEm = pagoEm; }
    public Long getDespesaId() { return despesaId; }
    public void setDespesaId(Long despesaId) { this.despesaId = despesaId; }
    public Instant getCriadoEm() { return criadoEm; }
    public void setCriadoEm(Instant criadoEm) { this.criadoEm = criadoEm; }
}

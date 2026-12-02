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

/** "Dividi com alguém": quanto uma pessoa deve da despesa. Só um registro de controle, sem cobrança. */
@Entity
@Table(name = "divisao")
public class Divisao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "despesa_id", nullable = false, updatable = false)
    private Long despesaId;

    @Column(name = "pessoa", nullable = false, length = 60)
    private String pessoa;

    @Column(name = "valor", nullable = false, precision = 12, scale = 2)
    private BigDecimal valor;

    @Column(name = "recebido", nullable = false)
    private boolean recebido;

    @Column(name = "recebido_em")
    private LocalDate recebidoEm;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @PrePersist
    void antesDeInserir() {
        if (criadoEm == null) {
            criadoEm = Instant.now();
        }
    }

    public Long getId() { return id; }
    public Long getDespesaId() { return despesaId; }
    public void setDespesaId(Long despesaId) { this.despesaId = despesaId; }
    public String getPessoa() { return pessoa; }
    public void setPessoa(String pessoa) { this.pessoa = pessoa; }
    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
    public boolean isRecebido() { return recebido; }
    public void setRecebido(boolean recebido) { this.recebido = recebido; }
    public LocalDate getRecebidoEm() { return recebidoEm; }
    public void setRecebidoEm(LocalDate recebidoEm) { this.recebidoEm = recebidoEm; }
    public Instant getCriadoEm() { return criadoEm; }
    public void setCriadoEm(Instant criadoEm) { this.criadoEm = criadoEm; }
}

package com.Sobra.Aplicativo.repository;

import com.Sobra.Aplicativo.model.ContaPagamento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface ContaPagamentoRepository extends JpaRepository<ContaPagamento, Long> {

    Optional<ContaPagamento> findByContaIdAndMesReferencia(Long contaId, LocalDate mesReferencia);

    /** Pagamentos do mês de todas as contas do usuário. */
    @Query("""
            SELECT p FROM ContaPagamento p
            WHERE p.mesReferencia = :mes
              AND p.contaId IN (SELECT c.id FROM ContaFixa c WHERE c.usuarioId = :usuarioId)
            """)
    List<ContaPagamento> doMes(@Param("usuarioId") Long usuarioId, @Param("mes") LocalDate mes);
}

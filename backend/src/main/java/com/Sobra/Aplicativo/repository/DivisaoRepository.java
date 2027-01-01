package com.Sobra.Aplicativo.repository;

import com.Sobra.Aplicativo.model.Divisao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface DivisaoRepository extends JpaRepository<Divisao, Long> {

    Optional<Divisao> findByDespesaId(Long despesaId);

    /** Divisões de várias despesas de uma vez (sem N+1). */
    List<Divisao> findByDespesaIdIn(Collection<Long> despesaIds);

    /** Quanto ainda falta receber, por despesa, em ordem de data. [despesa_id, descricao, data, pessoa, valor] */
    @Query(value = """
            SELECT d.id, d.descricao, d.data, v.pessoa, v.valor
            FROM divisao v
            JOIN despesa d ON d.id = v.despesa_id
            WHERE d.usuario_id = :usuarioId AND v.recebido = FALSE
            ORDER BY d.data, d.id
            """, nativeQuery = true)
    List<Object[]> pendentes(@Param("usuarioId") Long usuarioId);

    /** Parte já recebida das despesas do mês (informativo na lista de Gastos). */
    @Query(value = """
            SELECT COALESCE(SUM(v.valor), 0)
            FROM divisao v
            JOIN despesa d ON d.id = v.despesa_id
            WHERE d.usuario_id = :usuarioId AND v.recebido = TRUE
              AND d.data >= :mesInicio AND d.data < :mesFim
            """, nativeQuery = true)
    java.math.BigDecimal recebidoDoMes(@Param("usuarioId") Long usuarioId,
                                       @Param("mesInicio") java.time.LocalDate mesInicio,
                                       @Param("mesFim") java.time.LocalDate mesFim);
}

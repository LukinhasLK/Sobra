package com.Sobra.Aplicativo.repository;

import com.Sobra.Aplicativo.model.Despesa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Todas as consultas filtram por usuarioId (regra 2 da seção 5.12) e usam intervalo
 * semiaberto de datas [início do mês, início do mês seguinte), que aproveita ix_despesa_usuario_data.
 */
public interface DespesaRepository extends JpaRepository<Despesa, Long> {

    /**
     * Busca uma despesa pelo id SÓ se for do usuário informado (editar e apagar).
     * O Spring Data monta a consulta a partir do nome do método:
     * "WHERE id = ? AND usuario_id = ?". Se for de outro usuário, volta vazio, igual a inexistente.
     */
    Optional<Despesa> findByIdAndUsuarioId(Long id, Long usuarioId);

    /** Várias despesas do usuário de uma vez (valor das contas pagas, sem N+1). */
    List<Despesa> findByUsuarioIdAndIdIn(Long usuarioId, java.util.Collection<Long> ids);

    /** Q2a: despesas do mês em ordem crescente de data (empate por id). */
    @Query("""
            SELECT d FROM Despesa d JOIN FETCH d.categoria
            WHERE d.usuarioId = :usuarioId
              AND d.data >= :mesInicio AND d.data < :mesFim
            ORDER BY d.data, d.id
            """)
    List<Despesa> doMes(@Param("usuarioId") Long usuarioId,
                        @Param("mesInicio") LocalDate mesInicio,
                        @Param("mesFim") LocalDate mesFim);

    /** Q2b: total do mês (0.00 se não houver despesas). */
    @Query(value = """
            SELECT COALESCE(SUM(valor), 0) AS total
            FROM despesa
            WHERE usuario_id = :usuarioId
              AND data >= :mesInicio AND data < :mesFim
            """, nativeQuery = true)
    BigDecimal totalDoMes(@Param("usuarioId") Long usuarioId,
                          @Param("mesInicio") LocalDate mesInicio,
                          @Param("mesFim") LocalDate mesFim);

    /**
     * Q1b: gasto por categoria no mês, só categorias com gasto. [codigo, nome, total]
     * O total é LÍQUIDO: desconta o que outra pessoa já devolveu (divisao.recebido). Enquanto a pessoa não
     * pagou, o gasto fica inteiro; ao marcar "recebi", abate (decisão de produto: só abate dinheiro que voltou).
     */
    @Query(value = """
            SELECT c.codigo, c.nome, SUM(d.valor - CASE WHEN v.recebido THEN v.valor ELSE 0 END) AS total
            FROM despesa d
            JOIN categoria c ON c.id = d.categoria_id
            LEFT JOIN divisao v ON v.despesa_id = d.id
            WHERE d.usuario_id = :usuarioId
              AND d.data >= :mesInicio AND d.data < :mesFim
            GROUP BY c.id, c.codigo, c.nome
            HAVING SUM(d.valor - CASE WHEN v.recebido THEN v.valor ELSE 0 END) > 0
            ORDER BY total DESC, c.id
            """, nativeQuery = true)
    List<Object[]> gastoPorCategoria(@Param("usuarioId") Long usuarioId,
                                     @Param("mesInicio") LocalDate mesInicio,
                                     @Param("mesFim") LocalDate mesFim);

    /** Parte (líquida do que já foi recebido) do gasto do mês que veio de pagamento de conta fixa (fora da média dos variáveis). */
    @Query(value = """
            SELECT COALESCE(SUM(d.valor - CASE WHEN v.recebido THEN v.valor ELSE 0 END), 0)
            FROM despesa d
            JOIN conta_pagamento p ON p.despesa_id = d.id
            LEFT JOIN divisao v ON v.despesa_id = d.id
            WHERE d.usuario_id = :usuarioId
              AND d.data >= :mesInicio AND d.data < :mesFim
            """, nativeQuery = true)
    BigDecimal gastoDeContasDoMes(@Param("usuarioId") Long usuarioId,
                                  @Param("mesInicio") LocalDate mesInicio,
                                  @Param("mesFim") LocalDate mesFim);

    /**
     * Parte (líquida) do gasto do mês que veio de parcelas. Como as contas fixas, parcela é compromisso
     * com data marcada, não ritmo diário: fica fora da média dos variáveis.
     */
    @Query(value = """
            SELECT COALESCE(SUM(d.valor - CASE WHEN v.recebido THEN v.valor ELSE 0 END), 0)
            FROM despesa d
            LEFT JOIN divisao v ON v.despesa_id = d.id
            WHERE d.usuario_id = :usuarioId AND d.compra_id IS NOT NULL
              AND d.data >= :mesInicio AND d.data < :mesFim
            """, nativeQuery = true)
    BigDecimal gastoDeParcelasDoMes(@Param("usuarioId") Long usuarioId,
                                    @Param("mesInicio") LocalDate mesInicio,
                                    @Param("mesFim") LocalDate mesFim);

    long countByCompraId(Long compraId);

    /** Parcelas de uma compra, em ordem. */
    java.util.List<Despesa> findByCompraIdOrderByParcelaNumero(Long compraId);

    /** Apaga as parcelas de número >= n (n = 1 apaga todas). As divisões vão junto (ON DELETE CASCADE). */
    @org.springframework.data.jpa.repository.Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("DELETE FROM Despesa d WHERE d.compraId = :compraId AND d.parcelaNumero >= :n")
    int apagarAPartirDaParcela(@Param("compraId") Long compraId, @Param("n") Short n);
}

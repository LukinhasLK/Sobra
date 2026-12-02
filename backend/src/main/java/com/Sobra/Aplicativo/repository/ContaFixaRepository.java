package com.Sobra.Aplicativo.repository;

import com.Sobra.Aplicativo.model.ContaFixa;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/** Todas as consultas filtram pelo dono (usuarioId). */
public interface ContaFixaRepository extends JpaRepository<ContaFixa, Long> {

    /** Só devolve a conta se for do usuário e estiver ativa; de outro usuário ou desativada = vazio (404). */
    Optional<ContaFixa> findByIdAndUsuarioIdAndAtivaTrue(Long id, Long usuarioId);

    /** Contas ativas que já existiam no mês (mes_inicio <= 1o dia do mês). */
    @Query("""
            SELECT c FROM ContaFixa c JOIN FETCH c.categoria
            WHERE c.usuarioId = :usuarioId AND c.ativa = TRUE AND c.mesInicio <= :mes
            """)
    List<ContaFixa> ativasNoMes(@Param("usuarioId") Long usuarioId, @Param("mes") LocalDate mes);
}

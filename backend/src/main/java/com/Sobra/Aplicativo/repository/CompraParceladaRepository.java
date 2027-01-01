package com.Sobra.Aplicativo.repository;

import com.Sobra.Aplicativo.model.CompraParcelada;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CompraParceladaRepository extends JpaRepository<CompraParcelada, Long> {

    /** Só devolve a compra se for do usuário (de outro usuário = inexistente = 404). */
    Optional<CompraParcelada> findByIdAndUsuarioId(Long id, Long usuarioId);
}

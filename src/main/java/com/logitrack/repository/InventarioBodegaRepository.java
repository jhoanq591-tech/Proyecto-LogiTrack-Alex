package com.logitrack.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.logitrack.model.InventarioBodega;

public interface InventarioBodegaRepository extends JpaRepository<InventarioBodega, Long> {

    Optional<InventarioBodega> findByBodegaIdAndProductoId(Long bodegaId, Long productoId);
}

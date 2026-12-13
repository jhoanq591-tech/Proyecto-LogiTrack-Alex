package com.logitrack.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.logitrack.model.InventarioBodega;

import jakarta.persistence.LockModeType;

public interface InventarioBodegaRepository extends JpaRepository<InventarioBodega, Long> {

    Optional<InventarioBodega> findByBodegaIdAndProductoId(Long bodegaId, Long productoId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from InventarioBodega i where i.bodega.id = :bodegaId and i.producto.id = :productoId")
    Optional<InventarioBodega> buscarConBloqueo(@Param("bodegaId") Long bodegaId,
                                                @Param("productoId") Long productoId);

    @Query("select coalesce(sum(i.cantidad), 0L) from InventarioBodega i where i.bodega.id = :bodegaId")
    Long totalEnBodega(@Param("bodegaId") Long bodegaId);
}

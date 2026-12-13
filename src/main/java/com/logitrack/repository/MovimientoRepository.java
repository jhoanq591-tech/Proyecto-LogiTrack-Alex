package com.logitrack.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.logitrack.model.Movimiento;

import jakarta.persistence.LockModeType;

public interface MovimientoRepository extends JpaRepository<Movimiento, Long>, JpaSpecificationExecutor<Movimiento> {

    @Override
    @EntityGraph(attributePaths = {"usuario", "anuladoPor", "bodegaOrigen", "bodegaDestino", "detalles",
            "detalles.producto"})
    List<Movimiento> findAll(Specification<Movimiento> filtro, Sort orden);

    @EntityGraph(attributePaths = {"usuario", "anuladoPor", "bodegaOrigen", "bodegaDestino", "detalles",
            "detalles.producto"})
    Optional<Movimiento> findConDetallesById(Long id);

    /** Bloquea el movimiento para que dos anulaciones simultáneas no reviertan el stock dos veces. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from Movimiento m where m.id = :id")
    Optional<Movimiento> buscarConBloqueo(@Param("id") Long id);

    @EntityGraph(attributePaths = {"usuario", "anuladoPor", "bodegaOrigen", "bodegaDestino", "detalles",
            "detalles.producto"})
    List<Movimiento> findByFechaBetweenOrderByFechaDesc(LocalDateTime desde, LocalDateTime hasta);

    @EntityGraph(attributePaths = {"usuario", "anuladoPor", "bodegaOrigen", "bodegaDestino", "detalles",
            "detalles.producto"})
    List<Movimiento> findTop5ByOrderByFechaDescIdDesc();
}

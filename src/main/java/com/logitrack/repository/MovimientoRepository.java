package com.logitrack.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.logitrack.model.Movimiento;

public interface MovimientoRepository extends JpaRepository<Movimiento, Long> {

    @EntityGraph(attributePaths = {"usuario", "bodegaOrigen", "bodegaDestino", "detalles", "detalles.producto"})
    List<Movimiento> findAllByOrderByFechaDesc();

    @EntityGraph(attributePaths = {"usuario", "bodegaOrigen", "bodegaDestino", "detalles", "detalles.producto"})
    Optional<Movimiento> findConDetallesById(Long id);

    List<Movimiento> findByFechaBetweenOrderByFechaDesc(LocalDateTime desde, LocalDateTime hasta);
}

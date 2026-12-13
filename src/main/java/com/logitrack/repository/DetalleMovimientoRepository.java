package com.logitrack.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.logitrack.model.DetalleMovimiento;

public interface DetalleMovimientoRepository extends JpaRepository<DetalleMovimiento, Long> {
}

package com.logitrack.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.logitrack.model.Bodega;

public interface BodegaRepository extends JpaRepository<Bodega, Long> {
}

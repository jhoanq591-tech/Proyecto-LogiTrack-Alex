package com.logitrack.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.logitrack.model.Bodega;

import jakarta.persistence.LockModeType;

public interface BodegaRepository extends JpaRepository<Bodega, Long> {

    /** Serializa los ingresos a una misma bodega para validar su capacidad sin condiciones de carrera. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Bodega b where b.id = :id")
    Optional<Bodega> buscarConBloqueo(@Param("id") Long id);
}

package com.logitrack.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.logitrack.model.Auditoria;
import com.logitrack.model.TipoOperacion;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Long> {

    List<Auditoria> findByUsuarioOrderByFechaDesc(String usuario);

    List<Auditoria> findByOperacionOrderByFechaDesc(TipoOperacion operacion);
}

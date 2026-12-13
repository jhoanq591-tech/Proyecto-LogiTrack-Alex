package com.logitrack.repository;

import java.time.LocalDateTime;

import org.springframework.data.jpa.domain.Specification;

import com.logitrack.model.Auditoria;
import com.logitrack.model.TipoOperacion;

public final class AuditoriaSpecifications {

    private AuditoriaSpecifications() {
    }

    public static Specification<Auditoria> conUsuario(String usuario) {
        String buscado = usuario.trim().toLowerCase();
        return (root, query, cb) -> cb.equal(cb.lower(root.get("usuario")), buscado);
    }

    public static Specification<Auditoria> conOperacion(TipoOperacion operacion) {
        return (root, query, cb) -> cb.equal(root.get("operacion"), operacion);
    }

    public static Specification<Auditoria> conEntidad(String entidad) {
        String buscada = entidad.trim().toLowerCase();
        return (root, query, cb) -> cb.equal(cb.lower(root.get("entidad")), buscada);
    }

    /** Fecha y hora mayor o igual al límite. */
    public static Specification<Auditoria> desde(LocalDateTime limite) {
        return (root, query, cb) -> cb.greaterThanOrEqualTo(root.get("fecha"), limite);
    }

    /** Fecha y hora estrictamente menor al límite (el día siguiente a 'hasta' a las 00:00). */
    public static Specification<Auditoria> antesDe(LocalDateTime limite) {
        return (root, query, cb) -> cb.lessThan(root.get("fecha"), limite);
    }
}

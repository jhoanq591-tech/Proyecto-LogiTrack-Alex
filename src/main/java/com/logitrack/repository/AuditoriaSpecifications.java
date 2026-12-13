package com.logitrack.repository;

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
}

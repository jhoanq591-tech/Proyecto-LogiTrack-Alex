package com.logitrack.repository;

import org.springframework.data.jpa.domain.Specification;

import com.logitrack.model.Movimiento;
import com.logitrack.model.TipoMovimiento;

public final class MovimientoSpecifications {

    private MovimientoSpecifications() {
    }

    public static Specification<Movimiento> conTipo(TipoMovimiento tipo) {
        return (root, query, cb) -> cb.equal(root.get("tipo"), tipo);
    }

    /** Movimientos donde la bodega participa como origen o como destino. */
    public static Specification<Movimiento> conBodega(Long bodegaId) {
        return (root, query, cb) -> cb.or(
                cb.equal(root.get("bodegaOrigen").get("id"), bodegaId),
                cb.equal(root.get("bodegaDestino").get("id"), bodegaId));
    }

    public static Specification<Movimiento> conProducto(Long productoId) {
        return (root, query, cb) -> {
            query.distinct(true);
            return cb.equal(root.join("detalles").get("producto").get("id"), productoId);
        };
    }
}

package com.logitrack.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;

import com.logitrack.model.Bodega;
import com.logitrack.model.DetalleMovimiento;
import com.logitrack.model.InventarioBodega;
import com.logitrack.model.Movimiento;
import com.logitrack.model.Producto;

class SnapshotsAuditoriaTest {

    @Test
    void detalleDeMovimientoGuardaSoloLosIdsDeSusRelaciones() {
        Movimiento movimiento = new Movimiento();
        movimiento.setId(7L);
        Producto producto = new Producto();
        producto.setId(10L);
        DetalleMovimiento detalle = new DetalleMovimiento();
        detalle.setId(3L);
        detalle.setMovimiento(movimiento);
        detalle.setProducto(producto);
        detalle.setCantidad(5);

        Map<String, Object> estado = detalle.snapshotAuditoria();

        assertEquals(7L, estado.get("movimientoId"));
        assertEquals(10L, estado.get("productoId"));
        assertEquals(5, estado.get("cantidad"));
    }

    @Test
    void inventarioGuardaBodegaProductoYCantidad() {
        Bodega bodega = new Bodega();
        bodega.setId(2L);
        Producto producto = new Producto();
        producto.setId(10L);
        InventarioBodega inventario = new InventarioBodega();
        inventario.setId(1L);
        inventario.setBodega(bodega);
        inventario.setProducto(producto);
        inventario.setCantidad(8);

        Map<String, Object> estado = inventario.snapshotAuditoria();

        assertEquals(2L, estado.get("bodegaId"));
        assertEquals(10L, estado.get("productoId"));
        assertEquals(8, estado.get("cantidad"));
    }
}

package com.logitrack.model;

import java.util.LinkedHashMap;
import java.util.Map;

import com.logitrack.audit.EntidadAuditable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Cantidad de un producto en una bodega concreta; permite el reporte de stock por bodega. */
@Entity
@Table(name = "inventario_bodega",
        uniqueConstraints = @UniqueConstraint(columnNames = {"bodega_id", "producto_id"}))
public class InventarioBodega extends EntidadAuditable {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bodega_id", nullable = false)
    private Bodega bodega;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "producto_id", nullable = false)
    private Producto producto;

    @Column(nullable = false)
    private Integer cantidad;

    public InventarioBodega() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Bodega getBodega() {
        return bodega;
    }

    public void setBodega(Bodega bodega) {
        this.bodega = bodega;
    }

    public Producto getProducto() {
        return producto;
    }

    public void setProducto(Producto producto) {
        this.producto = producto;
    }

    public Integer getCantidad() {
        return cantidad;
    }

    public void setCantidad(Integer cantidad) {
        this.cantidad = cantidad;
    }

    @Override
    public Map<String, Object> snapshotAuditoria() {
        Map<String, Object> estado = new LinkedHashMap<>();
        estado.put("id", id);
        estado.put("bodegaId", bodega.getId());
        estado.put("productoId", producto.getId());
        estado.put("cantidad", cantidad);
        return estado;
    }
}

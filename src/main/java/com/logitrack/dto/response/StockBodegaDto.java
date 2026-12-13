package com.logitrack.dto.response;

/** Unidades almacenadas hoy en una bodega (suma del inventario de todos sus productos). */
public record StockBodegaDto(Long bodegaId, String bodegaNombre, Integer capacidad, Long stockTotal) {
}

package com.logitrack.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/** Foto del estado actual del sistema; {@code generadoEn} permite mostrar "actualizado a las…" en el cliente. */
public record DashboardResponseDto(LocalDateTime generadoEn, long totalBodegas, long totalProductos,
                                   long totalMovimientos, List<StockBodegaDto> stockPorBodega,
                                   List<ProductoMasMovidoDto> productosMasMovidos,
                                   List<ProductoResponseDto> productosStockBajo,
                                   List<MovimientoResponseDto> ultimosMovimientos) {
}

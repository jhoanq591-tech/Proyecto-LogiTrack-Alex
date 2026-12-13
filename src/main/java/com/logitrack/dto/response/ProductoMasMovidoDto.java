package com.logitrack.dto.response;

/** Producto con las unidades y el número de movimientos vigentes (no anulados) en los que participó. */
public record ProductoMasMovidoDto(Long productoId, String productoNombre, Long unidadesMovidas,
                                   Long numeroMovimientos) {
}

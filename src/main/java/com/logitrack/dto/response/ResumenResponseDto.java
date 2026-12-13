package com.logitrack.dto.response;

import java.util.List;

public record ResumenResponseDto(List<StockBodegaDto> stockPorBodega,
                                 List<ProductoMasMovidoDto> productosMasMovidos) {
}

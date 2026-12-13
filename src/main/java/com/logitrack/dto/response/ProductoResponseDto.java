package com.logitrack.dto.response;

import java.math.BigDecimal;

public record ProductoResponseDto(Long id, String nombre, Long categoriaId, String categoriaNombre,
                                  Integer stock, BigDecimal precio) {
}

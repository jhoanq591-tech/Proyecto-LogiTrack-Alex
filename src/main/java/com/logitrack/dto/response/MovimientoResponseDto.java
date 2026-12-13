package com.logitrack.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import com.logitrack.model.TipoMovimiento;

public record MovimientoResponseDto(Long id, LocalDateTime fecha, TipoMovimiento tipo, String usuario,
                                    Long bodegaOrigenId, String bodegaOrigenNombre,
                                    Long bodegaDestinoId, String bodegaDestinoNombre,
                                    List<DetalleMovimientoResponseDto> detalles,
                                    boolean anulado, LocalDateTime fechaAnulacion, String anuladoPor,
                                    String motivoAnulacion) {
}

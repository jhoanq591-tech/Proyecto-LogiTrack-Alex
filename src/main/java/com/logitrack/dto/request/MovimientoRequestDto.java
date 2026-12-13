package com.logitrack.dto.request;

import java.util.List;

import com.logitrack.model.TipoMovimiento;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/**
 * ENTRADA: solo bodegaDestinoId. SALIDA: solo bodegaOrigenId. TRANSFERENCIA: ambas y distintas.
 */
public record MovimientoRequestDto(
        @NotNull(message = "El tipo de movimiento es obligatorio (ENTRADA, SALIDA o TRANSFERENCIA)")
        TipoMovimiento tipo,

        Long bodegaOrigenId,

        Long bodegaDestinoId,

        @NotEmpty(message = "Debe incluir al menos un producto")
        List<@Valid @NotNull(message = "El detalle no puede ser nulo") DetalleMovimientoRequestDto> detalles) {
}

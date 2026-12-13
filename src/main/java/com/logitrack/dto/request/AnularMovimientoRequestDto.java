package com.logitrack.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnularMovimientoRequestDto(
        @NotBlank(message = "El motivo de la anulación es obligatorio")
        @Size(max = 255, message = "El motivo admite máximo 255 caracteres")
        String motivo) {
}

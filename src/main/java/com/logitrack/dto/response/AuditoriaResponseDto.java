package com.logitrack.dto.response;

import java.time.LocalDateTime;

import com.fasterxml.jackson.databind.JsonNode;
import com.logitrack.model.TipoOperacion;

/** Los valores se devuelven como objetos JSON (no como texto escapado). */
public record AuditoriaResponseDto(Long id, TipoOperacion operacion, LocalDateTime fecha, String usuario,
                                   String entidad, Long entidadId, JsonNode valoresAnteriores,
                                   JsonNode valoresNuevos) {
}

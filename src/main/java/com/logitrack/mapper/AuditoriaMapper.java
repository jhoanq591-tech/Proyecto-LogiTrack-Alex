package com.logitrack.mapper;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.logitrack.dto.response.AuditoriaResponseDto;
import com.logitrack.model.Auditoria;

@Component
public class AuditoriaMapper {

    private final ObjectMapper objectMapper;

    public AuditoriaMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public AuditoriaResponseDto toResponse(Auditoria auditoria) {
        return new AuditoriaResponseDto(auditoria.getId(), auditoria.getOperacion(), auditoria.getFecha(),
                auditoria.getUsuario(), auditoria.getEntidad(), auditoria.getEntidadId(),
                aJson(auditoria.getValoresAnteriores()), aJson(auditoria.getValoresNuevos()));
    }

    private JsonNode aJson(String texto) {
        if (texto == null) {
            return null;
        }
        try {
            return objectMapper.readTree(texto);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("El JSON guardado en la auditoría está dañado", e);
        }
    }
}

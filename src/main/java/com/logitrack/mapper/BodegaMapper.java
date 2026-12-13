package com.logitrack.mapper;

import org.springframework.stereotype.Component;

import com.logitrack.dto.request.BodegaRequestDto;
import com.logitrack.dto.response.BodegaResponseDto;
import com.logitrack.model.Bodega;

@Component
public class BodegaMapper {

    public Bodega toEntity(BodegaRequestDto dto) {
        Bodega bodega = new Bodega();
        actualizar(bodega, dto);
        return bodega;
    }

    public void actualizar(Bodega bodega, BodegaRequestDto dto) {
        bodega.setNombre(dto.nombre().trim());
        bodega.setUbicacion(dto.ubicacion().trim());
        bodega.setCapacidad(dto.capacidad());
        bodega.setEncargado(dto.encargado().trim());
    }

    public BodegaResponseDto toResponse(Bodega bodega) {
        return new BodegaResponseDto(bodega.getId(), bodega.getNombre(), bodega.getUbicacion(),
                bodega.getCapacidad(), bodega.getEncargado());
    }
}

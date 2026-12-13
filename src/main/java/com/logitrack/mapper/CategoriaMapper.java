package com.logitrack.mapper;

import org.springframework.stereotype.Component;

import com.logitrack.dto.request.CategoriaRequestDto;
import com.logitrack.dto.response.CategoriaResponseDto;
import com.logitrack.model.Categoria;

@Component
public class CategoriaMapper {

    public Categoria toEntity(CategoriaRequestDto dto) {
        Categoria categoria = new Categoria();
        actualizar(categoria, dto);
        return categoria;
    }

    public void actualizar(Categoria categoria, CategoriaRequestDto dto) {
        categoria.setNombre(dto.nombre().trim());
        categoria.setDescripcion(dto.descripcion() == null ? null : dto.descripcion().trim());
    }

    public CategoriaResponseDto toResponse(Categoria categoria) {
        return new CategoriaResponseDto(categoria.getId(), categoria.getNombre(), categoria.getDescripcion());
    }
}

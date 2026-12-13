package com.logitrack.service;

import java.util.List;

import com.logitrack.dto.request.CategoriaRequestDto;
import com.logitrack.dto.response.CategoriaResponseDto;

public interface CategoriaService {

    List<CategoriaResponseDto> listar();

    CategoriaResponseDto obtener(Long id);

    CategoriaResponseDto crear(CategoriaRequestDto dto);

    CategoriaResponseDto actualizar(Long id, CategoriaRequestDto dto);

    void eliminar(Long id);
}

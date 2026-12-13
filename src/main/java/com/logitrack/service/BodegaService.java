package com.logitrack.service;

import java.util.List;

import com.logitrack.dto.request.BodegaRequestDto;
import com.logitrack.dto.response.BodegaResponseDto;

public interface BodegaService {

    List<BodegaResponseDto> listar();

    BodegaResponseDto obtener(Long id);

    BodegaResponseDto crear(BodegaRequestDto dto);

    BodegaResponseDto actualizar(Long id, BodegaRequestDto dto);

    void eliminar(Long id);
}

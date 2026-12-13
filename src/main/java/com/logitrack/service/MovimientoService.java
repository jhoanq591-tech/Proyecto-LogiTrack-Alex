package com.logitrack.service;

import java.util.List;

import com.logitrack.dto.request.MovimientoRequestDto;
import com.logitrack.dto.response.MovimientoResponseDto;

public interface MovimientoService {

    List<MovimientoResponseDto> listar();

    MovimientoResponseDto obtener(Long id);

    /**
     * Registra el movimiento a nombre del usuario autenticado y actualiza el stock por bodega y el total
     * del producto en la misma transacción: o se aplica todo o nada.
     */
    MovimientoResponseDto crear(MovimientoRequestDto dto);
}

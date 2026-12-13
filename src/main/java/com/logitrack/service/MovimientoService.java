package com.logitrack.service;

import java.util.List;

import com.logitrack.dto.request.AnularMovimientoRequestDto;
import com.logitrack.dto.request.MovimientoRequestDto;
import com.logitrack.dto.response.MovimientoResponseDto;
import com.logitrack.model.TipoMovimiento;

public interface MovimientoService {

    /** Lista del más reciente al más antiguo; cada filtro es opcional (nulo = sin filtrar). */
    List<MovimientoResponseDto> listar(TipoMovimiento tipo, Long bodegaId, Long productoId);

    MovimientoResponseDto obtener(Long id);

    /**
     * Registra el movimiento a nombre del usuario autenticado y actualiza el stock por bodega y el total
     * del producto en la misma transacción: o se aplica todo o nada.
     */
    MovimientoResponseDto crear(MovimientoRequestDto dto);

    /**
     * Revierte el efecto del movimiento sobre el stock y lo marca como anulado (no se borra). Falla si la
     * reversa deja stock negativo o supera la capacidad de una bodega.
     */
    MovimientoResponseDto anular(Long id, AnularMovimientoRequestDto dto);
}

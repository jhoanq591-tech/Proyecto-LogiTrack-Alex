package com.logitrack.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.logitrack.dto.response.DetalleMovimientoResponseDto;
import com.logitrack.dto.response.MovimientoResponseDto;
import com.logitrack.model.Bodega;
import com.logitrack.model.DetalleMovimiento;
import com.logitrack.model.Movimiento;

@Component
public class MovimientoMapper {

    public MovimientoResponseDto toResponse(Movimiento movimiento) {
        Bodega origen = movimiento.getBodegaOrigen();
        Bodega destino = movimiento.getBodegaDestino();
        List<DetalleMovimientoResponseDto> detalles = movimiento.getDetalles().stream()
                .map(this::toDetalleResponse)
                .toList();
        return new MovimientoResponseDto(movimiento.getId(), movimiento.getFecha(), movimiento.getTipo(),
                movimiento.getUsuario().getEmail(),
                origen == null ? null : origen.getId(), origen == null ? null : origen.getNombre(),
                destino == null ? null : destino.getId(), destino == null ? null : destino.getNombre(),
                detalles, movimiento.isAnulado(), movimiento.getFechaAnulacion(),
                movimiento.getAnuladoPor() == null ? null : movimiento.getAnuladoPor().getEmail(),
                movimiento.getMotivoAnulacion());
    }

    private DetalleMovimientoResponseDto toDetalleResponse(DetalleMovimiento detalle) {
        return new DetalleMovimientoResponseDto(detalle.getProducto().getId(), detalle.getProducto().getNombre(),
                detalle.getCantidad());
    }
}

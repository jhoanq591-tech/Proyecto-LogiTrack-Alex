package com.logitrack.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.logitrack.dto.request.AnularMovimientoRequestDto;
import com.logitrack.dto.request.MovimientoRequestDto;
import com.logitrack.dto.response.MovimientoResponseDto;
import com.logitrack.model.TipoMovimiento;
import com.logitrack.service.MovimientoService;

import jakarta.validation.Valid;

/** Los movimientos son un registro auditable: se crean, se consultan y se anulan, pero no se editan ni se borran. */
@RestController
@RequestMapping("/movimientos")
public class MovimientoController {

    private final MovimientoService movimientoService;

    public MovimientoController(MovimientoService movimientoService) {
        this.movimientoService = movimientoService;
    }

    @GetMapping
    public List<MovimientoResponseDto> listar(@RequestParam(required = false) TipoMovimiento tipo,
                                              @RequestParam(required = false) Long bodegaId,
                                              @RequestParam(required = false) Long productoId) {
        return movimientoService.listar(tipo, bodegaId, productoId);
    }

    @GetMapping("/{id}")
    public MovimientoResponseDto obtener(@PathVariable Long id) {
        return movimientoService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public MovimientoResponseDto crear(@Valid @RequestBody MovimientoRequestDto dto) {
        return movimientoService.crear(dto);
    }

    @PostMapping("/{id}/anular")
    public MovimientoResponseDto anular(@PathVariable Long id, @Valid @RequestBody AnularMovimientoRequestDto dto) {
        return movimientoService.anular(id, dto);
    }
}

package com.logitrack.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.logitrack.dto.response.MovimientoResponseDto;
import com.logitrack.dto.response.ProductoResponseDto;
import com.logitrack.dto.response.ResumenResponseDto;
import com.logitrack.service.ReporteService;

/** Consultas de solo lectura; las puede usar cualquier usuario autenticado. */
@RestController
@RequestMapping("/reportes")
public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController(ReporteService reporteService) {
        this.reporteService = reporteService;
    }

    @GetMapping("/stock-bajo")
    public List<ProductoResponseDto> stockBajo() {
        return reporteService.productosStockBajo();
    }

    @GetMapping("/movimientos")
    public List<MovimientoResponseDto> movimientosPorFechas(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        return reporteService.movimientosPorFechas(desde, hasta);
    }

    @GetMapping("/resumen")
    public ResumenResponseDto resumen() {
        return reporteService.resumen();
    }
}

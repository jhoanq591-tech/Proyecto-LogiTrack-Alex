package com.logitrack.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.logitrack.dto.response.AuditoriaResponseDto;
import com.logitrack.model.TipoOperacion;
import com.logitrack.service.AuditoriaService;

/** Solo consulta: las auditorías las genera el sistema y nadie puede crearlas, editarlas ni borrarlas. */
@RestController
@RequestMapping("/auditorias")
public class AuditoriaController {

    private final AuditoriaService auditoriaService;

    public AuditoriaController(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @GetMapping
    public List<AuditoriaResponseDto> listar(@RequestParam(required = false) String usuario,
                                             @RequestParam(required = false) TipoOperacion operacion,
                                             @RequestParam(required = false) String entidad,
                                             @RequestParam(required = false)
                                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                             @RequestParam(required = false)
                                             @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                             @RequestParam(defaultValue = "0") int pagina,
                                             @RequestParam(defaultValue = "50") int tamano) {
        return auditoriaService.listar(usuario, operacion, entidad, desde, hasta, pagina, tamano);
    }

    @GetMapping("/{id}")
    public AuditoriaResponseDto obtener(@PathVariable Long id) {
        return auditoriaService.obtener(id);
    }
}

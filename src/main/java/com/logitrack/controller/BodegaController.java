package com.logitrack.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.logitrack.dto.request.BodegaRequestDto;
import com.logitrack.dto.response.BodegaResponseDto;
import com.logitrack.service.BodegaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/bodegas")
public class BodegaController {

    private final BodegaService bodegaService;

    public BodegaController(BodegaService bodegaService) {
        this.bodegaService = bodegaService;
    }

    @GetMapping
    public List<BodegaResponseDto> listar() {
        return bodegaService.listar();
    }

    @GetMapping("/{id}")
    public BodegaResponseDto obtener(@PathVariable Long id) {
        return bodegaService.obtener(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BodegaResponseDto crear(@Valid @RequestBody BodegaRequestDto dto) {
        return bodegaService.crear(dto);
    }

    @PutMapping("/{id}")
    public BodegaResponseDto actualizar(@PathVariable Long id, @Valid @RequestBody BodegaRequestDto dto) {
        return bodegaService.actualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id) {
        bodegaService.eliminar(id);
    }
}

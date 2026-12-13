package com.logitrack.service;

import java.util.List;

import com.logitrack.dto.request.ProductoRequestDto;
import com.logitrack.dto.response.ProductoResponseDto;

public interface ProductoService {

    List<ProductoResponseDto> listar();

    ProductoResponseDto obtener(Long id);

    ProductoResponseDto crear(ProductoRequestDto dto);

    ProductoResponseDto actualizar(Long id, ProductoRequestDto dto);

    void eliminar(Long id);
}

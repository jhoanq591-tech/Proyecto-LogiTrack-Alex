package com.logitrack.mapper;

import org.springframework.stereotype.Component;

import com.logitrack.dto.request.ProductoRequestDto;
import com.logitrack.dto.response.ProductoResponseDto;
import com.logitrack.model.Categoria;
import com.logitrack.model.Producto;

@Component
public class ProductoMapper {

    public Producto toEntity(ProductoRequestDto dto, Categoria categoria) {
        Producto producto = new Producto();
        actualizar(producto, dto, categoria);
        return producto;
    }

    public void actualizar(Producto producto, ProductoRequestDto dto, Categoria categoria) {
        producto.setNombre(dto.nombre().trim());
        producto.setCategoria(categoria);
        producto.setStock(dto.stock());
        producto.setPrecio(dto.precio());
    }

    public ProductoResponseDto toResponse(Producto producto) {
        Categoria categoria = producto.getCategoria();
        return new ProductoResponseDto(producto.getId(), producto.getNombre(), categoria.getId(),
                categoria.getNombre(), producto.getStock(), producto.getPrecio());
    }
}

package com.logitrack.service.impl;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.logitrack.dto.request.CategoriaRequestDto;
import com.logitrack.dto.response.CategoriaResponseDto;
import com.logitrack.exception.ConflictException;
import com.logitrack.exception.ResourceNotFoundException;
import com.logitrack.mapper.CategoriaMapper;
import com.logitrack.model.Categoria;
import com.logitrack.repository.CategoriaRepository;
import com.logitrack.repository.ProductoRepository;
import com.logitrack.service.CategoriaService;

@Service
public class CategoriaServiceImpl implements CategoriaService {

    private final CategoriaRepository categoriaRepository;
    private final ProductoRepository productoRepository;
    private final CategoriaMapper categoriaMapper;

    public CategoriaServiceImpl(CategoriaRepository categoriaRepository, ProductoRepository productoRepository,
                                CategoriaMapper categoriaMapper) {
        this.categoriaRepository = categoriaRepository;
        this.productoRepository = productoRepository;
        this.categoriaMapper = categoriaMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoriaResponseDto> listar() {
        return categoriaRepository.findAll().stream().map(categoriaMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CategoriaResponseDto obtener(Long id) {
        return categoriaMapper.toResponse(buscar(id));
    }

    @Override
    @Transactional
    public CategoriaResponseDto crear(CategoriaRequestDto dto) {
        validarNombreLibre(dto.nombre(), null);
        return categoriaMapper.toResponse(categoriaRepository.save(categoriaMapper.toEntity(dto)));
    }

    @Override
    @Transactional
    public CategoriaResponseDto actualizar(Long id, CategoriaRequestDto dto) {
        Categoria categoria = buscar(id);
        validarNombreLibre(dto.nombre(), categoria);
        categoriaMapper.actualizar(categoria, dto);
        return categoriaMapper.toResponse(categoriaRepository.save(categoria));
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Categoria categoria = buscar(id);
        if (productoRepository.existsByCategoriaId(id)) {
            throw new ConflictException("La categoría tiene productos asociados y no puede eliminarse");
        }
        categoriaRepository.delete(categoria);
    }

    private Categoria buscar(Long id) {
        return categoriaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Categoría", id));
    }

    /** Rechaza nombres repetidos; al actualizar se permite conservar el nombre actual. */
    private void validarNombreLibre(String nombre, Categoria actual) {
        String limpio = nombre.trim();
        boolean mismoNombre = actual != null && actual.getNombre().equalsIgnoreCase(limpio);
        if (!mismoNombre && categoriaRepository.existsByNombreIgnoreCase(limpio)) {
            throw new ConflictException("Ya existe una categoría con el nombre '" + limpio + "'");
        }
    }
}

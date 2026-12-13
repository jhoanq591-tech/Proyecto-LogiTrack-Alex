package com.logitrack.service.impl;

import java.util.List;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.logitrack.dto.request.BodegaRequestDto;
import com.logitrack.dto.response.BodegaResponseDto;
import com.logitrack.exception.ConflictException;
import com.logitrack.exception.ResourceNotFoundException;
import com.logitrack.mapper.BodegaMapper;
import com.logitrack.model.Bodega;
import com.logitrack.repository.BodegaRepository;
import com.logitrack.service.BodegaService;

@Service
public class BodegaServiceImpl implements BodegaService {

    private final BodegaRepository bodegaRepository;
    private final BodegaMapper bodegaMapper;

    public BodegaServiceImpl(BodegaRepository bodegaRepository, BodegaMapper bodegaMapper) {
        this.bodegaRepository = bodegaRepository;
        this.bodegaMapper = bodegaMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<BodegaResponseDto> listar() {
        return bodegaRepository.findAll().stream().map(bodegaMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public BodegaResponseDto obtener(Long id) {
        return bodegaMapper.toResponse(buscar(id));
    }

    @Override
    @Transactional
    public BodegaResponseDto crear(BodegaRequestDto dto) {
        return bodegaMapper.toResponse(bodegaRepository.save(bodegaMapper.toEntity(dto)));
    }

    @Override
    @Transactional
    public BodegaResponseDto actualizar(Long id, BodegaRequestDto dto) {
        Bodega bodega = buscar(id);
        bodegaMapper.actualizar(bodega, dto);
        return bodegaMapper.toResponse(bodegaRepository.save(bodega));
    }

    @Override
    @Transactional
    public void eliminar(Long id) {
        Bodega bodega = buscar(id);
        try {
            bodegaRepository.delete(bodega);
            bodegaRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("La bodega tiene inventario o movimientos asociados y no puede eliminarse");
        }
    }

    private Bodega buscar(Long id) {
        return bodegaRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Bodega", id));
    }
}

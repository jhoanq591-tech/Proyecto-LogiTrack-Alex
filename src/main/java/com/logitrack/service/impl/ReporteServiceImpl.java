package com.logitrack.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.logitrack.dto.response.DashboardResponseDto;
import com.logitrack.dto.response.MovimientoResponseDto;
import com.logitrack.dto.response.ProductoResponseDto;
import com.logitrack.dto.response.ResumenResponseDto;
import com.logitrack.exception.ReglaNegocioException;
import com.logitrack.mapper.MovimientoMapper;
import com.logitrack.mapper.ProductoMapper;
import com.logitrack.model.Producto;
import com.logitrack.repository.BodegaRepository;
import com.logitrack.repository.DetalleMovimientoRepository;
import com.logitrack.repository.MovimientoRepository;
import com.logitrack.repository.ProductoRepository;
import com.logitrack.service.ReporteService;

@Service
public class ReporteServiceImpl implements ReporteService {

    static final int UMBRAL_STOCK_BAJO = 10;
    static final int TOP_PRODUCTOS_MOVIDOS = 5;

    private final ProductoRepository productoRepository;
    private final MovimientoRepository movimientoRepository;
    private final BodegaRepository bodegaRepository;
    private final DetalleMovimientoRepository detalleRepository;
    private final ProductoMapper productoMapper;
    private final MovimientoMapper movimientoMapper;

    public ReporteServiceImpl(ProductoRepository productoRepository, MovimientoRepository movimientoRepository,
                              BodegaRepository bodegaRepository, DetalleMovimientoRepository detalleRepository,
                              ProductoMapper productoMapper, MovimientoMapper movimientoMapper) {
        this.productoRepository = productoRepository;
        this.movimientoRepository = movimientoRepository;
        this.bodegaRepository = bodegaRepository;
        this.detalleRepository = detalleRepository;
        this.productoMapper = productoMapper;
        this.movimientoMapper = movimientoMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductoResponseDto> productosStockBajo() {
        return productoRepository.findByStockLessThan(UMBRAL_STOCK_BAJO).stream()
                .sorted(Comparator.comparing(Producto::getStock).thenComparing(Producto::getNombre))
                .map(productoMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovimientoResponseDto> movimientosPorFechas(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new ReglaNegocioException("La fecha 'desde' no puede ser posterior a 'hasta'");
        }
        // La columna es DATETIME (segundos): 23:59:59 cubre todo el último día sin que MySQL redondee al siguiente.
        return movimientoRepository
                .findByFechaBetweenOrderByFechaDesc(desde.atStartOfDay(), hasta.atTime(LocalTime.of(23, 59, 59)))
                .stream()
                .map(movimientoMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenResponseDto resumen() {
        return new ResumenResponseDto(bodegaRepository.stockPorBodega(),
                detalleRepository.productosMasMovidos(PageRequest.of(0, TOP_PRODUCTOS_MOVIDOS)));
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResponseDto dashboard() {
        ResumenResponseDto resumen = resumen();
        List<MovimientoResponseDto> ultimosMovimientos = movimientoRepository.findTop5ByOrderByFechaDescIdDesc()
                .stream()
                .map(movimientoMapper::toResponse)
                .toList();
        return new DashboardResponseDto(LocalDateTime.now(), bodegaRepository.count(), productoRepository.count(),
                movimientoRepository.count(), resumen.stockPorBodega(), resumen.productosMasMovidos(),
                productosStockBajo(), ultimosMovimientos);
    }
}

package com.logitrack.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import com.logitrack.dto.response.DashboardResponseDto;
import com.logitrack.dto.response.ProductoMasMovidoDto;
import com.logitrack.dto.response.ProductoResponseDto;
import com.logitrack.dto.response.ResumenResponseDto;
import com.logitrack.dto.response.StockBodegaDto;
import com.logitrack.exception.ReglaNegocioException;
import com.logitrack.mapper.MovimientoMapper;
import com.logitrack.mapper.ProductoMapper;
import com.logitrack.model.Categoria;
import com.logitrack.model.Producto;
import com.logitrack.repository.BodegaRepository;
import com.logitrack.repository.DetalleMovimientoRepository;
import com.logitrack.repository.MovimientoRepository;
import com.logitrack.repository.ProductoRepository;
import com.logitrack.service.impl.ReporteServiceImpl;

@ExtendWith(MockitoExtension.class)
class ReporteServiceTest {

    @Mock
    private ProductoRepository productoRepository;
    @Mock
    private MovimientoRepository movimientoRepository;
    @Mock
    private BodegaRepository bodegaRepository;
    @Mock
    private DetalleMovimientoRepository detalleRepository;

    private ReporteServiceImpl servicio;

    @BeforeEach
    void preparar() {
        servicio = new ReporteServiceImpl(productoRepository, movimientoRepository, bodegaRepository,
                detalleRepository, new ProductoMapper(), new MovimientoMapper());
    }

    @Test
    void stockBajoConsultaConUmbralDiezYOrdenaDelMenorAlMayor() {
        when(productoRepository.findByStockLessThan(10)).thenReturn(List.of(
                producto(1L, "Teclado", 8), producto(2L, "Mouse", 2), producto(3L, "Cable", 8)));

        List<ProductoResponseDto> respuesta = servicio.productosStockBajo();

        assertEquals(List.of("Mouse", "Cable", "Teclado"),
                respuesta.stream().map(ProductoResponseDto::nombre).toList());
    }

    @Test
    void movimientosPorFechasIncluyeElDiaCompletoDeAmbosExtremos() {
        when(movimientoRepository.findByFechaBetweenOrderByFechaDesc(any(), any())).thenReturn(List.of());

        servicio.movimientosPorFechas(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        verify(movimientoRepository).findByFechaBetweenOrderByFechaDesc(
                LocalDateTime.of(2026, 12, 1, 0, 0, 0), LocalDateTime.of(2026, 12, 31, 23, 59, 59));
    }

    @Test
    void movimientosPorFechasAceptaUnSoloDia() {
        when(movimientoRepository.findByFechaBetweenOrderByFechaDesc(any(), any())).thenReturn(List.of());

        assertTrue(servicio.movimientosPorFechas(LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 5)).isEmpty());
    }

    @Test
    void movimientosPorFechasRechazaRangoInvertidoSinConsultar() {
        assertThrows(ReglaNegocioException.class,
                () -> servicio.movimientosPorFechas(LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1)));

        verify(movimientoRepository, never()).findByFechaBetweenOrderByFechaDesc(any(), any());
    }

    @Test
    void resumenLimitaLosProductosMovidosAlTopCinco() {
        List<StockBodegaDto> stock = List.of(new StockBodegaDto(1L, "Central", 100, 40L));
        List<ProductoMasMovidoDto> movidos = List.of(new ProductoMasMovidoDto(10L, "Laptop", 30L, 4L));
        when(bodegaRepository.stockPorBodega()).thenReturn(stock);
        when(detalleRepository.productosMasMovidos(any(Pageable.class))).thenReturn(movidos);

        ResumenResponseDto resumen = servicio.resumen();

        assertEquals(stock, resumen.stockPorBodega());
        assertEquals(movidos, resumen.productosMasMovidos());
        ArgumentCaptor<Pageable> limite = ArgumentCaptor.forClass(Pageable.class);
        verify(detalleRepository).productosMasMovidos(limite.capture());
        assertEquals(5, limite.getValue().getPageSize());
    }

    @Test
    void dashboardReuneTotalesStockBajoYUltimosMovimientos() {
        when(bodegaRepository.stockPorBodega()).thenReturn(List.of());
        when(detalleRepository.productosMasMovidos(any(Pageable.class))).thenReturn(List.of());
        when(productoRepository.findByStockLessThan(10)).thenReturn(List.of(producto(2L, "Mouse", 2)));
        when(movimientoRepository.findTop5ByOrderByFechaDescIdDesc()).thenReturn(List.of());
        when(bodegaRepository.count()).thenReturn(3L);
        when(productoRepository.count()).thenReturn(6L);
        when(movimientoRepository.count()).thenReturn(4L);

        DashboardResponseDto dashboard = servicio.dashboard();

        assertEquals(3L, dashboard.totalBodegas());
        assertEquals(6L, dashboard.totalProductos());
        assertEquals(4L, dashboard.totalMovimientos());
        assertEquals(1, dashboard.productosStockBajo().size());
        assertTrue(dashboard.ultimosMovimientos().isEmpty());
    }

    private Producto producto(Long id, String nombre, int stock) {
        Categoria categoria = new Categoria();
        categoria.setId(1L);
        categoria.setNombre("General");
        Producto producto = new Producto();
        producto.setId(id);
        producto.setNombre(nombre);
        producto.setCategoria(categoria);
        producto.setStock(stock);
        producto.setPrecio(BigDecimal.TEN);
        return producto;
    }
}

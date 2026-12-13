package com.logitrack.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;

import com.logitrack.dto.request.DetalleMovimientoRequestDto;
import com.logitrack.dto.request.MovimientoRequestDto;
import com.logitrack.dto.response.MovimientoResponseDto;
import com.logitrack.exception.ReglaNegocioException;
import com.logitrack.exception.StockInsuficienteException;
import com.logitrack.mapper.MovimientoMapper;
import com.logitrack.model.Bodega;
import com.logitrack.model.InventarioBodega;
import com.logitrack.model.Movimiento;
import com.logitrack.model.Producto;
import com.logitrack.model.TipoMovimiento;
import com.logitrack.model.Usuario;
import com.logitrack.repository.BodegaRepository;
import com.logitrack.repository.InventarioBodegaRepository;
import com.logitrack.repository.MovimientoRepository;
import com.logitrack.repository.ProductoRepository;
import com.logitrack.repository.UsuarioRepository;
import com.logitrack.service.impl.MovimientoServiceImpl;

@ExtendWith(MockitoExtension.class)
class MovimientoServiceTest {

    @Mock
    private MovimientoRepository movimientoRepository;
    @Mock
    private BodegaRepository bodegaRepository;
    @Mock
    private ProductoRepository productoRepository;
    @Mock
    private InventarioBodegaRepository inventarioRepository;
    @Mock
    private UsuarioRepository usuarioRepository;

    private MovimientoServiceImpl servicio;
    private Bodega bodega1;
    private Bodega bodega2;
    private Producto producto;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        servicio = new MovimientoServiceImpl(movimientoRepository, bodegaRepository, productoRepository,
                inventarioRepository, usuarioRepository, new MovimientoMapper());

        bodega1 = bodega(1L, "Central", 100);
        bodega2 = bodega(2L, "Norte", 100);
        producto = new Producto();
        producto.setId(10L);
        producto.setNombre("Laptop");
        producto.setStock(20);
        usuario = new Usuario();
        usuario.setEmail("ana@logitrack.com");

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("ana@logitrack.com", null, AuthorityUtils.NO_AUTHORITIES));
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void entradaSumaAlInventarioDeLaBodegaYAlStockTotal() {
        when(bodegaRepository.buscarConBloqueo(2L)).thenReturn(Optional.of(bodega2));
        when(inventarioRepository.totalEnBodega(2L)).thenReturn(10L);
        when(usuarioRepository.findByEmail("ana@logitrack.com")).thenReturn(Optional.of(usuario));
        when(productoRepository.buscarConBloqueo(10L)).thenReturn(Optional.of(producto));
        when(inventarioRepository.buscarConBloqueo(2L, 10L)).thenReturn(Optional.empty());
        when(inventarioRepository.save(any(InventarioBodega.class))).thenAnswer(i -> i.getArgument(0));
        when(movimientoRepository.save(any(Movimiento.class))).thenAnswer(i -> i.getArgument(0));

        MovimientoResponseDto respuesta = servicio.crear(peticion(TipoMovimiento.ENTRADA, null, 2L, 10L, 5));

        assertEquals(25, producto.getStock());
        assertEquals("ana@logitrack.com", respuesta.usuario());
        assertEquals(5, respuesta.detalles().get(0).cantidad());
    }

    @Test
    void salidaSinExistenciasEnLaBodegaFallaYNoGuarda() {
        InventarioBodega enOrigen = inventario(bodega1, 3);
        when(bodegaRepository.findById(1L)).thenReturn(Optional.of(bodega1));
        when(usuarioRepository.findByEmail("ana@logitrack.com")).thenReturn(Optional.of(usuario));
        when(productoRepository.buscarConBloqueo(10L)).thenReturn(Optional.of(producto));
        when(inventarioRepository.buscarConBloqueo(1L, 10L)).thenReturn(Optional.of(enOrigen));

        assertThrows(StockInsuficienteException.class,
                () -> servicio.crear(peticion(TipoMovimiento.SALIDA, 1L, null, 10L, 5)));

        assertEquals(3, enOrigen.getCantidad());
        assertEquals(20, producto.getStock());
        verify(movimientoRepository, never()).save(any());
    }

    @Test
    void salidaDescuentaDelInventarioYDelStockTotal() {
        InventarioBodega enOrigen = inventario(bodega1, 8);
        when(bodegaRepository.findById(1L)).thenReturn(Optional.of(bodega1));
        when(usuarioRepository.findByEmail("ana@logitrack.com")).thenReturn(Optional.of(usuario));
        when(productoRepository.buscarConBloqueo(10L)).thenReturn(Optional.of(producto));
        when(inventarioRepository.buscarConBloqueo(1L, 10L)).thenReturn(Optional.of(enOrigen));
        when(movimientoRepository.save(any(Movimiento.class))).thenAnswer(i -> i.getArgument(0));

        servicio.crear(peticion(TipoMovimiento.SALIDA, 1L, null, 10L, 5));

        assertEquals(3, enOrigen.getCantidad());
        assertEquals(15, producto.getStock());
    }

    @Test
    void transferenciaMueveEntreBodegasSinCambiarElStockTotal() {
        InventarioBodega enOrigen = inventario(bodega1, 8);
        InventarioBodega enDestino = inventario(bodega2, 1);
        when(bodegaRepository.findById(1L)).thenReturn(Optional.of(bodega1));
        when(bodegaRepository.buscarConBloqueo(2L)).thenReturn(Optional.of(bodega2));
        when(inventarioRepository.totalEnBodega(2L)).thenReturn(1L);
        when(usuarioRepository.findByEmail("ana@logitrack.com")).thenReturn(Optional.of(usuario));
        when(productoRepository.buscarConBloqueo(10L)).thenReturn(Optional.of(producto));
        when(inventarioRepository.buscarConBloqueo(1L, 10L)).thenReturn(Optional.of(enOrigen));
        when(inventarioRepository.buscarConBloqueo(2L, 10L)).thenReturn(Optional.of(enDestino));
        when(movimientoRepository.save(any(Movimiento.class))).thenAnswer(i -> i.getArgument(0));

        servicio.crear(peticion(TipoMovimiento.TRANSFERENCIA, 1L, 2L, 10L, 5));

        assertEquals(3, enOrigen.getCantidad());
        assertEquals(6, enDestino.getCantidad());
        assertEquals(20, producto.getStock());
    }

    @Test
    void rechazaIngresoQueSuperaLaCapacidadDeLaBodega() {
        when(bodegaRepository.buscarConBloqueo(2L)).thenReturn(Optional.of(bodega2));
        when(inventarioRepository.totalEnBodega(2L)).thenReturn(98L);

        assertThrows(ReglaNegocioException.class,
                () -> servicio.crear(peticion(TipoMovimiento.ENTRADA, null, 2L, 10L, 5)));
        verify(movimientoRepository, never()).save(any());
    }

    @Test
    void transferenciaEntreLaMismaBodegaSeRechaza() {
        assertThrows(ReglaNegocioException.class,
                () -> servicio.crear(peticion(TipoMovimiento.TRANSFERENCIA, 1L, 1L, 10L, 5)));
    }

    @Test
    void entradaConBodegaDeOrigenSeRechaza() {
        assertThrows(ReglaNegocioException.class,
                () -> servicio.crear(peticion(TipoMovimiento.ENTRADA, 1L, 2L, 10L, 5)));
    }

    @Test
    void salidaSinBodegaDeOrigenSeRechaza() {
        assertThrows(ReglaNegocioException.class,
                () -> servicio.crear(peticion(TipoMovimiento.SALIDA, null, null, 10L, 5)));
    }

    @Test
    void productoRepetidoEnElMismoMovimientoSeRechaza() {
        MovimientoRequestDto peticion = new MovimientoRequestDto(TipoMovimiento.ENTRADA, null, 2L, List.of(
                new DetalleMovimientoRequestDto(10L, 1), new DetalleMovimientoRequestDto(10L, 2)));

        assertThrows(ReglaNegocioException.class, () -> servicio.crear(peticion));
    }

    private MovimientoRequestDto peticion(TipoMovimiento tipo, Long origen, Long destino, Long productoId,
                                          int cantidad) {
        return new MovimientoRequestDto(tipo, origen, destino,
                List.of(new DetalleMovimientoRequestDto(productoId, cantidad)));
    }

    private Bodega bodega(Long id, String nombre, int capacidad) {
        Bodega bodega = new Bodega();
        bodega.setId(id);
        bodega.setNombre(nombre);
        bodega.setCapacidad(capacidad);
        return bodega;
    }

    private InventarioBodega inventario(Bodega bodega, int cantidad) {
        InventarioBodega inventario = new InventarioBodega();
        inventario.setBodega(bodega);
        inventario.setProducto(producto);
        inventario.setCantidad(cantidad);
        return inventario;
    }
}

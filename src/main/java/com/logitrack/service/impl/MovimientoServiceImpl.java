package com.logitrack.service.impl;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.logitrack.dto.request.DetalleMovimientoRequestDto;
import com.logitrack.dto.request.MovimientoRequestDto;
import com.logitrack.dto.response.MovimientoResponseDto;
import com.logitrack.exception.CredencialesInvalidasException;
import com.logitrack.exception.ReglaNegocioException;
import com.logitrack.exception.ResourceNotFoundException;
import com.logitrack.exception.StockInsuficienteException;
import com.logitrack.mapper.MovimientoMapper;
import com.logitrack.model.Bodega;
import com.logitrack.model.DetalleMovimiento;
import com.logitrack.model.InventarioBodega;
import com.logitrack.model.Movimiento;
import com.logitrack.model.Producto;
import com.logitrack.model.Usuario;
import com.logitrack.repository.BodegaRepository;
import com.logitrack.repository.InventarioBodegaRepository;
import com.logitrack.repository.MovimientoRepository;
import com.logitrack.repository.ProductoRepository;
import com.logitrack.repository.UsuarioRepository;
import com.logitrack.security.UsuarioActual;
import com.logitrack.service.MovimientoService;

@Service
public class MovimientoServiceImpl implements MovimientoService {

    private final MovimientoRepository movimientoRepository;
    private final BodegaRepository bodegaRepository;
    private final ProductoRepository productoRepository;
    private final InventarioBodegaRepository inventarioRepository;
    private final UsuarioRepository usuarioRepository;
    private final MovimientoMapper movimientoMapper;

    public MovimientoServiceImpl(MovimientoRepository movimientoRepository, BodegaRepository bodegaRepository,
                                 ProductoRepository productoRepository,
                                 InventarioBodegaRepository inventarioRepository,
                                 UsuarioRepository usuarioRepository, MovimientoMapper movimientoMapper) {
        this.movimientoRepository = movimientoRepository;
        this.bodegaRepository = bodegaRepository;
        this.productoRepository = productoRepository;
        this.inventarioRepository = inventarioRepository;
        this.usuarioRepository = usuarioRepository;
        this.movimientoMapper = movimientoMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovimientoResponseDto> listar() {
        return movimientoRepository.findAllByOrderByFechaDesc().stream().map(movimientoMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MovimientoResponseDto obtener(Long id) {
        return movimientoRepository.findConDetallesById(id)
                .map(movimientoMapper::toResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Movimiento", id));
    }

    @Override
    @Transactional
    public MovimientoResponseDto crear(MovimientoRequestDto dto) {
        validarBodegasSegunTipo(dto);
        // Orden fijo por producto: evita bloqueos cruzados entre movimientos simultáneos.
        List<DetalleMovimientoRequestDto> detalles = ordenarSinRepetidos(dto.detalles());

        Bodega origen = dto.bodegaOrigenId() == null ? null : buscarBodega(dto.bodegaOrigenId());
        Bodega destino = dto.bodegaDestinoId() == null ? null : buscarBodegaConBloqueo(dto.bodegaDestinoId());
        if (destino != null) {
            validarCapacidad(destino, detalles);
        }

        Movimiento movimiento = new Movimiento();
        movimiento.setFecha(LocalDateTime.now());
        movimiento.setTipo(dto.tipo());
        movimiento.setUsuario(usuarioActual());
        movimiento.setBodegaOrigen(origen);
        movimiento.setBodegaDestino(destino);

        for (DetalleMovimientoRequestDto item : detalles) {
            Producto producto = productoRepository.buscarConBloqueo(item.productoId())
                    .orElseThrow(() -> new ResourceNotFoundException("Producto", item.productoId()));
            aplicar(movimiento, producto, item.cantidad());

            DetalleMovimiento detalle = new DetalleMovimiento();
            detalle.setProducto(producto);
            detalle.setCantidad(item.cantidad());
            movimiento.agregarDetalle(detalle);
        }
        return movimientoMapper.toResponse(movimientoRepository.save(movimiento));
    }

    private void validarBodegasSegunTipo(MovimientoRequestDto dto) {
        Long origen = dto.bodegaOrigenId();
        Long destino = dto.bodegaDestinoId();
        switch (dto.tipo()) {
            case ENTRADA -> {
                exigir(destino != null, "La entrada requiere bodega de destino");
                exigir(origen == null, "La entrada no lleva bodega de origen");
            }
            case SALIDA -> {
                exigir(origen != null, "La salida requiere bodega de origen");
                exigir(destino == null, "La salida no lleva bodega de destino");
            }
            case TRANSFERENCIA -> {
                exigir(origen != null && destino != null, "La transferencia requiere bodega de origen y de destino");
                exigir(!origen.equals(destino), "La bodega de origen y la de destino deben ser distintas");
            }
        }
    }

    private List<DetalleMovimientoRequestDto> ordenarSinRepetidos(List<DetalleMovimientoRequestDto> detalles) {
        Set<Long> vistos = new HashSet<>();
        for (DetalleMovimientoRequestDto detalle : detalles) {
            exigir(vistos.add(detalle.productoId()),
                    "El producto " + detalle.productoId() + " aparece repetido; sume sus cantidades en una sola línea");
        }
        return detalles.stream().sorted(Comparator.comparing(DetalleMovimientoRequestDto::productoId)).toList();
    }

    private void validarCapacidad(Bodega destino, List<DetalleMovimientoRequestDto> detalles) {
        long entrante = detalles.stream().mapToLong(DetalleMovimientoRequestDto::cantidad).sum();
        long ocupado = inventarioRepository.totalEnBodega(destino.getId());
        long libre = destino.getCapacidad() - ocupado;
        exigir(entrante <= libre, "La bodega '" + destino.getNombre() + "' no tiene capacidad: espacio libre "
                + Math.max(libre, 0) + ", se intentan ingresar " + entrante);
    }

    private void aplicar(Movimiento movimiento, Producto producto, int cantidad) {
        switch (movimiento.getTipo()) {
            case ENTRADA -> {
                sumar(inventario(movimiento.getBodegaDestino(), producto), cantidad);
                producto.setStock(producto.getStock() + cantidad);
            }
            case SALIDA -> {
                restar(inventario(movimiento.getBodegaOrigen(), producto), cantidad);
                restarStockTotal(producto, movimiento.getBodegaOrigen(), cantidad);
            }
            case TRANSFERENCIA -> transferir(movimiento, producto, cantidad);
        }
    }

    /** Bloquea las filas de inventario siempre en orden de id de bodega para evitar interbloqueos. */
    private void transferir(Movimiento movimiento, Producto producto, int cantidad) {
        Bodega origen = movimiento.getBodegaOrigen();
        Bodega destino = movimiento.getBodegaDestino();
        InventarioBodega enOrigen;
        InventarioBodega enDestino;
        if (destino.getId() < origen.getId()) {
            enDestino = inventario(destino, producto);
            enOrigen = inventario(origen, producto);
        } else {
            enOrigen = inventario(origen, producto);
            enDestino = inventario(destino, producto);
        }
        restar(enOrigen, cantidad);
        sumar(enDestino, cantidad);
    }

    private InventarioBodega inventario(Bodega bodega, Producto producto) {
        return inventarioRepository.buscarConBloqueo(bodega.getId(), producto.getId())
                .orElseGet(() -> {
                    InventarioBodega nuevo = new InventarioBodega();
                    nuevo.setBodega(bodega);
                    nuevo.setProducto(producto);
                    nuevo.setCantidad(0);
                    return inventarioRepository.save(nuevo);
                });
    }

    private void sumar(InventarioBodega inventario, int cantidad) {
        inventario.setCantidad(inventario.getCantidad() + cantidad);
    }

    private void restar(InventarioBodega inventario, int cantidad) {
        if (inventario.getCantidad() < cantidad) {
            throw new StockInsuficienteException(inventario.getProducto().getNombre(),
                    inventario.getBodega().getNombre(), inventario.getCantidad(), cantidad);
        }
        inventario.setCantidad(inventario.getCantidad() - cantidad);
    }

    private void restarStockTotal(Producto producto, Bodega bodega, int cantidad) {
        if (producto.getStock() < cantidad) {
            throw new StockInsuficienteException(producto.getNombre(), bodega.getNombre(),
                    producto.getStock(), cantidad);
        }
        producto.setStock(producto.getStock() - cantidad);
    }

    private Bodega buscarBodega(Long id) {
        return bodegaRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Bodega", id));
    }

    private Bodega buscarBodegaConBloqueo(Long id) {
        return bodegaRepository.buscarConBloqueo(id).orElseThrow(() -> new ResourceNotFoundException("Bodega", id));
    }

    private Usuario usuarioActual() {
        String email = UsuarioActual.email().orElseThrow(CredencialesInvalidasException::new);
        return usuarioRepository.findByEmail(email).orElseThrow(CredencialesInvalidasException::new);
    }

    private void exigir(boolean condicion, String mensaje) {
        if (!condicion) {
            throw new ReglaNegocioException(mensaje);
        }
    }
}

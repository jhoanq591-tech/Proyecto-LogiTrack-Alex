package com.logitrack.repository;

import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.logitrack.dto.response.ProductoMasMovidoDto;
import com.logitrack.model.DetalleMovimiento;

public interface DetalleMovimientoRepository extends JpaRepository<DetalleMovimiento, Long> {

    /** Los movimientos anulados no cuentan: su efecto ya fue revertido. */
    @Query("""
            select new com.logitrack.dto.response.ProductoMasMovidoDto(p.id, p.nombre, sum(d.cantidad),
                   count(distinct m.id))
            from DetalleMovimiento d join d.producto p join d.movimiento m
            where m.anulado = false
            group by p.id, p.nombre
            order by sum(d.cantidad) desc, p.nombre
            """)
    List<ProductoMasMovidoDto> productosMasMovidos(Pageable limite);
}

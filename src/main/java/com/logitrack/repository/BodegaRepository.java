package com.logitrack.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.logitrack.dto.response.StockBodegaDto;
import com.logitrack.model.Bodega;

import jakarta.persistence.LockModeType;

public interface BodegaRepository extends JpaRepository<Bodega, Long> {

    /** Serializa los ingresos a una misma bodega para validar su capacidad sin condiciones de carrera. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select b from Bodega b where b.id = :id")
    Optional<Bodega> buscarConBloqueo(@Param("id") Long id);

    /** Incluye las bodegas vacías (stock 0), por eso es un left join desde la bodega. */
    @Query("""
            select new com.logitrack.dto.response.StockBodegaDto(b.id, b.nombre, b.capacidad,
                   coalesce(sum(i.cantidad), 0L))
            from Bodega b left join InventarioBodega i on i.bodega = b
            group by b.id, b.nombre, b.capacidad
            order by b.nombre
            """)
    List<StockBodegaDto> stockPorBodega();
}

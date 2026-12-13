package com.logitrack.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.logitrack.model.Producto;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

    @Override
    @EntityGraph(attributePaths = "categoria")
    List<Producto> findAll();

    List<Producto> findByStockLessThan(Integer stock);

    boolean existsByCategoriaId(Long categoriaId);
}

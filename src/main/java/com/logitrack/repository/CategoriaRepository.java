package com.logitrack.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.logitrack.model.Categoria;

public interface CategoriaRepository extends JpaRepository<Categoria, Long> {

    boolean existsByNombreIgnoreCase(String nombre);
}

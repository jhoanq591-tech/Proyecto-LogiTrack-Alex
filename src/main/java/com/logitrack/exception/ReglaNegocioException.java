package com.logitrack.exception;

/** Petición bien formada pero que incumple una regla del negocio. */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}

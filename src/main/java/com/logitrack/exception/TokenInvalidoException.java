package com.logitrack.exception;

public class TokenInvalidoException extends RuntimeException {

    public TokenInvalidoException() {
        super("El refresh token es inválido, está vencido o ya fue usado");
    }
}

package com.logitrack.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.UNAUTHORIZED)
public class TokenInvalidoException extends RuntimeException {

    public TokenInvalidoException() {
        super("El refresh token es inválido, está vencido o ya fue usado");
    }
}

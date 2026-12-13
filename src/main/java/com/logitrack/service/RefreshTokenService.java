package com.logitrack.service;

import com.logitrack.model.Usuario;

public interface RefreshTokenService {

    /** Crea y guarda un refresh token para el usuario; devuelve el valor en claro (solo se entrega una vez). */
    String emitir(Usuario usuario);

    /**
     * Valida el refresh token y lo marca como usado (rotación). Si ya estaba usado se asume robo y se
     * revocan todos los tokens del usuario.
     */
    Usuario consumir(String refreshToken);
}

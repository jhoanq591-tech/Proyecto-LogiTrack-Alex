package com.logitrack.dto.response;

import com.logitrack.model.Rol;

/**
 * @param token         JWT de acceso (vida corta) para el encabezado Authorization
 * @param refreshToken  token opaco de vida larga para pedir un nuevo par en /auth/refresh
 * @param expiraEnMs    vigencia del JWT de acceso
 */
public record AuthResponseDto(String token, String refreshToken, String tipo, String nombre, String email,
                              Rol rol, long expiraEnMs) {
}

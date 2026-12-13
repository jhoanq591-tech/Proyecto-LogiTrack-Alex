package com.logitrack.dto.response;

import com.logitrack.model.Rol;

public record AuthResponseDto(String token, String tipo, String nombre, String email, Rol rol, long expiraEnMs) {
}

package com.logitrack.service;

import com.logitrack.dto.request.LoginRequestDto;
import com.logitrack.dto.request.RefreshTokenRequestDto;
import com.logitrack.dto.request.RegisterRequestDto;
import com.logitrack.dto.response.AuthResponseDto;

public interface AuthService {

    AuthResponseDto login(LoginRequestDto dto);

    /** Crea un usuario con el rol indicado en la petición (ADMIN o EMPLEADO). */
    AuthResponseDto register(RegisterRequestDto dto);

    /** Cambia un refresh token válido por un nuevo par de tokens (el anterior queda inutilizable). */
    AuthResponseDto refresh(RefreshTokenRequestDto dto);
}

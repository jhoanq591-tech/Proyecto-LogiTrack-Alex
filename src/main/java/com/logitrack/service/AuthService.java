package com.logitrack.service;

import com.logitrack.dto.request.LoginRequestDto;
import com.logitrack.dto.request.RegisterRequestDto;
import com.logitrack.dto.response.AuthResponseDto;

public interface AuthService {

    AuthResponseDto login(LoginRequestDto dto);

    /** Crea un usuario con rol EMPLEADO; los ADMIN solo se crean directamente en la base de datos. */
    AuthResponseDto register(RegisterRequestDto dto);
}

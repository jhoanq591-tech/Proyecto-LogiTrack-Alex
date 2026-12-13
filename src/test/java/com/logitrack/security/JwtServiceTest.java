package com.logitrack.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import io.jsonwebtoken.JwtException;

class JwtServiceTest {

    private static final String SECRETO = "secreto-de-pruebas-con-mas-de-32-caracteres";

    private final UserDetails usuario = User.withUsername("ana@logitrack.com").password("x").roles("EMPLEADO").build();

    @Test
    void generaTokenQueSeValidaYDevuelveElCorreo() {
        JwtService servicio = new JwtService(SECRETO, 60_000);

        String token = servicio.generarToken(usuario);

        assertEquals("ana@logitrack.com", servicio.extraerEmail(token));
        assertTrue(servicio.esValido(token, usuario));
    }

    @Test
    void rechazaTokenVencido() {
        JwtService servicio = new JwtService(SECRETO, -1_000);

        String token = servicio.generarToken(usuario);

        assertThrows(JwtException.class, () -> servicio.extraerEmail(token));
    }

    @Test
    void rechazaTokenFirmadoConOtroSecreto() {
        String token = new JwtService(SECRETO, 60_000).generarToken(usuario);
        JwtService otro = new JwtService("otro-secreto-distinto-con-mas-de-32-caracteres", 60_000);

        assertThrows(JwtException.class, () -> otro.extraerEmail(token));
    }

    @Test
    void rechazaTokenAlterado() {
        JwtService servicio = new JwtService(SECRETO, 60_000);
        String token = servicio.generarToken(usuario) + "x";

        assertThrows(JwtException.class, () -> servicio.extraerEmail(token));
    }

    @Test
    void noArrancaConSecretoCorto() {
        assertThrows(IllegalStateException.class, () -> new JwtService("corto", 60_000));
    }

    @Test
    void tokenDeOtroUsuarioNoEsValido() {
        JwtService servicio = new JwtService(SECRETO, 60_000);
        String token = servicio.generarToken(usuario);
        UserDetails otroUsuario = User.withUsername("otro@logitrack.com").password("x").roles("ADMIN").build();

        assertFalse(servicio.esValido(token, otroUsuario));
    }
}

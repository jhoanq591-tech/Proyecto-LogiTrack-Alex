package com.logitrack.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.logitrack.exception.TokenInvalidoException;
import com.logitrack.model.RefreshToken;
import com.logitrack.model.Usuario;
import com.logitrack.repository.RefreshTokenRepository;
import com.logitrack.service.impl.RefreshTokenServiceImpl;

@ExtendWith(MockitoExtension.class)
class RefreshTokenServiceTest {

    @Mock
    private RefreshTokenRepository repositorio;

    private RefreshTokenServiceImpl servicio;
    private Usuario usuario;

    @BeforeEach
    void preparar() {
        servicio = new RefreshTokenServiceImpl(repositorio, 60_000);
        usuario = new Usuario();
        usuario.setId(7L);
    }

    @Test
    void emiteTokenYGuardaSoloSuHash() {
        String valor = servicio.emitir(usuario);

        ArgumentCaptor<RefreshToken> guardado = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repositorio).save(guardado.capture());
        assertNotEquals(valor, guardado.getValue().getTokenHash());
        assertEquals(64, guardado.getValue().getTokenHash().length());
        assertFalse(guardado.getValue().isRevocado());
        assertTrue(guardado.getValue().getExpiraEn().isAfter(LocalDateTime.now()));
    }

    @Test
    void consumeTokenValidoYLoRevoca() {
        String valor = servicio.emitir(usuario);
        ArgumentCaptor<RefreshToken> guardado = ArgumentCaptor.forClass(RefreshToken.class);
        verify(repositorio).save(guardado.capture());
        RefreshToken token = guardado.getValue();
        when(repositorio.findByTokenHash(token.getTokenHash())).thenReturn(Optional.of(token));

        Usuario resultado = servicio.consumir(valor);

        assertEquals(usuario, resultado);
        assertTrue(token.isRevocado());
    }

    @Test
    void rechazaTokenDesconocido() {
        when(repositorio.findByTokenHash(anyString())).thenReturn(Optional.empty());

        assertThrows(TokenInvalidoException.class, () -> servicio.consumir("inexistente"));
    }

    @Test
    void rechazaTokenVencido() {
        RefreshToken vencido = tokenGuardado(LocalDateTime.now().minusMinutes(1), false);
        when(repositorio.findByTokenHash(anyString())).thenReturn(Optional.of(vencido));

        assertThrows(TokenInvalidoException.class, () -> servicio.consumir("cualquiera"));
        verify(repositorio, never()).revocarTodosDe(any());
    }

    @Test
    void reutilizarTokenYaUsadoRevocaTodosLosDelUsuario() {
        RefreshToken usado = tokenGuardado(LocalDateTime.now().plusMinutes(5), true);
        when(repositorio.findByTokenHash(anyString())).thenReturn(Optional.of(usado));

        assertThrows(TokenInvalidoException.class, () -> servicio.consumir("cualquiera"));
        verify(repositorio).revocarTodosDe(7L);
    }

    private RefreshToken tokenGuardado(LocalDateTime expiraEn, boolean revocado) {
        RefreshToken token = new RefreshToken();
        token.setUsuario(usuario);
        token.setExpiraEn(expiraEn);
        token.setRevocado(revocado);
        return token;
    }
}

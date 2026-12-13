package com.logitrack.audit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.logitrack.model.Bodega;
import com.logitrack.model.TipoOperacion;
import com.logitrack.model.Usuario;
import com.logitrack.model.Rol;
import com.logitrack.service.AuditoriaService;

@ExtendWith(MockitoExtension.class)
class AuditoriaListenerTest {

    @Mock
    private AuditoriaService auditoriaService;

    private AuditoriaListener listener;
    private Bodega bodega;

    @BeforeEach
    void preparar() {
        listener = new AuditoriaListener(auditoriaService);
        bodega = new Bodega();
        bodega.setId(1L);
        bodega.setNombre("Central");
        bodega.setUbicacion("Bogotá");
        bodega.setCapacidad(100);
        bodega.setEncargado("Laura");
    }

    @Test
    void insertRegistraSoloValoresNuevos() {
        listener.alInsertar(bodega);

        ArgumentCaptor<Map<String, Object>> nuevo = mapaCaptor();
        verify(auditoriaService).registrar(eq(TipoOperacion.INSERT), eq("Bodega"), eq(1L), isNull(), nuevo.capture(),
                isNull());
        assertEquals("Central", nuevo.getValue().get("nombre"));
    }

    @Test
    void updateRegistraValoresAnterioresYNuevos() {
        listener.alCargar(bodega);
        bodega.setNombre("Central Bogotá");
        bodega.setCapacidad(200);

        listener.alActualizar(bodega);

        ArgumentCaptor<Map<String, Object>> anterior = mapaCaptor();
        ArgumentCaptor<Map<String, Object>> nuevo = mapaCaptor();
        verify(auditoriaService).registrar(eq(TipoOperacion.UPDATE), eq("Bodega"), eq(1L),
                anterior.capture(), nuevo.capture(), isNull());
        assertEquals("Central", anterior.getValue().get("nombre"));
        assertEquals(100, anterior.getValue().get("capacidad"));
        assertEquals("Central Bogotá", nuevo.getValue().get("nombre"));
        assertEquals(200, nuevo.getValue().get("capacidad"));
    }

    @Test
    void updateSinCambiosEnElEstadoAuditadoNoRegistraNada() {
        listener.alCargar(bodega);

        listener.alActualizar(bodega);

        verify(auditoriaService, never()).registrar(any(), any(), any(), any(), any(), any());
    }

    @Test
    void segundoUpdateTomaComoAnteriorElResultadoDelPrimero() {
        listener.alCargar(bodega);
        bodega.setNombre("Uno");
        listener.alActualizar(bodega);
        bodega.setNombre("Dos");

        listener.alActualizar(bodega);

        ArgumentCaptor<Map<String, Object>> anterior = mapaCaptor();
        verify(auditoriaService).registrar(eq(TipoOperacion.UPDATE), eq("Bodega"), eq(1L), anterior.capture(),
                org.mockito.ArgumentMatchers.argThat(m -> "Dos".equals(m.get("nombre"))), isNull());
        assertEquals("Uno", anterior.getValue().get("nombre"));
    }

    @Test
    void deleteRegistraElUltimoEstadoComoValoresAnteriores() {
        listener.alCargar(bodega);

        listener.alEliminar(bodega);

        ArgumentCaptor<Map<String, Object>> anterior = mapaCaptor();
        verify(auditoriaService).registrar(eq(TipoOperacion.DELETE), eq("Bodega"), eq(1L), anterior.capture(),
                isNull(), isNull());
        assertEquals("Central", anterior.getValue().get("nombre"));
    }

    @Test
    void snapshotDeUsuarioNoIncluyeLaContrasena() {
        Usuario usuario = new Usuario();
        usuario.setId(5L);
        usuario.setEmail("ana@logitrack.com");
        usuario.setPassword("hash-secreto");
        usuario.setRol(Rol.EMPLEADO);

        Map<String, Object> estado = usuario.snapshotAuditoria();

        assertFalse(estado.containsKey("password"));
        assertEquals("ana@logitrack.com", estado.get("email"));
    }

    @Test
    void usuarioNuevoSeRegistraConSuPropioCorreoCuandoNoHaySesion() {
        Usuario usuario = new Usuario();
        usuario.setId(5L);
        usuario.setEmail("ana@logitrack.com");
        usuario.setRol(Rol.EMPLEADO);

        listener.alInsertar(usuario);

        verify(auditoriaService).registrar(eq(TipoOperacion.INSERT), eq("Usuario"), eq(5L), isNull(), any(),
                eq("ana@logitrack.com"));
    }

    @Test
    void ignoraObjetosQueNoSonAuditables() {
        listener.alInsertar("no soy una entidad auditable");

        verify(auditoriaService, never()).registrar(any(), any(), any(), any(), any(), any());
        assertNull(bodega.getEstadoAuditado());
    }

    @SuppressWarnings("unchecked")
    private ArgumentCaptor<Map<String, Object>> mapaCaptor() {
        return ArgumentCaptor.forClass((Class<Map<String, Object>>) (Class<?>) Map.class);
    }
}

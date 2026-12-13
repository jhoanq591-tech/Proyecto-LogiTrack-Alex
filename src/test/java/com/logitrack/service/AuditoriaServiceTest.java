package com.logitrack.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.logitrack.exception.ReglaNegocioException;
import com.logitrack.exception.ResourceNotFoundException;
import com.logitrack.mapper.AuditoriaMapper;
import com.logitrack.model.Auditoria;
import com.logitrack.model.TipoOperacion;
import com.logitrack.repository.AuditoriaRepository;
import com.logitrack.service.impl.AuditoriaServiceImpl;

@ExtendWith(MockitoExtension.class)
class AuditoriaServiceTest {

    @Mock
    private AuditoriaRepository repositorio;

    private AuditoriaServiceImpl servicio;

    @BeforeEach
    void preparar() {
        ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        servicio = new AuditoriaServiceImpl(repositorio, new AuditoriaMapper(mapper), mapper);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("admin@logitrack.com", null, AuthorityUtils.NO_AUTHORITIES));
    }

    @AfterEach
    void limpiar() {
        SecurityContextHolder.clearContext();
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.clearSynchronization();
        }
        TransactionSynchronizationManager.unbindResourceIfPossible(claveInterna());
    }

    @Test
    void sinTransaccionGuardaDeInmediatoConElUsuarioYElJson() {
        servicio.registrar(TipoOperacion.INSERT, "Bodega", 3L, null, estado("Central", 100), null);

        ArgumentCaptor<Auditoria> guardada = ArgumentCaptor.forClass(Auditoria.class);
        verify(repositorio).save(guardada.capture());
        Auditoria auditoria = guardada.getValue();
        assertEquals(TipoOperacion.INSERT, auditoria.getOperacion());
        assertEquals("admin@logitrack.com", auditoria.getUsuario());
        assertEquals("Bodega", auditoria.getEntidad());
        assertEquals(3L, auditoria.getEntidadId());
        assertNull(auditoria.getValoresAnteriores());
        assertTrue(auditoria.getValoresNuevos().contains("\"nombre\":\"Central\""));
    }

    @Test
    void sinUsuarioAutenticadoRegistraComoAnonimo() {
        SecurityContextHolder.clearContext();

        servicio.registrar(TipoOperacion.INSERT, "Usuario", 9L, null, estado("Ana", 1), null);

        ArgumentCaptor<Auditoria> guardada = ArgumentCaptor.forClass(Auditoria.class);
        verify(repositorio).save(guardada.capture());
        assertEquals("ANONIMO", guardada.getValue().getUsuario());
    }

    @Test
    void sinSesionUsaElUsuarioIndicadoPorLaEntidad() {
        SecurityContextHolder.clearContext();

        servicio.registrar(TipoOperacion.INSERT, "Usuario", 9L, null, estado("Ana", 1), "ana@logitrack.com");

        ArgumentCaptor<Auditoria> guardada = ArgumentCaptor.forClass(Auditoria.class);
        verify(repositorio).save(guardada.capture());
        assertEquals("ana@logitrack.com", guardada.getValue().getUsuario());
    }

    @Test
    void conSesionIgnoraElUsuarioAlternativo() {
        servicio.registrar(TipoOperacion.INSERT, "Usuario", 9L, null, estado("Ana", 1), "ana@logitrack.com");

        ArgumentCaptor<Auditoria> guardada = ArgumentCaptor.forClass(Auditoria.class);
        verify(repositorio).save(guardada.capture());
        assertEquals("admin@logitrack.com", guardada.getValue().getUsuario());
    }

    @Test
    void obtenerUnaAuditoriaInexistenteDevuelve404() {
        when(repositorio.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> servicio.obtener(99L));
    }

    @Test
    void rangoDeFechasInvertidoSeRechaza() {
        assertThrows(ReglaNegocioException.class, () -> servicio.listar(null, null, null,
                LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1), 0, 50));
    }

    @Test
    void conservaLosCamposNulosEnElJson() {
        Map<String, Object> conNulo = estado("Central", 100);
        conNulo.put("descripcion", null);

        servicio.registrar(TipoOperacion.UPDATE, "Categoria", 1L, estado("Central", 100), conNulo, null);

        ArgumentCaptor<Auditoria> guardada = ArgumentCaptor.forClass(Auditoria.class);
        verify(repositorio).save(guardada.capture());
        assertTrue(guardada.getValue().getValoresNuevos().contains("\"descripcion\":null"));
    }

    @Test
    void dentroDeUnaTransaccionGuardaRecienEnBeforeCommit() {
        TransactionSynchronizationManager.initSynchronization();

        servicio.registrar(TipoOperacion.UPDATE, "Bodega", 3L, estado("Central", 100), estado("Norte", 100), null);
        servicio.registrar(TipoOperacion.DELETE, "Bodega", 4L, estado("Sur", 50), null, null);

        verify(repositorio, never()).save(any());
        verify(repositorio, never()).saveAll(any());

        List<TransactionSynchronization> sincronizaciones = TransactionSynchronizationManager.getSynchronizations();
        assertEquals(1, sincronizaciones.size());
        sincronizaciones.get(0).beforeCommit(false);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Auditoria>> guardadas = ArgumentCaptor.forClass(List.class);
        verify(repositorio).flush();
        verify(repositorio).saveAll(guardadas.capture());
        assertEquals(2, guardadas.getValue().size());
        assertNull(guardadas.getValue().get(1).getValoresNuevos());

        sincronizaciones.get(0).afterCompletion(TransactionSynchronization.STATUS_COMMITTED);
    }

    @Test
    void siLaTransaccionSeRevierteNoSeGuardaNada() {
        TransactionSynchronizationManager.initSynchronization();
        servicio.registrar(TipoOperacion.INSERT, "Bodega", 3L, null, estado("Central", 100), null);

        TransactionSynchronizationManager.getSynchronizations()
                .forEach(s -> s.afterCompletion(TransactionSynchronization.STATUS_ROLLED_BACK));

        verify(repositorio, never()).save(any());
        verify(repositorio, never()).saveAll(any());
    }

    private Map<String, Object> estado(String nombre, int capacidad) {
        Map<String, Object> estado = new LinkedHashMap<>();
        estado.put("nombre", nombre);
        estado.put("capacidad", capacidad);
        estado.put("creada", LocalDateTime.of(2026, 12, 1, 9, 0));
        return estado;
    }

    /** Clave privada del servicio; se recupera por reflexión solo para dejar limpio el hilo entre pruebas. */
    private Object claveInterna() {
        try {
            var campo = AuditoriaServiceImpl.class.getDeclaredField("CLAVE_PENDIENTES");
            campo.setAccessible(true);
            return campo.get(null);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }
}

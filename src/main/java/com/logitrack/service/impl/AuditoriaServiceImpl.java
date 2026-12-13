package com.logitrack.service.impl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.logitrack.dto.response.AuditoriaResponseDto;
import com.logitrack.mapper.AuditoriaMapper;
import com.logitrack.model.Auditoria;
import com.logitrack.model.TipoOperacion;
import com.logitrack.repository.AuditoriaRepository;
import com.logitrack.repository.AuditoriaSpecifications;
import com.logitrack.security.UsuarioActual;
import com.logitrack.service.AuditoriaService;

@Service
public class AuditoriaServiceImpl implements AuditoriaService {

    private static final String USUARIO_ANONIMO = "ANONIMO";
    private static final int TAMANO_MAXIMO = 200;
    private static final Object CLAVE_PENDIENTES = new Object();

    private final AuditoriaRepository auditoriaRepository;
    private final AuditoriaMapper auditoriaMapper;
    private final ObjectMapper objectMapper;

    public AuditoriaServiceImpl(AuditoriaRepository auditoriaRepository, AuditoriaMapper auditoriaMapper,
                                ObjectMapper objectMapper) {
        this.auditoriaRepository = auditoriaRepository;
        this.auditoriaMapper = auditoriaMapper;
        // Copia propia: en la auditoría los campos nulos también se guardan (un campo que pasa a null es un cambio).
        this.objectMapper = objectMapper.copy().setSerializationInclusion(JsonInclude.Include.ALWAYS);
    }

    @Override
    public void registrar(TipoOperacion operacion, String entidad, Long entidadId,
                          Map<String, Object> anterior, Map<String, Object> nuevo) {
        Auditoria auditoria = new Auditoria();
        auditoria.setOperacion(operacion);
        auditoria.setFecha(LocalDateTime.now());
        auditoria.setUsuario(UsuarioActual.email().orElse(USUARIO_ANONIMO));
        auditoria.setEntidad(entidad);
        auditoria.setEntidadId(entidadId);
        auditoria.setValoresAnteriores(aJson(anterior));
        auditoria.setValoresNuevos(aJson(nuevo));

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            pendientes().auditorias.add(auditoria);
        } else {
            auditoriaRepository.save(auditoria);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditoriaResponseDto> listar(String usuario, TipoOperacion operacion, String entidad,
                                             int pagina, int tamano) {
        List<Specification<Auditoria>> filtros = new ArrayList<>();
        if (usuario != null && !usuario.isBlank()) {
            filtros.add(AuditoriaSpecifications.conUsuario(usuario));
        }
        if (operacion != null) {
            filtros.add(AuditoriaSpecifications.conOperacion(operacion));
        }
        if (entidad != null && !entidad.isBlank()) {
            filtros.add(AuditoriaSpecifications.conEntidad(entidad));
        }
        PageRequest pagina2 = PageRequest.of(Math.max(pagina, 0), Math.min(Math.max(tamano, 1), TAMANO_MAXIMO),
                Sort.by(Sort.Direction.DESC, "fecha").and(Sort.by(Sort.Direction.DESC, "id")));
        return auditoriaRepository.findAll(Specification.allOf(filtros), pagina2).stream()
                .map(auditoriaMapper::toResponse)
                .toList();
    }

    private String aJson(Map<String, Object> estado) {
        if (estado == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(estado);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar a JSON el estado a auditar", e);
        }
    }

    /**
     * Las auditorías se acumulan durante la transacción y se guardan en beforeCommit, dentro de la misma
     * transacción. Los callbacks de JPA corren en pleno flush y no pueden usar el EntityManager.
     */
    private Pendientes pendientes() {
        Pendientes existentes = (Pendientes) TransactionSynchronizationManager.getResource(CLAVE_PENDIENTES);
        if (existentes != null) {
            return existentes;
        }
        Pendientes nuevas = new Pendientes();
        TransactionSynchronizationManager.bindResource(CLAVE_PENDIENTES, nuevas);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void beforeCommit(boolean soloLectura) {
                if (soloLectura) {
                    return;
                }
                // El flush dispara los callbacks de los cambios que aún no se han enviado a la base.
                auditoriaRepository.flush();
                auditoriaRepository.saveAll(new ArrayList<>(nuevas.auditorias));
                nuevas.auditorias.clear();
            }

            @Override
            public void afterCompletion(int estado) {
                TransactionSynchronizationManager.unbindResourceIfPossible(CLAVE_PENDIENTES);
            }
        });
        return nuevas;
    }

    private static final class Pendientes {
        private final List<Auditoria> auditorias = new ArrayList<>();
    }
}

package com.logitrack.audit;

import java.util.Map;

import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import com.logitrack.model.TipoOperacion;
import com.logitrack.service.AuditoriaService;

import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PostRemove;
import jakarta.persistence.PostUpdate;

/**
 * Listener de JPA que registra INSERT, UPDATE y DELETE de las entidades {@link EntidadAuditable}.
 * El servicio se inyecta {@link Lazy} para evitar el ciclo con el EntityManagerFactory al arrancar.
 */
@Component
public class AuditoriaListener {

    private final AuditoriaService auditoriaService;

    public AuditoriaListener(@Lazy AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @PostLoad
    public void alCargar(Object entidad) {
        if (entidad instanceof EntidadAuditable auditable) {
            auditable.setEstadoAuditado(auditable.snapshotAuditoria());
        }
    }

    @PostPersist
    public void alInsertar(Object entidad) {
        if (entidad instanceof EntidadAuditable auditable) {
            Map<String, Object> nuevo = auditable.snapshotAuditoria();
            auditoriaService.registrar(TipoOperacion.INSERT, auditable.nombreEntidad(), auditable.getId(), null, nuevo,
                    auditable.usuarioSiAnonimo());
            auditable.setEstadoAuditado(nuevo);
        }
    }

    @PostUpdate
    public void alActualizar(Object entidad) {
        if (entidad instanceof EntidadAuditable auditable) {
            Map<String, Object> anterior = auditable.getEstadoAuditado();
            Map<String, Object> nuevo = auditable.snapshotAuditoria();
            if (!nuevo.equals(anterior)) {
                auditoriaService.registrar(TipoOperacion.UPDATE, auditable.nombreEntidad(), auditable.getId(),
                        anterior, nuevo, auditable.usuarioSiAnonimo());
            }
            auditable.setEstadoAuditado(nuevo);
        }
    }

    @PostRemove
    public void alEliminar(Object entidad) {
        if (entidad instanceof EntidadAuditable auditable) {
            Map<String, Object> anterior = auditable.getEstadoAuditado() != null
                    ? auditable.getEstadoAuditado()
                    : auditable.snapshotAuditoria();
            auditoriaService.registrar(TipoOperacion.DELETE, auditable.nombreEntidad(), auditable.getId(),
                    anterior, null, auditable.usuarioSiAnonimo());
        }
    }
}

package com.logitrack.audit;

import java.util.Map;

import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.Transient;

/**
 * Base de las entidades que se auditan automáticamente. El listener se hereda, así que basta con extender
 * esta clase e indicar qué campos forman el estado auditado.
 */
@MappedSuperclass
@EntityListeners(AuditoriaListener.class)
public abstract class EntidadAuditable {

    /** Estado con el que se cargó o guardó la entidad; sirve como "valores anteriores" en un UPDATE. */
    @Transient
    private Map<String, Object> estadoAuditado;

    public abstract Long getId();

    /**
     * Estado actual en tipos simples (las relaciones solo con su id) para serializarlo a JSON sin tocar
     * relaciones perezosas ni datos sensibles como contraseñas.
     */
    public abstract Map<String, Object> snapshotAuditoria();

    public Map<String, Object> getEstadoAuditado() {
        return estadoAuditado;
    }

    public void setEstadoAuditado(Map<String, Object> estadoAuditado) {
        this.estadoAuditado = estadoAuditado;
    }

    /** Usuario a registrar cuando no hay sesión (por ejemplo, un usuario que se registra a sí mismo). */
    public String usuarioSiAnonimo() {
        return null;
    }

    public String nombreEntidad() {
        return getClass().getSimpleName();
    }
}

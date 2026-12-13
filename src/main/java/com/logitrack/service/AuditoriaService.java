package com.logitrack.service;

import java.util.List;
import java.util.Map;

import com.logitrack.dto.response.AuditoriaResponseDto;
import com.logitrack.model.TipoOperacion;

public interface AuditoriaService {

    /**
     * Registra un cambio con el usuario autenticado y el estado anterior y nuevo en JSON. Dentro de una
     * transacción se guarda justo antes del commit, así queda o se descarta junto con el cambio auditado.
     */
    void registrar(TipoOperacion operacion, String entidad, Long entidadId,
                   Map<String, Object> anterior, Map<String, Object> nuevo);

    /** Más recientes primero; los filtros son opcionales y el tamaño de página se limita a 200. */
    List<AuditoriaResponseDto> listar(String usuario, TipoOperacion operacion, String entidad,
                                      int pagina, int tamano);
}

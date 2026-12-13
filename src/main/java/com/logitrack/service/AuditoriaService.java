package com.logitrack.service;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import com.logitrack.dto.response.AuditoriaResponseDto;
import com.logitrack.model.TipoOperacion;

public interface AuditoriaService {

    /**
     * Registra un cambio con el usuario autenticado y el estado anterior y nuevo en JSON. Dentro de una
     * transacción se guarda justo antes del commit, así queda o se descarta junto con el cambio auditado.
     *
     * @param usuarioSiAnonimo usuario a registrar si no hay sesión; si es nulo se registra como ANONIMO
     */
    void registrar(TipoOperacion operacion, String entidad, Long entidadId,
                   Map<String, Object> anterior, Map<String, Object> nuevo, String usuarioSiAnonimo);

    AuditoriaResponseDto obtener(Long id);

    /**
     * Más recientes primero. Los filtros son opcionales; desde y hasta son fechas inclusivas y el tamaño de
     * página se limita a 200.
     */
    List<AuditoriaResponseDto> listar(String usuario, TipoOperacion operacion, String entidad,
                                      LocalDate desde, LocalDate hasta, int pagina, int tamano);
}

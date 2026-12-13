package com.logitrack.config;

import java.util.List;

import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;

/** Documentación Swagger: todas las rutas piden Bearer JWT salvo las de autenticación. */
@Configuration
public class OpenApiConfig {

    private static final String ESQUEMA_JWT = "bearerAuth";
    private static final List<String> RUTAS_SIN_TOKEN = List.of("/auth/login", "/auth/register", "/auth/refresh");

    @Bean
    OpenAPI logiTrackOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("LogiTrack API")
                        .version("1.0")
                        .description("Gestión y auditoría de bodegas, productos y movimientos de inventario. "
                                + "Obtenga un token en POST /auth/login y péguelo en «Authorize»."))
                .components(new Components().addSecuritySchemes(ESQUEMA_JWT, new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(ESQUEMA_JWT));
    }

    /** Quita el candado de login/registro/refresh: son públicas aunque el resto exija token. */
    @Bean
    OpenApiCustomizer rutasPublicasSinSeguridad() {
        return openApi -> RUTAS_SIN_TOKEN.forEach(ruta -> {
            if (openApi.getPaths() != null && openApi.getPaths().get(ruta) != null) {
                openApi.getPaths().get(ruta).readOperations().forEach(operacion -> operacion.setSecurity(List.of()));
            }
        });
    }
}

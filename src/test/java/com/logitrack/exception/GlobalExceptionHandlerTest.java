package com.logitrack.exception;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

class GlobalExceptionHandlerTest {

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.standaloneSetup(new ControladorDePrueba())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void noEncontradoDevuelve404ConElFormatoUniforme() throws Exception {
        mvc.perform(get("/prueba/no-encontrado"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Bodega con id 9 no existe"))
                .andExpect(jsonPath("$.path").value("/prueba/no-encontrado"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    void conflictoEIntegridadDevuelven409() throws Exception {
        mvc.perform(get("/prueba/conflicto")).andExpect(status().isConflict());
        mvc.perform(get("/prueba/integridad")).andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "La operación viola una restricción de datos (duplicado o registro en uso)"));
    }

    @Test
    void reglaDeNegocioYStockInsuficienteDevuelven400() throws Exception {
        mvc.perform(get("/prueba/regla")).andExpect(status().isBadRequest());
        mvc.perform(get("/prueba/stock")).andExpect(status().isBadRequest());
    }

    @Test
    void credencialesYTokenInvalidosDevuelven401() throws Exception {
        mvc.perform(get("/prueba/credenciales")).andExpect(status().isUnauthorized());
        mvc.perform(get("/prueba/token")).andExpect(status().isUnauthorized());
    }

    @Test
    void accesoDenegadoDevuelve403() throws Exception {
        mvc.perform(get("/prueba/prohibido")).andExpect(status().isForbidden());
    }

    @Test
    void validacionListaLosCamposInvalidos() throws Exception {
        mvc.perform(post("/prueba/validar").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\",\"codigo\":\"abcdefghijk\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.allOf(
                        org.hamcrest.Matchers.containsString("nombre:"),
                        org.hamcrest.Matchers.containsString("codigo:"))));
    }

    @Test
    void jsonMalformadoDevuelve400() throws Exception {
        mvc.perform(post("/prueba/validar").contentType(MediaType.APPLICATION_JSON).content("{no es json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void parametroFaltanteOConTipoIncorrectoDevuelve400() throws Exception {
        mvc.perform(get("/prueba/numero")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Falta el parámetro obligatorio 'n'"));
        mvc.perform(get("/prueba/numero").param("n", "abc")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("El parámetro 'n' tiene un valor inválido"));
    }

    @Test
    void metodoNoSoportadoDevuelve405() throws Exception {
        mvc.perform(post("/prueba/no-encontrado")).andExpect(status().isMethodNotAllowed());
    }

    @Test
    void errorInesperadoDevuelve500SinFiltrarElDetalle() throws Exception {
        mvc.perform(get("/prueba/error"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("Error interno del servidor"));
    }

    record Cuerpo(@NotBlank String nombre, @Size(max = 5) String codigo) {
    }

    @RestController
    static class ControladorDePrueba {

        @GetMapping("/prueba/no-encontrado")
        String noEncontrado() {
            throw new ResourceNotFoundException("Bodega", 9L);
        }

        @GetMapping("/prueba/conflicto")
        String conflicto() {
            throw new ConflictException("Ya existe");
        }

        @GetMapping("/prueba/integridad")
        String integridad() {
            throw new DataIntegrityViolationException("Duplicate entry 'x' for key 'uk'");
        }

        @GetMapping("/prueba/regla")
        String regla() {
            throw new ReglaNegocioException("Regla incumplida");
        }

        @GetMapping("/prueba/stock")
        String stock() {
            throw new StockInsuficienteException("Laptop", "Central", 1, 5);
        }

        @GetMapping("/prueba/credenciales")
        String credenciales() {
            throw new CredencialesInvalidasException();
        }

        @GetMapping("/prueba/token")
        String token() {
            throw new TokenInvalidoException();
        }

        @GetMapping("/prueba/prohibido")
        String prohibido() {
            throw new AccessDeniedException("no");
        }

        @PostMapping("/prueba/validar")
        String validar(@Valid @RequestBody Cuerpo cuerpo) {
            return "ok";
        }

        @GetMapping("/prueba/numero")
        String numero(@RequestParam int n) {
            return "ok";
        }

        @GetMapping("/prueba/error")
        String error() {
            throw new IllegalStateException("detalle interno secreto");
        }
    }
}

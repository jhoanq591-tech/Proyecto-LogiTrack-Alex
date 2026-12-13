package com.logitrack.exception;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.logitrack.dto.response.ErrorResponseDto;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Traduce toda excepción a un JSON uniforme ({@link ErrorResponseDto}). Los 401/403 que lanza el filtro de
 * seguridad antes de llegar al controlador los responde {@code SecurityErrorHandler}.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    ResponseEntity<ErrorResponseDto> noEncontrado(ResourceNotFoundException e, HttpServletRequest request) {
        return responder(HttpStatus.NOT_FOUND, e.getMessage(), request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ResponseEntity<ErrorResponseDto> rutaInexistente(NoResourceFoundException e, HttpServletRequest request) {
        return responder(HttpStatus.NOT_FOUND, "No existe el recurso solicitado", request);
    }

    @ExceptionHandler(ConflictException.class)
    ResponseEntity<ErrorResponseDto> conflicto(ConflictException e, HttpServletRequest request) {
        return responder(HttpStatus.CONFLICT, e.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ErrorResponseDto> integridad(DataIntegrityViolationException e, HttpServletRequest request) {
        log.warn("Violación de integridad en {}: {}", request.getRequestURI(), e.getMostSpecificCause().getMessage());
        return responder(HttpStatus.CONFLICT,
                "La operación viola una restricción de datos (duplicado o registro en uso)", request);
    }

    @ExceptionHandler({CredencialesInvalidasException.class, TokenInvalidoException.class})
    ResponseEntity<ErrorResponseDto> noAutenticado(RuntimeException e, HttpServletRequest request) {
        return responder(HttpStatus.UNAUTHORIZED, e.getMessage(), request);
    }

    @ExceptionHandler(AuthenticationException.class)
    ResponseEntity<ErrorResponseDto> autenticacion(AuthenticationException e, HttpServletRequest request) {
        return responder(HttpStatus.UNAUTHORIZED, "Autenticación requerida: envíe un token JWT válido", request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ErrorResponseDto> accesoDenegado(AccessDeniedException e, HttpServletRequest request) {
        return responder(HttpStatus.FORBIDDEN, "No tiene permisos para realizar esta acción", request);
    }

    @ExceptionHandler(ReglaNegocioException.class)
    ResponseEntity<ErrorResponseDto> reglaNegocio(ReglaNegocioException e, HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST, e.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ErrorResponseDto> validacion(MethodArgumentNotValidException e, HttpServletRequest request) {
        String detalle = e.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining("; "));
        return responder(HttpStatus.BAD_REQUEST, "Datos inválidos: " + detalle, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ErrorResponseDto> cuerpoIlegible(HttpMessageNotReadableException e, HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST,
                "El cuerpo de la petición no es un JSON válido o tiene campos/valores no permitidos", request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ErrorResponseDto> tipoIncorrecto(MethodArgumentTypeMismatchException e,
                                                   HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST,
                "El parámetro '" + e.getName() + "' tiene un valor inválido", request);
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    ResponseEntity<ErrorResponseDto> parametroFaltante(MissingServletRequestParameterException e,
                                                      HttpServletRequest request) {
        return responder(HttpStatus.BAD_REQUEST, "Falta el parámetro obligatorio '" + e.getParameterName() + "'",
                request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ErrorResponseDto> metodoNoPermitido(HttpRequestMethodNotSupportedException e,
                                                      HttpServletRequest request) {
        return responder(HttpStatus.METHOD_NOT_ALLOWED, "El método " + e.getMethod() + " no está permitido aquí",
                request);
    }

    /** Red de seguridad: el detalle va al log y el cliente solo recibe un mensaje genérico. */
    @ExceptionHandler(Exception.class)
    ResponseEntity<ErrorResponseDto> inesperado(Exception e, HttpServletRequest request) {
        log.error("Error no controlado en {} {}", request.getMethod(), request.getRequestURI(), e);
        return responder(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno del servidor", request);
    }

    private ResponseEntity<ErrorResponseDto> responder(HttpStatus estado, String mensaje,
                                                      HttpServletRequest request) {
        return ResponseEntity.status(estado).body(new ErrorResponseDto(LocalDateTime.now(), estado.value(),
                estado.getReasonPhrase(), mensaje, request.getRequestURI()));
    }
}

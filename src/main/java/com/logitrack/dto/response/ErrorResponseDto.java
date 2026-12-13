package com.logitrack.dto.response;

import java.time.LocalDateTime;

public record ErrorResponseDto(LocalDateTime timestamp, int status, String error, String message, String path) {
}

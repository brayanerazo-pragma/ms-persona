package com.example.resilient_api.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public record RegistrarPersonaRequest(
        @Schema(description = "Nombre obligatorio, sin espacios exteriores", maxLength = 100,
                requiredMode = Schema.RequiredMode.REQUIRED, example = "Ana Perez")
        String nombre,
        @Schema(description = "Correo ASCII obligatorio, local de hasta 64 caracteres con puntos entre segmentos; " +
                "dominio de etiquetas alfanumericas con guiones interiores. Unico y sensible a mayusculas.", maxLength = 100,
                requiredMode = Schema.RequiredMode.REQUIRED, example = "ana@example.com")
        String correo) {
}

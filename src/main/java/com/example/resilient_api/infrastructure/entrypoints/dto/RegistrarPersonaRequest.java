package com.example.resilient_api.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import com.example.resilient_api.infrastructure.entrypoints.validation.MaxCodePoints;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RegistrarPersonaRequest(
        @Schema(description = "Nombre obligatorio, sin espacios exteriores", maxLength = 100,
                requiredMode = Schema.RequiredMode.REQUIRED, example = "Ana Perez")
        @NotBlank @MaxCodePoints(100) String nombre,
        @Schema(description = "Correo obligatorio, unico y sensible a mayusculas", maxLength = 100,
                requiredMode = Schema.RequiredMode.REQUIRED, example = "ana@example.com")
        @NotBlank @MaxCodePoints(100) @Email @Pattern(regexp = "[^@\\s]+@[^@\\s]+") String correo) {
    public RegistrarPersonaRequest {
        nombre = nombre == null ? null : nombre.strip();
        correo = correo == null ? null : correo.strip();
    }
}

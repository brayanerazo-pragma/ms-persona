package com.example.resilient_api.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record InscripcionesResponse(
        @Schema(example = "7") Long personaId,
        @Schema(description = "Inscripciones creadas en esta solicitud, en el orden recibido")
        List<InscripcionResponse> inscripciones) {
}

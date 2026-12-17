package com.example.resilient_api.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record PersonasPageResponse(
        @Schema(description = "Personas de la pagina, vacia si no hay resultados")
        List<PersonaResponse> personas,
        @Schema(description = "Numero de pagina desde 0") int page,
        @Schema(description = "Cantidad maxima solicitada") int size,
        @Schema(description = "Indica si existe una pagina siguiente") boolean hasNext) {
}

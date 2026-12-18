package com.example.resilient_api.infrastructure.entrypoints.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record InscribirPersonaRequest(
        @Schema(description = "Entre 1 y 5 identificadores enteros positivos y no repetidos de bootcamps",
                requiredMode = Schema.RequiredMode.REQUIRED, example = "[1, 2]", minimum = "1")
        List<Long> bootcampIds) {
}

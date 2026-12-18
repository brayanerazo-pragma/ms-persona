package com.example.resilient_api.infrastructure.entrypoints.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;
import java.time.LocalTime;

@Schema(description = "Inscripcion en un bootcamp con su calendario")
public record InscripcionResponse(
        @Schema(example = "1") Long bootcampId,
        @Schema(example = "Bootcamp Java") String nombre,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        @Schema(example = "2027-01-15", format = "date") LocalDate fechaLanzamiento,
        @Schema(example = "30") Integer duracionDias,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd")
        @Schema(description = "fechaLanzamiento + duracionDias - 1", example = "2027-02-13", format = "date")
        LocalDate fechaFin,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm")
        @Schema(description = "Hora diaria de inicio en America/Bogota", example = "08:00", type = "string")
        LocalTime horaInicio,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm")
        @Schema(description = "Hora diaria de fin en America/Bogota", example = "12:00", type = "string")
        LocalTime horaFin) {
}

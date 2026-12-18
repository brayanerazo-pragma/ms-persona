package com.example.resilient_api.infrastructure.adapters.bootcampadapter;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.time.LocalDate;
import java.time.LocalTime;

/** Contrato de GET /bootcamps/{id} de ms-bootcamp (HU 4A). Los campos desconocidos se ignoran. */
public record BootcampClientDto(
        Long id,
        String nombre,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd") LocalDate fechaLanzamiento,
        Integer duracionDias,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm") LocalTime horaInicio,
        @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "HH:mm") LocalTime horaFin) {
}

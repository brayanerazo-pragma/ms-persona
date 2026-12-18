package com.example.resilient_api.infrastructure.adapters.persistenceadapter.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.LocalDate;
import java.time.LocalTime;

@Table("inscripciones")
public record InscripcionEntity(@Id Long id, Long personaId, Long bootcampId, String bootcampNombre,
                                LocalDate fechaLanzamiento, Integer duracionDias, LocalDate fechaFin,
                                LocalTime horaInicio, LocalTime horaFin) {
}

package com.example.resilient_api.domain.model;

/** Inscripcion confirmada que ms-reporte todavia no recibio. */
public record ReportePendiente(Long inscripcionId, Long bootcampId, Persona persona) {
}

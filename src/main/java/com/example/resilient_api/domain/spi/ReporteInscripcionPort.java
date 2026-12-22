package com.example.resilient_api.domain.spi;

import com.example.resilient_api.domain.model.Persona;
import reactor.core.publisher.Mono;

public interface ReporteInscripcionPort {
    /** Avisa a ms-reporte de una inscripcion confirmada (HU 8). Falla si ms-reporte no la recibe. */
    Mono<Void> enviar(Persona persona, Long bootcampId);
}

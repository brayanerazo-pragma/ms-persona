package com.example.resilient_api.domain.spi;

import com.example.resilient_api.domain.model.Inscripcion;
import com.example.resilient_api.domain.model.Persona;
import reactor.core.publisher.Mono;

import java.util.List;

public interface ReporteInscripcionPort {
    /**
     * Avisa a ms-reporte de las inscripciones recien confirmadas (HU 8). El envio se programa en segundo plano:
     * completa sin esperar a ms-reporte y nunca falla, aunque este lento o caido, para no afectar la inscripcion.
     */
    Mono<Void> notificarInscripciones(Persona persona, List<Inscripcion> inscripciones);
}

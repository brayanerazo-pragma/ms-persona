package com.example.resilient_api.domain.spi;

import com.example.resilient_api.domain.model.Bootcamp;
import com.example.resilient_api.domain.model.Inscripcion;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.util.List;
import java.util.function.Consumer;

public interface InscripcionPersistencePort {
    /**
     * Guarda todas las inscripciones o ninguna. Con la persona bloqueada, entrega al validador sus
     * bootcamps activos (que terminan en {@code hoy} o despues) y guarda solo si no lanza excepcion.
     */
    Mono<List<Inscripcion>> inscribir(Long personaId, List<Bootcamp> solicitados, LocalDate hoy,
                                      Consumer<List<Bootcamp>> validadorActivas);
}

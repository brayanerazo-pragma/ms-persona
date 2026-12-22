package com.example.resilient_api.domain.spi;

import com.example.resilient_api.domain.model.ReportePendiente;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Avisos a ms-reporte guardados junto con la inscripcion. */
public interface ReportePendientePort {
    Flux<ReportePendiente> porEnviar(int limite);

    Mono<Void> marcarEntregado(Long inscripcionId);

    /** Aplaza el siguiente intento. */
    Mono<Void> marcarFallido(Long inscripcionId);
}

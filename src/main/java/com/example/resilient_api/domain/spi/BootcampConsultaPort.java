package com.example.resilient_api.domain.spi;

import com.example.resilient_api.domain.model.Bootcamp;
import reactor.core.publisher.Mono;

public interface BootcampConsultaPort {
    /** Vacio si el bootcamp no existe; error tecnico si el servicio no esta disponible. */
    Mono<Bootcamp> consultarPorId(Long id);
}

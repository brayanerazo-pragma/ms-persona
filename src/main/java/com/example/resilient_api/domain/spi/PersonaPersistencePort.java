package com.example.resilient_api.domain.spi;

import com.example.resilient_api.domain.model.Persona;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

public interface PersonaPersistencePort {
    Mono<Persona> guardar(Persona persona);

    Mono<Persona> consultarPorId(Long id);

    Flux<Persona> listar(long offset, int limit);
}

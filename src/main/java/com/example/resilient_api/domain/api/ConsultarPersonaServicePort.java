package com.example.resilient_api.domain.api;

import com.example.resilient_api.domain.model.Persona;
import reactor.core.publisher.Mono;

public interface ConsultarPersonaServicePort {
    Mono<Persona> consultarPorId(Long id);
}

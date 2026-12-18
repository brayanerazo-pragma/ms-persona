package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.domain.api.PersonaServicePort;
import com.example.resilient_api.domain.spi.PersonaPersistencePort;
import reactor.core.publisher.Mono;

public class RegistrarPersonaUseCase implements PersonaServicePort {
    private final PersonaPersistencePort persistence;

    public RegistrarPersonaUseCase(PersonaPersistencePort persistence) {
        this.persistence = persistence;
    }

    @Override
    public Mono<Persona> registrar(Persona persona) {
        return persistence.guardar(persona);
    }
}

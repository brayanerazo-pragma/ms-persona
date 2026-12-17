package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.api.ConsultarPersonaServicePort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.domain.spi.PersonaPersistencePort;
import reactor.core.publisher.Mono;

public class ConsultarPersonaUseCase implements ConsultarPersonaServicePort {
    private final PersonaPersistencePort persistence;

    public ConsultarPersonaUseCase(PersonaPersistencePort persistence) {
        this.persistence = persistence;
    }

    @Override
    public Mono<Persona> consultarPorId(Long id) {
        return persistence.consultarPorId(id)
            .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.PERSONA_NO_ENCONTRADA)));
    }
}

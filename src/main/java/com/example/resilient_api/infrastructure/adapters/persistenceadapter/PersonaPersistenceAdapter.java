package com.example.resilient_api.infrastructure.adapters.persistenceadapter;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.domain.spi.PersonaPersistencePort;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.mapper.PersonaEntityMapper;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.repository.PersonaRepository;
import org.springframework.stereotype.Component;
import org.springframework.dao.DuplicateKeyException;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Flux;

@Component
public class PersonaPersistenceAdapter implements PersonaPersistencePort {
    private final PersonaRepository repository;
    private final PersonaEntityMapper mapper;

    public PersonaPersistenceAdapter(PersonaRepository repository, PersonaEntityMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Mono<Persona> guardar(Persona persona) {
        return repository.save(mapper.toNewEntity(persona))
                .onErrorMap(DuplicateKeyException.class,
                        ex -> new BusinessException(TechnicalMessage.CORREO_DUPLICADO))
                .map(mapper::toDomain);
    }

    @Override
    public Mono<Persona> consultarPorId(Long id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Flux<Persona> listar(long offset, int limit) {
        return repository.listar(offset, limit).map(mapper::toDomain);
    }
}

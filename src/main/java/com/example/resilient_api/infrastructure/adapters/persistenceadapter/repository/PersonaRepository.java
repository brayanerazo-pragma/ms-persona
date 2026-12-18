package com.example.resilient_api.infrastructure.adapters.persistenceadapter.repository;

import com.example.resilient_api.infrastructure.adapters.persistenceadapter.entity.PersonaEntity;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import org.springframework.data.r2dbc.repository.Query;
import reactor.core.publisher.Flux;

public interface PersonaRepository extends ReactiveCrudRepository<PersonaEntity, Long> {
    @Query("SELECT id, nombre, correo FROM personas ORDER BY id ASC LIMIT :limit OFFSET :offset")
    Flux<PersonaEntity> listar(long offset, int limit);
}

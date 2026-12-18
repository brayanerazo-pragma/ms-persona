package com.example.resilient_api.infrastructure.adapters.persistenceadapter.repository;

import com.example.resilient_api.infrastructure.adapters.persistenceadapter.entity.InscripcionEntity;
import org.springframework.data.r2dbc.repository.Query;
import org.springframework.data.repository.reactive.ReactiveCrudRepository;
import reactor.core.publisher.Flux;

import java.time.LocalDate;

public interface InscripcionRepository extends ReactiveCrudRepository<InscripcionEntity, Long> {
    @Query("SELECT * FROM inscripciones WHERE persona_id = :personaId AND fecha_fin >= :hoy ORDER BY id ASC")
    Flux<InscripcionEntity> activas(Long personaId, LocalDate hoy);
}

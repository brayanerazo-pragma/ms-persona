package com.example.resilient_api.domain.api;

import com.example.resilient_api.domain.model.Inscripcion;
import reactor.core.publisher.Mono;

import java.util.List;

public interface InscribirPersonaServicePort {
    Mono<List<Inscripcion>> inscribir(Long personaId, List<Long> bootcampIds);
}

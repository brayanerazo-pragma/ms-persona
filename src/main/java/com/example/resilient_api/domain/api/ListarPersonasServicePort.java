package com.example.resilient_api.domain.api;

import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.domain.model.Paginacion;
import reactor.core.publisher.Flux;

public interface ListarPersonasServicePort {
    Flux<Persona> listar(Paginacion paginacion);
}

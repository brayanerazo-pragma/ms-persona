package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.api.ListarPersonasServicePort;
import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.domain.model.Paginacion;
import com.example.resilient_api.domain.spi.PersonaPersistencePort;
import reactor.core.publisher.Flux;

public class ListarPersonasUseCase implements ListarPersonasServicePort {
    private final PersonaPersistencePort persistence;

    public ListarPersonasUseCase(PersonaPersistencePort persistence) {
        this.persistence = persistence;
    }

    @Override
    public Flux<Persona> listar(Paginacion paginacion) {
        return persistence.listar(paginacion.offset(), paginacion.size() + 1);
    }
}

package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.domain.api.PersonaServicePort;
import com.example.resilient_api.domain.api.ConsultarPersonaServicePort;
import com.example.resilient_api.domain.api.ListarPersonasServicePort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.infrastructure.entrypoints.dto.RegistrarPersonaRequest;
import com.example.resilient_api.infrastructure.entrypoints.dto.PersonasPageResponse;
import com.example.resilient_api.infrastructure.entrypoints.mapper.PersonaMapper;
import com.example.resilient_api.infrastructure.entrypoints.mapper.PaginacionRequestMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Component
public class PersonaHandler {
    private final PersonaServicePort service;
    private final ConsultarPersonaServicePort consulta;
    private final ListarPersonasServicePort listado;
    private final PersonaMapper mapper;
    private final PaginacionRequestMapper paginacionMapper;

    public PersonaHandler(PersonaServicePort service, ConsultarPersonaServicePort consulta,
                          ListarPersonasServicePort listado, PersonaMapper mapper,
                          PaginacionRequestMapper paginacionMapper) {
        this.service = service;
        this.consulta = consulta;
        this.listado = listado;
        this.mapper = mapper;
        this.paginacionMapper = paginacionMapper;
    }

    public Mono<ServerResponse> registrar(ServerRequest request) {
        return request.bodyToMono(RegistrarPersonaRequest.class)
                .switchIfEmpty(Mono.defer(() -> Mono.error(new BusinessException(TechnicalMessage.PERSONA_INVALIDA))))
                .map(mapper::toDomain)
                .flatMap(service::registrar)
                .map(mapper::toResponse)
                .flatMap(saved -> ServerResponse.status(HttpStatus.CREATED).bodyValue(saved));
    }

    public Mono<ServerResponse> consultarPorId(ServerRequest request) {
        return Mono.fromSupplier(() -> request.pathVariable("id"))
                .filter(id -> id.matches("\\d+"))
                .map(Long::parseLong)
                .onErrorMap(NumberFormatException.class,
                        exception -> new BusinessException(TechnicalMessage.PERSONA_ID_INVALIDO))
                .filter(id -> id > 0)
                .switchIfEmpty(Mono.defer(() -> Mono.error(new BusinessException(TechnicalMessage.PERSONA_ID_INVALIDO))))
                .flatMap(consulta::consultarPorId)
                .map(mapper::toResponse)
                .flatMap(persona -> ServerResponse.ok().bodyValue(persona));
    }

    public Mono<ServerResponse> listar(ServerRequest request) {
        return Mono.fromSupplier(() -> paginacionMapper.toDomain(request))
                .flatMap(paginacion -> listado.listar(paginacion)
                        .map(mapper::toResponse)
                        .collectList()
                        .flatMap(personas -> ServerResponse.ok().bodyValue(
                                new PersonasPageResponse(
                                    personas.subList(0, Math.min(personas.size(), paginacion.size())),
                                    paginacion.page(), paginacion.size(), personas.size() > paginacion.size()))
                        )
                );
    }

}

package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.domain.api.PersonaServicePort;
import com.example.resilient_api.domain.api.ConsultarPersonaServicePort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.infrastructure.entrypoints.dto.RegistrarPersonaRequest;
import com.example.resilient_api.infrastructure.entrypoints.mapper.PersonaMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Component
public class PersonaHandler {
    private final PersonaServicePort service;
    private final ConsultarPersonaServicePort consulta;
    private final PersonaMapper mapper;

    public PersonaHandler(PersonaServicePort service, ConsultarPersonaServicePort consulta, PersonaMapper mapper) {
        this.service = service;
        this.consulta = consulta;
        this.mapper = mapper;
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
}

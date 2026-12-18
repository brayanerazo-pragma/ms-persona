package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.domain.api.InscribirPersonaServicePort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.infrastructure.entrypoints.dto.InscribirPersonaRequest;
import com.example.resilient_api.infrastructure.entrypoints.mapper.InscripcionMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import org.springframework.web.server.ServerWebInputException;
import reactor.core.publisher.Mono;

@Component
public class InscripcionHandler {
    private final InscribirPersonaServicePort service;
    private final InscripcionMapper mapper;

    public InscripcionHandler(InscribirPersonaServicePort service, InscripcionMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    public Mono<ServerResponse> inscribir(ServerRequest request) {
        return Mono.fromSupplier(() -> request.pathVariable("personaId"))
                .filter(id -> id.matches("\\d+"))
                .map(Long::parseLong)
                .onErrorMap(NumberFormatException.class,
                        exception -> new BusinessException(TechnicalMessage.PERSONA_ID_INVALIDO))
                .filter(id -> id > 0)
                .switchIfEmpty(Mono.defer(() -> Mono.error(new BusinessException(TechnicalMessage.PERSONA_ID_INVALIDO))))
                .flatMap(personaId -> request.bodyToMono(InscribirPersonaRequest.class)
                        .onErrorMap(ServerWebInputException.class,
                                exception -> new BusinessException(TechnicalMessage.INSCRIPCION_INVALIDA))
                        .switchIfEmpty(Mono.defer(() -> Mono.error(
                                new BusinessException(TechnicalMessage.INSCRIPCION_INVALIDA))))
                        .flatMap(body -> service.inscribir(personaId, body.bootcampIds()))
                        .map(inscripciones -> mapper.toResponse(personaId, inscripciones)))
                .flatMap(response -> ServerResponse.status(HttpStatus.CREATED).bodyValue(response));
    }
}

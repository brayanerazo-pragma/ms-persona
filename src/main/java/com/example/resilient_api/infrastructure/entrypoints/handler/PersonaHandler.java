package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.domain.api.PersonaServicePort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.infrastructure.entrypoints.dto.RegistrarPersonaRequest;
import com.example.resilient_api.infrastructure.entrypoints.mapper.PersonaMapper;
import jakarta.validation.Validator;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Component
public class PersonaHandler {
    private final PersonaServicePort service;
    private final PersonaMapper mapper;
    private final Validator validator;

    public PersonaHandler(PersonaServicePort service, PersonaMapper mapper, Validator validator) {
        this.service = service;
        this.mapper = mapper;
        this.validator = validator;
    }

    public Mono<ServerResponse> registrar(ServerRequest request) {
        return request.bodyToMono(RegistrarPersonaRequest.class)
                .switchIfEmpty(Mono.defer(() -> Mono.error(new BusinessException(TechnicalMessage.PERSONA_INVALIDA))))
                .<RegistrarPersonaRequest>handle((body, sink) -> {
                    if (!validator.validate(body).isEmpty()) {
                        sink.error(new BusinessException(TechnicalMessage.PERSONA_INVALIDA));
                    } else {
                        sink.next(body);
                    }
                })
                .map(mapper::toDomain)
                .flatMap(service::registrar)
                .map(mapper::toResponse)
                .flatMap(saved -> ServerResponse.status(HttpStatus.CREATED).bodyValue(saved));
    }
}

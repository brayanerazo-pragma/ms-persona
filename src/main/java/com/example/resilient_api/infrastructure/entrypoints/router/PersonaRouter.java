package com.example.resilient_api.infrastructure.entrypoints.router;

import com.example.resilient_api.infrastructure.entrypoints.handler.InscripcionHandler;
import com.example.resilient_api.infrastructure.entrypoints.handler.InscripcionHandler;
import com.example.resilient_api.infrastructure.entrypoints.handler.PersonaHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.web.server.MethodNotAllowedException;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

import java.util.Set;

import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RequestPredicates.GET;
import static org.springframework.web.reactive.function.server.RequestPredicates.path;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class PersonaRouter {
    @Bean
    public RouterFunction<ServerResponse> personaRoutes(PersonaHandler handler, InscripcionHandler inscripcionHandler) {
        return route(POST(PersonaPaths.PERSONAS), handler::registrar)
                .andRoute(POST(PersonaPaths.INSCRIPCIONES_POR_PERSONA), inscripcionHandler::inscribir)
                .andRoute(GET(PersonaPaths.PERSONA_POR_ID), handler::consultarPorId)
                .andRoute(GET(PersonaPaths.PERSONAS), handler::listar)
                .andRoute(path(PersonaPaths.PERSONAS),
                        request -> Mono.error(new MethodNotAllowedException(request.method(), Set.of(HttpMethod.GET, HttpMethod.POST))))
                .andRoute(path(PersonaPaths.INSCRIPCIONES_POR_PERSONA),
                        request -> Mono.error(new MethodNotAllowedException(request.method(), Set.of(HttpMethod.POST))))
                .andRoute(path(PersonaPaths.PERSONA_POR_ID),
                        request -> Mono.error(new MethodNotAllowedException(request.method(), Set.of(HttpMethod.GET))));
    }
}

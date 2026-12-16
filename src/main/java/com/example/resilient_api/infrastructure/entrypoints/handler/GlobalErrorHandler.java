package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.infrastructure.entrypoints.handler.ErrorResponseTranslator.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Component
@Order(-2)
public class GlobalErrorHandler implements ErrorWebExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(GlobalErrorHandler.class);
    private final ErrorResponseWriter writer;
    private final ErrorResponseTranslator translator;

    public GlobalErrorHandler(ErrorResponseWriter writer, ErrorResponseTranslator translator) {
        this.writer = writer;
        this.translator = translator;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable exception) {
        if (exchange.getResponse().isCommitted()) {
            return Mono.error(exception);
        }
        ErrorResponse error = translator.translate(exception);
        if (error.status().is5xxServerError()) {
            log.error("Error interno al procesar solicitud: {}", exception.getClass().getSimpleName());
        }
        return writer.write(exchange, error);
    }
}

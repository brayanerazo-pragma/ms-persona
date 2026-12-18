package com.example.resilient_api.infrastructure.adapters.bootcampadapter;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.ProcessorException;
import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.domain.model.Bootcamp;
import com.example.resilient_api.domain.spi.BootcampConsultaPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.concurrent.TimeoutException;

/** Consulta bootcamps a ms-bootcamp con timeout y un reintento ante fallos transitorios. */
@Component
public class BootcampClient implements BootcampConsultaPort {
    private static final Logger log = LoggerFactory.getLogger(BootcampClient.class);
    private static final Duration ESPERA_REINTENTO = Duration.ofMillis(200);

    private final WebClient webClient;
    private final BootcampClientMapper mapper;
    private final Duration timeout;

    public BootcampClient(@Qualifier("bootcampWebClient") WebClient webClient, BootcampClientMapper mapper,
                          @Value("${bootcamp-service.timeout}") Duration timeout) {
        this.webClient = webClient;
        this.mapper = mapper;
        this.timeout = timeout;
    }

    @Override
    public Mono<Bootcamp> consultarPorId(Long id) {
        return webClient.get().uri("/bootcamps/{id}", id)
                .exchangeToMono(this::leerRespuesta)
                .timeout(timeout)
                .retryWhen(Retry.backoff(1, ESPERA_REINTENTO).filter(BootcampClient::esTransitorio)
                        .onRetryExhaustedThrow((spec, signal) -> signal.failure()))
                .map(mapper::toDomain)
                .onErrorMap(error -> !(error instanceof ProcessorException), error -> {
                    log.warn("No se pudo consultar ms-bootcamp: {}", error.getClass().getSimpleName());
                    return new TechnicalException(error, TechnicalMessage.BOOTCAMP_NO_DISPONIBLE);
                });
    }

    private Mono<BootcampClientDto> leerRespuesta(ClientResponse response) {
        if (response.statusCode().is2xxSuccessful()) {
            return response.bodyToMono(BootcampClientDto.class);
        }
        if (response.statusCode().value() == 404) {
            return response.releaseBody().then(Mono.empty());
        }
        return response.createException().flatMap(Mono::error);
    }

    private static boolean esTransitorio(Throwable error) {
        if (error instanceof WebClientResponseException response) {
            HttpStatusCode status = response.getStatusCode();
            return status.is5xxServerError();
        }
        return error instanceof WebClientRequestException || error instanceof TimeoutException;
    }
}

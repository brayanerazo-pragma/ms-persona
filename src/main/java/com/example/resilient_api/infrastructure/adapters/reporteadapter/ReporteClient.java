package com.example.resilient_api.infrastructure.adapters.reporteadapter;

import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.domain.spi.ReporteInscripcionPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.util.retry.Retry;

import java.time.Duration;
import java.util.concurrent.TimeoutException;

/**
 * Envia a ms-reporte una inscripcion confirmada (HU 8) con timeout y reintentos acotados: ms-reporte es
 * idempotente por personaId, asi que reintentar es seguro. Si aun asi falla, el aviso queda pendiente.
 */
@Component
public class ReporteClient implements ReporteInscripcionPort {
    private static final Logger log = LoggerFactory.getLogger(ReporteClient.class);
    private static final Duration ESPERA_REINTENTO = Duration.ofMillis(200);
    private static final int REINTENTOS = 2;

    private final WebClient webClient;
    private final Duration timeout;

    public ReporteClient(@Qualifier("reporteWebClient") WebClient webClient,
                         @Value("${report-service.timeout:2s}") Duration timeout) {
        this.webClient = webClient;
        this.timeout = timeout;
    }

    @Override
    public Mono<Void> enviar(Persona persona, Long bootcampId) {
        InscripcionReporteRequest cuerpo = new InscripcionReporteRequest(String.valueOf(persona.id()),
                persona.nombre(), persona.correo().valor());
        return webClient.post().uri("/reportes/bootcamps/{id}/inscripciones", bootcampId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(cuerpo)
                .retrieve().toBodilessEntity()
                .timeout(timeout)
                .retryWhen(Retry.backoff(REINTENTOS, ESPERA_REINTENTO).filter(ReporteClient::esTransitorio)
                        .onRetryExhaustedThrow((spec, signal) -> signal.failure()))
                .then()
                .doOnError(error -> log.warn(
                        "La inscripcion de la persona {} en el bootcamp {} sigue pendiente de reportar: {}",
                        cuerpo.personaId(), bootcampId, describir(error)));
    }

    private static String describir(Throwable error) {
        return error instanceof WebClientResponseException response
                ? "HTTP " + response.getStatusCode().value() : error.getClass().getSimpleName();
    }

    private static boolean esTransitorio(Throwable error) {
        if (error instanceof WebClientResponseException response) {
            return response.getStatusCode().is5xxServerError();
        }
        return error instanceof WebClientRequestException || error instanceof TimeoutException;
    }

    record InscripcionReporteRequest(String personaId, String nombre, String correo) {
    }
}

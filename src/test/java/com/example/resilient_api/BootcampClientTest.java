package com.example.resilient_api;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.domain.model.Bootcamp;
import com.example.resilient_api.infrastructure.adapters.bootcampadapter.BootcampClient;
import com.example.resilient_api.infrastructure.adapters.bootcampadapter.BootcampClientMapper;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class BootcampClientTest {
    static final String CUERPO = "{\"id\":3,\"nombre\":\"Java\",\"fechaLanzamiento\":\"2027-01-15\",\"duracionDias\":30,"
            + "\"fechaFin\":\"2027-02-13\",\"horaInicio\":\"08:00\",\"horaFin\":\"12:30\",\"otro\":1}";

    BootcampClientMapper mapper = new com.example.resilient_api.infrastructure.adapters.bootcampadapter
            .BootcampClientMapperImpl();

    BootcampClient cliente(ExchangeFunction exchange, Duration timeout) {
        return new BootcampClient(WebClient.builder().baseUrl("http://bootcamp").exchangeFunction(exchange).build(),
                mapper, timeout);
    }

    static ClientResponse json(HttpStatus status, String body) {
        return ClientResponse.create(status).header("Content-Type", MediaType.APPLICATION_JSON_VALUE).body(body).build();
    }

    @Test
    void leeElBootcampYConsultaLaRutaPorId() {
        StringBuilder uri = new StringBuilder();
        BootcampClient client = cliente(request -> {
            uri.append(request.method()).append(' ').append(request.url());
            return Mono.just(json(HttpStatus.OK, CUERPO));
        }, Duration.ofSeconds(2));
        StepVerifier.create(client.consultarPorId(3L))
                .expectNext(new Bootcamp(3L, "Java", LocalDate.of(2027, 1, 15), 30, LocalTime.of(8, 0), LocalTime.of(12, 30)))
                .verifyComplete();
        assertThat(uri.toString()).isEqualTo("GET http://bootcamp/bootcamps/3");
    }

    @Test
    void respuesta404EsVacioSinReintentar() {
        AtomicInteger llamadas = new AtomicInteger();
        BootcampClient client = cliente(request -> {
            llamadas.incrementAndGet();
            return Mono.just(json(HttpStatus.NOT_FOUND, "{\"code\":\"404\"}"));
        }, Duration.ofSeconds(2));
        StepVerifier.create(client.consultarPorId(9L)).verifyComplete();
        assertThat(llamadas).hasValue(1);
    }

    @Test
    void reintentaUnaVezAnteError5xxYSeRecupera() {
        AtomicInteger llamadas = new AtomicInteger();
        BootcampClient client = cliente(request -> Mono.just(llamadas.incrementAndGet() == 1
                ? json(HttpStatus.SERVICE_UNAVAILABLE, "{}") : json(HttpStatus.OK, CUERPO)), Duration.ofSeconds(2));
        StepVerifier.create(client.consultarPorId(3L)).expectNextCount(1).verifyComplete();
        assertThat(llamadas).hasValue(2);
    }

    @Test
    void traduceFallosPersistentesATecnicoDeNoDisponible() {
        AtomicInteger llamadas = new AtomicInteger();
        BootcampClient client = cliente(request -> {
            llamadas.incrementAndGet();
            return Mono.just(json(HttpStatus.INTERNAL_SERVER_ERROR, "{}"));
        }, Duration.ofSeconds(2));
        StepVerifier.create(client.consultarPorId(3L)).expectErrorSatisfies(error -> assertThat(error)
                .isInstanceOfSatisfying(TechnicalException.class,
                        e -> assertThat(e.getTechnicalMessage()).isEqualTo(TechnicalMessage.BOOTCAMP_NO_DISPONIBLE))).verify();
        assertThat(llamadas).hasValue(2);
    }

    @Test
    void noReintentaErrores4xxDistintosDe404() {
        AtomicInteger llamadas = new AtomicInteger();
        BootcampClient client = cliente(request -> {
            llamadas.incrementAndGet();
            return Mono.just(json(HttpStatus.BAD_REQUEST, "{}"));
        }, Duration.ofSeconds(2));
        StepVerifier.create(client.consultarPorId(3L)).expectError(TechnicalException.class).verify();
        assertThat(llamadas).hasValue(1);
    }

    @Test
    void superarElTimeoutEsNoDisponible() {
        BootcampClient client = cliente(request -> Mono.<ClientResponse>never(), Duration.ofMillis(50));
        StepVerifier.create(client.consultarPorId(3L)).expectError(TechnicalException.class).verify(Duration.ofSeconds(5));
    }

    @Test
    void unaRespuestaIncoherenteSeTrataComoNoDisponible() {
        BootcampClient client = cliente(request -> Mono.just(json(HttpStatus.OK,
                "{\"id\":3,\"nombre\":\"Java\",\"fechaLanzamiento\":\"2027-01-15\",\"duracionDias\":30,"
                        + "\"horaInicio\":\"12:00\",\"horaFin\":\"08:00\"}")), Duration.ofSeconds(2));
        StepVerifier.create(client.consultarPorId(3L)).expectError(TechnicalException.class).verify();
    }
}

package com.example.resilient_api.infrastructure.adapters.reporteadapter;

import com.example.resilient_api.domain.model.Correo;
import com.example.resilient_api.domain.model.Persona;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.reactive.MockClientHttpRequest;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ReporteClientTest {
    static final Persona ANA = new Persona(7L, "Ana", new Correo("ana@example.com"));

    static ClientResponse respuesta(HttpStatus status) {
        return ClientResponse.create(status).header("Content-Type", MediaType.APPLICATION_JSON_VALUE).body("{}").build();
    }

    ReporteClient cliente(ExchangeFunction exchange, Duration timeout) {
        return new ReporteClient(WebClient.builder().baseUrl("http://reporte").exchangeFunction(exchange).build(),
                timeout);
    }

    static String cuerpo(ClientRequest request) {
        MockClientHttpRequest salida = new MockClientHttpRequest(request.method(), request.url());
        request.writeTo(salida, ExchangeStrategies.withDefaults()).block();
        return salida.getBodyAsString().block();
    }

    @Test
    void envia_la_inscripcion_con_persona_nombre_y_correo() {
        List<String> envios = Collections.synchronizedList(new ArrayList<>());
        ReporteClient client = cliente(request -> {
            envios.add(request.method() + " " + request.url() + " " + cuerpo(request));
            return Mono.just(respuesta(HttpStatus.OK));
        }, Duration.ofSeconds(2));

        StepVerifier.create(client.enviar(ANA, 3L)).verifyComplete();

        assertThat(envios).containsExactly("POST http://reporte/reportes/bootcamps/3/inscripciones "
                + "{\"personaId\":\"7\",\"nombre\":\"Ana\",\"correo\":\"ana@example.com\"}");
    }

    @Test
    void reintenta_ante_5xx_y_se_recupera() {
        AtomicInteger llamadas = new AtomicInteger();
        ReporteClient client = cliente(request -> Mono.just(respuesta(llamadas.incrementAndGet() < 3
                ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.OK)), Duration.ofSeconds(2));

        StepVerifier.create(client.enviar(ANA, 3L)).verifyComplete();

        assertThat(llamadas).hasValue(3);
    }

    @Test
    void agotados_los_reintentos_propaga_el_error() {
        AtomicInteger llamadas = new AtomicInteger();
        ReporteClient client = cliente(request -> {
            llamadas.incrementAndGet();
            return Mono.just(respuesta(HttpStatus.BAD_GATEWAY));
        }, Duration.ofSeconds(2));

        StepVerifier.create(client.enviar(ANA, 3L)).expectError(WebClientResponseException.class).verify();

        assertThat(llamadas).hasValue(3);
    }

    @Test
    void un_404_no_se_reintenta_en_la_llamada_pero_falla() {
        AtomicInteger llamadas = new AtomicInteger();
        ReporteClient client = cliente(request -> {
            llamadas.incrementAndGet();
            return Mono.just(respuesta(HttpStatus.NOT_FOUND));
        }, Duration.ofSeconds(2));

        StepVerifier.create(client.enviar(ANA, 3L)).expectError(WebClientResponseException.NotFound.class).verify();

        assertThat(llamadas).hasValue(1);
    }

    @Test
    void el_timeout_se_reintenta_y_termina_en_error() {
        AtomicInteger llamadas = new AtomicInteger();
        ReporteClient client = cliente(request -> {
            llamadas.incrementAndGet();
            return Mono.never();
        }, Duration.ofMillis(50));

        StepVerifier.create(client.enviar(ANA, 3L)).expectError(TimeoutException.class).verify(Duration.ofSeconds(5));

        assertThat(llamadas).hasValue(3);
    }
}

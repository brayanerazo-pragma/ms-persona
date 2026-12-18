package com.example.resilient_api.infrastructure.adapters.reporteadapter;

import com.example.resilient_api.domain.model.Bootcamp;
import com.example.resilient_api.domain.model.Correo;
import com.example.resilient_api.domain.model.Inscripcion;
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
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ReporteClientTest {
    static final Persona ANA = new Persona(7L, "Ana", new Correo("ana@example.com"));

    static Inscripcion inscripcion(long bootcampId) {
        return new Inscripcion(1L, 7L, new Bootcamp(bootcampId, "Bootcamp " + bootcampId,
                LocalDate.of(2027, 2, 1), 5, LocalTime.of(8, 0), LocalTime.of(12, 0)));
    }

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
    void envia_una_inscripcion_por_bootcamp_con_persona_nombre_y_correo() {
        List<String> envios = Collections.synchronizedList(new ArrayList<>());
        ReporteClient client = cliente(request -> {
            envios.add(request.method() + " " + request.url() + " " + cuerpo(request));
            return Mono.just(respuesta(HttpStatus.OK));
        }, Duration.ofSeconds(2));

        StepVerifier.create(client.enviar(ANA, List.of(inscripcion(3), inscripcion(4)))).verifyComplete();

        String cuerpoEsperado = "{\"personaId\":\"7\",\"nombre\":\"Ana\",\"correo\":\"ana@example.com\"}";
        assertThat(envios).containsExactlyInAnyOrder(
                "POST http://reporte/reportes/bootcamps/3/inscripciones " + cuerpoEsperado,
                "POST http://reporte/reportes/bootcamps/4/inscripciones " + cuerpoEsperado);
    }

    @Test
    void reintenta_ante_5xx_y_se_recupera() {
        AtomicInteger llamadas = new AtomicInteger();
        ReporteClient client = cliente(request -> Mono.just(respuesta(llamadas.incrementAndGet() < 3
                ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.OK)), Duration.ofSeconds(2));

        StepVerifier.create(client.enviar(ANA, List.of(inscripcion(3)))).verifyComplete();

        assertThat(llamadas).hasValue(3);
    }

    @Test
    void agotados_los_reintentos_no_propaga_el_error() {
        AtomicInteger llamadas = new AtomicInteger();
        ReporteClient client = cliente(request -> {
            llamadas.incrementAndGet();
            return Mono.just(respuesta(HttpStatus.BAD_GATEWAY));
        }, Duration.ofSeconds(2));

        StepVerifier.create(client.enviar(ANA, List.of(inscripcion(3)))).verifyComplete();

        assertThat(llamadas).hasValue(3);
    }

    @Test
    void un_404_no_se_reintenta_ni_falla() {
        AtomicInteger llamadas = new AtomicInteger();
        ReporteClient client = cliente(request -> {
            llamadas.incrementAndGet();
            return Mono.just(respuesta(HttpStatus.NOT_FOUND));
        }, Duration.ofSeconds(2));

        StepVerifier.create(client.enviar(ANA, List.of(inscripcion(3)))).verifyComplete();

        assertThat(llamadas).hasValue(1);
    }

    @Test
    void un_fallo_en_un_bootcamp_no_impide_reportar_los_demas() {
        List<String> exitosos = Collections.synchronizedList(new ArrayList<>());
        ReporteClient client = cliente(request -> {
            if (request.url().getPath().contains("/3/")) {
                return Mono.just(respuesta(HttpStatus.NOT_FOUND));
            }
            exitosos.add(request.url().getPath());
            return Mono.just(respuesta(HttpStatus.OK));
        }, Duration.ofSeconds(2));

        StepVerifier.create(client.enviar(ANA, List.of(inscripcion(3), inscripcion(4)))).verifyComplete();

        assertThat(exitosos).containsExactly("/reportes/bootcamps/4/inscripciones");
    }

    @Test
    void el_timeout_se_reintenta_y_termina_sin_error() {
        AtomicInteger llamadas = new AtomicInteger();
        ReporteClient client = cliente(request -> {
            llamadas.incrementAndGet();
            return Mono.never();
        }, Duration.ofMillis(50));

        StepVerifier.create(client.enviar(ANA, List.of(inscripcion(3)))).expectComplete().verify(Duration.ofSeconds(5));

        assertThat(llamadas).hasValue(3);
    }

    @Test
    void notificar_completa_de_inmediato_aunque_ms_reporte_no_responda() throws InterruptedException {
        CountDownLatch iniciado = new CountDownLatch(1);
        ReporteClient client = cliente(request -> {
            iniciado.countDown();
            return Mono.never();
        }, Duration.ofSeconds(30));

        StepVerifier.create(client.notificarInscripciones(ANA, List.of(inscripcion(3))))
                .expectComplete().verify(Duration.ofSeconds(1));

        // El envio ocurre en segundo plano: llega a ms-reporte sin que la inscripcion lo espere.
        assertThat(iniciado.await(2, TimeUnit.SECONDS)).isTrue();
    }

    @Test
    void notificar_nunca_falla_aunque_el_envio_lance_una_excepcion() {
        ReporteClient client = cliente(request -> {
            throw new IllegalStateException("fallo inesperado");
        }, Duration.ofSeconds(2));

        StepVerifier.create(client.notificarInscripciones(ANA, List.of(inscripcion(3)))).verifyComplete();
    }
}

package com.example.resilient_api;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import com.example.resilient_api.infrastructure.entrypoints.dto.PersonaResponse;

import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@EnabledIfEnvironmentVariable(named = "HU10_R2DBC_URL", matches = ".+")
@SpringBootTest(properties = "spring.sql.init.mode=always")
@AutoConfigureWebTestClient
class PersonaMySqlTest {
    @Autowired
    WebTestClient client;
    @Autowired
    DatabaseClient database;

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.r2dbc.url", () -> System.getenv("HU10_R2DBC_URL"));
        registry.add("spring.r2dbc.username", () -> System.getenv("HU10_DB_USER"));
        registry.add("spring.r2dbc.password", () -> System.getenv("HU10_DB_PASSWORD"));
    }

    @Test
    void consultaPersonaRegistradaEnMySql() {
        String correo = "hu7b-" + UUID.randomUUID() + "@example.com";
        PersonaResponse creada = client.post().uri("/personas").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"nombre\":\"Ana\",\"correo\":\"" + correo + "\"}")
                .exchange().expectStatus().isCreated().expectBody(PersonaResponse.class)
                .returnResult().getResponseBody();
        assertThat(creada).isNotNull();
        client.get().uri("/personas/{id}", creada.id()).exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.id").isEqualTo(creada.id().intValue())
                .jsonPath("$.nombre").isEqualTo("Ana")
                .jsonPath("$.correo").isEqualTo(correo);
        client.get().uri("/personas/{id}", Long.MAX_VALUE).exchange().expectStatus().isNotFound()
                .expectBody().jsonPath("$.code").isEqualTo("404");
    }

    @Test
    void unicidadEsAtomicaYDistingueMayusculas() {
        String correo = "hu10-" + UUID.randomUUID() + "@example.com";
        List<Integer> statuses = Flux.range(0, 20)
                .flatMap(i -> Mono.fromCallable(() -> client.post().uri("/personas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .bodyValue("{\"nombre\":\"Ana\",\"correo\":\"" + correo + "\"}")
                        .exchange().returnResult(String.class).getStatus().value())
                        .subscribeOn(Schedulers.boundedElastic()), 20)
                .collectList().block(Duration.ofSeconds(60));
        assertThat(statuses).hasSize(20);
        assertThat(statuses.stream().filter(status -> status == 201)).hasSize(1);
        assertThat(statuses.stream().filter(status -> status == 409)).hasSize(19);

        Long count = database.sql("SELECT count(*) AS total FROM personas WHERE correo = :correo")
                .bind("correo", correo).map(row -> row.get("total", Long.class)).one().block(Duration.ofSeconds(10));
        assertThat(count).isEqualTo(1L);
        client.post().uri("/personas").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"nombre\":\"Ana\",\"correo\":\"" + correo.toUpperCase() + "\"}")
                .exchange().expectStatus().isCreated();
    }
}

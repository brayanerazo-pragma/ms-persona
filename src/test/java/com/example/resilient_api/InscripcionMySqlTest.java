package com.example.resilient_api;

import com.example.resilient_api.domain.model.Bootcamp;
import com.example.resilient_api.domain.model.ReportePendiente;
import com.example.resilient_api.domain.spi.BootcampConsultaPort;
import com.example.resilient_api.domain.spi.ReportePendientePort;
import com.example.resilient_api.infrastructure.entrypoints.dto.PersonaResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@EnabledIfEnvironmentVariable(named = "HU10_R2DBC_URL", matches = ".+")
@SpringBootTest(properties = {"spring.sql.init.mode=always", "report-service.delivery.enabled=false"})
@AutoConfigureWebTestClient
class InscripcionMySqlTest {
    @Autowired
    WebTestClient client;
    @Autowired
    DatabaseClient database;
    @MockBean
    BootcampConsultaPort bootcamps;
    @Autowired
    ReportePendientePort pendientes;

    @Test
    void cadaInscripcionConfirmadaQuedaPendienteDeReportarHastaEntregarse() {
        bootcampsDisjuntos();
        long personaId = crearPersona();
        assertThat(post(personaId, "{\"bootcampIds\":[21,22]}")).isEqualTo(201);

        List<ReportePendiente> mios = pendientesDe(personaId);
        assertThat(mios).extracting(ReportePendiente::bootcampId).containsExactlyInAnyOrder(21L, 22L);

        pendientes.marcarFallido(mios.get(0).inscripcionId()).block(Duration.ofSeconds(10));
        assertThat(pendientesDe(personaId)).hasSize(1);

        pendientes.marcarEntregado(mios.get(1).inscripcionId()).block(Duration.ofSeconds(10));
        assertThat(pendientesDe(personaId)).isEmpty();
    }

    List<ReportePendiente> pendientesDe(long personaId) {
        return pendientes.porEnviar(1000).filter(p -> p.persona().id() == personaId)
                .collectList().block(Duration.ofSeconds(10));
    }

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.r2dbc.url", () -> System.getenv("HU10_R2DBC_URL"));
        registry.add("spring.r2dbc.username", () -> System.getenv("HU10_DB_USER"));
        registry.add("spring.r2dbc.password", () -> System.getenv("HU10_DB_PASSWORD"));
    }

    long crearPersona() {
        PersonaResponse creada = client.post().uri("/personas").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"nombre\":\"Ana\",\"correo\":\"hu7-" + UUID.randomUUID() + "@example.com\"}")
                .exchange().expectStatus().isCreated().expectBody(PersonaResponse.class).returnResult()
                .getResponseBody();
        assertThat(creada).isNotNull();
        return creada.id();
    }

    /** Bootcamps de 5 dias separados entre si, uno por identificador. */
    void bootcampsDisjuntos() {
        when(bootcamps.consultarPorId(anyLong())).thenAnswer(call -> {
            long id = call.getArgument(0);
            return Mono.just(new Bootcamp(id, "Bootcamp " + id, LocalDate.now().plusDays(10 + 10 * (id % 1000)), 5,
                    LocalTime.of(8, 0), LocalTime.of(12, 0)));
        });
    }

    int post(long personaId, String body) {
        return client.post().uri("/personas/{id}/inscripciones", personaId).contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body).exchange().returnResult(String.class).getStatus().value();
    }

    long contar(long personaId) {
        Long total = database.sql("SELECT count(*) AS total FROM inscripciones WHERE persona_id = :id")
                .bind("id", personaId).map(row -> row.get("total", Long.class)).one().block(Duration.ofSeconds(10));
        return total == null ? 0 : total;
    }

    @Test
    void sieteInscripcionesSimultaneasGuardanExactamenteCinco() {
        bootcampsDisjuntos();
        long personaId = crearPersona();
        long base = Math.abs(UUID.randomUUID().getMostSignificantBits() % 100_000) * 10;
        List<Integer> estados = Flux.range(0, 7)
                .flatMap(i -> Mono.fromSupplier(() -> post(personaId, "{\"bootcampIds\":[" + (base + i) + "]}"))
                        .subscribeOn(Schedulers.boundedElastic()), 7)
                .collectList().block(Duration.ofSeconds(60));
        assertThat(estados).isNotNull();
        assertThat(estados.stream().filter(s -> s == 201).count()).isEqualTo(5);
        assertThat(estados.stream().filter(s -> s == 409).count()).isEqualTo(2);
        assertThat(contar(personaId)).isEqualTo(5);
    }

    @Test
    void laMismaInscripcionConcurrenteSoloSeGuardaUnaVez() {
        bootcampsDisjuntos();
        long personaId = crearPersona();
        long bootcamp = Math.abs(UUID.randomUUID().getMostSignificantBits() % 100_000) * 10;
        List<Integer> estados = Flux.range(0, 4)
                .flatMap(i -> Mono.fromSupplier(() -> post(personaId, "{\"bootcampIds\":[" + bootcamp + "]}"))
                        .subscribeOn(Schedulers.boundedElastic()), 4)
                .collectList().block(Duration.ofSeconds(60));
        assertThat(estados).isNotNull();
        assertThat(estados.stream().filter(s -> s == 201).count()).isEqualTo(1);
        assertThat(estados.stream().filter(s -> s == 409).count()).isEqualTo(3);
        assertThat(contar(personaId)).isEqualTo(1);
    }

    @Test
    void unaSolicitudConUnSolapamientoNoGuardaNada() {
        long personaId = crearPersona();
        when(bootcamps.consultarPorId(anyLong())).thenAnswer(call -> {
            long id = call.getArgument(0);
            return Mono.just(new Bootcamp(id, "Bootcamp " + id, LocalDate.now().plusDays(20), 5,
                    LocalTime.of(8, 0), LocalTime.of(12, 0)));
        });
        assertThat(post(personaId, "{\"bootcampIds\":[1,2]}")).isEqualTo(409);
        assertThat(contar(personaId)).isZero();
    }

    @Test
    void permiteDosBootcampsElMismoDiaYContiguos() {
        long personaId = crearPersona();
        LocalDate inicio = LocalDate.now().plusDays(30);
        when(bootcamps.consultarPorId(11L)).thenReturn(Mono.just(
                new Bootcamp(11L, "Manana", inicio, 5, LocalTime.of(8, 0), LocalTime.of(12, 0))));
        when(bootcamps.consultarPorId(12L)).thenReturn(Mono.just(
                new Bootcamp(12L, "Tarde", inicio, 5, LocalTime.of(12, 0), LocalTime.of(16, 0))));
        assertThat(post(personaId, "{\"bootcampIds\":[11,12]}")).isEqualTo(201);
        assertThat(post(personaId, "{\"bootcampIds\":[11]}")).isEqualTo(409);
        assertThat(contar(personaId)).isEqualTo(2);
    }

    @Test
    void personaInexistenteDevuelve404() {
        bootcampsDisjuntos();
        assertThat(post(Long.MAX_VALUE, "{\"bootcampIds\":[1]}")).isEqualTo(404);
    }
}

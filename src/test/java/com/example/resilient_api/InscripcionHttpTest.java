package com.example.resilient_api;

import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.model.Bootcamp;
import com.example.resilient_api.domain.model.Correo;
import com.example.resilient_api.domain.model.Inscripcion;
import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.domain.spi.BootcampConsultaPort;
import com.example.resilient_api.domain.spi.InscripcionPersistencePort;
import com.example.resilient_api.domain.spi.PersonaPersistencePort;
import com.example.resilient_api.domain.spi.ReporteInscripcionPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

@SpringBootTest(properties = {
        "spring.sql.init.mode=never",
        "spring.r2dbc.url=r2dbc:mysql://localhost:3306/test",
        "spring.r2dbc.username=test",
        "spring.r2dbc.password=test"
})
@AutoConfigureWebTestClient
class InscripcionHttpTest {
    @Autowired
    WebTestClient client;
    @MockBean
    PersonaPersistencePort personas;
    @MockBean
    BootcampConsultaPort bootcamps;
    @MockBean
    InscripcionPersistencePort inscripciones;
    @MockBean
    ReporteInscripcionPort reporte;

    static LocalDate inicio(long id) {
        return LocalDate.now().plusDays(10 + 40 * id);
    }

    static Bootcamp bootcamp(long id) {
        return new Bootcamp(id, "Bootcamp " + id, inicio(id), 30, LocalTime.of(8, 0),
                LocalTime.of(12, 0));
    }

    @BeforeEach
    void preparar() {
        when(personas.consultarPorId(7L)).thenReturn(Mono.just(new Persona(7L, "Ana", new Correo("ana@example.com"))));
        when(personas.consultarPorId(8L)).thenReturn(Mono.empty());
        when(reporte.notificarInscripciones(any(), any())).thenReturn(Mono.empty());
        when(bootcamps.consultarPorId(anyLong())).thenAnswer(call -> Mono.just(bootcamp(call.getArgument(0))));
        when(inscripciones.inscribir(anyLong(), any(), any(), any())).thenAnswer(call -> {
            List<Bootcamp> solicitados = call.getArgument(1);
            Consumer<List<Bootcamp>> validador = call.getArgument(3);
            return Mono.fromSupplier(() -> {
                validador.accept(List.of());
                return solicitados.stream().map(b -> new Inscripcion(1L, 7L, b)).toList();
            });
        });
    }

    WebTestClient.ResponseSpec post(String uri, String body) {
        return client.post().uri(uri).contentType(MediaType.APPLICATION_JSON).bodyValue(body).exchange();
    }

    @Test
    void inscribeYDevuelveElCalendarioConFechaFin() {
        LocalDate inicio = inicio(1);
        post("/personas/7/inscripciones", "{\"bootcampIds\":[1,2]}")
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.personaId").isEqualTo(7)
                .jsonPath("$.inscripciones.length()").isEqualTo(1 + 1)
                .jsonPath("$.inscripciones[0].bootcampId").isEqualTo(1)
                .jsonPath("$.inscripciones[0].fechaLanzamiento").isEqualTo(inicio.toString())
                .jsonPath("$.inscripciones[0].fechaFin").isEqualTo(inicio.plusDays(29).toString())
                .jsonPath("$.inscripciones[0].horaInicio").isEqualTo("08:00")
                .jsonPath("$.inscripciones[0].horaFin").isEqualTo("12:00");
    }

    @Test
    void rechazaIdentificadorDePersonaInvalido() {
        for (String id : new String[]{"0", "abc", "-1", "1.5"}) {
            post("/personas/" + id + "/inscripciones", "{\"bootcampIds\":[1]}")
                    .expectStatus().isBadRequest().expectBody().jsonPath("$.errors[0].param").isEqualTo("id");
        }
    }

    @Test
    void rechazaCuerposInvalidos() {
        for (String body : new String[]{"", "{", "{}", "{\"bootcampIds\":[]}", "{\"bootcampIds\":[0]}",
                "{\"bootcampIds\":[null]}", "{\"bootcampIds\":\"1\"}", "{\"bootcampIds\":[\"a\"]}"}) {
            post("/personas/7/inscripciones", body).expectStatus().isBadRequest()
                    .expectBody().jsonPath("$.errors[0].param").isEqualTo("bootcampIds");
        }
    }

    @Test
    void traduceLosErroresDeNegocio() {
        post("/personas/7/inscripciones", "{\"bootcampIds\":[1,1]}").expectStatus().isEqualTo(409);
        post("/personas/7/inscripciones", "{\"bootcampIds\":[1,2,3,4,5,6]}").expectStatus().isEqualTo(409);
        post("/personas/8/inscripciones", "{\"bootcampIds\":[1]}").expectStatus().isNotFound()
                .expectBody().jsonPath("$.message").isEqualTo("Persona no encontrada");
        when(bootcamps.consultarPorId(99L)).thenReturn(Mono.empty());
        post("/personas/7/inscripciones", "{\"bootcampIds\":[99]}").expectStatus().isNotFound()
                .expectBody().jsonPath("$.message").isEqualTo("Bootcamp no encontrado");
    }

    @Test
    void respondeConflictoPorSolapamientoYLimite() {
        when(inscripciones.inscribir(anyLong(), any(), any(), any())).thenAnswer(call -> {
            Consumer<List<Bootcamp>> validador = call.getArgument(3);
            return Mono.fromSupplier(() -> {
                validador.accept(List.of(new Bootcamp(50L, "Coincide", inicio(1), 30, LocalTime.of(11, 0),
                        LocalTime.of(13, 0))));
                return List.<Inscripcion>of();
            });
        });
        post("/personas/7/inscripciones", "{\"bootcampIds\":[1]}").expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.errors[0].message").isEqualTo("Los bootcamps coinciden en fecha y horario");
        when(inscripciones.inscribir(anyLong(), any(), any(), any())).thenAnswer(call -> {
            Consumer<List<Bootcamp>> validador = call.getArgument(3);
            return Mono.fromSupplier(() -> {
                validador.accept(List.of(bootcamp(51), bootcamp(52), bootcamp(53), bootcamp(54), bootcamp(55)));
                return List.<Inscripcion>of();
            });
        });
        post("/personas/7/inscripciones", "{\"bootcampIds\":[1]}").expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.errors[0].message").isEqualTo("Maximo 5 bootcamps al tiempo");
    }

    @Test
    void respondeServicioNoDisponibleSinDetallesInternos() {
        when(bootcamps.consultarPorId(1L)).thenReturn(Mono.error(
                new TechnicalException(new RuntimeException("connection refused 10.0.0.5"),
                        TechnicalMessage.BOOTCAMP_NO_DISPONIBLE)));
        post("/personas/7/inscripciones", "{\"bootcampIds\":[1]}").expectStatus().isEqualTo(503)
                .expectBody().jsonPath("$.code").isEqualTo("503")
                .jsonPath("$.message").isEqualTo("Servicio de bootcamps no disponible, intente mas tarde")
                .jsonPath("$.errors[0].message").value(m -> org.assertj.core.api.Assertions.assertThat((String) m)
                        .doesNotContain("10.0.0.5"));
    }

    @Test
    void soloAceptaPostEnLaRutaDeInscripciones() {
        client.get().uri("/personas/7/inscripciones").exchange().expectStatus().isEqualTo(405);
        client.delete().uri("/personas/7/inscripciones").exchange().expectStatus().isEqualTo(405);
    }

    @Test
    void publicaElContratoEnOpenApi() {
        client.get().uri("/v3/api-docs").exchange().expectStatus().isOk().expectBody()
                .jsonPath("$.paths['/personas/{personaId}/inscripciones'].post.operationId")
                .isEqualTo("inscribirPersonaEnBootcamps")
                .jsonPath("$.paths['/personas/{personaId}/inscripciones'].post.responses['503']").exists()
                .jsonPath("$.paths['/personas/{personaId}/inscripciones'].post.responses['409']").exists()
                .jsonPath("$.components.schemas.InscribirPersonaRequest").exists()
                .jsonPath("$.components.schemas.InscripcionesResponse").exists();
    }
}

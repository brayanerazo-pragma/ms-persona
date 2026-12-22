package com.example.resilient_api;

import com.example.resilient_api.infrastructure.adapters.persistenceadapter.entity.PersonaEntity;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.repository.PersonaRepository;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.infrastructure.entrypoints.filter.RouteRoleRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Flux;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.never;

@SpringBootTest(properties = {
        "spring.sql.init.mode=never",
        "spring.r2dbc.url=r2dbc:mysql://localhost:3306/test",
        "spring.r2dbc.username=test",
        "spring.r2dbc.password=test",
        "report-service.delivery.enabled=false"
})
@AutoConfigureWebTestClient
@Import(PersonaHttpTest.RoleTestConfig.class)
class PersonaHttpTest {
    @TestConfiguration
    static class RoleTestConfig {
        @Bean
        RouteRoleRule testRoleRule() {
            return new RouteRoleRule(HttpMethod.GET, "/prueba-roles/**", Set.of("ADMIN", "PERSONA"),
                    TechnicalMessage.ROL_NO_PERMITIDO);
        }

        @Bean
        RouteRoleRule testStricterRule() {
            return new RouteRoleRule(HttpMethod.GET, "/prueba-roles/restringido", Set.of("ADMIN"),
                    TechnicalMessage.INVALID_EMAIL);
        }
    }
    @Autowired
    private WebTestClient client;
    @MockBean
    private PersonaRepository repository;

    @BeforeEach
    void setUp() {
        when(repository.save(any(PersonaEntity.class))).thenReturn(Mono.error(
                new org.springframework.dao.DuplicateKeyException("duplicate")));
    }

    @Test
    void creaPersonaNormalizada() {
        when(repository.save(new PersonaEntity(null, "Ana Perez", "Ana@example.com")))
                .thenReturn(Mono.just(new PersonaEntity(4L, "Ana Perez", "Ana@example.com")));
        client.post().uri("/personas").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"nombre\":\" Ana Perez \",\"correo\":\" Ana@example.com \"}")
                .exchange().expectStatus().isCreated()
                .expectBody().jsonPath("$.id").isEqualTo(4)
                .jsonPath("$.nombre").isEqualTo("Ana Perez")
                .jsonPath("$.correo").isEqualTo("Ana@example.com");
        verify(repository).save(new PersonaEntity(null, "Ana Perez", "Ana@example.com"));
    }

    @Test
    void rechazaDuplicado() {
        client.post().uri("/personas").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"nombre\":\"Ana\",\"correo\":\"ana@example.com\"}")
                .exchange().expectStatus().isEqualTo(409)
                .expectBody().jsonPath("$.code").isEqualTo("409");
    }

    @Test
    void rechazaDatosInvalidos() {
        for (String body : new String[]{
                "{\"nombre\":\" \",\"correo\":\"ana@example.com\"}",
                "{\"nombre\":\"Ana\",\"correo\":\"invalido\"}",
                "{\"nombre\":\"Ana\",\"correo\":\"ana@-example.com\"}",
                "{\"nombre\":\"Ana\",\"correo\":\" \"}",
                "{\"nombre\":\"" + "a".repeat(101) + "\",\"correo\":\"ana@example.com\"}",
                "{\"nombre\":\"Ana\",\"correo\":\"" + "a".repeat(100) + "@x.co\"}",
                "{}",
                "{",
                ""}) {
            client.post().uri("/personas").contentType(MediaType.APPLICATION_JSON).bodyValue(body)
                    .exchange().expectStatus().isBadRequest()
                    .expectBody().jsonPath("$.code").isEqualTo("400");
        }
    }

    @Test
    void admiteLongitudesMaximas() {
        String nombre = "a".repeat(100);
        String correo = "b".repeat(60) + "@" + "c".repeat(35) + ".com";
        when(repository.save(new PersonaEntity(null, nombre, correo))).thenReturn(Mono.just(new PersonaEntity(5L, nombre, correo)));
        client.post().uri("/personas").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"nombre\":\"" + nombre + "\",\"correo\":\"" + correo + "\"}")
                .exchange().expectStatus().isCreated();
    }

    @Test
    void mideNombrePorPuntosDeCodigoUnicode() {
        String nombre = "\uD83D\uDE00".repeat(100);
        when(repository.save(new PersonaEntity(null, nombre, "ana@example.com")))
                .thenReturn(Mono.just(new PersonaEntity(6L, nombre, "ana@example.com")));
        client.post().uri("/personas").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"nombre\":\"" + nombre + "\",\"correo\":\"ana@example.com\"}")
                .exchange().expectStatus().isCreated();
        client.post().uri("/personas").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"nombre\":\"" + nombre + "\uD83D\uDE00\",\"correo\":\"ana@example.com\"}")
                .exchange().expectStatus().isBadRequest();
    }

    @Test
    void noExponeErroresInternos() {
        when(repository.save(any(PersonaEntity.class))).thenReturn(Mono.error(new IllegalStateException("detalle privado")));
        client.post().uri("/personas").contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"nombre\":\"Ana\",\"correo\":\"ana@example.com\"}")
                .exchange().expectStatus().is5xxServerError()
                .expectBody().jsonPath("$.code").isEqualTo("500")
                .jsonPath("$.message").isEqualTo("Something went wrong, please try again");
    }

    @Test
    void consultaPersonaPublicamente() {
        when(repository.findById(4L)).thenReturn(Mono.just(new PersonaEntity(4L, "Ana", "ana@example.com")));
        client.get().uri("/personas/4").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.id").isEqualTo(4)
                .jsonPath("$.nombre").isEqualTo("Ana")
                .jsonPath("$.correo").isEqualTo("ana@example.com");
        verify(repository).findById(4L);
    }

    @Test
    void consultaIdInexistente() {
        when(repository.findById(Long.MAX_VALUE)).thenReturn(Mono.empty());
        client.get().uri("/personas/9223372036854775807").exchange().expectStatus().isNotFound()
                .expectBody().jsonPath("$.code").isEqualTo("404")
                .jsonPath("$.message").isEqualTo("Persona no encontrada")
                .jsonPath("$.errors[0].param").isEqualTo("id");
    }

    @Test
    void consultaRechazaIdsInvalidos() {
        for (String id : new String[]{"0", "-1", "abc", "1.5", "9223372036854775808"}) {
            client.get().uri("/personas/" + id).exchange().expectStatus().isBadRequest()
                    .expectBody().jsonPath("$.code").isEqualTo("400")
                    .jsonPath("$.errors[0].param").isEqualTo("id");
        }
        verify(repository, never()).findById(any(Long.class));
    }

    @Test
    void consultaNoExponeErroresInternos() {
        when(repository.findById(1L)).thenReturn(Mono.error(new IllegalStateException("detalle privado")));
        client.get().uri("/personas/1").exchange().expectStatus().is5xxServerError()
                .expectBody().jsonPath("$.code").isEqualTo("500")
                .jsonPath("$.message").isEqualTo("Something went wrong, please try again");
    }

    @Test
    void errorNumericoDePersistenciaNoSeConfundeConIdInvalido() {
        when(repository.findById(1L)).thenReturn(Mono.error(new NumberFormatException("detalle privado")));
        client.get().uri("/personas/1").exchange().expectStatus().is5xxServerError()
                .expectBody().jsonPath("$.code").isEqualTo("500")
                .jsonPath("$.message").isEqualTo("Something went wrong, please try again");
    }

    @Test
    void listaPersonasConValoresPorDefectoYDetectaPaginaSiguiente() {
        when(repository.listar(0L, 21)).thenReturn(Flux.range(1, 21)
                .map(i -> new PersonaEntity((long) i, "Ana", "ana@example.com")));
        client.get().uri("/personas").header("X-Role", "ADMIN").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.personas.length()").isEqualTo(20)
                .jsonPath("$.personas[0].id").isEqualTo(1)
                .jsonPath("$.personas[0].nombre").isEqualTo("Ana")
                .jsonPath("$.personas[0].correo").isEqualTo("ana@example.com")
                .jsonPath("$.page").isEqualTo(0).jsonPath("$.size").isEqualTo(20)
                .jsonPath("$.hasNext").isEqualTo(true);
        verify(repository).listar(0L, 21);
    }

    @Test
    void listaPaginaVaciaYRespetaLimites() {
        when(repository.listar(214748364700L, 101)).thenReturn(Flux.empty());
        client.get().uri("/personas?page=2147483647&size=100").header("X-Role", "ADMIN").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.personas.length()").isEqualTo(0)
                .jsonPath("$.page").isEqualTo(2147483647).jsonPath("$.size").isEqualTo(100)
                .jsonPath("$.hasNext").isEqualTo(false);
        verify(repository).listar(214748364700L, 101);
    }

    @Test
    void rechazaPaginacionInvalida() {
        for (String query : new String[]{"page=-1", "page=abc", "page=2147483648", "page=",
                "page=1&page=2", "size=0", "size=101", "size=-1", "size=abc", "size=1&size=2"}) {
            client.get().uri("/personas?" + query).header("X-Role", "ADMIN").exchange().expectStatus().isBadRequest()
                    .expectBody().jsonPath("$.code").isEqualTo("400");
        }
        verify(repository, never()).listar(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void listadoNoExponeErroresInternos() {
        when(repository.listar(0L, 21)).thenReturn(Flux.error(new IllegalStateException("detalle privado")));
        client.get().uri("/personas").header("X-Role", "ADMIN").exchange().expectStatus().is5xxServerError()
                .expectBody().jsonPath("$.code").isEqualTo("500")
                .jsonPath("$.message").isEqualTo("Something went wrong, please try again");
    }

    @Test
    void listadoExigeUnaUnicaCabeceraDeAdministrador() {
        client.get().uri("/personas").exchange().expectStatus().isForbidden()
                .expectBody().jsonPath("$.code").isEqualTo("403")
                .jsonPath("$.message").isEqualTo("Rol no autorizado para esta operacion");
        client.get().uri("/personas").header("X-Role", "PERSONA").exchange().expectStatus().isForbidden();
        client.get().uri("/personas").header("X-Role", "").exchange().expectStatus().isForbidden();
        client.get().uri("/personas").header("X-Role", "ADMIN", "PERSONA").exchange().expectStatus().isForbidden();
        client.get().uri("/personas").header("X-Role", "ADMIN,PERSONA").exchange().expectStatus().isForbidden();
        client.get().uri("/personas").header("X-Role", "admin").exchange().expectStatus().isForbidden();
        verify(repository, never()).listar(org.mockito.ArgumentMatchers.anyLong(), org.mockito.ArgumentMatchers.anyInt());
    }

    @Test
    void publicaOpenApiYSwagger() {
        client.get().uri("/v3/api-docs").exchange().expectStatus().isOk()
                .expectBody().jsonPath("$.paths['/personas'].post.responses['201']").exists()
                .jsonPath("$.paths['/personas'].post.responses['400']").exists()
                .jsonPath("$.paths['/personas'].post.responses['409']").exists()
                .jsonPath("$.paths['/personas'].post.responses['500']").exists()
                .jsonPath("$.paths['/personas'].post.requestBody.required").isEqualTo(true)
                .jsonPath("$.paths['/personas'].post.security").doesNotExist()
                .jsonPath("$.components.schemas.RegistrarPersonaRequest.properties.nombre.maxLength").isEqualTo(100)
                .jsonPath("$.components.schemas.RegistrarPersonaRequest.properties.correo.maxLength").isEqualTo(100)
                .jsonPath("$.components.schemas.RegistrarPersonaRequest.required").isArray()
                .jsonPath("$.paths['/personas/{id}'].get.parameters[0].required").isEqualTo(true)
                .jsonPath("$.paths['/personas/{id}'].get.parameters[0].schema.minimum").isEqualTo(1)
                .jsonPath("$.paths['/personas/{id}'].get.responses['200']").exists()
                .jsonPath("$.paths['/personas/{id}'].get.responses['400']").exists()
                .jsonPath("$.paths['/personas/{id}'].get.responses['404']").exists()
                .jsonPath("$.paths['/personas/{id}'].get.responses['500']").exists()
                .jsonPath("$.paths['/personas/{id}'].get.security").doesNotExist()
                .jsonPath("$.paths['/personas'].get.parameters[0].schema.default").isEqualTo(0)
                .jsonPath("$.paths['/personas'].get.parameters[1].schema.default").isEqualTo(20)
                .jsonPath("$.paths['/personas'].get.parameters[1].schema.maximum").isEqualTo(100)
                .jsonPath("$.paths['/personas'].get.responses['200']").exists()
                .jsonPath("$.paths['/personas'].get.responses['400']").exists()
                .jsonPath("$.paths['/personas'].get.responses['403']").exists()
                .jsonPath("$.paths['/personas'].get.responses['500']").exists()
                .jsonPath("$.paths['/personas'].get.parameters[2].name").isEqualTo("X-Role")
                .jsonPath("$.paths['/personas'].get.parameters[2].required").isEqualTo(true)
                .jsonPath("$.paths['/personas'].get.parameters[2].schema.enum[0]").isEqualTo("ADMIN")
                .jsonPath("$.components.schemas.PersonasPageResponse.properties.personas").exists()
                .jsonPath("$.components.schemas.PersonasPageResponse.properties.page").exists()
                .jsonPath("$.components.schemas.PersonasPageResponse.properties.size").exists()
                .jsonPath("$.components.schemas.PersonasPageResponse.properties.hasNext").exists()
                .jsonPath("$.paths['/personas'].get.security").doesNotExist();
        var redirect = client.get().uri("/swagger-ui.html").exchange().expectStatus().is3xxRedirection()
                .returnResult(Void.class).getResponseHeaders().getLocation();
        assertThat(redirect).isNotNull();
        client.get().uri(redirect).exchange().expectStatus().isOk()
                .expectBody(String.class).value(body -> assertThat(body).contains("Swagger UI"));
    }

    @Test
    void noPublicaEndpointDelArquetipo() {
        client.post().uri("/user").exchange().expectStatus().isNotFound();
    }

    @Test
    void conservaEstadoDeMetodoNoPermitido() {
        client.put().uri("/personas").exchange().expectStatus().isEqualTo(405)
                .expectHeader().valueMatches("Allow", ".*GET.*")
                .expectHeader().valueMatches("Allow", ".*POST.*");
        client.put().uri("/personas/1").exchange().expectStatus().isEqualTo(405)
                .expectHeader().valueEquals("Allow", "GET");
    }

    @Test
    void conservaEstadoDeFormatoNoAdmitido() {
        client.post().uri("/personas").contentType(MediaType.TEXT_PLAIN)
                .bodyValue("texto")
                .exchange().expectStatus().isEqualTo(415);
    }

    @Test
    void rolesSoloAplicanEnRutasConfiguradas() {
        client.get().uri("/prueba-roles/restringido").exchange()
                .expectStatus().isForbidden().expectBody().jsonPath("$.code").isEqualTo("403");
        client.get().uri("/prueba-roles/restringido").header("X-Role", "PERSONA").exchange()
                .expectStatus().isForbidden().expectBody().jsonPath("$.message").isEqualTo("Invalid email, please verify");
        client.get().uri("/prueba-roles/restringido").header("X-Role", "ADMIN", "PERSONA").exchange()
                .expectStatus().isForbidden();
        client.get().uri("/prueba-roles/restringido").header("X-Role", "ADMIN,PERSONA").exchange()
                .expectStatus().isForbidden();
        client.get().uri("/prueba-roles/restringido").header("X-Role", "ADMIN").exchange()
                .expectStatus().isNotFound();
        client.get().uri("/prueba-roles/otro").header("X-Role", "PERSONA").exchange()
                .expectStatus().isNotFound();
        client.post().uri("/prueba-roles/restringido").exchange().expectStatus().isNotFound();
    }
}

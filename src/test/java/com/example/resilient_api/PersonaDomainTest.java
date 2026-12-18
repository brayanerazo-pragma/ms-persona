package com.example.resilient_api;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.domain.model.Correo;
import com.example.resilient_api.domain.model.Paginacion;
import com.example.resilient_api.domain.spi.PersonaPersistencePort;
import com.example.resilient_api.domain.usecase.RegistrarPersonaUseCase;
import com.example.resilient_api.domain.usecase.ConsultarPersonaUseCase;
import com.example.resilient_api.domain.usecase.ListarPersonasUseCase;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PersonaDomainTest {
    @Test
    void normalizaSinCambiarMayusculas() {
        Persona persona = new Persona(null, " Ana ", new Correo(" Ana@example.com "));
        assertThat(persona.nombre()).isEqualTo("Ana");
        assertThat(persona.correo().valor()).isEqualTo("Ana@example.com");
    }

    @Test
    void rechazaModeloInvalido() {
        Correo correo = new Correo("ana@example.com");
        assertThatThrownBy(() -> new Persona(null, " ", correo))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getTechnicalMessage())
                .isEqualTo(TechnicalMessage.PERSONA_INVALIDA);
        assertThatThrownBy(() -> new Correo("invalido"))
                .isInstanceOf(BusinessException.class);
        assertThatThrownBy(() -> new Persona(null, "Ana", null)).isInstanceOf(BusinessException.class);
    }

    @Test
    void casoDeUsoDevuelvePersonaPersistida() {
        PersonaPersistencePort persistence = mock(PersonaPersistencePort.class);
        Persona entrada = new Persona(null, "Ana", new Correo("ana@example.com"));
        Persona guardada = new Persona(1L, "Ana", new Correo("ana@example.com"));
        when(persistence.guardar(entrada)).thenReturn(Mono.just(guardada));
        StepVerifier.create(new RegistrarPersonaUseCase(persistence).registrar(entrada))
                .expectNext(guardada).verifyComplete();
        verify(persistence).guardar(entrada);
    }

    @Test
    void consultaPersonaYPropagaErroresDePersistencia() {
        PersonaPersistencePort persistence = mock(PersonaPersistencePort.class);
        Persona persona = new Persona(1L, "Ana", new Correo("ana@example.com"));
        when(persistence.consultarPorId(1L)).thenReturn(Mono.just(persona));
        when(persistence.consultarPorId(2L)).thenReturn(Mono.error(new IllegalStateException("interno")));
        ConsultarPersonaUseCase consulta = new ConsultarPersonaUseCase(persistence);
        StepVerifier.create(consulta.consultarPorId(1L)).expectNext(persona).verifyComplete();
        StepVerifier.create(consulta.consultarPorId(2L)).expectError(IllegalStateException.class).verify();
    }

    @Test
    void consultaReportaPersonaInexistente() {
        PersonaPersistencePort persistence = mock(PersonaPersistencePort.class);
        when(persistence.consultarPorId(1L)).thenReturn(Mono.empty());
        StepVerifier.create(new ConsultarPersonaUseCase(persistence).consultarPorId(1L))
                .expectErrorMatches(e -> e instanceof BusinessException business
                        && business.getTechnicalMessage() == TechnicalMessage.PERSONA_NO_ENCONTRADA)
                .verify();
    }

    @Test
    void listadoSolicitaUnaPersonaAdicionalYCalculaOffsetSinDesbordamiento() {
        PersonaPersistencePort persistence = mock(PersonaPersistencePort.class);
        Persona persona = new Persona(1L, "Ana", new Correo("ana@example.com"));
        when(persistence.listar(214748364700L, 101)).thenReturn(Flux.just(persona));
        StepVerifier.create(new ListarPersonasUseCase(persistence).listar(new Paginacion(Integer.MAX_VALUE, 100)))
                .expectNext(persona).verifyComplete();
        verify(persistence).listar(214748364700L, 101);
    }

    @Test
    void paginacionValidaLimitesYCalculaDesplazamiento() {
        assertThat(new Paginacion(0, 1).offset()).isZero();
        assertThat(new Paginacion(Integer.MAX_VALUE, 100).offset()).isEqualTo(214748364700L);
        for (int[] valores : new int[][]{{-1, 1}, {0, 0}, {0, 101}}) {
            assertThatThrownBy(() -> new Paginacion(valores[0], valores[1]))
                    .isInstanceOf(BusinessException.class)
                    .extracting(e -> ((BusinessException) e).getTechnicalMessage())
                    .isEqualTo(TechnicalMessage.INVALID_PARAMETERS);
        }
    }

    @Test
    void rechazaCorreosConFormatoInvalido() {
        for (String valor : new String[]{"", "a@@example.com", ".ana@example.com",
                "ana..p@example.com", "ana@-example.com", "ana@example-.com",
                "ana@example..com", "ana@exa mple.com", "ana@example.com.",
                "a".repeat(65) + "@example.com", "ana@" + "a".repeat(64) + ".com",
                "ana@éxample.com"}) {
            assertThatThrownBy(() -> new Correo(valor)).isInstanceOf(BusinessException.class);
        }
        assertThatThrownBy(() -> new Correo(null)).isInstanceOf(BusinessException.class);
    }

    @Test
    void aceptaCorreosComunesYRespetaElLimite() {
        assertThat(new Correo(" Ana+etiqueta.Test@Example.COM ").valor())
                .isEqualTo("Ana+etiqueta.Test@Example.COM");
        String limite = "a".repeat(60) + "@" + "b".repeat(35) + ".com";
        assertThat(limite).hasSize(100);
        assertThat(new Correo(limite).valor()).isEqualTo(limite);
        assertThatThrownBy(() -> new Correo("a" + limite)).isInstanceOf(BusinessException.class);
    }
}

package com.example.resilient_api;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.domain.spi.PersonaPersistencePort;
import com.example.resilient_api.domain.usecase.RegistrarPersonaUseCase;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class PersonaDomainTest {
    @Test
    void normalizaSinCambiarMayusculas() {
        Persona persona = new Persona(null, " Ana ", " Ana@example.com ");
        assertThat(persona.nombre()).isEqualTo("Ana");
        assertThat(persona.correo()).isEqualTo("Ana@example.com");
    }

    @Test
    void rechazaModeloInvalido() {
        assertThatThrownBy(() -> new Persona(null, " ", "ana@example.com"))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getTechnicalMessage())
                .isEqualTo(TechnicalMessage.PERSONA_INVALIDA);
        assertThatThrownBy(() -> new Persona(null, "Ana", "invalido"))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void casoDeUsoDevuelvePersonaPersistida() {
        PersonaPersistencePort persistence = mock(PersonaPersistencePort.class);
        Persona entrada = new Persona(null, "Ana", "ana@example.com");
        Persona guardada = new Persona(1L, "Ana", "ana@example.com");
        when(persistence.guardar(entrada)).thenReturn(Mono.just(guardada));
        StepVerifier.create(new RegistrarPersonaUseCase(persistence).registrar(entrada))
                .expectNext(guardada).verifyComplete();
        verify(persistence).guardar(entrada);
    }
}

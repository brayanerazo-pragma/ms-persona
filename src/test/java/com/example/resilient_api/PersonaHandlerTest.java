package com.example.resilient_api;

import com.example.resilient_api.domain.api.ConsultarPersonaServicePort;
import com.example.resilient_api.domain.api.PersonaServicePort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.infrastructure.entrypoints.handler.PersonaHandler;
import com.example.resilient_api.infrastructure.entrypoints.mapper.PersonaMapper;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.server.ServerRequest;
import reactor.test.StepVerifier;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class PersonaHandlerTest {
    @Test
    void validaElIdAlSuscribirseSinInvocarLaConsulta() {
        ServerRequest request = mock(ServerRequest.class);
        ConsultarPersonaServicePort consulta = mock(ConsultarPersonaServicePort.class);
        PersonaHandler handler = new PersonaHandler(mock(PersonaServicePort.class), consulta, mock(PersonaMapper.class));
        when(request.pathVariable("id")).thenReturn("0");

        var response = handler.consultarPorId(request);
        verifyNoInteractions(request, consulta);

        StepVerifier.create(response)
                .expectErrorMatches(error -> error instanceof BusinessException business
                        && business.getTechnicalMessage() == TechnicalMessage.PERSONA_ID_INVALIDO)
                .verify();
        verify(request).pathVariable("id");
        verifyNoInteractions(consulta);
    }
}

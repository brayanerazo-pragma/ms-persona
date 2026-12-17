package com.example.resilient_api;

import com.example.resilient_api.domain.api.ConsultarPersonaServicePort;
import com.example.resilient_api.domain.api.PersonaServicePort;
import com.example.resilient_api.domain.api.ListarPersonasServicePort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.infrastructure.entrypoints.handler.PersonaHandler;
import com.example.resilient_api.infrastructure.entrypoints.mapper.PersonaMapper;
import com.example.resilient_api.infrastructure.entrypoints.mapper.PaginacionRequestMapper;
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
        PersonaHandler handler = new PersonaHandler(mock(PersonaServicePort.class), consulta,
                mock(ListarPersonasServicePort.class), mock(PersonaMapper.class),
                mock(PaginacionRequestMapper.class));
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

    @Test
    void validaPaginacionAlSuscribirseSinConsultarPersonasSiEsInvalida() {
        ServerRequest request = mock(ServerRequest.class);
        ListarPersonasServicePort listado = mock(ListarPersonasServicePort.class);
        PaginacionRequestMapper paginacionMapper = mock(PaginacionRequestMapper.class);
        PersonaHandler handler = new PersonaHandler(mock(PersonaServicePort.class),
                mock(ConsultarPersonaServicePort.class), listado, mock(PersonaMapper.class), paginacionMapper);
        when(paginacionMapper.toDomain(request)).thenThrow(new BusinessException(TechnicalMessage.INVALID_PARAMETERS));

        var response = handler.listar(request);
        verifyNoInteractions(paginacionMapper, listado);

        StepVerifier.create(response)
                .expectErrorMatches(error -> error instanceof BusinessException business
                        && business.getTechnicalMessage() == TechnicalMessage.INVALID_PARAMETERS)
                .verify();
        verify(paginacionMapper).toDomain(request);
        verifyNoInteractions(listado);
    }
}

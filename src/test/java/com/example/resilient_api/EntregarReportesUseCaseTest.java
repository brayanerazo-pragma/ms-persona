package com.example.resilient_api;

import com.example.resilient_api.domain.model.Correo;
import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.domain.model.ReportePendiente;
import com.example.resilient_api.domain.spi.ReporteInscripcionPort;
import com.example.resilient_api.domain.spi.ReportePendientePort;
import com.example.resilient_api.domain.usecase.EntregarReportesUseCase;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EntregarReportesUseCaseTest {
    private final ReportePendientePort pendientes = mock(ReportePendientePort.class);
    private final ReporteInscripcionPort reporte = mock(ReporteInscripcionPort.class);

    @Test
    void borraLosEntregadosYConservaLosFallidosSinDetenerElLote() {
        Persona ana = new Persona(7L, "Ana", new Correo("ana@example.com"));
        when(pendientes.porEnviar(20)).thenReturn(Flux.just(
                new ReportePendiente(1L, 3L, ana), new ReportePendiente(2L, 4L, ana)));
        when(reporte.enviar(ana, 3L)).thenReturn(Mono.error(new IllegalStateException("caido")));
        when(reporte.enviar(ana, 4L)).thenReturn(Mono.empty());
        when(pendientes.marcarFallido(1L)).thenReturn(Mono.empty());
        when(pendientes.marcarEntregado(2L)).thenReturn(Mono.empty());

        StepVerifier.create(new EntregarReportesUseCase(pendientes, reporte).entregarPendientes()).verifyComplete();

        verify(pendientes).marcarFallido(1L);
        verify(pendientes, never()).marcarEntregado(1L);
        verify(pendientes).marcarEntregado(2L);
    }
}

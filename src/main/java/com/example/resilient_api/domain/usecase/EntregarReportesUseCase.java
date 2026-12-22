package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.spi.ReporteInscripcionPort;
import com.example.resilient_api.domain.spi.ReportePendientePort;
import reactor.core.publisher.Mono;

public class EntregarReportesUseCase {
    private static final int LOTE = 20;

    private final ReportePendientePort pendientes;
    private final ReporteInscripcionPort reporte;

    public EntregarReportesUseCase(ReportePendientePort pendientes, ReporteInscripcionPort reporte) {
        this.pendientes = pendientes;
        this.reporte = reporte;
    }

    public Mono<Void> entregarPendientes() {
        return pendientes.porEnviar(LOTE)
                .concatMap(pendiente -> reporte.enviar(pendiente.persona(), pendiente.bootcampId())
                        .then(Mono.defer(() -> pendientes.marcarEntregado(pendiente.inscripcionId())))
                        .onErrorResume(error -> pendientes.marcarFallido(pendiente.inscripcionId())))
                .then();
    }
}

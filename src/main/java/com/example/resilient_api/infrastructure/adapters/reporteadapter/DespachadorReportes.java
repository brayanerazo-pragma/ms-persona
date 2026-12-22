package com.example.resilient_api.infrastructure.adapters.reporteadapter;

import com.example.resilient_api.domain.usecase.EntregarReportesUseCase;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

@Component
@ConditionalOnProperty(name = "report-service.delivery.enabled", matchIfMissing = true)
public class DespachadorReportes {
    private final EntregarReportesUseCase useCase;

    public DespachadorReportes(EntregarReportesUseCase useCase) {
        this.useCase = useCase;
    }

    @Scheduled(fixedDelayString = "${report-service.delivery.interval:PT2S}")
    public Mono<Void> despachar() {
        return useCase.entregarPendientes();
    }
}

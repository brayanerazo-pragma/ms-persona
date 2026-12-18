package com.example.resilient_api.domain.usecase;

import com.example.resilient_api.domain.api.InscribirPersonaServicePort;
import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Bootcamp;
import com.example.resilient_api.domain.model.Inscripcion;
import com.example.resilient_api.domain.model.PoliticaInscripcion;
import com.example.resilient_api.domain.spi.BootcampConsultaPort;
import com.example.resilient_api.domain.spi.InscripcionPersistencePort;
import com.example.resilient_api.domain.spi.PersonaPersistencePort;
import com.example.resilient_api.domain.spi.ReporteInscripcionPort;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;

public class InscribirPersonaUseCase implements InscribirPersonaServicePort {
    private final PersonaPersistencePort personas;
    private final BootcampConsultaPort bootcamps;
    private final InscripcionPersistencePort inscripciones;
    private final ReporteInscripcionPort reporte;
    private final Clock clock;

    public InscribirPersonaUseCase(PersonaPersistencePort personas, BootcampConsultaPort bootcamps,
                                   InscripcionPersistencePort inscripciones, ReporteInscripcionPort reporte,
                                   Clock clock) {
        this.personas = personas;
        this.bootcamps = bootcamps;
        this.inscripciones = inscripciones;
        this.reporte = reporte;
        this.clock = clock;
    }

    @Override
    public Mono<List<Inscripcion>> inscribir(Long personaId, List<Long> bootcampIds) {
        return Mono.defer(() -> {
            validarIdentificadores(bootcampIds);
            LocalDate hoy = LocalDate.now(clock);
            return personas.consultarPorId(personaId)
                    .switchIfEmpty(Mono.error(new BusinessException(TechnicalMessage.PERSONA_NO_ENCONTRADA)))
                    .flatMap(persona -> Flux.fromIterable(bootcampIds)
                            .flatMapSequential(id -> bootcamps.consultarPorId(id)
                                    .switchIfEmpty(Mono.error(
                                            new BusinessException(TechnicalMessage.BOOTCAMP_NO_ENCONTRADO))))
                            .collectList()
                            .doOnNext(solicitados -> PoliticaInscripcion.validarSolicitados(solicitados, hoy))
                            .flatMap(solicitados -> inscripciones.inscribir(personaId, solicitados, hoy,
                                    activas -> PoliticaInscripcion.validar(activas, solicitados)))
                            .flatMap(confirmadas -> reporte.notificarInscripciones(persona, confirmadas)
                                    .thenReturn(confirmadas)));
        });
    }

    private void validarIdentificadores(List<Long> bootcampIds) {
        if (bootcampIds == null || bootcampIds.isEmpty()
                || bootcampIds.stream().anyMatch(id -> id == null || id <= 0)) {
            throw new BusinessException(TechnicalMessage.INSCRIPCION_INVALIDA);
        }
        if (new HashSet<>(bootcampIds).size() != bootcampIds.size()) {
            throw new BusinessException(TechnicalMessage.INSCRIPCION_DUPLICADA);
        }
        if (bootcampIds.size() > PoliticaInscripcion.MAXIMO_ACTIVAS) {
            throw new BusinessException(TechnicalMessage.LIMITE_INSCRIPCIONES);
        }
    }
}

package com.example.resilient_api;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.domain.model.Bootcamp;
import com.example.resilient_api.domain.model.Correo;
import com.example.resilient_api.domain.model.Inscripcion;
import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.domain.spi.BootcampConsultaPort;
import com.example.resilient_api.domain.spi.InscripcionPersistencePort;
import com.example.resilient_api.domain.spi.PersonaPersistencePort;
import com.example.resilient_api.domain.spi.ReporteInscripcionPort;
import com.example.resilient_api.domain.usecase.InscribirPersonaUseCase;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class InscribirPersonaUseCaseTest {
    static final Clock RELOJ = Clock.fixed(Instant.parse("2027-01-10T15:00:00Z"), ZoneId.of("America/Bogota"));

    PersonaPersistencePort personas = mock(PersonaPersistencePort.class);
    BootcampConsultaPort bootcamps = mock(BootcampConsultaPort.class);
    InscripcionPersistencePort inscripciones = mock(InscripcionPersistencePort.class);
    ReporteInscripcionPort reporte = mock(ReporteInscripcionPort.class);
    InscribirPersonaUseCase useCase = new InscribirPersonaUseCase(personas, bootcamps, inscripciones, reporte, RELOJ);

    static Bootcamp bootcamp(long id, String desde) {
        return new Bootcamp(id, "Bootcamp " + id, LocalDate.parse(desde), 5, LocalTime.of(8, 0), LocalTime.of(12, 0));
    }

    @BeforeEach
    void persona() {
        when(personas.consultarPorId(7L)).thenReturn(Mono.just(new Persona(7L, "Ana", new Correo("ana@example.com"))));
        when(reporte.notificarInscripciones(any(), any())).thenReturn(Mono.empty());
    }

    @Test
    void inscribeEnElOrdenSolicitadoYEntregaLasReglas() {
        Bootcamp uno = bootcamp(1, "2027-02-01");
        Bootcamp dos = bootcamp(2, "2027-03-01");
        when(bootcamps.consultarPorId(1L)).thenReturn(Mono.just(uno));
        when(bootcamps.consultarPorId(2L)).thenReturn(Mono.just(dos));
        List<Inscripcion> guardadas = List.of(new Inscripcion(1L, 7L, uno), new Inscripcion(2L, 7L, dos));
        when(inscripciones.inscribir(anyLong(), any(), any(), any())).thenReturn(Mono.just(guardadas));

        StepVerifier.create(useCase.inscribir(7L, List.of(1L, 2L))).expectNext(guardadas).verifyComplete();

        verify(inscripciones).inscribir(org.mockito.ArgumentMatchers.eq(7L), org.mockito.ArgumentMatchers.eq(List.of(uno, dos)),
                org.mockito.ArgumentMatchers.eq(LocalDate.of(2027, 1, 10)), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void elValidadorRechazaSiLaPersonaYaTieneCincoActivas() {
        Bootcamp nuevo = bootcamp(6, "2027-08-01");
        when(bootcamps.consultarPorId(6L)).thenReturn(Mono.just(nuevo));
        when(inscripciones.inscribir(anyLong(), any(), any(), any())).thenReturn(Mono.just(List.of()));
        useCase.inscribir(7L, List.of(6L)).block();
        ArgumentCaptor<Consumer<List<Bootcamp>>> validador = ArgumentCaptor.forClass(Consumer.class);
        verify(inscripciones).inscribir(anyLong(), any(), any(), validador.capture());

        List<Bootcamp> cinco = List.of(bootcamp(1, "2027-02-01"), bootcamp(2, "2027-03-01"), bootcamp(3, "2027-04-01"),
                bootcamp(4, "2027-05-01"), bootcamp(5, "2027-06-01"));
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> validador.getValue().accept(cinco))
                .isInstanceOfSatisfying(BusinessException.class,
                        e -> assertThat(e.getTechnicalMessage()).isEqualTo(TechnicalMessage.LIMITE_INSCRIPCIONES));
    }

    @Test
    void rechazaSolicitudesInvalidasSinConsultarNada() {
        for (List<Long> ids : new List[]{null, List.of(), java.util.Arrays.asList(1L, null), List.of(0L), List.of(-3L)}) {
            StepVerifier.create(useCase.inscribir(7L, ids))
                    .expectErrorSatisfies(e -> assertThat(((BusinessException) e).getTechnicalMessage())
                            .isEqualTo(TechnicalMessage.INSCRIPCION_INVALIDA)).verify();
        }
        StepVerifier.create(useCase.inscribir(7L, List.of(1L, 1L)))
                .expectErrorSatisfies(e -> assertThat(((BusinessException) e).getTechnicalMessage())
                        .isEqualTo(TechnicalMessage.INSCRIPCION_DUPLICADA)).verify();
        StepVerifier.create(useCase.inscribir(7L, List.of(1L, 2L, 3L, 4L, 5L, 6L)))
                .expectErrorSatisfies(e -> assertThat(((BusinessException) e).getTechnicalMessage())
                        .isEqualTo(TechnicalMessage.LIMITE_INSCRIPCIONES)).verify();
        verifyNoInteractions(personas, bootcamps, inscripciones, reporte);
    }

    @Test
    void personaInexistenteNoConsultaBootcamps() {
        when(personas.consultarPorId(9L)).thenReturn(Mono.empty());
        StepVerifier.create(useCase.inscribir(9L, List.of(1L)))
                .expectErrorSatisfies(e -> assertThat(((BusinessException) e).getTechnicalMessage())
                        .isEqualTo(TechnicalMessage.PERSONA_NO_ENCONTRADA)).verify();
        verifyNoInteractions(bootcamps, inscripciones, reporte);
    }

    @Test
    void bootcampInexistenteONoDisponibleNoGuardaNada() {
        when(bootcamps.consultarPorId(1L)).thenReturn(Mono.just(bootcamp(1, "2027-02-01")));
        when(bootcamps.consultarPorId(2L)).thenReturn(Mono.empty());
        StepVerifier.create(useCase.inscribir(7L, List.of(1L, 2L)))
                .expectErrorSatisfies(e -> assertThat(((BusinessException) e).getTechnicalMessage())
                        .isEqualTo(TechnicalMessage.BOOTCAMP_NO_ENCONTRADO)).verify();
        when(bootcamps.consultarPorId(2L)).thenReturn(Mono.error(new TechnicalException(TechnicalMessage.BOOTCAMP_NO_DISPONIBLE)));
        StepVerifier.create(useCase.inscribir(7L, List.of(1L, 2L)))
                .expectErrorSatisfies(e -> assertThat(((TechnicalException) e).getTechnicalMessage())
                        .isEqualTo(TechnicalMessage.BOOTCAMP_NO_DISPONIBLE)).verify();
        verify(inscripciones, never()).inscribir(anyLong(), any(), any(), any());
    }

    @Test
    void rechazaBootcampFinalizadoSinGuardar() {
        when(bootcamps.consultarPorId(3L)).thenReturn(Mono.just(bootcamp(3, "2027-01-01")));
        StepVerifier.create(useCase.inscribir(7L, List.of(3L)))
                .expectErrorSatisfies(e -> assertThat(((BusinessException) e).getTechnicalMessage())
                        .isEqualTo(TechnicalMessage.BOOTCAMP_FINALIZADO)).verify();
        verify(inscripciones, never()).inscribir(anyLong(), any(), any(), any());
    }

    @Test
    void usaLaFechaDeBogotaParaDecidirSiFinalizo() {
        Clock casiMedianoche = Clock.fixed(Instant.parse("2027-01-11T03:30:00Z"), ZoneId.of("America/Bogota"));
        InscribirPersonaUseCase tarde = new InscribirPersonaUseCase(personas, bootcamps, inscripciones, reporte, casiMedianoche);
        when(bootcamps.consultarPorId(4L)).thenReturn(Mono.just(bootcamp(4, "2027-01-06")));
        when(inscripciones.inscribir(anyLong(), any(), any(), any())).thenReturn(Mono.just(List.of()));
        StepVerifier.create(tarde.inscribir(7L, List.of(4L))).expectNext(List.of()).verifyComplete();
    }

    @Test
    void avisaAlReporteConLaPersonaYLasInscripcionesConfirmadas() {
        Bootcamp uno = bootcamp(1, "2027-02-01");
        when(bootcamps.consultarPorId(1L)).thenReturn(Mono.just(uno));
        List<Inscripcion> guardadas = List.of(new Inscripcion(1L, 7L, uno));
        when(inscripciones.inscribir(anyLong(), any(), any(), any())).thenReturn(Mono.just(guardadas));

        StepVerifier.create(useCase.inscribir(7L, List.of(1L))).expectNext(guardadas).verifyComplete();

        verify(reporte).notificarInscripciones(new Persona(7L, "Ana", new Correo("ana@example.com")), guardadas);
    }

    @Test
    void noAvisaAlReporteSiLaInscripcionNoSeConfirma() {
        when(bootcamps.consultarPorId(1L)).thenReturn(Mono.just(bootcamp(1, "2027-02-01")));
        when(inscripciones.inscribir(anyLong(), any(), any(), any()))
                .thenReturn(Mono.error(new BusinessException(TechnicalMessage.INSCRIPCION_SOLAPADA)));
        StepVerifier.create(useCase.inscribir(7L, List.of(1L))).expectError(BusinessException.class).verify();

        when(bootcamps.consultarPorId(2L)).thenReturn(Mono.empty());
        StepVerifier.create(useCase.inscribir(7L, List.of(2L))).expectError(BusinessException.class).verify();

        when(bootcamps.consultarPorId(3L)).thenReturn(Mono.just(bootcamp(3, "2027-01-01")));
        StepVerifier.create(useCase.inscribir(7L, List.of(3L))).expectError(BusinessException.class).verify();

        verify(reporte, never()).notificarInscripciones(any(), any());
    }
}

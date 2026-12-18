package com.example.resilient_api;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.domain.model.Bootcamp;
import com.example.resilient_api.domain.model.PoliticaInscripcion;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InscripcionDominioTest {
    static final LocalDate HOY = LocalDate.of(2027, 1, 10);

    static Bootcamp bootcamp(long id, String desde, int dias, String inicio, String fin) {
        return new Bootcamp(id, "Bootcamp " + id, LocalDate.parse(desde), dias,
                LocalTime.parse(inicio), LocalTime.parse(fin));
    }

    static void assertMensaje(Runnable accion, TechnicalMessage esperado) {
        assertThatThrownBy(accion::run).isInstanceOfSatisfying(BusinessException.class,
                error -> assertThat(error.getTechnicalMessage()).isEqualTo(esperado));
    }

    @Test
    void calculaFechaFinIncluyendoElUltimoDia() {
        assertThat(bootcamp(1, "2027-01-15", 30, "08:00", "12:00").fechaFin()).isEqualTo(LocalDate.of(2027, 2, 13));
        assertThat(bootcamp(1, "2027-01-15", 1, "08:00", "12:00").fechaFin()).isEqualTo(LocalDate.of(2027, 1, 15));
    }

    @Test
    void finalizaDespuesDeSuUltimoDia() {
        Bootcamp b = bootcamp(1, "2027-01-05", 5, "08:00", "12:00");
        assertThat(b.haFinalizado(LocalDate.of(2027, 1, 9))).isFalse();
        assertThat(b.haFinalizado(LocalDate.of(2027, 1, 10))).isTrue();
    }

    @Test
    void rechazaDatosIncoherentesDeBootcamp() {
        assertThatThrownBy(() -> bootcamp(1, "2027-01-15", 30, "12:00", "12:00")).isInstanceOf(TechnicalException.class);
        assertThatThrownBy(() -> bootcamp(1, "2027-01-15", 0, "08:00", "12:00")).isInstanceOf(TechnicalException.class);
        assertThatThrownBy(() -> new Bootcamp(null, "x", HOY, 1, LocalTime.of(8, 0), LocalTime.of(9, 0)))
                .isInstanceOf(TechnicalException.class);
    }

    @Test
    void permiteMismoDiaEnHorariosDistintosYContiguos() {
        Bootcamp manana = bootcamp(1, "2027-01-15", 10, "08:00", "12:00");
        assertThat(manana.seSolapaCon(bootcamp(2, "2027-01-15", 10, "12:00", "16:00"))).isFalse();
        assertThat(bootcamp(2, "2027-01-15", 10, "12:00", "16:00").seSolapaCon(manana)).isFalse();
        assertThat(manana.seSolapaCon(bootcamp(3, "2027-01-15", 10, "14:00", "18:00"))).isFalse();
    }

    @Test
    void detectaSolapamientoCuandoCruzanDiasYHorarios() {
        Bootcamp base = bootcamp(1, "2027-01-15", 10, "08:00", "12:00");
        assertThat(base.seSolapaCon(bootcamp(2, "2027-01-20", 10, "11:59", "14:00"))).isTrue();
        assertThat(base.seSolapaCon(bootcamp(3, "2027-01-15", 10, "08:00", "12:00"))).isTrue();
        assertThat(base.seSolapaCon(bootcamp(4, "2027-01-10", 6, "09:00", "10:00"))).isTrue();
    }

    @Test
    void noSolapaCuandoLasFechasNoSeCruzan() {
        Bootcamp base = bootcamp(1, "2027-01-15", 10, "08:00", "12:00");
        assertThat(base.seSolapaCon(bootcamp(2, "2027-01-25", 5, "08:00", "12:00"))).isFalse();
        assertThat(base.seSolapaCon(bootcamp(3, "2027-01-05", 10, "08:00", "12:00"))).isFalse();
        assertThat(base.seSolapaCon(bootcamp(4, "2027-01-24", 5, "08:00", "12:00"))).isTrue();
    }

    @Test
    void permiteCincoActivasYRechazaLaSexta() {
        List<Bootcamp> cuatro = List.of(
                bootcamp(1, "2027-02-01", 3, "08:00", "09:00"), bootcamp(2, "2027-03-01", 3, "08:00", "09:00"),
                bootcamp(3, "2027-04-01", 3, "08:00", "09:00"), bootcamp(4, "2027-05-01", 3, "08:00", "09:00"));
        Bootcamp quinto = bootcamp(5, "2027-06-01", 3, "08:00", "09:00");
        Bootcamp sexto = bootcamp(6, "2027-07-01", 3, "08:00", "09:00");
        assertThatCode(() -> PoliticaInscripcion.validar(cuatro, List.of(quinto))).doesNotThrowAnyException();
        List<Bootcamp> cinco = List.of(cuatro.get(0), cuatro.get(1), cuatro.get(2), cuatro.get(3), quinto);
        assertMensaje(() -> PoliticaInscripcion.validar(cinco, List.of(sexto)), TechnicalMessage.LIMITE_INSCRIPCIONES);
        assertMensaje(() -> PoliticaInscripcion.validar(cuatro, List.of(quinto, sexto)),
                TechnicalMessage.LIMITE_INSCRIPCIONES);
    }

    @Test
    void rechazaDuplicadasYSolapadasEntreSolicitadas() {
        Bootcamp a = bootcamp(1, "2027-02-01", 3, "08:00", "12:00");
        assertMensaje(() -> PoliticaInscripcion.validar(List.of(a), List.of(a)), TechnicalMessage.INSCRIPCION_DUPLICADA);
        Bootcamp solapado = bootcamp(2, "2027-02-02", 3, "10:00", "14:00");
        assertMensaje(() -> PoliticaInscripcion.validar(List.of(a), List.of(solapado)),
                TechnicalMessage.INSCRIPCION_SOLAPADA);
        Bootcamp b = bootcamp(3, "2027-02-02", 3, "11:00", "13:00");
        assertMensaje(() -> PoliticaInscripcion.validar(List.of(), List.of(solapado, b)),
                TechnicalMessage.INSCRIPCION_SOLAPADA);
    }

    @Test
    void rechazaSolicitadosFinalizadosOMasDeCinco() {
        Bootcamp pasado = bootcamp(1, "2027-01-01", 5, "08:00", "09:00");
        assertMensaje(() -> PoliticaInscripcion.validarSolicitados(List.of(pasado), HOY),
                TechnicalMessage.BOOTCAMP_FINALIZADO);
        List<Bootcamp> seis = List.of(pasado, pasado, pasado, pasado, pasado, pasado);
        assertMensaje(() -> PoliticaInscripcion.validarSolicitados(seis, HOY), TechnicalMessage.LIMITE_INSCRIPCIONES);
        Bootcamp enCurso = bootcamp(2, "2027-01-08", 3, "08:00", "09:00");
        assertThatCode(() -> PoliticaInscripcion.validarSolicitados(List.of(enCurso), HOY)).doesNotThrowAnyException();
    }
}

package com.example.resilient_api.domain.model;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.TechnicalException;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Datos de un bootcamp necesarios para inscribir personas. El horario es diario: el bootcamp
 * ocurre cada dia entre {@code fechaLanzamiento} y {@link #fechaFin()} de {@code horaInicio}
 * a {@code horaFin}, siempre en la zona America/Bogota.
 */
public record Bootcamp(Long id, String nombre, LocalDate fechaLanzamiento, Integer duracionDias,
                       LocalTime horaInicio, LocalTime horaFin) {
    public Bootcamp {
        if (id == null || id <= 0 || nombre == null || nombre.isBlank() || fechaLanzamiento == null
                || duracionDias == null || duracionDias <= 0 || horaInicio == null || horaFin == null
                || !horaInicio.isBefore(horaFin)) {
            throw new TechnicalException(TechnicalMessage.BOOTCAMP_NO_DISPONIBLE);
        }
    }

    public LocalDate fechaFin() {
        return fechaLanzamiento.plusDays(duracionDias - 1L);
    }

    public boolean haFinalizado(LocalDate hoy) {
        return fechaFin().isBefore(hoy);
    }

    /**
     * Hay solapamiento si los rangos de fechas se cruzan y los horarios diarios se cruzan por mas
     * de un instante. Un bootcamp que termina justo cuando empieza otro no se solapa.
     */
    public boolean seSolapaCon(Bootcamp otro) {
        boolean fechasCruzadas = !fechaLanzamiento.isAfter(otro.fechaFin())
                && !otro.fechaLanzamiento.isAfter(fechaFin());
        boolean horasCruzadas = horaInicio.isBefore(otro.horaFin) && otro.horaInicio.isBefore(horaFin);
        return fechasCruzadas && horasCruzadas;
    }
}

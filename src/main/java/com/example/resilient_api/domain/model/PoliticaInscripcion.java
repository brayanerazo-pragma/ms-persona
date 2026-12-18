package com.example.resilient_api.domain.model;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Reglas de negocio de la inscripcion: maximo de bootcamps activos y ausencia de solapamientos. */
public final class PoliticaInscripcion {
    public static final int MAXIMO_ACTIVAS = 5;

    private PoliticaInscripcion() {
    }

    /** Valida los bootcamps solicitados antes de consultar inscripciones existentes. */
    public static void validarSolicitados(List<Bootcamp> solicitados, LocalDate hoy) {
        if (solicitados.size() > MAXIMO_ACTIVAS) {
            throw new BusinessException(TechnicalMessage.LIMITE_INSCRIPCIONES);
        }
        if (solicitados.stream().anyMatch(bootcamp -> bootcamp.haFinalizado(hoy))) {
            throw new BusinessException(TechnicalMessage.BOOTCAMP_FINALIZADO);
        }
    }

    /**
     * Valida los bootcamps solicitados frente a las inscripciones activas (en curso o futuras)
     * de la persona. Debe ejecutarse con la persona bloqueada para respetar el limite en concurrencia.
     */
    public static void validar(List<Bootcamp> activas, List<Bootcamp> solicitados) {
        for (Bootcamp solicitado : solicitados) {
            if (activas.stream().anyMatch(activa -> activa.id().equals(solicitado.id()))) {
                throw new BusinessException(TechnicalMessage.INSCRIPCION_DUPLICADA);
            }
        }
        if (activas.size() + solicitados.size() > MAXIMO_ACTIVAS) {
            throw new BusinessException(TechnicalMessage.LIMITE_INSCRIPCIONES);
        }
        List<Bootcamp> todas = new ArrayList<>(activas);
        for (Bootcamp solicitado : solicitados) {
            if (todas.stream().anyMatch(solicitado::seSolapaCon)) {
                throw new BusinessException(TechnicalMessage.INSCRIPCION_SOLAPADA);
            }
            todas.add(solicitado);
        }
    }
}

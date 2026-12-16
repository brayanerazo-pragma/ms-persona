package com.example.resilient_api.domain.model;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;

public record Persona(Long id, String nombre, Correo correo) {
    public Persona {
        nombre = normalize(nombre);
        if (nombre == null || nombre.isBlank() || nombre.codePointCount(0, nombre.length()) > 100
                || correo == null) {
            throw new BusinessException(TechnicalMessage.PERSONA_INVALIDA);
        }
    }

    private static String normalize(String value) {
        return value == null ? null : value.strip();
    }
}

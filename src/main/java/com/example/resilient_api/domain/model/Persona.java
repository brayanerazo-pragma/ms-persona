package com.example.resilient_api.domain.model;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;

public record Persona(Long id, String nombre, String correo) {
    public Persona {
        nombre = normalize(nombre);
        correo = normalize(correo);
        if (nombre == null || nombre.isBlank() || nombre.codePointCount(0, nombre.length()) > 100
                || correo == null || correo.isBlank() || correo.codePointCount(0, correo.length()) > 100
                || !correo.matches("[^@\\s]+@[^@\\s]+")) {
            throw new BusinessException(TechnicalMessage.PERSONA_INVALIDA);
        }
    }

    private static String normalize(String value) {
        return value == null ? null : value.strip();
    }
}

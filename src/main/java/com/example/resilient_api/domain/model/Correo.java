package com.example.resilient_api.domain.model;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;

import java.util.regex.Pattern;

public record Correo(String valor) {
    private static final Pattern LOCAL = Pattern.compile(
            "[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+(?:\\.[A-Za-z0-9!#$%&'*+/=?^_`{|}~-]+)*+");
    private static final Pattern ETIQUETA_DOMINIO = Pattern.compile(
            "[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?");

    public Correo {
        valor = valor == null ? null : valor.strip();
        if (!esValido(valor)) {
            throw new BusinessException(TechnicalMessage.PERSONA_INVALIDA);
        }
    }

    private static boolean esValido(String correo) {
        if (correo == null || correo.length() > 100) {
            return false;
        }
        int arroba = correo.indexOf('@');
        if (arroba <= 0 || arroba > 64 || arroba != correo.lastIndexOf('@')
                || !LOCAL.matcher(correo.substring(0, arroba)).matches()) {
            return false;
        }
        String dominio = correo.substring(arroba + 1);
        for (String etiqueta : dominio.split("\\.", -1)) {
            if (!ETIQUETA_DOMINIO.matcher(etiqueta).matches()) {
                return false;
            }
        }
        return true;
    }
}

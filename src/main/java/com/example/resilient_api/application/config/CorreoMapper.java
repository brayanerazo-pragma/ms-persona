package com.example.resilient_api.application.config;

import com.example.resilient_api.domain.model.Correo;
import org.springframework.stereotype.Component;

@Component
public class CorreoMapper {
    public Correo toDomain(String valor) {
        return new Correo(valor);
    }

    public String toString(Correo correo) {
        return correo == null ? null : correo.valor();
    }
}

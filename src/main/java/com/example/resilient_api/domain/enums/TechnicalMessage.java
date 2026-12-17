package com.example.resilient_api.domain.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
@Getter
public enum TechnicalMessage {

    INTERNAL_ERROR("500","Something went wrong, please try again", ""),
    INTERNAL_ERROR_IN_ADAPTERS("PRC501","Something went wrong in adapters, please try again", ""),
    INVALID_REQUEST("400", "Bad Request, please verify data", ""),
    INVALID_PARAMETERS(INVALID_REQUEST.getCode(), "Bad Parameters, please verify data", ""),
    INVALID_EMAIL("403", "Invalid email, please verify", "email"),
    INVALID_MESSAGE_ID("404", "Invalid Message ID, please verify", "messageId"),
    UNSUPPORTED_OPERATION("501", "Method not supported, please try again", ""),
    PERSONA_INVALIDA("400", "Datos de persona invalidos", ""),
    PERSONA_ID_INVALIDO("400", "Identificador de persona invalido", "id"),
    PERSONA_NO_ENCONTRADA("404", "Persona no encontrada", "id"),
    ROL_NO_PERMITIDO("403", "Rol no autorizado para esta operacion", ""),
    CORREO_DUPLICADO("409", "El correo ya esta registrado", "correo"),
    ADAPTER_RESPONSE_NOT_FOUND("404-0", "invalid email, please verify", "");

    private final String code;
    private final String message;
    private final String param;
}
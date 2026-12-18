package com.example.resilient_api.infrastructure.entrypoints.handler;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.exceptions.TechnicalException;
import com.example.resilient_api.infrastructure.entrypoints.util.APIResponse;
import com.example.resilient_api.infrastructure.entrypoints.util.ErrorDTO;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebInputException;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Component
public class ErrorResponseTranslator {
    private static final Map<TechnicalMessage, HttpStatus> BUSINESS_STATUSES = Map.of(
            TechnicalMessage.CORREO_DUPLICADO, HttpStatus.CONFLICT,
            TechnicalMessage.PERSONA_NO_ENCONTRADA, HttpStatus.NOT_FOUND,
            TechnicalMessage.BOOTCAMP_NO_ENCONTRADO, HttpStatus.NOT_FOUND,
            TechnicalMessage.INSCRIPCION_DUPLICADA, HttpStatus.CONFLICT,
            TechnicalMessage.INSCRIPCION_SOLAPADA, HttpStatus.CONFLICT,
            TechnicalMessage.LIMITE_INSCRIPCIONES, HttpStatus.CONFLICT,
            TechnicalMessage.BOOTCAMP_FINALIZADO, HttpStatus.CONFLICT
    );

    public ErrorResponse translate(Throwable exception) {
        if (exception instanceof BusinessException business) {
            TechnicalMessage message = business.getTechnicalMessage();
            return apiError(BUSINESS_STATUSES.getOrDefault(message, HttpStatus.BAD_REQUEST), message);
        }
        if (exception instanceof TechnicalException technical
                && technical.getTechnicalMessage() == TechnicalMessage.BOOTCAMP_NO_DISPONIBLE) {
            return apiError(HttpStatus.SERVICE_UNAVAILABLE, TechnicalMessage.BOOTCAMP_NO_DISPONIBLE);
        }
        if (exception instanceof ServerWebInputException) {
            return apiError(HttpStatus.BAD_REQUEST, TechnicalMessage.PERSONA_INVALIDA);
        }
        if (exception instanceof ResponseStatusException statusException
                && statusException.getStatusCode().is4xxClientError()) {
            return new ErrorResponse(statusException.getStatusCode(), statusException.getBody(),
                    statusException.getHeaders());
        }
        return apiError(HttpStatus.INTERNAL_SERVER_ERROR, TechnicalMessage.INTERNAL_ERROR);
    }

    public ErrorResponse forbidden(TechnicalMessage message) {
        return apiError(HttpStatus.FORBIDDEN, message);
    }

    private ErrorResponse apiError(HttpStatus status, TechnicalMessage message) {
        ErrorDTO error = ErrorDTO.builder().code(message.getCode()).message(message.getMessage())
                .param(message.getParam()).build();
        APIResponse body = APIResponse.builder().code(message.getCode()).message(message.getMessage())
                .date(Instant.now().toString()).errors(List.of(error)).build();
        return new ErrorResponse(status, body, HttpHeaders.EMPTY);
    }

    public record ErrorResponse(HttpStatusCode status, Object body, HttpHeaders headers) {
    }
}

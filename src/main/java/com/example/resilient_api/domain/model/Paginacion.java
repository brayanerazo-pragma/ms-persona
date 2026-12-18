package com.example.resilient_api.domain.model;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;

public record Paginacion(int page, int size) {
    public static final int SIZE_MAXIMO = 100;

    public Paginacion {
        if (page < 0 || size < 1 || size > SIZE_MAXIMO) {
            throw new BusinessException(TechnicalMessage.INVALID_PARAMETERS);
        }
    }

    public long offset() {
        return (long) page * size;
    }
}

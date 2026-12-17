package com.example.resilient_api.infrastructure.entrypoints.mapper;

import com.example.resilient_api.domain.enums.TechnicalMessage;
import com.example.resilient_api.domain.exceptions.BusinessException;
import com.example.resilient_api.domain.model.Paginacion;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;

import java.util.List;
import java.util.regex.Pattern;

@Component
public class PaginacionRequestMapper {
    private static final Pattern ENTERO = Pattern.compile("\\d+");
    private static final int PAGE_POR_DEFECTO = 0;
    private static final int SIZE_POR_DEFECTO = 20;

    public Paginacion toDomain(ServerRequest request) {
        return new Paginacion(parametro(request, "page", PAGE_POR_DEFECTO),
                parametro(request, "size", SIZE_POR_DEFECTO));
    }

    private int parametro(ServerRequest request, String nombre, int valorPorDefecto) {
        List<String> valores = request.queryParams().get(nombre);
        if (valores == null) {
            return valorPorDefecto;
        }
        if (valores.size() != 1 || !ENTERO.matcher(valores.get(0)).matches()) {
            throw new BusinessException(TechnicalMessage.INVALID_PARAMETERS);
        }
        try {
            return Integer.parseInt(valores.get(0));
        } catch (NumberFormatException exception) {
            throw new BusinessException(TechnicalMessage.INVALID_PARAMETERS);
        }
    }
}

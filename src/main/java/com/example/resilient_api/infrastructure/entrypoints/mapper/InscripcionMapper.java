package com.example.resilient_api.infrastructure.entrypoints.mapper;

import com.example.resilient_api.application.config.MapStructConfig;
import com.example.resilient_api.domain.model.Inscripcion;
import com.example.resilient_api.infrastructure.entrypoints.dto.InscripcionResponse;
import com.example.resilient_api.infrastructure.entrypoints.dto.InscripcionesResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(config = MapStructConfig.class)
public interface InscripcionMapper {
    @Mapping(target = "bootcampId", source = "bootcamp.id")
    @Mapping(target = "nombre", source = "bootcamp.nombre")
    @Mapping(target = "fechaLanzamiento", source = "bootcamp.fechaLanzamiento")
    @Mapping(target = "duracionDias", source = "bootcamp.duracionDias")
    @Mapping(target = "fechaFin", expression = "java(inscripcion.bootcamp().fechaFin())")
    @Mapping(target = "horaInicio", source = "bootcamp.horaInicio")
    @Mapping(target = "horaFin", source = "bootcamp.horaFin")
    InscripcionResponse toResponse(Inscripcion inscripcion);

    default InscripcionesResponse toResponse(Long personaId, List<Inscripcion> inscripciones) {
        return new InscripcionesResponse(personaId, inscripciones.stream().map(this::toResponse).toList());
    }
}

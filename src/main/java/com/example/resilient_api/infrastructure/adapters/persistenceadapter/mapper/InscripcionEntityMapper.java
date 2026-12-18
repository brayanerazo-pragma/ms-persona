package com.example.resilient_api.infrastructure.adapters.persistenceadapter.mapper;

import com.example.resilient_api.application.config.MapStructConfig;
import com.example.resilient_api.domain.model.Bootcamp;
import com.example.resilient_api.domain.model.Inscripcion;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.entity.InscripcionEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapStructConfig.class)
public interface InscripcionEntityMapper {
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "bootcampId", source = "bootcamp.id")
    @Mapping(target = "bootcampNombre", source = "bootcamp.nombre")
    @Mapping(target = "fechaLanzamiento", source = "bootcamp.fechaLanzamiento")
    @Mapping(target = "duracionDias", source = "bootcamp.duracionDias")
    @Mapping(target = "fechaFin", expression = "java(inscripcion.bootcamp().fechaFin())")
    @Mapping(target = "horaInicio", source = "bootcamp.horaInicio")
    @Mapping(target = "horaFin", source = "bootcamp.horaFin")
    InscripcionEntity toNewEntity(Inscripcion inscripcion);

    default Inscripcion toDomain(InscripcionEntity entity) {
        return new Inscripcion(entity.id(), entity.personaId(), toBootcamp(entity));
    }

    default Bootcamp toBootcamp(InscripcionEntity entity) {
        return new Bootcamp(entity.bootcampId(), entity.bootcampNombre(), entity.fechaLanzamiento(),
                entity.duracionDias(), entity.horaInicio(), entity.horaFin());
    }
}

package com.example.resilient_api.infrastructure.adapters.persistenceadapter.mapper;

import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.application.config.MapStructConfig;
import com.example.resilient_api.application.config.CorreoMapper;
import com.example.resilient_api.infrastructure.adapters.persistenceadapter.entity.PersonaEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapStructConfig.class, uses = CorreoMapper.class)
public interface PersonaEntityMapper {
    @Mapping(target = "id", ignore = true)
    PersonaEntity toNewEntity(Persona persona);

    Persona toDomain(PersonaEntity entity);
}

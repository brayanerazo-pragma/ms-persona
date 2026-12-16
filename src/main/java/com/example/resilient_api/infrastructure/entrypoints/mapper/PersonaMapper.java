package com.example.resilient_api.infrastructure.entrypoints.mapper;

import com.example.resilient_api.domain.model.Persona;
import com.example.resilient_api.application.config.MapStructConfig;
import com.example.resilient_api.application.config.CorreoMapper;
import com.example.resilient_api.infrastructure.entrypoints.dto.PersonaResponse;
import com.example.resilient_api.infrastructure.entrypoints.dto.RegistrarPersonaRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(config = MapStructConfig.class, uses = CorreoMapper.class)
public interface PersonaMapper {
    @Mapping(target = "id", ignore = true)
    Persona toDomain(RegistrarPersonaRequest request);
    PersonaResponse toResponse(Persona persona);
}

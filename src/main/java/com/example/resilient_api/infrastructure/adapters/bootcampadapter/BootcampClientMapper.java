package com.example.resilient_api.infrastructure.adapters.bootcampadapter;

import com.example.resilient_api.application.config.MapStructConfig;
import com.example.resilient_api.domain.model.Bootcamp;
import org.mapstruct.Mapper;

@Mapper(config = MapStructConfig.class)
public interface BootcampClientMapper {
    Bootcamp toDomain(BootcampClientDto dto);
}
